package org.delcom.ifs25030springbootartchallenge.domain.generation;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;

/** Port pembuat prompt. Murni Java: tanpa Spring, Vaadin, atau java.net. */
public interface IPromptGenerator {

    /** Membuat request.days() prompt, satu per hari, berurutan dari hari 1. */
    GenerationResult generate(GenerationRequest request) throws GenerationException;

    /** Membuat satu kalimat twist untuk prompt yang sudah ada. */
    String twistFor(String promptText, Difficulty difficulty) throws GenerationException;
}
