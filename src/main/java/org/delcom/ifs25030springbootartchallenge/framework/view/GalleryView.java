package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;
import org.delcom.ifs25030springbootartchallenge.usecase.PromptUseCase;

import java.util.ArrayList;
import java.util.List;

/** Galeri seluruh karya milik pengguna. Klik karya membuka lightbox dengan navigasi Prev/Next. */
@Route(value = "gallery", layout = MainLayout.class)
@PageTitle("Galeri Karya")
public class GalleryView extends VerticalLayout {

    public GalleryView(PromptUseCase promptUseCase, IUserRepository userRepository) {
        setWidthFull();
        addClassName("ac-page");
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "var(--ac-bg)");

        User user = AuthSession.currentUser(userRepository).orElse(null);
        if (user == null) {
            // MainLayout menampilkan form login.
            return;
        }

        H1 title = new H1("Galeri Karya");
        title.getStyle().set("margin", "0");

        List<Prompt> artworks = promptUseCase.listArtworks(user.getId());
        List<ImagePreviewDialog.Item> items = new ArrayList<>();
        for (Prompt prompt : artworks) {
            items.add(new ImagePreviewDialog.Item(
                    "/uploads/" + prompt.getArtworkPath(),
                    "Karya hari ke-" + prompt.getDayNumber() + " challenge " + prompt.getChallengeId(),
                    "Challenge #" + prompt.getChallengeId() + " · Hari " + prompt.getDayNumber(),
                    prompt.getChallengeId()));
        }

        Paragraph subtitle = new Paragraph(artworks.isEmpty()
                ? "Belum ada karya. Unggah karya dari halaman detail challenge."
                : artworks.size() + " karya. Klik untuk memperbesar; geser dengan tombol atau panah keyboard.");
        subtitle.getStyle().set("margin", "0").set("color", "var(--ac-ink-soft)");

        Div grid = new Div();
        grid.addClassName("ac-gallery");
        for (int i = 0; i < items.size(); i++) {
            grid.add(tile(items, i));
        }
        grid.setVisible(!artworks.isEmpty());

        add(PageCard.wrap(title, subtitle, grid));
    }

    private static Div tile(List<ImagePreviewDialog.Item> items, int index) {
        ImagePreviewDialog.Item item = items.get(index);
        Image image = Images.safe(item.url(), item.alt());
        Span caption = new Span(item.caption());
        caption.addClassName("ac-gallery-caption");

        Div tile = new Div(image, caption);
        tile.addClassName("ac-gallery-item");
        tile.getStyle().set("cursor", "pointer");
        tile.getElement().setAttribute("title", "Klik untuk memperbesar");
        Images.activatable(tile, "Buka " + item.alt());
        tile.addClickListener(event -> ImagePreviewDialog.openGallery(items, index));
        return tile;
    }
}
