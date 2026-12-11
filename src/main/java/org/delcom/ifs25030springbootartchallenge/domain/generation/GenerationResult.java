package org.delcom.ifs25030springbootartchallenge.domain.generation;

import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;

import java.util.List;

public record GenerationResult(List<GeneratedPrompt> prompts, GenerationSource source) {
}
