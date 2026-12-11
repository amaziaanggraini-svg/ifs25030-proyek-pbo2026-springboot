package org.delcom.ifs25030springbootartchallenge.domain.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;

import java.util.List;

public interface IPromptRepository extends IRepository<Prompt, Integer> {
    /** Menyimpan semua prompt sekaligus: semuanya masuk atau tidak sama sekali. */
    void saveAll(int challengeId, List<GeneratedPrompt> prompts);

    /** Prompt satu challenge, urut menurut nomor hari. */
    List<Prompt> findByChallengeId(int challengeId);
}
