package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.PromptUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.UserUseCase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Daftar pengguna (khusus admin) lengkap dengan ringkasan aktivitas tiap pengguna. */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengguna")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    /** Ringkasan aktivitas satu pengguna untuk ditampilkan di tabel. */
    private record UserStats(int challenges, int prompts, int donePrompts, int artworks) {
    }

    private final IUserRepository userRepository;

    public UsersView(UserUseCase userUseCase, ChallengeUseCase challengeUseCase,
                     PromptUseCase promptUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        setWidthFull();
        addClassName("ac-page");
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "var(--ac-bg)");

        List<User> users = userUseCase.listUsers();
        // Dihitung sekali per pengguna agar kolom-kolom tidak menjalankan query berulang.
        Map<Integer, UserStats> stats = new HashMap<>();
        int totalChallenges = 0;
        int totalArtworks = 0;
        for (User user : users) {
            ChallengeUseCase.Summary summary = challengeUseCase.getSummary(user.getId());
            int artworks = promptUseCase.listArtworks(user.getId()).size();
            stats.put(user.getId(), new UserStats(summary.totalChallenges(), summary.totalPrompts(),
                    summary.donePrompts(), artworks));
            totalChallenges += summary.totalChallenges();
            totalArtworks += artworks;
        }

        Grid<User> grid = new Grid<>(User.class, false);
        grid.addComponentColumn(UsersView::avatarCell).setHeader("Foto").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(User::getId).setHeader("ID").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(User::getUsername).setHeader("Username").setFlexGrow(1);
        grid.addColumn(User::getFullName).setHeader("Nama").setFlexGrow(1);
        grid.addColumn(user -> user.isAdmin() ? "Admin" : "Pengguna").setHeader("Role").setAutoWidth(true);
        grid.addColumn(user -> stats.get(user.getId()).challenges()).setHeader("Challenge").setAutoWidth(true);
        grid.addColumn(user -> stats.get(user.getId()).donePrompts() + " / " + stats.get(user.getId()).prompts())
                .setHeader("Prompt selesai").setAutoWidth(true);
        grid.addColumn(user -> stats.get(user.getId()).artworks()).setHeader("Karya").setAutoWidth(true);
        grid.addComponentColumn(user -> {
            Button open = new Button("Lihat Challenge", event ->
                    UI.getCurrent().navigate(UserChallengesView.class, user.getId()));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            open.getStyle().set("cursor", "pointer");
            open.getElement().setAttribute("aria-label", "Lihat challenge " + user.getUsername());
            return open;
        }).setHeader("Tindakan").setAutoWidth(true).setFlexGrow(0);

        grid.setItems(users);
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        GridStyles.apply(grid);

        H1 title = new H1("Daftar Pengguna");
        title.getStyle().set("margin", "0");
        Paragraph subtitle = new Paragraph(users.size() + " pengguna · " + totalChallenges + " challenge · "
                + totalArtworks + " karya. Admin dapat membuka challenge pengguna lain (hanya melihat).");
        subtitle.getStyle().set("margin", "0").set("color", "var(--ac-ink-soft)");

        add(PageCard.wrap(title, subtitle, grid));
    }

    /** Foto pengguna; bila belum ada foto tampil lingkaran inisial, bila gagal dimuat tampil placeholder. */
    private static Component avatarCell(User user) {
        if (user.getPhotoPath() == null || user.getPhotoPath().isBlank()) {
            String source = user.getFullName() == null || user.getFullName().isBlank()
                    ? user.getUsername() : user.getFullName();
            Span initial = new Span(source.substring(0, 1).toUpperCase());
            initial.getStyle()
                    .set("width", "40px")
                    .set("height", "40px")
                    .set("border-radius", "50%")
                    .set("display", "inline-flex")
                    .set("align-items", "center")
                    .set("justify-content", "center")
                    .set("background", "var(--ac-orange)")
                    .set("color", "var(--ac-ink)")
                    .set("border", "2px solid var(--ac-ink)")
                    .set("font-weight", "800")
                    .set("box-sizing", "border-box");
            initial.getElement().setAttribute("aria-label", "Belum ada foto");
            return initial;
        }
        Div wrapper = new Div(ImagePreviewDialog.clickableThumbnail(
                "/uploads/" + user.getPhotoPath(), "Foto " + user.getUsername(), "40px", "50%"));
        wrapper.getStyle().set("width", "40px");
        return wrapper;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser(userRepository).orElse(null);
        if (current == null || !current.isAdmin()) {
            event.forwardTo(ChallengeView.class);
        }
    }
}
