package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;

import java.util.function.IntSupplier;

/**
 * Judul challenge: sel yang bisa diklik untuk membaca judul lengkap, dan dialog
 * untuk mengganti nama. Teks selalu lewat komponen teks (bukan HTML).
 */
final class TitleDialogs {

    private TitleDialogs() {
    }

    /** Sel judul: teks penuh (membungkus), klik/Enter membuka dialog judul lengkap. */
    static Component titleCell(Challenge challenge, ChallengeUseCase useCase, IntSupplier userId,
                               boolean canRename, Runnable onChanged) {
        Span text = new Span(challenge.getTitle());
        text.addClassName("ac-title-link");
        text.getElement().setAttribute("role", "button");
        text.getElement().setAttribute("tabindex", "0");
        text.getElement().setAttribute("title", "Klik untuk melihat judul lengkap");
        text.getElement().setAttribute("aria-label", "Lihat judul lengkap: " + challenge.getTitle());
        text.getElement().executeJs(
                "this.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') "
                        + "{ e.preventDefault(); this.click(); } });");
        text.addClickListener(event -> open(challenge, useCase, userId, canRename, onChanged));
        return text;
    }

    /** Dialog judul lengkap; bila canRename, ada kolom ganti nama. */
    static void open(Challenge challenge, ChallengeUseCase useCase, IntSupplier userId,
                     boolean canRename, Runnable onChanged) {
        Dialog dialog = new Dialog();
        ProgressBar bar = new ProgressBar();
        bar.setVisible(false);

        Paragraph full = new Paragraph(challenge.getTitle());
        full.addClassName("ac-title-full");

        Div body = new Div(full);
        Button close = new Button("Tutup", VaadinIcon.CLOSE.create(), event -> dialog.close());

        if (!canRename) {
            AppDialogs.build(dialog, "Judul Lengkap", AppDialogs.Tone.PRIMARY, bar, body, close);
            dialog.open();
            return;
        }

        Span oldLabel = new Span("Judul lama");
        oldLabel.addClassName("ac-field-label");
        full.addClassName("ac-title-old");
        body.removeAll();
        body.add(oldLabel, full);

        TextField field = new TextField("Judul baru");
        field.setValue(challenge.getTitle());
        field.setWidthFull();
        field.setMaxLength(ChallengeUseCase.MAX_TITLE_LENGTH);
        field.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.EAGER);
        field.setHelperText("Ubah teks di atas lalu simpan. Maksimal " + ChallengeUseCase.MAX_TITLE_LENGTH + " karakter");
        body.add(field);

        Button save = new Button("Simpan", VaadinIcon.CHECK.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Runnable submit = () -> {
            try {
                useCase.renameChallenge(userId.getAsInt(), challenge.getId(), field.getValue());
                Notifications.success("Judul berhasil diganti");
                dialog.close();
                onChanged.run();
            } catch (ValidationException | EntityNotFoundException ex) {
                field.setInvalid(true);
                field.setErrorMessage(ex.getMessage());
            }
        };
        save.addClickListener(event -> submit.run());
        field.addKeyDownListener(com.vaadin.flow.component.Key.ENTER, event -> submit.run());

        AppDialogs.build(dialog, "Judul Challenge", AppDialogs.Tone.PRIMARY, bar, body, close, save);
        dialog.open();
        field.focus();
    }
}
