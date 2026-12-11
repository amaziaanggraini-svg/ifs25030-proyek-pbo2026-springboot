package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IPromptRepository;

import java.util.List;

/** Implementasi in-memory prompt (unit test). */
public class PromptRepository extends InMemoryRepository<Prompt, Integer> implements IPromptRepository {
    private int idCounter = 0;

    public PromptRepository() {
        super(Prompt::getId);
    }

    @Override
    public void saveAll(int challengeId, List<GeneratedPrompt> prompts) {
        for (GeneratedPrompt prompt : prompts) {
            save(new Prompt(++idCounter, challengeId, prompt.day(), prompt.text(), prompt.mood(),
                    prompt.medium(), prompt.composition(), prompt.palette(), prompt.twist(),
                    false, false, null, null));
        }
    }

    @Override
    public List<Prompt> findByChallengeId(int challengeId) {
        return findBy(prompt -> prompt.getChallengeId() == challengeId);
    }
}
