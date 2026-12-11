package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FallbackPromptGenerator implements IPromptGenerator {

    private static final Logger LOG = LoggerFactory.getLogger(FallbackPromptGenerator.class);

    private final IPromptGenerator primary;
    private final IPromptGenerator fallback;

    public FallbackPromptGenerator(IPromptGenerator primary, IPromptGenerator fallback) {
        this.primary = primary;
        this.fallback = fallback;
    }

    @Override
    public GenerationResult generate(GenerationRequest request) throws GenerationException {
        try {
            return primary.generate(request);
        } catch (GenerationException ex) {
            LOG.warn("Generator utama gagal, memakai fallback: {}", ex.getMessage());
            return fallback.generate(request);
        }
    }

    @Override
    public String twistFor(String promptText, Difficulty difficulty) throws GenerationException {
        try {
            return primary.twistFor(promptText, difficulty);
        } catch (GenerationException ex) {
            LOG.warn("Generator utama gagal, memakai fallback: {}", ex.getMessage());
            return fallback.twistFor(promptText, difficulty);
        }
    }
}
