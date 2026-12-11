package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;

import java.util.List;

/** Komponen kecil bersama untuk menampilkan bagian prompt (subject, mood, medium, ...). */
final class PromptFields {

    private PromptFields() {
    }

    /** Satu baris: label kecil, nilai, dan (opsional) komponen di kanan seperti tombol kunci. */
    static Div row(String label, Component value, Component trailing) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("ac-field-label");
        Div text = new Div(labelSpan, value);
        text.addClassName("ac-field-main");
        Div row = new Div(text);
        row.addClassName("ac-field-row");
        if (trailing != null) {
            row.add(trailing);
        }
        return row;
    }

    /** Baris dengan nilai teks biasa. Teks hanya lewat Span (bukan HTML). */
    static Div textRow(String label, String value, boolean headline, Component trailing) {
        Span valueSpan = new Span(value);
        valueSpan.addClassName(headline ? "ac-field-headline" : "ac-field-value");
        return row(label, valueSpan, trailing);
    }

    /**
     * Chip palet: swatch warna, nama, dan kode hex. Klik (atau Enter/Spasi) menyalin kode hex.
     * Hex sudah divalidasi di domain sehingga aman dipakai sebagai nilai CSS; teks selalu berupa Span.
     */
    static Div swatches(List<PaletteColor> palette) {
        Div box = new Div();
        box.addClassName("ac-swatches");
        for (PaletteColor color : palette) {
            Span swatch = new Span();
            swatch.addClassName("ac-chip-swatch");
            swatch.getStyle().set("background", color.hex());
            swatch.getElement().setAttribute("aria-hidden", "true");

            Span name = new Span(color.name());
            name.addClassName("ac-chip-name");
            Span hex = new Span(color.hex());
            hex.addClassName("ac-chip-hex");

            Div chip = new Div(swatch, name, hex);
            chip.addClassName("ac-chip");
            chip.getElement().setAttribute("role", "button");
            chip.getElement().setAttribute("tabindex", "0");
            chip.getElement().setAttribute("aria-label", "Salin kode warna " + color.name() + " " + color.hex());
            chip.getElement().setAttribute("title", "Klik untuk menyalin " + color.hex());
            chip.getElement().executeJs(
                    "this.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') "
                            + "{ e.preventDefault(); this.click(); } });");
            chip.addClickListener(event -> copyHex(color.hex()));
            box.add(chip);
        }
        return box;
    }

    private static void copyHex(String hex) {
        UI.getCurrent().getPage().executeJs("navigator.clipboard.writeText($0)", hex);
        Notifications.success("Kode warna " + hex + " disalin");
    }

    /** Tombol kunci: aria-pressed menandai status, label menyebut bagian yang dikunci. */
    static Button lockButton(String what, boolean locked, Runnable onToggle) {
        Button button = new Button(locked ? VaadinIcon.LOCK.create() : VaadinIcon.UNLOCK.create());
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        button.addClassName("ac-lock");
        if (locked) {
            button.addClassName("ac-lock-on");
        }
        button.getElement().setAttribute("aria-label", (locked ? "Buka kunci " : "Kunci ") + what);
        button.getElement().setAttribute("aria-pressed", String.valueOf(locked));
        button.getElement().setAttribute("title", locked ? "Terkunci" : "Klik untuk mengunci");
        button.addClickListener(event -> onToggle.run());
        return button;
    }
}
