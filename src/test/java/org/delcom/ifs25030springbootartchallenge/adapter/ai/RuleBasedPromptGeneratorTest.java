package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RuleBasedPromptGeneratorTest {

    @Test
    void generatesValidPromptsForEveryCombination() {
        RuleBasedPromptGenerator generator = new RuleBasedPromptGenerator(new Random(42));
        for (Difficulty difficulty : Difficulty.values()) {
            for (Medium medium : Medium.values()) {
                for (String theme : new String[]{"bebas", "teh hutan"}) {
                    GenerationResult result = generator.generate(new GenerationRequest(theme, medium, difficulty, 31));
                    assertEquals(GenerationSource.TEMPLATE, result.source());
                    assertEquals(31, result.prompts().size());
                    for (int i = 0; i < 31; i++) {
                        GeneratedPrompt prompt = result.prompts().get(i);
                        assertEquals(i + 1, prompt.day());
                        assertFalse(prompt.text().isBlank());
                        assertTrue(prompt.palette().size() >= 4 && prompt.palette().size() <= 5);
                        if (difficulty == Difficulty.HARD) {
                            assertNotNull(prompt.twist());
                        }
                        if (difficulty == Difficulty.EASY) {
                            assertNull(prompt.twist());
                        }
                    }
                    if (!"bebas".equals(theme)) {
                        assertTrue(result.prompts().get(0).text().contains(theme));
                    }
                }
            }
        }
    }

    @Test
    void mediumTwistAppearsSometimes() {
        RuleBasedPromptGenerator generator = new RuleBasedPromptGenerator(new Random(1));
        GenerationResult result = generator.generate(
                new GenerationRequest("bebas", Medium.ANY, Difficulty.MEDIUM, 31));
        long withTwist = result.prompts().stream().filter(p -> p.twist() != null).count();
        assertTrue(withTwist > 0 && withTwist < 31);
    }

    @Test
    void descriptionDrivesMoodAndLocksAreKept() {
        RuleBasedPromptGenerator generator = new RuleBasedPromptGenerator(new Random(3));
        String[][] cases = {{"aku sedih", "melankolis"}, {"lagi kangen rumah", "nostalgia"},
                {"hari ini senang", "ceria"}, {"capek banget", "tenang"}, {"biasa saja", null}};
        for (String[] c : cases) {
            GenerationResult result = generator.generate(new GenerationRequest(
                    "x", c[0], Medium.ANY, Difficulty.EASY, 3, org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields.NONE));
            for (GeneratedPrompt prompt : result.prompts()) {
                assertNotNull(prompt.mood());
                if (c[1] != null) {
                    assertEquals(c[1], prompt.mood());
                }
            }
        }
        GenerationResult locked = generator.generate(new GenerationRequest("bebas", null, Medium.DIGITAL,
                Difficulty.HARD, 2, new org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields("Subjek", "Mood", null, null, null, null)));
        assertEquals("Subjek", locked.prompts().get(1).text());
        assertEquals("Mood", locked.prompts().get(1).mood());
        assertTrue(locked.prompts().get(0).medium().contains("digital"));
        GenerationResult traditional = generator.generate(
                new GenerationRequest("bebas", Medium.TRADITIONAL, Difficulty.EASY, 5));
        assertTrue(traditional.prompts().stream().noneMatch(p -> p.medium().contains("digital")));
    }

    @Test
    void twistForAndDefaultConstructor() {
        RuleBasedPromptGenerator generator = new RuleBasedPromptGenerator();
        assertFalse(generator.twistFor("apa saja", Difficulty.EASY).isBlank());
    }

    @Test
    void promptsAreShortAndToThePoint() {
        RuleBasedPromptGenerator generator = new RuleBasedPromptGenerator(new Random(3));
        for (Difficulty difficulty : Difficulty.values()) {
            GenerationResult result = generator.generate(new GenerationRequest("teh", Medium.ANY, difficulty, 31));
            for (GeneratedPrompt prompt : result.prompts()) {
                assertTrue(prompt.text().length() <= 130, prompt.text());
                assertTrue(prompt.text().endsWith("."), prompt.text());
            }
        }
    }

    @Test
    void palettesAreVariedAcrossDays() {
        GenerationResult result = new RuleBasedPromptGenerator(new Random(11))
                .generate(new GenerationRequest("bebas", Medium.ANY, Difficulty.EASY, 31));
        long distinct = result.prompts().stream().map(p -> p.palette().toString()).distinct().count();
        assertTrue(distinct >= 20, "palet harus bervariasi, hanya " + distinct);
    }

    @Test
    void descriptionIsNotCopiedIntoThePrompt() {
        GenerationRequest request = new GenerationRequest("aku sedih banget", "aku sedih banget",
                Medium.ANY, Difficulty.MEDIUM, 1,
                org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields.NONE);
        String text = new RuleBasedPromptGenerator(new Random(5)).generate(request).prompts().get(0).text();
        assertFalse(text.contains("sedih banget"), text);
        GenerationResult result = new RuleBasedPromptGenerator(new Random(5)).generate(request);
        assertEquals("melankolis", result.prompts().get(0).mood());
    }

    private static int textLength(Difficulty difficulty) {
        GenerationRequest request = new GenerationRequest("teh", Medium.ANY, difficulty, 1);
        return new RuleBasedPromptGenerator(new Random(3)).generate(request).prompts().get(0).text().length();
    }
}
