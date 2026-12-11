package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Role;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Menguji repository JDBC memakai H2 (mode PostgreSQL), termasuk batch dan ON DELETE CASCADE. */
class JdbcRepositoryTest {

    private JdbcUserRepository users;
    private JdbcChallengeRepository challenges;
    private JdbcPromptRepository prompts;
    private int userId;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource); // idempoten
        users = new JdbcUserRepository(dataSource);
        challenges = new JdbcChallengeRepository(dataSource);
        prompts = new JdbcPromptRepository(dataSource);
        User user = users.saveNew("budi", "hash", "Budi", Role.USER);
        userId = user.getId();
    }

    private Challenge newChallenge(int days) {
        return challenges.save(userId, "T", "tema", Medium.DIGITAL, Difficulty.HARD, days,
                GenerationSource.AI, LocalDate.of(2026, 11, 15));
    }

    private static List<GeneratedPrompt> generated(int count) {
        return java.util.stream.IntStream.rangeClosed(1, count)
                .mapToObj(day -> new GeneratedPrompt(day, "p" + day, "tenang", "cat air", "sudut atas",
                        List.of(new PaletteColor("a", "#112233")), day == 1 ? "tw" : null))
                .toList();
    }

    @Test
    void userRepository() {
        assertTrue(users.findByUsername("budi").isPresent());
        assertTrue(users.findById(userId).isPresent());
        assertTrue(users.findById(999).isEmpty());
        assertEquals(1, users.findAll().size());
        User user = users.findById(userId).orElseThrow();
        user.changeFullName("Budi B");
        users.update(user);
        assertEquals("Budi B", users.findById(userId).orElseThrow().getFullName());
        assertEquals(1, users.findBy(u -> u.getUsername().equals("budi")).size());
        assertTrue(users.findByUsername("tidak ada").isEmpty());
    }

    @Test
    void challengeWithProgressAndCascade() {
        Challenge c = newChallenge(3);
        prompts.saveAll(c.getId(), generated(3));

        Challenge loaded = challenges.findById(c.getId()).orElseThrow();
        assertEquals(3, loaded.getTotalPrompts());
        assertEquals(0, loaded.getDonePrompts());
        assertEquals(Medium.DIGITAL, loaded.getMedium());
        assertEquals(LocalDate.of(2026, 11, 15), loaded.getStartDate());

        List<Prompt> list = prompts.findByChallengeId(c.getId());
        assertEquals(3, list.size());
        assertEquals("tw", list.get(0).getTwist());
        assertNull(list.get(1).getTwist());
        assertEquals("a", list.get(0).getPalette().get(0).name());

        assertEquals("tenang", list.get(0).getMood());
        assertEquals("cat air", list.get(0).getMedium());
        assertEquals("sudut atas", list.get(0).getComposition());
        assertFalse(list.get(0).isLocked());

        Prompt first = list.get(0);
        first.setLocked(true);
        first.replaceContent("diganti", "ceria", "digital", "melingkar", first.getPalette(), "batas");
        first.markDone(LocalDateTime.of(2026, 11, 16, 8, 0));
        first.changeArtworkPath("artworks/x.png");
        prompts.update(first);
        Prompt reloaded = prompts.findById(first.getId()).orElseThrow();
        assertTrue(reloaded.isDone());
        assertEquals(LocalDateTime.of(2026, 11, 16, 8, 0), reloaded.getDoneAt());
        assertEquals("artworks/x.png", reloaded.getArtworkPath());
        assertTrue(reloaded.isLocked());
        assertEquals("diganti", reloaded.getText());
        assertEquals("ceria", reloaded.getMood());
        assertEquals("batas", reloaded.getTwist());
        assertEquals(1, challenges.findById(c.getId()).orElseThrow().getDonePrompts());

        reloaded.markUndone();
        prompts.update(reloaded);
        assertNull(prompts.findById(first.getId()).orElseThrow().getDoneAt());

        assertEquals(1, challenges.findByUserId(userId).size());
        assertEquals(1, challenges.findAll().size());
        assertEquals(1, challenges.findBy(x -> x.getId() == c.getId()).size());
        assertEquals(3, prompts.findAll().size());
        assertEquals(3, prompts.findBy(p -> p.getDayNumber() > 0).size());
        challenges.update(c);

        // Judul dan jumlah hari (tambah prompt) tersimpan lewat update
        c.setTitle("Judul baru yang panjang");
        c.setDurationDays(5);
        challenges.update(c);
        Challenge persisted = challenges.findById(c.getId()).orElseThrow();
        assertEquals("Judul baru yang panjang", persisted.getTitle());
        assertEquals(5, persisted.getDurationDays());

        assertTrue(challenges.deleteById(c.getId()));
        assertFalse(challenges.deleteById(c.getId()));
        assertTrue(prompts.findByChallengeId(c.getId()).isEmpty());
        assertTrue(challenges.findById(c.getId()).isEmpty());
    }

    @Test
    void saveEntityVariants() {
        Challenge template = new Challenge(0, userId, "T2", "x", Medium.ANY, Difficulty.EASY, 1,
                GenerationSource.TEMPLATE, LocalDate.of(2026, 1, 1), LocalDateTime.now());
        Challenge saved = challenges.save(template);
        assertTrue(saved.getId() > 0);

        Prompt p = prompts.save(new Prompt(0, saved.getId(), 1, "solo", List.of(), null, false, null, null));
        assertEquals("solo", p.getText());
        assertTrue(prompts.deleteById(p.getId()));
        assertFalse(prompts.deleteById(p.getId()));
    }

    @Test
    void batchIsAllOrNothing() {
        Challenge c = newChallenge(2);
        List<GeneratedPrompt> duplicated = List.of(
                new GeneratedPrompt(1, "a", null, null, null, List.of(), null),
                new GeneratedPrompt(1, "b", null, null, null, List.of(), null));
        assertThrows(IllegalStateException.class, () -> prompts.saveAll(c.getId(), duplicated));
        assertTrue(prompts.findByChallengeId(c.getId()).isEmpty());
    }

    @Test
    void saveToUnknownUserFails() {
        assertThrows(IllegalStateException.class, () -> challenges.save(999, "T", "x", Medium.ANY,
                Difficulty.EASY, 1, GenerationSource.AI, LocalDate.now()));
    }
}
