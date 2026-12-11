package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LlmGeneratorsTest {

    private static final GenerationRequest ONE_DAY =
            new GenerationRequest("bebas", Medium.ANY, Difficulty.EASY, 1);
    private static final String JSON = "[{\"prompt\":\"Gambar kucing\",\"palette\":"
            + "[{\"name\":\"a\",\"hex\":\"#112233\"}],\"twist\":\"\"}]";

    @Test
    void llmGeneratorUsesClient() throws Exception {
        LlmPromptGenerator generator = new LlmPromptGenerator((system, user, temperature) -> JSON);
        GenerationResult result = generator.generate(ONE_DAY);
        assertEquals(GenerationSource.AI, result.source());
        assertEquals("Gambar kucing", result.prompts().get(0).text());
    }

    @Test
    void longRequestsAreSplitIntoBatchesWithoutRepeats() throws Exception {
        java.util.List<String> userPrompts = new java.util.ArrayList<>();
        LlmClient fake = (system, user, temperature) -> {
            userPrompts.add(user);
            int count = Integer.parseInt(user.replaceAll("(?s).*Buat tepat (\\d+) prompt.*", "$1"));
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < count; i++) {
                json.append(i == 0 ? "" : ",").append("{\"subject\":\"s").append(userPrompts.size())
                        .append("-").append(i).append("\"}");
            }
            return json.append("]").toString();
        };
        GenerationResult result = new LlmPromptGenerator(fake).generate(
                new GenerationRequest("bebas", Medium.ANY, Difficulty.EASY, 20));
        assertEquals(3, userPrompts.size());
        assertEquals(20, result.prompts().size());
        assertEquals(20, result.prompts().get(19).day());
        assertTrue(userPrompts.get(1).contains("s1-0"));
    }

    @Test
    void lockedFieldsOverrideAiOutput() throws Exception {
        LlmPromptGenerator generator = new LlmPromptGenerator((s, u, t) -> JSON);
        GenerationRequest request = new GenerationRequest("bebas", null, Medium.ANY, Difficulty.EASY, 1,
                new org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields("Terkunci", null, null, null, null, null));
        assertEquals("Terkunci", generator.generate(request).prompts().get(0).text());
    }

    @Test
    void llmGeneratorTwist() throws Exception {
        assertEquals("garis putus", new LlmPromptGenerator((s, u, t) -> "\"garis putus\"")
                .twistFor("x", Difficulty.EASY));
        assertEquals(300, new LlmPromptGenerator((s, u, t) -> "y".repeat(400))
                .twistFor("x", Difficulty.EASY).length());
        assertThrows(GenerationException.class,
                () -> new LlmPromptGenerator((s, u, t) -> " \"\" ").twistFor("x", Difficulty.EASY));
    }

    @Test
    void fallbackUsedWhenPrimaryFails() throws Exception {
        IPromptGenerator failing = new IPromptGenerator() {
            @Override
            public GenerationResult generate(GenerationRequest request) throws GenerationException {
                throw new GenerationException("mati");
            }

            @Override
            public String twistFor(String promptText, Difficulty difficulty) throws GenerationException {
                throw new GenerationException("mati");
            }
        };
        FallbackPromptGenerator generator = new FallbackPromptGenerator(failing, new RuleBasedPromptGenerator());
        assertEquals(GenerationSource.TEMPLATE, generator.generate(ONE_DAY).source());
        assertFalse(generator.twistFor("x", Difficulty.EASY).isBlank());
    }

    @Test
    void fallbackNotUsedWhenPrimaryWorks() throws Exception {
        IPromptGenerator primary = new LlmPromptGenerator((s, u, t) -> JSON);
        IPromptGenerator mustNotRun = new IPromptGenerator() {
            @Override
            public GenerationResult generate(GenerationRequest request) {
                throw new AssertionError("fallback tidak boleh dipakai");
            }

            @Override
            public String twistFor(String promptText, Difficulty difficulty) {
                throw new AssertionError("fallback tidak boleh dipakai");
            }
        };
        FallbackPromptGenerator generator = new FallbackPromptGenerator(primary, mustNotRun);
        assertEquals(GenerationSource.AI, generator.generate(ONE_DAY).source());
        assertEquals("tw", new FallbackPromptGenerator(new LlmPromptGenerator((s, u, t) -> "tw"), mustNotRun)
                .twistFor("x", Difficulty.EASY));
    }
}
