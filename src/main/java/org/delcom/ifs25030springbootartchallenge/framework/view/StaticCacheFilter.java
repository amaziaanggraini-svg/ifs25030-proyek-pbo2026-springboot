package org.delcom.ifs25030springbootartchallenge.framework.view;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Memberi masa simpan cache panjang pada aset statis agar kunjungan ulang tidak mengunduh ulang
 * (audit Lighthouse "Use efficient cache lifetimes").
 * Berkas hasil build Vaadin ({@code /VAADIN/build/}) dan berkas ber-versi ({@code ?v-c=}) namanya berubah
 * setiap rilis, jadi aman disimpan setahun. Font dan ikon juga disimpan setahun (Lighthouse menandai masa simpan di bawah itu); ganti nama berkasnya bila isinya berubah.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class StaticCacheFilter extends OncePerRequestFilter {

    private static final String IMMUTABLE = "public, max-age=31536000, immutable";
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String policy = policyFor(request);
        if (policy == null) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("Cache-Control", policy);
        // Cegah lapisan di bawah (servlet statis Vaadin) menimpa kebijakan ini.
        chain.doFilter(request, new HttpServletResponseWrapper(response) {
            @Override
            public void setHeader(String name, String value) {
                if (!isCacheHeader(name)) {
                    super.setHeader(name, value);
                }
            }

            @Override
            public void addHeader(String name, String value) {
                if (!isCacheHeader(name)) {
                    super.addHeader(name, value);
                }
            }

            @Override
            public void setDateHeader(String name, long date) {
                if (!isCacheHeader(name)) {
                    super.setDateHeader(name, date);
                }
            }

            @Override
            public void addDateHeader(String name, long date) {
                if (!isCacheHeader(name)) {
                    super.addDateHeader(name, date);
                }
            }
        });
    }

    private static boolean isCacheHeader(String name) {
        return "Cache-Control".equalsIgnoreCase(name)
                || "Expires".equalsIgnoreCase(name)
                || "Pragma".equalsIgnoreCase(name);
    }

    private static String policyFor(HttpServletRequest request) {
        if (!"GET".equals(request.getMethod())) {
            return null;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/VAADIN/build/") || request.getParameter("v-c") != null) {
            return IMMUTABLE;
        }
        if (path.startsWith("/fonts/") || path.startsWith("/icons/")) {
            return IMMUTABLE;
        }
        return null;
    }
}
