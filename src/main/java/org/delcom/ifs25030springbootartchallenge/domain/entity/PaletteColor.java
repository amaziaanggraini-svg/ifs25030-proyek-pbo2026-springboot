package org.delcom.ifs25030springbootartchallenge.domain.entity;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Satu warna palet. Hex wajib berformat #RRGGBB. */
public record PaletteColor(String name, String hex) {

    private static final Pattern HEX = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final int MAX_NAME = 30;

    /** Kosong bila nama kosong atau hex tidak berformat #RRGGBB. */
    public static Optional<PaletteColor> tryCreate(String name, String hex) {
        if (name == null || name.isBlank() || hex == null || !HEX.matcher(hex.trim()).matches()) {
            return Optional.empty();
        }
        String cleanName = name.replaceAll("[;=]", " ").trim().toLowerCase(Locale.ROOT);
        if (cleanName.isEmpty()) {
            return Optional.empty();
        }
        if (cleanName.length() > MAX_NAME) {
            cleanName = cleanName.substring(0, MAX_NAME);
        }
        return Optional.of(new PaletteColor(cleanName, hex.trim().toUpperCase(Locale.ROOT)));
    }
}
