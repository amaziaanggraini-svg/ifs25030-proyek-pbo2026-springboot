package org.delcom.ifs25030springbootartchallenge.domain.entity;

import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArtEntityTest {

    private static Challenge challenge(int id, int days, LocalDateTime createdAt) {
        return new Challenge(id, 1, "t" + id, "tema", Medium.ANY, Difficulty.EASY, days,
                GenerationSource.TEMPLATE, LocalDate.of(2026, 11, 15), createdAt);
    }

    @Test
    void paletteColorValidation() {
        assertTrue(PaletteColor.tryCreate("Berry", "#a63a5f").isPresent());
        assertEquals("#A63A5F", PaletteColor.tryCreate("Berry", "#a63a5f").orElseThrow().hex());
        assertEquals("berry", PaletteColor.tryCreate("Berry", "#a63a5f").orElseThrow().name());
        assertTrue(PaletteColor.tryCreate(null, "#A63A5F").isEmpty());
        assertTrue(PaletteColor.tryCreate("  ", "#A63A5F").isEmpty());
        assertTrue(PaletteColor.tryCreate("x", null).isEmpty());
        assertTrue(PaletteColor.tryCreate("x", "red").isEmpty());
        assertTrue(PaletteColor.tryCreate("x", "#12345").isEmpty());
        assertTrue(PaletteColor.tryCreate(";=", "#A63A5F").isEmpty());
        assertEquals("a b", PaletteColor.tryCreate("a;b", "#A63A5F").orElseThrow().name());
        assertEquals(30, PaletteColor.tryCreate("x".repeat(50), "#A63A5F").orElseThrow().name().length());
    }

    @Test
    void paletteFormatAndParse() {
        List<PaletteColor> colors = List.of(new PaletteColor("berry", "#A63A5F"), new PaletteColor("honey", "#FFB800"));
        String stored = Palette.format(colors);
        assertEquals("berry=#A63A5F;honey=#FFB800", stored);
        assertEquals(colors, Palette.parse(stored));
        assertTrue(Palette.parse(null).isEmpty());
        assertTrue(Palette.parse("  ").isEmpty());
        assertEquals(1, Palette.parse("rusak;ok=#112233;bad=zzz").size());
    }

    @Test
    void challengeBehaviour() {
        Challenge c = challenge(1, 7, LocalDateTime.now());
        assertEquals(0, c.progressPercent());
        c.setProgress(7, 3);
        assertEquals(42, c.progressPercent());
        assertEquals(7, c.getTotalPrompts());
        assertEquals(3, c.getDonePrompts());
        assertFalse(c.isSingle());
        assertTrue(challenge(2, 1, LocalDateTime.now()).isSingle());
        assertEquals(LocalDate.of(2026, 11, 17), c.dateOf(3));
        assertEquals(1, c.getId());
        assertEquals(1, c.getUserId());
        assertEquals("t1", c.getTitle());
        assertEquals("tema", c.getTheme());
        assertEquals(Medium.ANY, c.getMedium());
        assertEquals(Difficulty.EASY, c.getDifficulty());
        assertEquals(7, c.getDurationDays());
        assertEquals(GenerationSource.TEMPLATE, c.getSource());
        assertEquals(LocalDate.of(2026, 11, 15), c.getStartDate());
        assertNotNull(c.getCreatedAt());
    }

    @Test
    void promptBehaviour() {
        Prompt p = new Prompt(1, 2, 3, "teks", List.of(), null, false, null, null);
        LocalDateTime now = LocalDateTime.now();
        p.markDone(now);
        assertTrue(p.isDone());
        assertEquals(now, p.getDoneAt());
        p.markUndone();
        assertFalse(p.isDone());
        assertNull(p.getDoneAt());
        p.replaceContent("baru", "tenang", "cat air", "sudut atas", List.of(new PaletteColor("a", "#000000")), "twist");
        assertEquals("tenang", p.getMood());
        assertEquals("cat air", p.getMedium());
        assertEquals("sudut atas", p.getComposition());
        assertFalse(p.isLocked());
        p.setLocked(true);
        assertTrue(p.isLocked());
        assertEquals("baru", p.getText());
        assertEquals(1, p.getPalette().size());
        assertEquals("twist", p.getTwist());
        p.changeTwist("lain");
        p.changeArtworkPath("artworks/x.png");
        assertEquals("lain", p.getTwist());
        assertEquals("artworks/x.png", p.getArtworkPath());
        assertEquals(1, p.getId());
        assertEquals(2, p.getChallengeId());
        assertEquals(3, p.getDayNumber());
    }

    @Test
    void sortOptions() {
        LocalDateTime now = LocalDateTime.now();
        Challenge a = challenge(1, 7, now.minusDays(2));
        Challenge b = challenge(2, 14, now.minusDays(1));
        a.setProgress(10, 9);
        b.setProgress(10, 1);
        assertEquals(2, sorted(SortOption.NEWEST, a, b).get(0).getId());
        assertEquals(1, sorted(SortOption.OLDEST, a, b).get(0).getId());
        assertEquals(1, sorted(SortOption.DURATION_ASC, a, b).get(0).getId());
        assertEquals(2, sorted(SortOption.DURATION_DESC, a, b).get(0).getId());
        assertEquals(1, sorted(SortOption.PROGRESS_DESC, a, b).get(0).getId());
        for (SortOption option : SortOption.values()) {
            assertFalse(option.label().isEmpty());
        }
    }

    private static List<Challenge> sorted(SortOption option, Challenge... items) {
        return java.util.Arrays.stream(items).sorted(option.comparator()).toList();
    }

    @Test
    void enumLabelsAndException() {
        assertEquals("Mudah", Difficulty.EASY.label());
        assertEquals("Sedang", Difficulty.MEDIUM.label());
        assertEquals("Menantang", Difficulty.HARD.label());
        assertEquals("Digital", Medium.DIGITAL.label());
        assertEquals("Tradisional", Medium.TRADITIONAL.label());
        assertEquals("Bebas", Medium.ANY.label());
        assertEquals("AI", GenerationSource.AI.label());
        assertEquals("Template", GenerationSource.TEMPLATE.label());
        Exception cause = new RuntimeException("x");
        assertSame(cause, new GenerationException("m", cause).getCause());
        assertEquals("m", new GenerationException("m").getMessage());
    }
}
