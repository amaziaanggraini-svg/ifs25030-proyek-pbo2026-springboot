package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25030springbootartchallenge.adapter.storage.FileStorage;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.PromptUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.UserUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil")
public class ProfileView extends VerticalLayout {

    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;
    private final Image photoPreview = new Image();
    private final Span photoInitial = new Span();
    private final Div photoFrame = new Div();
    private final Span photoPlaceholder = new Span("Belum ada foto profil. Upload foto di bawah.");
    private final Span sideName = new Span();

    public ProfileView(UserUseCase userUseCase, FileStorage fileStorage, IUserRepository userRepository,
                       ChallengeUseCase challengeUseCase, PromptUseCase promptUseCase) {
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        setWidthFull();
        addClassName("ac-page");
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "var(--ac-bg)");

        User user = AuthSession.currentUser(userRepository).orElse(null);
        if (user == null) {
            // MainLayout akan mengarahkan ke /login.
            return;
        }

        TextField fullName = new TextField("Nama Lengkap");
        fullName.setWidthFull();
        fullName.setValue(user.getFullName());

        TextField username = new TextField("Username");
        username.setWidthFull();
        username.setValue(user.getUsername());
        username.setReadOnly(true);

        PasswordField password = new PasswordField("Password Baru (opsional)");
        password.setWidthFull();

        configurePhotoFrame();
        refreshPhoto(user);

        AtomicReference<String> pendingPhotoName = new AtomicReference<>();
        AtomicReference<byte[]> pendingPhotoData = new AtomicReference<>();

        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pendingPhotoName.set(metadata.fileName());
            pendingPhotoData.set(data);
        }));
        upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/webp");
        upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".webp");
        upload.setMaxFiles(1);
        upload.setWidthFull();

        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setWidthFull();

        Button savePhoto = new Button("Simpan Foto");
        savePhoto.getStyle().set("cursor", "pointer");

        Button saveProfile = new Button("Simpan Profil");
        saveProfile.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveProfile.getStyle().set("margin-top", "0.5rem");
        saveProfile.getStyle().set("cursor", "pointer");

        savePhoto.addClickListener(event -> {
            loadingBar.setVisible(true);
            savePhoto.setEnabled(false);
            try {
                String filename = pendingPhotoName.get();
                byte[] data = pendingPhotoData.get();
                if (filename == null || filename.isBlank() || data == null) {
                    loadingBar.setVisible(false);
                    savePhoto.setEnabled(true);
                    showError("Pilih file foto terlebih dahulu");
                    return;
                }
                String path = fileStorage.store("profiles", filename, new ByteArrayInputStream(data));
                User updated = userUseCase.updatePhoto(user.getId(), path);
                AuthSession.refresh(updated);
                refreshPhoto(updated);
                pendingPhotoName.set(null);
                pendingPhotoData.set(null);
                loadingBar.setVisible(false);
                savePhoto.setEnabled(true);
                showSuccess("Foto profil diperbarui");
                UI.getCurrent().navigate(ProfileView.class);
            } catch (ValidationException | EntityNotFoundException | IOException ex) {
                loadingBar.setVisible(false);
                savePhoto.setEnabled(true);
                showError(ex.getMessage());
            }
        });

        saveProfile.addClickListener(event -> {
            loadingBar.setVisible(true);
            saveProfile.setEnabled(false);
            try {
                User updated = userUseCase.updateProfile(user.getId(), fullName.getValue(), password.getValue());
                AuthSession.refresh(updated);
                password.clear();
                loadingBar.setVisible(false);
                saveProfile.setEnabled(true);
                sideName.setText(updated.getFullName());
                showSuccess("Profil diperbarui");
            } catch (ValidationException | EntityNotFoundException ex) {
                loadingBar.setVisible(false);
                saveProfile.setEnabled(true);
                showError(ex.getMessage());
            }
        });

        H1 title = new H1("Profil");
        title.getStyle().set("margin", "0");
        Paragraph subtitle = new Paragraph("Perbarui nama, password, dan foto profil.");
        subtitle.getStyle().set("margin", "0").set("color", "var(--ac-ink-soft)");

        Span photoLabel = new Span("Foto Profil");
        photoLabel.getStyle().set("font-weight", "600").set("color", "var(--ac-ink)");

        HorizontalLayout photoRow = new HorizontalLayout(photoFrame, photoPlaceholder);
        photoRow.setAlignItems(FlexComponent.Alignment.CENTER);
        photoRow.setSpacing(true);
        photoRow.setWidthFull();

        Div mainColumn = new Div(photoLabel, photoRow, upload, savePhoto, fullName, username, password,
                loadingBar, saveProfile);
        mainColumn.addClassName("ac-profile-main");

        Div layout = new Div(mainColumn, buildSide(user, challengeUseCase, promptUseCase));
        layout.addClassName("ac-profile-layout");

        add(PageCard.wrap(title, subtitle, layout));
    }

    /** Kolom kanan: ringkasan akun dan aktivitas menggambar. */
    private Div buildSide(User user, ChallengeUseCase challengeUseCase, PromptUseCase promptUseCase) {
        ChallengeUseCase.Summary summary = challengeUseCase.getSummary(user.getId());
        int artworks = promptUseCase.listArtworks(user.getId()).size();

        Span heading = new Span("Ringkasan Akun");
        heading.getStyle().set("font-family", "Rockwell, 'Roboto Slab', Georgia, serif")
                .set("font-size", "1.1rem").set("font-weight", "700");

        sideName.setText(user.getFullName());
        sideName.getStyle().set("display", "block").set("font-weight", "800").set("font-size", "1.05rem");
        Span handle = new Span("@" + user.getUsername() + " · " + (user.isAdmin() ? "Administrator" : "Pengguna"));
        handle.getStyle().set("display", "block").set("font-size", "0.88rem");
        Div identity = new Div(sideName, handle);

        Div stats = new Div(
                stat("Challenge", String.valueOf(summary.totalChallenges())),
                stat("Prompt", String.valueOf(summary.totalPrompts())),
                stat("Selesai", String.valueOf(summary.donePrompts())),
                stat("Karya", String.valueOf(artworks)));
        stats.addClassName("ac-stat-grid");

        Span progressLabel = new Span("Progres keseluruhan: " + summary.percent() + "%");
        progressLabel.getStyle().set("font-size", "0.88rem").set("font-weight", "600");
        ProgressBar progress = new ProgressBar(0, 1, summary.percent() / 100.0);
        progress.getElement().setAttribute("aria-label", "Progres keseluruhan " + summary.percent() + " persen");

        Div card = new Div(heading, identity, stats, progressLabel, progress);
        card.addClassName("ac-profile-card");

        Paragraph tip = new Paragraph("Foto dan nama profilmu tampil di pojok kanan atas. "
                + "Karya yang kamu unggah dikumpulkan di menu Galeri.");
        tip.addClassName("ac-hint");

        Div side = new Div(card, tip);
        side.addClassName("ac-profile-side");
        return side;
    }

    private static Div stat(String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("ac-stat-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("ac-stat-value");
        return new Div(labelSpan, valueSpan);
    }

    private void configurePhotoFrame() {
        photoPreview.setWidth("120px");
        photoPreview.setHeight("120px");
        photoPreview.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("display", "block")
                .set("cursor", "zoom-in");
        photoPreview.getElement().setAttribute("title", "Klik untuk memperbesar");
        Images.watch(photoPreview);
        photoPreview.addClickListener(
                event -> ImagePreviewDialog.open(photoPreview.getSrc(), photoPreview.getAlt().orElse("Foto profil")));

        photoInitial.getStyle()
                .set("width", "120px")
                .set("height", "120px")
                .set("border-radius", "50%")
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("background", "var(--ac-orange)")
                .set("color", "var(--ac-ink)")
                .set("font-weight", "800")
                .set("font-size", "2.5rem");

        photoFrame.getStyle()
                .set("width", "120px")
                .set("height", "120px")
                .set("border-radius", "50%")
                .set("overflow", "hidden")
                .set("border", "3px solid var(--ac-ink)")
                .set("flex-shrink", "0")
                .set("background", "var(--ac-orange)");

        photoPlaceholder.getStyle().set("color", "var(--ac-ink-soft)");
    }

    private void refreshPhoto(User user) {
        String initial = user.getFullName() == null || user.getFullName().isBlank()
                ? user.getUsername().substring(0, 1).toUpperCase()
                : user.getFullName().substring(0, 1).toUpperCase();
        photoInitial.setText(initial);

        photoFrame.removeAll();
        if (user.getPhotoPath() == null || user.getPhotoPath().isBlank()) {
            photoFrame.add(photoInitial);
            photoPlaceholder.setVisible(true);
            return;
        }
        Images.show(photoPreview, "/uploads/" + user.getPhotoPath() + "?t=" + System.currentTimeMillis(),
                user.getFullName());
        photoFrame.add(photoPreview);
        photoPlaceholder.setVisible(false);
    }

    private void showSuccess(String message) {
        Notification n = Notification.show(message, 3000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String message) {
        Notification n = Notification.show(message, 4000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
