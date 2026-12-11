package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Card konten halaman agar tampilan konsisten.
 */
final class PageCard {

    private PageCard() {
    }

    /**
     * Membungkus konten dalam kartu halaman. Tinggi kartu mengikuti isi (bukan 100% layar)
     * sehingga konten yang panjang menggulir normal dan tidak saling menimpa;
     * gaya ada di kelas CSS {@code ac-page-card}.
     */
    static Div wrap(Component... content) {
        VerticalLayout body = new VerticalLayout(content);
        body.setPadding(false);
        body.setSpacing(true);
        body.setWidthFull();

        Div card = new Div(body);
        card.getElement().setAttribute("role", "main");
        card.addClassName("ac-page-card");
        return card;
    }
}
