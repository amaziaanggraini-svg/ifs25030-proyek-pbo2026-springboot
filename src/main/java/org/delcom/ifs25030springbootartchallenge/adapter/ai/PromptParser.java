package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

/** Pintu masuk tunggal untuk semua balasan AI: data AI tidak dipercaya, selalu divalidasi. */
public final class PromptParser {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final int MAX_SUBJECT = 280;
    private static final int MAX_COLORS = 5;
    private static final int MAX_MOOD = 60;
    private static final int MAX_MEDIUM = 40;
    private static final int MAX_COMPOSITION = 140;
    private static final int MAX_CONSTRAINT = 150;
    private static final List<PaletteColor> DEFAULT_PALETTE = List.of(
            new PaletteColor("berry", "#A63A5F"),
            new PaletteColor("honey", "#FFB800"),
            new PaletteColor("ivory", "#FDF8E8"),
            new PaletteColor("plum", "#4B1D3F"));

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Item(String subject, String prompt, String mood, String medium, String composition,
                List<Color> palette, String constraint, String twist) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Color(String name, String hex) {
    }

    public List<GeneratedPrompt> parse(String raw, int expectedDays) throws GenerationException {
        return parse(raw, expectedDays, 1);
    }

    /** firstDay = nomor hari untuk elemen pertama (untuk permintaan bertahap). */
    public List<GeneratedPrompt> parse(String raw, int expectedCount, int firstDay) throws GenerationException {
        Item[] items = readItems(raw);
        if (items.length != expectedCount) {
            throw new GenerationException(
                    "AI memberi " + items.length + " prompt, diminta " + expectedCount);
        }
        List<GeneratedPrompt> result = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            result.add(toPrompt(firstDay + i, items[i]));
        }
        return result;
    }

    private Item[] readItems(String raw) throws GenerationException {
        if (raw == null) {
            throw new GenerationException("Balasan AI kosong");
        }
        // Tahan terhadap pembungkus markdown atau kalimat pembuka: ambil '[' pertama sampai ']' terakhir.
        int start = raw.indexOf('[');
        int end = raw.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new GenerationException("Balasan AI bukan JSON array");
        }
        try {
            return MAPPER.readValue(raw.substring(start, end + 1), Item[].class);
        } catch (RuntimeException ex) { // JacksonException bersifat unchecked
            throw new GenerationException("Format JSON dari AI tidak valid", ex);
        }
    }

    private GeneratedPrompt toPrompt(int day, Item item) throws GenerationException {
        String subject = item == null ? null : first(item.subject(), item.prompt());
        if (subject == null) {
            throw new GenerationException("Prompt hari " + day + " kosong");
        }
        return new GeneratedPrompt(day,
                clipAtWord(subject, MAX_SUBJECT),
                optional(item.mood(), MAX_MOOD),
                optional(item.medium(), MAX_MEDIUM),
                optional(item.composition(), MAX_COMPOSITION),
                palette(item.palette()),
                optional(first(item.constraint(), item.twist()), MAX_CONSTRAINT));
    }

    private static String first(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a.trim();
        }
        return b != null && !b.isBlank() ? b.trim() : null;
    }

    private List<PaletteColor> palette(List<Color> colors) {
        List<PaletteColor> valid = new ArrayList<>();
        if (colors != null) {
            for (Color color : colors) {
                if (color != null) {
                    PaletteColor.tryCreate(color.name(), color.hex()).ifPresent(valid::add);
                }
            }
        }
        return valid.isEmpty() ? DEFAULT_PALETTE : valid.stream().limit(MAX_COLORS).toList();
    }

    private static String optional(String text, int max) {
        return text == null || text.isBlank() ? null : clip(text.trim(), max);
    }

    private static String clip(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    /** Memotong teks panjang di batas kata terakhir agar tidak berhenti di tengah kata. */
    private static String clipAtWord(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        int cut = text.lastIndexOf(' ', max);
        return (cut > max / 2 ? text.substring(0, cut) : text.substring(0, max)).trim();
    }
}
