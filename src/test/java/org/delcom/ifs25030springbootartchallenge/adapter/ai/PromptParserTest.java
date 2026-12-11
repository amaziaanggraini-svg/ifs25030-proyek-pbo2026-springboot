package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PromptParserTest {

    private final PromptParser parser = new PromptParser();

    private static final String ONE = "[{\"day\":9,\"prompt\":\"Gambar kucing\",\"palette\":"
            + "[{\"name\":\"Berry\",\"hex\":\"#A63A5F\"},{\"name\":\"bad\",\"hex\":\"nope\"}],\"twist\":\"garis putus\"}]";

    @Test
    void parsesCleanJsonAndRecomputesDay() throws Exception {
        List<GeneratedPrompt> result = parser.parse(ONE, 1);
        assertEquals(1, result.get(0).day());
        assertEquals("Gambar kucing", result.get(0).text());
        assertEquals(1, result.get(0).palette().size());
        assertEquals("garis putus", result.get(0).twist());
    }

    @Test
    void toleratesMarkdownFenceAndIntro() throws Exception {
        assertEquals(1, parser.parse("Ini hasilnya:\n```json\n" + ONE + "\n```", 1).size());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(GenerationException.class, () -> parser.parse(null, 1));
        assertThrows(GenerationException.class, () -> parser.parse("tanpa array", 1));
        assertThrows(GenerationException.class, () -> parser.parse("[{rusak", 1));
        assertThrows(GenerationException.class, () -> parser.parse("[ {\"prompt\": 1, ] ", 1));
        assertThrows(GenerationException.class, () -> parser.parse(ONE, 2));
        assertThrows(GenerationException.class, () -> parser.parse("[null]", 1));
        assertThrows(GenerationException.class, () -> parser.parse("[{\"prompt\":\"  \"}]", 1));
        assertThrows(GenerationException.class, () -> parser.parse("[{\"day\":1}]", 1));
    }

    @Test
    void defaultsAndClipping() throws Exception {
        String longText = "x".repeat(900);
        String json = "[{\"prompt\":\"" + longText + "\",\"palette\":null,\"twist\":\"" + "y".repeat(500) + "\"},"
                + "{\"prompt\":\"b\",\"palette\":[null,{\"name\":\"a\",\"hex\":\"#112233\"}],\"twist\":\"\"}]";
        List<GeneratedPrompt> result = parser.parse(json, 2);
        assertEquals(280, result.get(0).text().length());
        assertEquals(150, result.get(0).twist().length());
        assertEquals(4, result.get(0).palette().size());
        assertNull(result.get(1).twist());
        assertEquals(1, result.get(1).palette().size());
        String sixColors = "[{\"prompt\":\"c\",\"palette\":[" + "{\"name\":\"a\",\"hex\":\"#112233\"},".repeat(6)
                + "{\"name\":\"a\",\"hex\":\"#112233\"}]}]";
        assertEquals(5, parser.parse(sixColors, 1).get(0).palette().size());
        assertEquals(4, parser.parse("[{\"prompt\":\"d\",\"palette\":[]}]", 1).get(0).palette().size());
        String words = "kata ".repeat(100);
        String wordJson = "[{\"prompt\":\"" + words + "\"}]";
        String clipped = parser.parse(wordJson, 1).get(0).text();
        assertTrue(clipped.length() <= 280 && clipped.endsWith("kata"), clipped);
    }

    @Test
    void parsesNewFieldsAndAliases() throws Exception {
        String json = "[{\"subject\":\"Teko\",\"mood\":\"tenang\",\"medium\":\"cat air\","
                + "\"composition\":\"sudut atas\",\"constraint\":\"garis putus\"},"
                + "{\"prompt\":\"Kucing\",\"twist\":\"tanpa garis\"}]";
        List<GeneratedPrompt> result = parser.parse(json, 2, 5);
        assertEquals(5, result.get(0).day());
        assertEquals(6, result.get(1).day());
        assertEquals("Teko", result.get(0).text());
        assertEquals("tenang", result.get(0).mood());
        assertEquals("cat air", result.get(0).medium());
        assertEquals("sudut atas", result.get(0).composition());
        assertEquals("garis putus", result.get(0).twist());
        assertEquals("Kucing", result.get(1).text());
        assertNull(result.get(1).mood());
        assertEquals("tanpa garis", result.get(1).twist());
        assertEquals("a", parser.parse("[{\"subject\":\" \",\"prompt\":\"a\"}]", 1).get(0).text());
    }

    @Test
    void builderMentionsDescriptionBatchAndLocks() {
        GenerationRequest request = new GenerationRequest("tema", "lagi capek", Medium.ANY, Difficulty.EASY, 20,
                new org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields("S", "M", "MED", "KOMP",
                        List.of(new org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor("a", "#112233")), "C"));
        String text = PromptBuilder.user(request, 9, 16, List.of("kucing", "teko"));
        assertTrue(text.contains("hari ke-9 sampai 16 dari total 20"));
        assertTrue(text.contains("lagi capek"));
        assertTrue(text.contains("kucing; teko"));
        assertTrue(text.contains("TERKUNCI"));
        for (String part : new String[]{"subject: S", "mood: M", "medium: MED", "composition: KOMP",
                "a=#112233", "constraint: C"}) {
            assertTrue(text.contains(part), part);
        }
        String plain = PromptBuilder.user(new GenerationRequest("tema", Medium.ANY, Difficulty.EASY, 3));
        assertFalse(plain.contains("TERKUNCI"));
        assertFalse(plain.contains("Deskripsi"));
    }

    @Test
    void builderMentionsRequestAndAllHints() {
        for (Difficulty difficulty : Difficulty.values()) {
            String text = PromptBuilder.user(new GenerationRequest("teh hutan", Medium.DIGITAL, difficulty, 7));
            assertTrue(text.contains("7"));
            assertTrue(text.contains("teh hutan"));
            assertTrue(text.contains("Digital"));
            assertTrue(text.contains(difficulty.label()));
        }
        assertTrue(PromptBuilder.twistUser("kucing", Difficulty.HARD).contains("kucing"));
    }
}
