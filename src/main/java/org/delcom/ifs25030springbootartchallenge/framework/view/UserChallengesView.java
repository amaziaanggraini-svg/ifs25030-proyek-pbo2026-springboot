package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25030springbootartchallenge.adapter.presenter.ChallengePresenter;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.PromptUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.UserUseCase;

import java.util.Comparator;
import java.util.List;

/** Halaman admin: challenge milik pengguna lain (read-only). */
@Route(value = "user-challenges", layout = MainLayout.class)
@PageTitle("Challenge Pengguna")
public class UserChallengesView extends VerticalLayout implements HasUrlParameter<Integer> {

    private final UserUseCase userUseCase;
    private final ChallengeUseCase challengeUseCase;
    private final PromptUseCase promptUseCase;
    private final ChallengePresenter presenter;
    private final IUserRepository userRepository;
    private final Grid<Challenge> grid = new Grid<>(Challenge.class, false);
    private final H1 title = new H1("Challenge Pengguna");
    private final Paragraph empty = new Paragraph("Belum ada challenge.");

    public UserChallengesView(UserUseCase userUseCase, ChallengeUseCase challengeUseCase,
                              PromptUseCase promptUseCase, ChallengePresenter presenter,
                              IUserRepository userRepository) {
        this.userUseCase = userUseCase;
        this.challengeUseCase = challengeUseCase;
        this.promptUseCase = promptUseCase;
        this.presenter = presenter;
        this.userRepository = userRepository;

        setWidthFull();
        addClassName("ac-page");
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "var(--ac-bg)");

        title.getStyle().set("margin", "0");
        empty.getStyle().set("margin", "0").set("color", "var(--ac-ink-soft)");
        Paragraph readOnly = new Paragraph("Mode lihat saja: challenge pengguna lain tidak dapat diubah atau dihapus.");
        readOnly.getStyle().set("margin", "0").set("color", "var(--ac-ink-soft)");

        grid.addColumn(Challenge::getId).setHeader("ID").setAutoWidth(true).setFlexGrow(0)
                .setSortable(true).setComparator(Challenge::getId);
        grid.addComponentColumn(challenge -> TitleDialogs.titleCell(challenge, null, () -> 0, false, () -> { }))
                .setHeader("Judul").setFlexGrow(1).setWidth("260px")
                .setSortable(true)
                .setComparator(Comparator.comparing(Challenge::getTitle, String.CASE_INSENSITIVE_ORDER));
        grid.addColumn(challenge -> challenge.getDurationDays() + " hari").setHeader("Durasi").setAutoWidth(true);
        grid.addColumn(presenter::formatProgress).setHeader("Progres").setAutoWidth(true);
        grid.addColumn(challenge -> challenge.getSource().label()).setHeader("Sumber").setAutoWidth(true);
        grid.addComponentColumn(challenge -> {
            Button open = new Button("Lihat Prompt", event -> openPromptsDialog(challenge));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            open.getStyle().set("cursor", "pointer");
            return open;
        }).setHeader("Tindakan").setAutoWidth(true).setFlexGrow(0);
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        GridStyles.apply(grid);

        Div card = PageCard.wrap(title, readOnly, empty, grid);
        add(card);
    }

    private boolean isAdmin() {
        User current = AuthSession.currentUser(userRepository).orElse(null);
        return current != null && current.isAdmin();
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer userId) {
        if (!isAdmin()) {
            event.forwardTo(ChallengeView.class);
            return;
        }
        if (userId == null) {
            event.forwardTo(UsersView.class);
            return;
        }
        try {
            User owner = userUseCase.getUser(userId);
            title.setText("Challenge milik " + owner.getFullName() + " (@" + owner.getUsername() + ")");
            List<Challenge> challenges = challengeUseCase.getChallengesByUser(userId);
            grid.setItems(challenges);
            empty.setVisible(challenges.isEmpty());
            grid.setVisible(!challenges.isEmpty());
        } catch (EntityNotFoundException ex) {
            event.forwardTo(UsersView.class);
        }
    }

    private void openPromptsDialog(Challenge challenge) {
        Div body = new Div();
        body.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.5rem")
                .set("max-height", "60vh").set("overflow", "auto");
        for (Prompt prompt : promptUseCase.listPromptsForAdmin(challenge.getId())) {
            Paragraph line = new Paragraph(presenter.formatPromptLine(challenge, prompt));
            line.getStyle().set("margin", "0").set("color", "var(--ac-ink)");
            body.add(line);
        }
        Dialog dialog = new Dialog();
        Button close = new Button("Tutup", event -> dialog.close());
        AppDialogs.build(dialog, challenge.getTitle(), AppDialogs.Tone.PRIMARY, new ProgressBar(), body, close);
        dialog.open();
    }
}
