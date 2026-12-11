package org.delcom.ifs25030springbootartchallenge.adapter.presenter;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChallengePresenterTest {

    private final ChallengePresenter presenter = new ChallengePresenter();

    private Challenge challenge(int days) {
        Challenge c = new Challenge(7, 1, "7 Hari · teh hutan", "teh hutan", Medium.ANY, Difficulty.EASY,
                days, GenerationSource.AI, LocalDate.of(2026, 11, 15), LocalDateTime.of(2026, 11, 14, 9, 5));
        c.setProgress(7, 3);
        return c;
    }

    @Test
    void formatsLines() {
        Challenge c = challenge(7);
        assertEquals("[7] 7 Hari · teh hutan | 7 hari | 3/7 (42%) | [AI]", presenter.formatChallengeLine(c));
        assertEquals("3/7 (42%)", presenter.formatProgress(c));

        Prompt full = new Prompt(1, 7, 3, "Gambar teko", List.of(new PaletteColor("berry", "#A63A5F"),
                new PaletteColor("honey", "#FFB800")), "garis putus", false, null, null);
        String line = presenter.formatPromptLine(c, full);
        assertTrue(line.startsWith("Hari 03 ("));
        assertTrue(line.contains("Gambar teko | Palet: berry, honey | Twist: garis putus"));

        Prompt bare = new Prompt(2, 7, 1, "Polos", List.of(), null, false, null, null);
        assertEquals(-1, presenter.formatPromptLine(c, bare).indexOf("Palet"));
        assertEquals(-1, presenter.formatPromptLine(c, bare).indexOf("Twist"));
    }

    @Test
    void formatsDayTitleAndDates() {
        Prompt p = new Prompt(1, 7, 3, "x", List.of(), null, false, null, null);
        assertTrue(presenter.formatDayTitle(challenge(7), p).startsWith("Hari 03 · "));
        assertFalse(presenter.formatDayTitle(challenge(1), p).contains("Hari 03"));
        assertTrue(presenter.formatDate(LocalDate.of(2026, 11, 17)).contains("2026"));
        assertTrue(presenter.formatCreatedAt(LocalDateTime.of(2026, 11, 14, 9, 5)).contains("09:05"));
    }

    @Test
    void textColorGivesReadableContrast() {
        assertEquals("#FFFFFF", presenter.readableTextColor("#000000"));
        assertEquals("#000000", presenter.readableTextColor("#FFFFFF"));
        for (String hex : new String[]{"#A63A5F", "#FFB800", "#777777", "#1F2A44", "#4F6F52"}) {
            String text = presenter.readableTextColor(hex);
            assertTrue(contrast(hex, text) >= 4.5, hex);
        }
    }

    private static double lum(String hex) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = Integer.parseInt(hex.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0;
            c[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private static double contrast(String a, String b) {
        double x = lum(a);
        double y = lum(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    @Test
    void copyTextIncludesOnlyFilledParts() {
        Prompt full = new Prompt(1, 7, 1, "Gambar teko", "tenang", "cat air", "sudut atas",
                List.of(new PaletteColor("berry", "#A63A5F")), "garis putus", false, false, null, null);
        String text = presenter.copyText(full);
        assertTrue(text.startsWith("Gambar teko\nMood: tenang"));
        assertTrue(text.contains("Medium: cat air"));
        assertTrue(text.contains("Komposisi: sudut atas"));
        assertTrue(text.contains("Palet: berry #A63A5F"));
        assertTrue(text.contains("Twist: garis putus"));
        assertEquals("Polos", presenter.copyText("Polos", null, " ", null, List.of(), null));
        assertEquals("Polos", presenter.copyText("Polos", null, null, null, null, null));
    }

    @Test
    void messages() {
        Challenge c = challenge(7);
        assertTrue(presenter.showGenerateSuccess(c).contains("AI"));
        assertFalse(presenter.showRemoveSuccess().isEmpty());
        assertTrue(presenter.showRemoveFailed(5).contains("5"));
        assertTrue(presenter.showRerollSuccess(2).contains("2"));
        assertTrue(presenter.showTwistSuccess(2).contains("2"));
        assertNotEquals(presenter.showDoneSuccess(true), presenter.showDoneSuccess(false));
        assertFalse(presenter.showArtworkSuccess().isEmpty());
        assertTrue(presenter.showValidationError("x").contains("x"));
        assertNotEquals(presenter.showLockSuccess(true), presenter.showLockSuccess(false));
        assertFalse(presenter.showRollSaved().isEmpty());
        assertFalse(presenter.showAiFallback().isEmpty());
    }
}
