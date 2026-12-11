package org.delcom.ifs25030springbootartchallenge.domain.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Konversi palet dari/ke satu kolom teks: nama=#HEX;nama=#HEX. */
public final class Palette {

    private Palette() {
    }

    public static String format(List<PaletteColor> colors) {
        return colors.stream()
                .map(color -> color.name() + "=" + color.hex())
                .collect(Collectors.joining(";"));
    }

    public static List<PaletteColor> parse(String stored) {
        List<PaletteColor> result = new ArrayList<>();
        if (stored == null || stored.isBlank()) {
            return result;
        }
        for (String part : stored.split(";")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2) {
                PaletteColor.tryCreate(pair[0], pair[1]).ifPresent(result::add);
            }
        }
        return result;
    }
}
