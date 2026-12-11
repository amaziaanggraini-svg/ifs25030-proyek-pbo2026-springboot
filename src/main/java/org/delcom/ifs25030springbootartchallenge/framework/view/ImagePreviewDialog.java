package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lightbox gambar: zoom (klik gambar atau tombol), navigasi Prev/Next dengan animasi slide
 * (tombol atau panah kiri/kanan di keyboard), dan tombol menuju halaman detail challenge.
 */
final class ImagePreviewDialog {

    /** Satu karya pada lightbox; {@code challengeId} boleh null (tanpa tombol menuju challenge). */
    record Item(String url, String alt, String caption, Integer challengeId) {
    }

    private static final double MAX_SCALE = 3.0;

    private ImagePreviewDialog() {
    }

    /** Membuka satu gambar saja. */
    static void open(String imageUrl, String alt) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }
        openGallery(List.of(new Item(imageUrl, alt, null, null)), 0);
    }

    /** Membuka lightbox untuk banyak gambar mulai dari {@code startIndex}. */
    static void openGallery(List<Item> items, int startIndex) {
        if (items == null || items.isEmpty()) {
            return;
        }
        AtomicInteger index = new AtomicInteger(Math.max(0, Math.min(startIndex, items.size() - 1)));
        AtomicReference<Double> scale = new AtomicReference<>(1.0);

        Span headerTitle = new Span();
        headerTitle.getStyle()
                .set("display", "block")
                .set("color", "var(--ac-ink)")
                .set("font-size", "1.125rem")
                .set("font-weight", "700")
                .set("line-height", "1.4");
        Span headerHint = new Span();
        headerHint.getStyle()
                .set("display", "block")
                .set("margin-top", "0.2rem")
                .set("color", "var(--ac-ink)")
                .set("font-size", "0.82rem");
        Div header = new Div(headerTitle, headerHint);
        header.getStyle()
                .set("background", "var(--ac-slate)")
                .set("border-bottom", "2px solid var(--ac-ink)")
                .set("padding", "0.9rem 1.5rem")
                .set("box-sizing", "border-box")
                .set("width", "100%");

        Item first = items.get(index.get());
        Image image = Images.safe(first.url(), altOf(first));
        image.addClassName("ac-lightbox-image");
        image.getStyle()
                .set("cursor", "zoom-in")
                .set("transition", "transform 0.25s ease")
                .set("user-select", "none");
        image.getElement().setAttribute("title", "Klik untuk zoom");

        Div viewport = new Div(image);
        viewport.addClassName("ac-lightbox-viewport");

        Button prev = navButton(VaadinIcon.ANGLE_LEFT, "Karya sebelumnya");
        Button next = navButton(VaadinIcon.ANGLE_RIGHT, "Karya berikutnya");
        boolean several = items.size() > 1;
        prev.setVisible(several);
        next.setVisible(several);

        Div stage = new Div(prev, viewport, next);
        stage.addClassName("ac-lightbox-stage");
        Span caption = new Span();
        caption.addClassName("ac-lightbox-caption");
        Div body = new Div(stage, caption);
        body.getStyle().set("background", "var(--ac-card)").set("width", "100%").set("box-sizing", "border-box");

        Dialog dialog = new Dialog();
        dialog.setCloseOnEsc(true);
        dialog.setCloseOnOutsideClick(true);
        dialog.setResizable(false);
        dialog.setMaxWidth("96vw");

        Runnable applyScale = () -> {
            double value = scale.get();
            if (value <= 1.0) {
                scale.set(1.0);
                image.getStyle().set("transform", "scale(1)").set("cursor", "zoom-in");
            } else {
                image.getStyle()
                        .set("transform", "scale(" + value + ")")
                        .set("transform-origin", "center center")
                        .set("cursor", "zoom-out");
            }
        };

        Button openChallenge = new Button("Buka challenge", VaadinIcon.EXTERNAL_LINK.create());
        openChallenge.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        openChallenge.addClickListener(event -> {
            Integer challengeId = items.get(index.get()).challengeId();
            if (challengeId != null) {
                dialog.close();
                UI.getCurrent().navigate(ChallengeDetailView.class, challengeId);
            }
        });

        // direction: +1 = berikutnya (slide dari kanan), -1 = sebelumnya (slide dari kiri), 0 = awal
        java.util.function.IntConsumer show = direction -> {
            Item item = items.get(index.get());
            Images.show(image, item.url(), altOf(item));
            headerTitle.setText(item.caption() != null && !item.caption().isBlank()
                    ? item.caption() : altOf(item));
            headerHint.setText((several ? (index.get() + 1) + " / " + items.size()
                    + " · Panah kiri/kanan untuk berpindah · " : "") + "Klik gambar untuk zoom");
            caption.setText(altOf(item));
            openChallenge.setVisible(item.challengeId() != null);
            scale.set(1.0);
            applyScale.run();
            if (direction != 0) {
                image.getElement().executeJs(
                        "this.classList.remove('ac-slide-next','ac-slide-prev'); void this.offsetWidth; "
                                + "this.classList.add($0);",
                        direction > 0 ? "ac-slide-next" : "ac-slide-prev");
            }
        };
        java.util.function.IntConsumer step = direction -> {
            index.set(Math.floorMod(index.get() + direction, items.size()));
            show.accept(direction);
        };
        prev.addClickListener(event -> step.accept(-1));
        next.addClickListener(event -> step.accept(1));
        if (several) {
            Shortcuts.addShortcutListener(dialog, () -> step.accept(-1), Key.ARROW_LEFT);
            Shortcuts.addShortcutListener(dialog, () -> step.accept(1), Key.ARROW_RIGHT);
        }

        image.addClickListener(event -> {
            scale.set(scale.get() > 1.0 ? 1.0 : 1.8);
            applyScale.run();
        });

        Button zoomOutButton = new Button("Perkecil", VaadinIcon.SEARCH_MINUS.create(), event -> {
            scale.set(Math.max(scale.get() - 0.4, 1.0));
            applyScale.run();
        });
        Button zoomInButton = new Button("Perbesar", VaadinIcon.SEARCH_PLUS.create(), event -> {
            scale.set(Math.min(scale.get() + 0.4, MAX_SCALE));
            applyScale.run();
        });
        Button closeButton = new Button("Tutup", VaadinIcon.CLOSE.create(), event -> dialog.close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div footer = new Div(zoomOutButton, zoomInButton, openChallenge, closeButton);
        footer.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("justify-content", "flex-end")
                .set("align-items", "center")
                .set("gap", "0.6rem")
                .set("background", "var(--ac-cream)")
                .set("border-top", "2px solid var(--ac-ink)")
                .set("padding", "0.85rem 1.5rem 1.1rem")
                .set("box-sizing", "border-box")
                .set("width", "100%");

        Div shell = new Div(header, body, footer);
        shell.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("width", "100%")
                .set("overflow", "hidden")
                .set("border-radius", "12px")
                .set("background", "var(--ac-card)");

        dialog.removeAll();
        dialog.add(shell);
        dialog.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                dialog.getElement().executeJs("""
                        const overlay = this.$.overlay;
                        if (!overlay || !overlay.shadowRoot) {
                          return;
                        }
                        const content = overlay.shadowRoot.querySelector('[part="content"]');
                        if (content) {
                          content.style.padding = '0';
                          content.style.overflow = 'visible';
                          content.style.maxHeight = 'none';
                        }
                        const overlayPart = overlay.shadowRoot.querySelector('[part="overlay"]');
                        if (overlayPart) {
                          overlayPart.style.padding = '0';
                          overlayPart.style.overflow = 'hidden';
                        }
                        """);
            }
        });

        show.accept(0);
        dialog.open();
    }

    private static Button navButton(VaadinIcon icon, String label) {
        Button button = new Button(icon.create());
        button.addClassName("ac-lightbox-nav");
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.getElement().setAttribute("aria-label", label);
        button.getElement().setAttribute("title", label);
        return button;
    }

    private static String altOf(Item item) {
        return item.alt() == null || item.alt().isBlank() ? "Karya" : item.alt();
    }

    static Image clickableThumbnail(String imageUrl, String alt, String height) {
        return clickableThumbnail(imageUrl, alt, height, "6px");
    }

    static Image clickableThumbnail(String imageUrl, String alt, String height, String borderRadius) {
        Image image = Images.safe(imageUrl, alt);
        image.setHeight(height);
        image.getStyle()
                .set("border-radius", borderRadius)
                .set("object-fit", "cover")
                .set("cursor", "pointer")
                .set("display", "block");
        image.getElement().setAttribute("title", "Klik untuk memperbesar");
        image.addClickListener(event -> open(imageUrl, alt));
        return image;
    }
}
