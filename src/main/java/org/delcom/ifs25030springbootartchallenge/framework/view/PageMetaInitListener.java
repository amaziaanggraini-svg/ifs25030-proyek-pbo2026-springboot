package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Cadangan untuk metadata halaman (bahasa dan deskripsi) agar tetap ada
 * walaupun index.html bawaan dipakai. Nilai utama ada di src/main/frontend/index.html.
 */
@Component
public class PageMetaInitListener implements VaadinServiceInitListener {

    private static final String DESCRIPTION =
            "Art Challenge: generator prompt dan challenge menggambar harian dengan bantuan AI, lengkap dengan palet warna dan galeri karya.";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> uiEvent.getUI().getPage().executeJs("""
                const root = document.documentElement;
                if (!root.getAttribute('lang')) { root.setAttribute('lang', 'id'); }
                if (!document.querySelector('meta[name="description"]')) {
                  const meta = document.createElement('meta');
                  meta.name = 'description';
                  meta.content = $0;
                  document.head.appendChild(meta);
                }
                const indicator = document.querySelector('vaadin-connection-indicator');
                if (indicator && !indicator.hasAttribute('role')) {
                  indicator.setAttribute('role', 'region');
                  indicator.setAttribute('aria-label', 'Status koneksi');
                }
                """, DESCRIPTION));
    }
}
