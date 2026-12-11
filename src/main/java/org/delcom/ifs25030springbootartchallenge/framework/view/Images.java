package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Image;

/**
 * Pembuat gambar dengan cadangan: bila file gagal dimuat (hilang, rusak, 404),
 * gambar otomatis diganti placeholder rapi sehingga tidak muncul ikon "broken image".
 */
final class Images {

    /** Placeholder statis di META-INF/resources/icons. */
    static final String BROKEN = "/icons/broken-image.svg";

    private static final String WATCH_ERRORS = """
            const fallback = () => {
              if (this.dataset.fallback) { return; }
              this.dataset.fallback = '1';
              this.classList.add('ac-img-broken');
              this.src = $0;
            };
            this.addEventListener('error', fallback);
            if (this.complete && this.naturalWidth === 0 && this.getAttribute('src')) { fallback(); }
            """;

    private static final String RESET = """
            delete this.dataset.fallback;
            this.classList.remove('ac-img-broken');
            """;

    private Images() {
    }

    /** Gambar dengan teks alternatif dan placeholder otomatis saat gagal dimuat. */
    static Image safe(String url, String alt) {
        Image image = new Image(url, alt);
        image.getElement().setAttribute("loading", "lazy");
        watch(image);
        return image;
    }

    /** Menjadikan komponen bisa difokus dan dioperasikan seperti tombol (klik, Enter, Spasi). */
    static void activatable(Component component, String label) {
        component.getElement().setAttribute("role", "button");
        component.getElement().setAttribute("tabindex", "0");
        component.getElement().setAttribute("aria-label", label);
        component.getElement().executeJs(
                "this.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') "
                        + "{ e.preventDefault(); this.click(); } });");
    }

    /** Memasang placeholder otomatis pada gambar yang sudah ada. */
    static void watch(Image image) {
        image.getElement().executeJs(WATCH_ERRORS, BROKEN);
    }

    /** Mengganti sumber gambar yang sama (mis. pada lightbox) dan mengaktifkan ulang placeholder. */
    static void show(Image image, String url, String alt) {
        image.getElement().executeJs(RESET);
        image.setSrc(url);
        image.setAlt(alt);
    }
}
