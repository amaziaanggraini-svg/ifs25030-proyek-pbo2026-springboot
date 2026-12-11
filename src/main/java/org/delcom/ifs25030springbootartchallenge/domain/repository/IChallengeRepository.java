package org.delcom.ifs25030springbootartchallenge.domain.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;

import java.time.LocalDate;
import java.util.List;

public interface IChallengeRepository extends IRepository<Challenge, Integer> {
    Challenge save(int userId, String title, String theme, Medium medium, Difficulty difficulty,
                   int durationDays, GenerationSource source, LocalDate startDate);

    List<Challenge> findByUserId(int userId);
}
