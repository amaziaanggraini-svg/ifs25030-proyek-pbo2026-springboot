package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/** Kartu angka kecil untuk ringkasan. */
final class SummaryTile {

    private SummaryTile() {
    }

    static Div of(String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.getStyle().set("display", "block").set("font-size", "0.85rem").set("color", "var(--ac-ink-soft)");
        Span valueSpan = new Span(value);
        valueSpan.getStyle().set("display", "block").set("font-size", "1.5rem")
                .set("font-weight", "700").set("color", "var(--ac-ink)");
        Div tile = new Div(labelSpan, valueSpan);
        tile.getStyle()
                .set("background", "var(--ac-bg)")
                .set("border", "2px solid var(--ac-ink)")
                .set("border-radius", "10px")
                .set("padding", "0.75rem 1rem")
                .set("min-width", "140px")
                .set("flex", "1 1 140px");
        return tile;
    }
}
