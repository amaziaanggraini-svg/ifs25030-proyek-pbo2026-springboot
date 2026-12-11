package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter port IPromptGenerator yang memakai LlmClient. Permintaan panjang dipecah per
 * BATCH_SIZE hari agar jawaban tidak terpotong; subject yang sudah dipakai dikirim ulang
 * supaya hari berikutnya tidak mengulang.
 */
public class LlmPromptGenerator implements IPromptGenerator {

    static final int BATCH_SIZE = 8;
    private static final double CREATIVE_TEMPERATURE = 0.9;
    private static final int MAX_TWIST_LENGTH = 150;

    private final LlmClient client;
    private final PromptParser parser = new PromptParser();

    public LlmPromptGenerator(LlmClient client) {
        this.client = client;
    }

    @Override
    public GenerationResult generate(GenerationRequest request) throws GenerationException {
        List<GeneratedPrompt> all = new ArrayList<>();
        for (int from = 1; from <= request.days(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE - 1, request.days());
            List<String> used = all.stream().map(GeneratedPrompt::text).toList();
            String raw = client.complete(PromptBuilder.SYSTEM,
                    PromptBuilder.user(request, from, to, used), CREATIVE_TEMPERATURE);
            all.addAll(parser.parse(raw, to - from + 1, from));
        }
        List<GeneratedPrompt> locked = all.stream().map(request.locked()::applyTo).toList();
        return new GenerationResult(locked, GenerationSource.AI);
    }

    @Override
    public String twistFor(String promptText, Difficulty difficulty) throws GenerationException {
        String raw = client.complete(
                PromptBuilder.TWIST_SYSTEM, PromptBuilder.twistUser(promptText, difficulty), 1.0);
        String twist = raw.replace("\"", "").trim();
        if (twist.isEmpty()) {
            throw new GenerationException("Twist dari AI kosong");
        }
        return twist.length() <= MAX_TWIST_LENGTH ? twist : twist.substring(0, MAX_TWIST_LENGTH);
    }
}
