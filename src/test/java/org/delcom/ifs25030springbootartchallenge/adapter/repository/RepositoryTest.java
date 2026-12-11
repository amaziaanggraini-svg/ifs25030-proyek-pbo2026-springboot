package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Role;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {

    @Test
    void inMemoryRepositoriesWork() {
        UserRepository users = new UserRepository();
        assertEquals(1, users.saveNew("Budi", "h", "Budi", Role.USER).getId());
        assertTrue(users.findByUsername("budi").isPresent());
        assertTrue(users.findByUsername("x").isEmpty());

        ChallengeRepository challenges = new ChallengeRepository();
        var c = challenges.save(1, "t", "x", Medium.ANY, Difficulty.EASY, 7, GenerationSource.AI, LocalDate.now());
        assertEquals(1, challenges.findByUserId(1).size());
        assertTrue(challenges.findByUserId(2).isEmpty());
        assertTrue(challenges.findById(c.getId()).isPresent());
        assertEquals(1, challenges.findAll().size());
        challenges.update(c);
        assertTrue(challenges.deleteById(c.getId()));
        assertFalse(challenges.deleteById(c.getId()));
    }
}
