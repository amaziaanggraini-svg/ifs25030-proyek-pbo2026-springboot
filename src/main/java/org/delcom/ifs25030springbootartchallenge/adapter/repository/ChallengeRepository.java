package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IChallengeRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Implementasi in-memory challenge (unit test). */
public class ChallengeRepository extends InMemoryRepository<Challenge, Integer> implements IChallengeRepository {
    private int idCounter = 0;

    public ChallengeRepository() {
        super(Challenge::getId);
    }

    @Override
    public Challenge save(int userId, String title, String theme, Medium medium, Difficulty difficulty,
                          int durationDays, GenerationSource source, LocalDate startDate) {
        return save(new Challenge(++idCounter, userId, title, theme, medium, difficulty,
                durationDays, source, startDate, LocalDateTime.now()));
    }

    @Override
    public List<Challenge> findByUserId(int userId) {
        return findBy(challenge -> challenge.getUserId() == userId);
    }
}
