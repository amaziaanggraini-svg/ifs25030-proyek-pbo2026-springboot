package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25030springbootartchallenge.adapter.presenter.ChallengePresenter;
import org.delcom.ifs25030springbootartchallenge.adapter.storage.FileStorage;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.PromptUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Detail challenge: satu kartu per hari. Hanya pemilik yang boleh membuka. */
@Route(value = "challenge", layout = MainLayout.class)
@PageTitle("Detail Challenge")
public class ChallengeDetailView extends VerticalLayout implements HasUrlParameter<Integer> {

    private final ChallengeUseCase challengeUseCase;
    private final PromptUseCase promptUseCase;
    private final ChallengePresenter presenter;
    private final FileStorage fileStorage;
    private final IUserRepository userRepository;

    private final H1 title = new H1("Detail Challenge");
    private final Paragraph info = new Paragraph();
    private final Paragraph description = new Paragraph();
    private final ProgressBar loadingBar = new ProgressBar();
    private final Div cards = new Div();
    private Challenge challenge;
    private boolean busy;
    private final List<ImagePreviewDialog.Item> artworkItems = new ArrayList<>();
    private final Map<Integer, Integer> artworkIndex = new HashMap<>();

    public ChallengeDetailView(ChallengeUseCase challengeUseCase, PromptUseCase promptUseCase,
                               ChallengePresenter presenter, FileStorage fileStorage,
                               IUserRepository userRepository) {
        this.challengeUseCase = challengeUseCase;
        this.promptUseCase = promptUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.userRepository = userRepository;

        setWidthFull();
        addClassName("ac-page");
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "var(--ac-bg)");

        title.addClassName("ac-title");
        info.getStyle().set("margin", "0").set("color", "var(--ac-ink-soft)");
        description.addClassName("ac-title-desc");
        description.setVisible(false);
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setWidthFull();
        cards.setWidthFull();
        cards.addClassName("ac-day-list");

        Button back = new Button("Kembali ke daftar", VaadinIcon.ARROW_LEFT.create(),
                event -> UI.getCurrent().navigate(ChallengeView.class));
        back.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        back.getStyle().set("cursor", "pointer");

        Button rename = new Button("Ganti nama", VaadinIcon.EDIT.create(),
                event -> TitleDialogs.open(challenge, challengeUseCase, this::userId, true, this::reload));
        rename.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        rename.addClassName("ac-rename");
        rename.getElement().setAttribute("aria-label", "Ganti nama challenge");
        rename.getStyle().set("cursor", "pointer");
        Div titleRow = new Div(title, rename);
        titleRow.addClassName("ac-title-row");

        Button addPrompt = new Button("Tambah Prompt", VaadinIcon.PLUS.create(), event -> openAddPromptDialog());
        addPrompt.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addPrompt.addClassName("ac-add-prompt");
        addPrompt.getStyle().set("cursor", "pointer").set("align-self", "flex-start");
        addPrompt.getElement().setAttribute("aria-label", "Tambah prompt ke challenge ini");

        Div card = PageCard.wrap(back, titleRow, description, info, addPrompt, loadingBar, cards);
        add(card);
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer challengeId) {
        User current = AuthSession.currentUser(userRepository).orElse(null);
        if (current == null) {
            // MainLayout menampilkan form login.
            return;
        }
        if (challengeId == null) {
            event.forwardTo(ChallengeView.class);
            return;
        }
        try {
            challenge = challengeUseCase.getChallengeForUser(current.getId(), challengeId);
        } catch (EntityNotFoundException ex) {
            event.forwardTo(ChallengeView.class);
            return;
        }
        reload();
    }

    private int userId() {
        return AuthSession.currentUser(userRepository).orElseThrow().getId();
    }

    private void reload() {
        try {
            challenge = challengeUseCase.getChallengeForUser(userId(), challenge.getId());
            List<Prompt> prompts = promptUseCase.listPrompts(userId(), challenge.getId());
            title.setText(challenge.getTitle());
            boolean showDescription = challenge.getSource() != GenerationSource.MANUAL
                    && !"bebas".equals(challenge.getTheme())
                    && !challenge.getTitle().endsWith(challenge.getTheme())
                    && challenge.getTheme().length() > 0;
            description.setText(challenge.getTheme());
            description.setVisible(showDescription);
            info.setText(challenge.getMedium().label() + " · " + challenge.getDifficulty().label()
                    + " · Mulai " + presenter.formatDate(challenge.getStartDate())
                    + " · Progres " + presenter.formatProgress(challenge)
                    + " · Sumber " + challenge.getSource().label());
            collectArtworks(prompts);
            cards.removeAll();
            for (Prompt prompt : prompts) {
                cards.add(promptCard(prompt));
            }
        } catch (EntityNotFoundException ex) {
            UI.getCurrent().navigate(ChallengeView.class);
        }
    }

    /** Mengumpulkan karya challenge ini agar lightbox bisa berpindah antar karya. */
    private void collectArtworks(List<Prompt> prompts) {
        artworkItems.clear();
        artworkIndex.clear();
        for (Prompt prompt : prompts) {
            if (prompt.getArtworkPath() != null && !prompt.getArtworkPath().isBlank()) {
                artworkIndex.put(prompt.getId(), artworkItems.size());
                artworkItems.add(new ImagePreviewDialog.Item(
                        "/uploads/" + prompt.getArtworkPath(),
                        "Karya hari ke-" + prompt.getDayNumber(),
                        presenter.formatDayTitle(challenge, prompt),
                        null));
            }
        }
    }

    /** Karya satu hari: proporsional (tidak terpotong), klik untuk lightbox. */
    private Component artworkBlock(Prompt prompt) {
        Span label = new Span("Karya");
        label.addClassName("ac-artwork-label");
        Image image = Images.safe("/uploads/" + prompt.getArtworkPath(), "Karya hari ke-" + prompt.getDayNumber());
        image.getElement().setAttribute("title", "Klik untuk memperbesar");
        Images.activatable(image, "Perbesar karya hari ke-" + prompt.getDayNumber());
        int index = artworkIndex.get(prompt.getId());
        image.addClickListener(event -> ImagePreviewDialog.openGallery(artworkItems, index));
        Button remove = new Button("Hapus karya", VaadinIcon.TRASH.create(), event -> openDeleteArtworkDialog(prompt));
        remove.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        remove.getStyle().set("cursor", "pointer");
        remove.getElement().setAttribute("aria-label", "Hapus karya hari ke-" + prompt.getDayNumber());
        Div block = new Div(label, image, remove);
        block.addClassName("ac-artwork");
        return block;
    }

    private void openDeleteArtworkDialog(Prompt prompt) {
        Paragraph message = new Paragraph("Hapus karya untuk " + presenter.formatDayTitle(challenge, prompt)
                + "? Gambar yang diunggah akan dihapus permanen, prompt-nya tetap ada.");
        message.getStyle().set("margin", "0");
        Dialog dialog = new Dialog();
        ProgressBar bar = new ProgressBar();
        bar.setVisible(false);
        Button confirm = new Button("Hapus karya", VaadinIcon.TRASH.create());
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(event -> {
            try {
                String oldPath = promptUseCase.removeArtwork(userId(), prompt.getId());
                fileStorage.delete(oldPath);
                Notifications.success("Karya dihapus");
                dialog.close();
                reload();
            } catch (EntityNotFoundException | ValidationException ex) {
                dialog.close();
                Notifications.error(presenter.showValidationError(ex.getMessage()));
            }
        });
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        AppDialogs.build(dialog, "Menghapus Karya", AppDialogs.Tone.DANGER, bar, message, cancel, confirm);
        dialog.open();
    }

    // ------------------------------------------------------------------ kartu

    private Component promptCard(Prompt prompt) {
        H2 heading = new H2(presenter.formatDayTitle(challenge, prompt));
        heading.addClassName("ac-day-title");

        Span status = new Span(prompt.isDone() ? "Selesai" : "Belum selesai");
        status.addClassName("ac-status");
        status.addClassName(prompt.isDone() ? "ac-status-done" : "ac-status-todo");

        Div head = new Div(heading, status);
        head.addClassName("ac-day-head");

        // Teks dari AI/pengguna hanya lewat Span/Paragraph (teks), tidak pernah HTML.
        Div rows = new Div();
        rows.addClassName("ac-roller");
        rows.add(PromptFields.textRow("Subject", prompt.getText(), true,
                PromptFields.lockButton("prompt hari ke-" + prompt.getDayNumber(), prompt.isLocked(),
                        () -> toggleLock(prompt))));
        if (prompt.getMood() != null) {
            rows.add(PromptFields.textRow("Mood", prompt.getMood(), false, null));
        }
        if (prompt.getMedium() != null) {
            rows.add(PromptFields.textRow("Suggested medium", prompt.getMedium(), false, null));
        }
        if (prompt.getComposition() != null) {
            rows.add(PromptFields.textRow("Suggested composition", prompt.getComposition(), false, null));
        }
        if (!prompt.getPalette().isEmpty()) {
            rows.add(PromptFields.row("Color palette", PromptFields.swatches(prompt.getPalette()), null));
        }
        if (prompt.getTwist() != null && !prompt.getTwist().isBlank()) {
            rows.add(PromptFields.textRow("Optional constraint", prompt.getTwist(), false, null));
        }

        Div body = new Div(head, rows);
        body.addClassName("ac-day-body");
        if (prompt.getArtworkPath() != null && !prompt.getArtworkPath().isBlank()) {
            body.add(artworkBlock(prompt));
        }
        body.add(actions(prompt));

        Div card = new Div(body);
        card.addClassName("ac-day-card");
        if (prompt.isLocked()) {
            card.addClassName("ac-day-locked");
        }
        return card;
    }

    private void toggleLock(Prompt prompt) {
        try {
            promptUseCase.setLocked(userId(), prompt.getId(), !prompt.isLocked());
            Notifications.success(presenter.showLockSuccess(!prompt.isLocked()));
            reload();
        } catch (EntityNotFoundException ex) {
            Notifications.error(presenter.showValidationError(ex.getMessage()));
        }
    }

    private Component actions(Prompt prompt) {
        Button reroll = actionButton("Ganti prompt", VaadinIcon.REFRESH);
        boolean manual = challenge.getSource() == GenerationSource.MANUAL;
        reroll.setEnabled(!prompt.isDone() && !prompt.isLocked() && !manual);
        reroll.setVisible(!manual);
        reroll.addClickListener(event -> runAi(
                () -> promptUseCase.reroll(userId(), prompt.getId()),
                presenter.showRerollSuccess(prompt.getDayNumber())));

        Button twist = actionButton("Tambah twist", VaadinIcon.MAGIC);
        twist.setEnabled(!prompt.isLocked() && !manual);
        twist.setVisible(!manual);
        twist.addClickListener(event -> runAi(
                () -> promptUseCase.addTwist(userId(), prompt.getId()),
                presenter.showTwistSuccess(prompt.getDayNumber())));

        Button copy = actionButton("Salin prompt", VaadinIcon.COPY);
        copy.addClickListener(event -> {
            UI.getCurrent().getPage().executeJs("navigator.clipboard.writeText($0)", presenter.copyText(prompt));
            Notifications.success("Prompt disalin");
        });

        Button done = actionButton(prompt.isDone() ? "Batal selesai" : "Tandai selesai", VaadinIcon.CHECK);
        done.addClickListener(event -> toggleDone(prompt));

        Button upload = actionButton("Unggah karya", VaadinIcon.UPLOAD);
        upload.addClickListener(event -> openUploadDialog(prompt));

        FlexLayout row = new FlexLayout(reroll, twist, copy, done, upload);
        row.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        row.getStyle().set("gap", "0.5rem");
        return row;
    }

    private Button actionButton(String label, VaadinIcon icon) {
        Button button = new Button(label, icon.create());
        button.getStyle().set("cursor", "pointer");
        return button;
    }

    private void toggleDone(Prompt prompt) {
        try {
            boolean markDone = !prompt.isDone();
            promptUseCase.setDone(userId(), prompt.getId(), markDone);
            Notifications.success(presenter.showDoneSuccess(markDone));
            reload();
            if (markDone) {
                Confetti.burst();
            }
        } catch (EntityNotFoundException ex) {
            Notifications.error(presenter.showValidationError(ex.getMessage()));
        }
    }

    /** Reroll/twist memanggil AI (lambat): jalankan di thread lain, satu per satu. */
    private void runAi(java.util.concurrent.Callable<Prompt> call, String successMessage) {
        if (busy) {
            return;
        }
        busy = true;
        loadingBar.setVisible(true);
        AsyncTasks.run(
                call,
                result -> {
                    Notifications.success(successMessage);
                    reload();
                },
                message -> Notifications.error(presenter.showValidationError(message)),
                () -> {
                    busy = false;
                    loadingBar.setVisible(false);
                });
    }

    /**
     * Menambah prompt ke challenge yang sudah ada supaya tidak hanya satu: challenge manual diisi tulisan
     * sendiri (palet opsional), challenge lainnya ditambah otomatis oleh template/AI.
     */
    private void openAddPromptDialog() {
        boolean manual = challenge.getSource() == GenerationSource.MANUAL;
        Dialog dialog = new Dialog();
        ProgressBar bar = new ProgressBar();
        bar.setVisible(false);
        bar.setIndeterminate(true);
        bar.getElement().setAttribute("aria-label", "Sedang menambah prompt");

        Component body;
        java.util.function.Supplier<java.util.concurrent.Callable<Challenge>> taskFactory;
        if (manual) {
            TextArea text = new TextArea("Prompt baru");
            text.setWidthFull();
            text.setMinRows(3);
            text.setMaxLength(ChallengeUseCase.MAX_MANUAL_TEXT);
            text.setHelperText("Tulis idemu sendiri. Prompt ini menjadi hari berikutnya di challenge ini.");
            TextField colors = new TextField("Warna (opsional)");
            colors.setWidthFull();
            colors.setPlaceholder("mis. #FFEEB3, #F47321");
            colors.setHelperText("Kode hex dipisah koma, maksimal "
                    + ChallengeUseCase.MAX_MANUAL_COLORS + " warna.");
            body = new Div(text, colors);
            ((Div) body).getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.75rem");
            taskFactory = () -> {
                int userId = userId();
                int challengeId = challenge.getId();
                String value = text.getValue();
                java.util.List<PaletteColor> palette = parseColors(colors.getValue());
                return () -> challengeUseCase.addManualPrompt(userId, challengeId, value, palette);
            };
        } else {
            IntegerField count = new IntegerField("Jumlah prompt tambahan");
            count.setWidthFull();
            count.setMin(1);
            count.setMax(ChallengeUseCase.MAX_DAYS);
            count.setValue(1);
            count.setStepButtonsVisible(true);
            count.setHelperText("Dibuat otomatis dengan tema, medium, dan kesulitan yang sama, "
                    + "melanjutkan hari terakhir. Maksimal " + ChallengeUseCase.MAX_DAYS + " prompt per challenge.");
            body = count;
            taskFactory = () -> {
                int userId = userId();
                int challengeId = challenge.getId();
                int total = count.getValue() == null ? 0 : count.getValue();
                return () -> challengeUseCase.addGeneratedPrompts(userId, challengeId, total);
            };
        }

        Button save = new Button("Tambah", VaadinIcon.PLUS.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        save.addClickListener(event -> {
            if (busy) {
                return;
            }
            busy = true;
            bar.setVisible(true);
            save.setEnabled(false);
            AsyncTasks.run(
                    taskFactory.get(),
                    result -> {
                        dialog.close();
                        Notifications.success("Prompt ditambahkan. Total sekarang " + result.getTotalPrompts() + ".");
                        reload();
                    },
                    message -> {
                        bar.setVisible(false);
                        save.setEnabled(true);
                        Notifications.error(presenter.showValidationError(message));
                    },
                    () -> busy = false);
        });

        AppDialogs.build(dialog, "Tambah Prompt", AppDialogs.Tone.PRIMARY, bar, body, cancel, save);
        dialog.open();
    }

    /** Mengubah teks "#AABBCC, #112233" menjadi palet; entri yang bukan hex valid diabaikan. */
    private static java.util.List<PaletteColor> parseColors(String raw) {
        java.util.List<PaletteColor> colors = new ArrayList<>();
        if (raw == null) {
            return colors;
        }
        int index = 1;
        for (String part : raw.split("[,;\\s]+")) {
            String hex = part.trim();
            if (hex.matches("#?[0-9A-Fa-f]{6}")) {
                String normalized = hex.startsWith("#") ? hex : "#" + hex;
                PaletteColor.tryCreate("Warna " + index, normalized).ifPresent(colors::add);
                index++;
            }
        }
        return colors;
    }

    private void openUploadDialog(Prompt prompt) {
        AtomicReference<String> pendingName = new AtomicReference<>();
        AtomicReference<byte[]> pendingData = new AtomicReference<>();
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pendingName.set(metadata.fileName());
            pendingData.set(data);
        }));
        upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/webp");
        upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".webp");
        upload.setMaxFiles(1);

        Dialog dialog = new Dialog();
        ProgressBar bar = new ProgressBar();
        bar.setVisible(false);

        Button save = new Button("Simpan", VaadinIcon.CHECK.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(event -> {
            if (pendingData.get() == null) {
                Notifications.error(presenter.showValidationError("Pilih gambar terlebih dahulu"));
                return;
            }
            try {
                String path = fileStorage.store("artworks", pendingName.get(),
                        new ByteArrayInputStream(pendingData.get()));
                promptUseCase.attachArtwork(userId(), prompt.getId(), path);
                Notifications.success(presenter.showArtworkSuccess());
                dialog.close();
                reload();
            } catch (IOException | EntityNotFoundException ex) {
                Notifications.error(presenter.showValidationError(ex.getMessage()));
            }
        });
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        AppDialogs.build(dialog, "Unggah Karya", AppDialogs.Tone.PRIMARY, bar, upload, cancel, save);
        dialog.open();
    }
}
