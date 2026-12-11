package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Perpustakaan palet warna untuk generator template: puluhan palet kurasi (4-5 warna)
 * ditambah palet harmonis yang dibangkitkan acak, sehingga hasilnya tidak berulang.
 */
final class PaletteBank {

    private static final List<List<PaletteColor>> CURATED = List.of(
            palette("berry", "#A63A5F", "honey", "#FFB800", "ivory", "#FDF8E8", "plum", "#4B1D3F"),
            palette("moss", "#4F6F52", "clay", "#C97C5D", "cream", "#F6EFE0", "bark", "#3B2F2F", "fern", "#86A789"),
            palette("ink", "#1F2A44", "coral", "#FF6B6B", "mist", "#E8EEF4", "teal", "#2A9D8F"),
            palette("jade", "#01AE6C", "mint", "#CCFFEA", "shadow", "#124F37", "lemon", "#F6E05E"),
            palette("sunset", "#E4572E", "gold", "#F2A93B", "plum", "#6B2D5C", "rose", "#F7A8B8", "dusk", "#2D1E4A"),
            palette("sage", "#B4D7CD", "slate", "#8EA8C3", "cream", "#FFEEB3", "ink", "#1F2A37"),
            palette("marigold", "#F47321", "sky", "#6EC1E4", "midnight", "#1F2A37", "chalk", "#F4F1EA"),
            palette("dusk", "#8EA8C3", "peach", "#F6B38E", "wine", "#6D2E46", "lilac", "#C9B6E4"),
            palette("ocean", "#0B3C5D", "foam", "#D9F0F4", "reef", "#1CA7A8", "sand", "#F2D6A2", "coral", "#F26B5B"),
            palette("lavender", "#B39DDB", "peony", "#F48FB1", "pearl", "#FAF3F8", "indigo", "#3F3D8F"),
            palette("autumn", "#BF4E1B", "mustard", "#E0A526", "olive", "#6B6B2C", "bark", "#4A2C1A", "cream", "#F5E9D3"),
            palette("neon", "#FF2E93", "cyan", "#00E5FF", "violet", "#7B2FF7", "night", "#0D0221", "lime", "#C6FF3D"),
            palette("cherry", "#C2185B", "blush", "#FFD6E0", "leaf", "#2E7D32", "snow", "#FFFFFF"),
            palette("desert", "#D98E4A", "terracotta", "#B5543A", "dune", "#EBCB9B", "cactus", "#5E8C61", "sky", "#9EC9E2"),
            palette("glacier", "#A8DADC", "frost", "#F1FAFE", "steel", "#457B9D", "navy", "#1D3557"),
            palette("candy", "#FF9AA2", "peach", "#FFDAC1", "pistachio", "#B5EAD7", "periwinkle", "#C7CEEA", "butter", "#FFF1A8"),
            palette("forest", "#1B4332", "pine", "#2D6A4F", "lichen", "#95D5B2", "bark", "#6F4E37", "mushroom", "#E9D8C4"),
            palette("saffron", "#F4A300", "ruby", "#9B1D20", "indigo", "#2B2D6E", "ivory", "#FFF6E5"),
            palette("tide", "#006D77", "seafoam", "#83C5BE", "linen", "#EDF6F9", "apricot", "#FFDDD2", "rust", "#E29578"),
            palette("noir", "#111111", "bone", "#EDE6DB", "blood", "#B3001B", "steel", "#6B7280"),
            palette("meadow", "#7CB342", "daisy", "#FFF176", "poppy", "#E53935", "sky", "#81D4FA", "soil", "#5D4037"),
            palette("twilight", "#2C2A4A", "amethyst", "#7D5BA6", "ember", "#F28F3B", "haze", "#DDD6F3"),
            palette("orchard", "#D62828", "peel", "#F77F00", "straw", "#FCBF49", "leaf", "#588157", "cream", "#EAE2B7"),
            palette("aurora", "#00F5D4", "magenta", "#F15BB5", "sun", "#FEE440", "azure", "#00BBF9", "grape", "#9B5DE5"),
            palette("vintage", "#C9A66B", "rose dust", "#B5838D", "teal fade", "#4F7C82", "paper", "#F2E8CF"),
            palette("storm", "#3D4F5C", "cloud", "#B8C4CE", "bolt", "#FFD60A", "rain", "#5C7C99", "foam", "#E6ECF0"),
            palette("tropic", "#FF595E", "mango", "#FFCA3A", "palm", "#8AC926", "lagoon", "#1982C4", "orchid", "#6A4C93"),
            palette("rosewood", "#7A2E3A", "blush", "#E8B4B8", "sage", "#9CAF88", "oat", "#EFE5D5"),
            palette("copper", "#B87333", "patina", "#4DA8A0", "soot", "#2B2B2B", "linen", "#F3EDE2"),
            palette("moonlit", "#0F172A", "silver", "#CBD5E1", "lantern", "#FBBF24", "river", "#38BDF8"));

    private static final List<String> HUE_NAMES = List.of(
            "merah", "jingga", "kuning", "lime", "hijau", "tosca", "biru", "nila", "ungu", "magenta");

    private PaletteBank() {
    }

    /** Palet acak: 60% kurasi, 40% harmonis hasil bangkitan. */
    static List<PaletteColor> random(Random random) {
        if (random.nextInt(10) < 6) {
            return CURATED.get(random.nextInt(CURATED.size()));
        }
        return generated(random);
    }

    /** Palet analog/komplementer dengan satu warna netral terang dan satu gelap. */
    static List<PaletteColor> generated(Random random) {
        float hue = random.nextFloat();
        float shift = random.nextBoolean() ? 0.5f : 0.08f + random.nextFloat() * 0.12f;
        List<PaletteColor> colors = new ArrayList<>();
        colors.add(color("utama", hue, 0.70f, 0.55f));
        colors.add(color("aksen", hue + shift, 0.75f, 0.60f));
        colors.add(color("lembut", hue + shift / 2, 0.45f, 0.80f));
        colors.add(color("gelap", hue, 0.50f, 0.20f));
        colors.add(color("terang", hue + shift, 0.30f, 0.94f));
        return colors;
    }

    private static PaletteColor color(String role, float hue, float saturation, float brightness) {
        float h = ((hue % 1f) + 1f) % 1f;
        int rgb = java.awt.Color.HSBtoRGB(h, saturation, brightness) & 0xFFFFFF;
        String name = role + " " + HUE_NAMES.get(Math.min(HUE_NAMES.size() - 1, (int) (h * HUE_NAMES.size())));
        return PaletteColor.tryCreate(name, String.format("#%06X", rgb)).orElseThrow();
    }

    static int curatedCount() {
        return CURATED.size();
    }

    private static List<PaletteColor> palette(String... nameAndHex) {
        List<PaletteColor> colors = new ArrayList<>();
        for (int i = 0; i < nameAndHex.length; i += 2) {
            colors.add(PaletteColor.tryCreate(nameAndHex[i], nameAndHex[i + 1]).orElseThrow());
        }
        return colors;
    }
}
