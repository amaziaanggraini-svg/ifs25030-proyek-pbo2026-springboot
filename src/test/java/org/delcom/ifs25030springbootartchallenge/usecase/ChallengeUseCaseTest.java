package org.delcom.ifs25030springbootartchallenge.usecase;

import org.delcom.ifs25030springbootartchallenge.adapter.repository.ChallengeRepository;
import org.delcom.ifs25030springbootartchallenge.adapter.repository.PromptRepository;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.entity.SortOption;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChallengeUseCaseTest {

    /** Generator palsu: tanpa jaringan, hasil deterministik. */
    static class FakeGenerator implements IPromptGenerator {
        boolean fail;
        GenerationRequest last;

        @Override
        public GenerationResult generate(GenerationRequest request) throws GenerationException {
            if (fail) {
                throw new GenerationException("gagal");
            }
            last = request;
            List<GeneratedPrompt> prompts = new ArrayList<>();
            for (int day = 1; day <= request.days(); day++) {
                prompts.add(new GeneratedPrompt(day, "prompt " + day, "mood", "cat air", "komposisi",
                        List.of(), day == 1 ? "twist" : null));
            }
            return new GenerationResult(prompts, GenerationSource.AI);
        }

        @Override
        public String twistFor(String promptText, Difficulty difficulty) throws GenerationException {
            if (fail) {
                throw new GenerationException("gagal");
            }
            return "twist baru";
        }
    }

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-15T00:00:00Z"), ZoneOffset.UTC);
    private ChallengeRepository challenges;
    private PromptRepository prompts;
    private FakeGenerator generator;
    private ChallengeUseCase useCase;
    private PromptUseCase promptUseCase;

    @BeforeEach
    void setUp() {
        challenges = new ChallengeRepository();
        prompts = new PromptRepository();
        generator = new FakeGenerator();
        useCase = new ChallengeUseCase(challenges, prompts, generator, clock);
        promptUseCase = new PromptUseCase(challenges, prompts, generator, clock);
    }

    @Test
    void generateSeries() throws Exception {
        Challenge c = useCase.generate(1, " teh \"hutan\" ", Medium.DIGITAL, Difficulty.HARD, "7", null);
        assertEquals("7 Hari · teh hutan", c.getTitle());
        assertEquals(LocalDate.of(2026, 11, 15), c.getStartDate());
        assertEquals(7, prompts.findByChallengeId(c.getId()).size());
        assertEquals("teh hutan", generator.last.theme());
        assertEquals(7, c.getTotalPrompts());
    }

    @Test
    void generateSingleWithExplicitStart() throws Exception {
        Challenge c = useCase.generate(1, null, Medium.ANY, Difficulty.EASY, " 1 ", LocalDate.of(2026, 1, 2));
        assertEquals("Prompt Tunggal · bebas", c.getTitle());
        assertEquals(LocalDate.of(2026, 1, 2), c.getStartDate());
    }

    @Test
    void durationRules() throws Exception {
        for (String ok : new String[]{"1", "7", "31"}) {
            assertNotNull(useCase.generate(1, "", Medium.ANY, Difficulty.EASY, ok, null));
        }
        for (String bad : new String[]{"0", "2", "6", "32", "-1", "abc", "", "  ", null}) {
            assertThrows(ValidationException.class,
                    () -> useCase.generate(1, "", Medium.ANY, Difficulty.EASY, bad, null), String.valueOf(bad));
        }
    }

    @Test
    void validation() {
        assertThrows(ValidationException.class,
                () -> useCase.generate(1, "x".repeat(81), Medium.ANY, Difficulty.EASY, "7", null));
        assertThrows(ValidationException.class,
                () -> useCase.generate(1, "", null, Difficulty.EASY, "7", null));
        assertThrows(ValidationException.class,
                () -> useCase.generate(1, "", Medium.ANY, null, "7", null));
    }

    @Test
    void generatorFailurePropagatesWithoutSaving() {
        generator.fail = true;
        assertThrows(GenerationException.class,
                () -> useCase.generate(1, "", Medium.ANY, Difficulty.EASY, "7", null));
        assertTrue(challenges.findAll().isEmpty());
    }

    @Test
    void compensatesWhenSavingPromptsFails() {
        PromptRepository broken = new PromptRepository() {
            @Override
            public void saveAll(int challengeId, List<GeneratedPrompt> items) {
                throw new IllegalStateException("db mati");
            }
        };
        ChallengeUseCase failing = new ChallengeUseCase(challenges, broken, generator, clock);
        assertThrows(IllegalStateException.class,
                () -> failing.generate(1, "", Medium.ANY, Difficulty.EASY, "7", null));
        assertTrue(challenges.findAll().isEmpty());
    }

    @Test
    void searchSortAndOwnership() throws Exception {
        Challenge a = useCase.generate(1, "Laut", Medium.ANY, Difficulty.EASY, "7", null);
        Challenge b = useCase.generate(1, "Hutan", Medium.ANY, Difficulty.EASY, "14", null);
        useCase.generate(2, "Laut", Medium.ANY, Difficulty.EASY, "7", null);

        assertEquals(2, useCase.findChallenges(1, null, null).size());
        assertEquals(1, useCase.findChallenges(1, " laut ", null).size());
        assertEquals(1, useCase.findChallenges(1, "HUTAN", null).size());
        assertEquals(1, useCase.findChallenges(1, "14 hari", null).size());
        assertEquals(14, useCase.findChallenges(1, "", SortOption.DURATION_DESC).get(0).getDurationDays());
        assertEquals(2, useCase.getChallengesByUser(1).size());

        assertEquals(a.getId(), useCase.getChallengeForUser(1, a.getId()).getId());
        assertThrows(EntityNotFoundException.class, () -> useCase.getChallengeForUser(2, a.getId()));
        assertThrows(EntityNotFoundException.class, () -> useCase.removeChallengeForUser(2, b.getId()));
        useCase.removeChallengeForUser(1, b.getId());
        assertEquals(1, useCase.getChallengesByUser(1).size());
    }

    @Test
    void summary() throws Exception {
        assertEquals(0, useCase.getSummary(1).percent());
        useCase.generate(1, "", Medium.ANY, Difficulty.EASY, "7", null).setProgress(7, 7);
        ChallengeUseCase.Summary summary = useCase.getSummary(1);
        assertEquals(1, summary.totalChallenges());
        assertEquals(100, summary.percent());
    }

    @Test
    void promptOperations() throws Exception {
        Challenge c = useCase.generate(1, "", Medium.ANY, Difficulty.EASY, "7", null);
        List<Prompt> list = promptUseCase.listPrompts(1, c.getId());
        assertEquals(7, list.size());
        assertEquals(1, list.get(0).getDayNumber());
        assertEquals(7, promptUseCase.listPromptsForAdmin(c.getId()).size());
        assertThrows(EntityNotFoundException.class, () -> promptUseCase.listPrompts(2, c.getId()));

        int id = list.get(1).getId();
        assertTrue(promptUseCase.setDone(1, id, true).isDone());
        assertNotNull(prompts.findById(id).orElseThrow().getDoneAt());
        assertFalse(promptUseCase.setDone(1, id, false).isDone());
        assertThrows(EntityNotFoundException.class, () -> promptUseCase.setDone(2, id, true));
        assertThrows(EntityNotFoundException.class, () -> promptUseCase.setDone(1, 999, true));

        assertEquals("twist baru", promptUseCase.addTwist(1, id).getTwist());
        assertEquals("prompt 1", promptUseCase.reroll(1, id).getText());

        promptUseCase.setDone(1, id, true);
        assertThrows(ValidationException.class, () -> promptUseCase.reroll(1, id));

        assertTrue(promptUseCase.listArtworks(1).isEmpty());
        promptUseCase.attachArtwork(1, id, "artworks/a.png");
        assertEquals(1, promptUseCase.listArtworks(1).size());
        assertTrue(promptUseCase.listArtworks(2).isEmpty());

        generator.fail = true;
        int other = list.get(2).getId();
        assertThrows(GenerationException.class, () -> promptUseCase.addTwist(1, other));
        assertThrows(GenerationException.class, () -> promptUseCase.reroll(1, other));
    }

    @Test
    void manualPromptWithOptionalPalette() throws Exception {
        Challenge plain = useCase.createManual(1, "", "  Gambar rumah pohon\nsaat senja  ", List.of(), null);
        assertEquals(GenerationSource.MANUAL, plain.getSource());
        assertTrue(plain.getTitle().startsWith("Challenge Manual · "));
        List<Prompt> prompts = promptUseCase.listPrompts(1, plain.getId());
        assertEquals(1, prompts.size());
        assertTrue(prompts.get(0).getPalette().isEmpty());
        assertEquals("Gambar rumah pohon\nsaat senja", prompts.get(0).getText());

        Challenge colored = useCase.createManual(1, "Rumah Pohon", "Rumah pohon",
                List.of(new PaletteColor("a", "#112233")), null);
        assertEquals("Rumah Pohon", colored.getTitle());
        assertEquals(1, promptUseCase.listPrompts(1, colored.getId()).get(0).getPalette().size());

        assertThrows(ValidationException.class, () -> useCase.createManual(1, "t", "  ", null, null));
        assertThrows(ValidationException.class,
                () -> useCase.createManual(1, "t", "x".repeat(ChallengeUseCase.MAX_MANUAL_TEXT + 1), null, null));
        List<PaletteColor> six = java.util.Collections.nCopies(6, new PaletteColor("a", "#112233"));
        assertThrows(ValidationException.class, () -> useCase.createManual(1, "t", "x", six, null));
        int id = prompts.get(0).getId();
        assertThrows(ValidationException.class, () -> promptUseCase.reroll(1, id));
        assertThrows(ValidationException.class, () -> promptUseCase.addTwist(1, id));
    }

    @Test
    void addManualPromptMakesChallengeNotSingle() throws Exception {
        Challenge c = useCase.createManual(1, "Apel", "apel di meja", List.of(), null);
        assertTrue(c.isSingle());

        Challenge updated = useCase.addManualPrompt(1, c.getId(), "  pisang di piring ",
                List.of(new PaletteColor("a", "#112233")));
        assertFalse(updated.isSingle());
        assertEquals(2, updated.getDurationDays());
        assertEquals(2, updated.getTotalPrompts());
        List<Prompt> all = promptUseCase.listPrompts(1, c.getId());
        assertEquals(2, all.size());
        assertEquals(2, all.get(1).getDayNumber());
        assertEquals("pisang di piring", all.get(1).getText());
        assertEquals(1, all.get(1).getPalette().size());

        promptUseCase.setDone(1, all.get(0).getId(), true);
        Challenge third = useCase.addManualPrompt(1, c.getId(), "jeruk", null);
        assertEquals(3, third.getTotalPrompts());
        assertEquals(1, third.getDonePrompts());
        assertEquals(3, third.getDurationDays());

        assertThrows(ValidationException.class, () -> useCase.addManualPrompt(1, c.getId(), "  ", null));
        assertThrows(ValidationException.class, () -> useCase.addManualPrompt(1, c.getId(),
                "x".repeat(ChallengeUseCase.MAX_MANUAL_TEXT + 1), null));
        List<PaletteColor> six = java.util.Collections.nCopies(6, new PaletteColor("a", "#112233"));
        assertThrows(ValidationException.class, () -> useCase.addManualPrompt(1, c.getId(), "x", six));
        assertThrows(EntityNotFoundException.class, () -> useCase.addManualPrompt(2, c.getId(), "x", null));
        Challenge auto = useCase.generate(1, "teh", Medium.ANY, Difficulty.EASY, "1", null);
        assertThrows(ValidationException.class, () -> useCase.addManualPrompt(1, auto.getId(), "x", null));
    }

    @Test
    void addGeneratedPromptsContinuesTheDays() throws Exception {
        Challenge c = useCase.generate(1, "teh", Medium.DIGITAL, Difficulty.HARD, "7", null);
        Challenge updated = useCase.addGeneratedPrompts(1, c.getId(), 2);
        assertEquals(9, updated.getDurationDays());
        assertEquals(9, updated.getTotalPrompts());
        assertEquals(2, generator.last.days());
        assertEquals("teh", generator.last.theme());
        assertEquals(Difficulty.HARD, generator.last.difficulty());
        List<Prompt> all = promptUseCase.listPrompts(1, c.getId());
        assertEquals(9, all.get(8).getDayNumber());
        assertEquals(8, all.get(7).getDayNumber());

        assertThrows(ValidationException.class, () -> useCase.addGeneratedPrompts(1, c.getId(), 0));
        assertThrows(ValidationException.class, () -> useCase.addGeneratedPrompts(1, c.getId(), 25));
        assertThrows(EntityNotFoundException.class, () -> useCase.addGeneratedPrompts(2, c.getId(), 1));
        Challenge manual = useCase.createManual(1, "m", "isi", null, null);
        assertThrows(ValidationException.class, () -> useCase.addGeneratedPrompts(1, manual.getId(), 1));

        generator.fail = true;
        assertThrows(GenerationException.class, () -> useCase.addGeneratedPrompts(1, c.getId(), 1));
        assertEquals(9, promptUseCase.listPrompts(1, c.getId()).size());
    }

    @Test
    void manualChallengeStopsAtCapacity() throws Exception {
        Challenge c = useCase.createManual(1, "penuh", "satu", null, null);
        for (int i = 2; i <= ChallengeUseCase.MAX_DAYS; i++) {
            useCase.addManualPrompt(1, c.getId(), "prompt " + i, null);
        }
        assertEquals(ChallengeUseCase.MAX_DAYS, promptUseCase.listPrompts(1, c.getId()).size());
        assertThrows(ValidationException.class, () -> useCase.addManualPrompt(1, c.getId(), "kelebihan", null));
    }

    @Test
    void removeArtwork() throws Exception {
        Challenge c = useCase.generate(1, "teh", Medium.ANY, Difficulty.EASY, "1", null);
        int id = promptUseCase.listPrompts(1, c.getId()).get(0).getId();
        assertThrows(ValidationException.class, () -> promptUseCase.removeArtwork(1, id));
        promptUseCase.attachArtwork(1, id, "artworks/a.png");
        assertEquals("artworks/a.png", promptUseCase.removeArtwork(1, id));
        assertNull(promptUseCase.listPrompts(1, c.getId()).get(0).getArtworkPath());
        assertThrows(EntityNotFoundException.class, () -> promptUseCase.removeArtwork(2, id));
    }

    @Test
    void renameChallenge() throws Exception {
        Challenge c = useCase.generate(1, "teh", Medium.ANY, Difficulty.EASY, "1", null);
        Challenge renamed = useCase.renameChallenge(1, c.getId(), "  Judul   baru \n yang panjang  ");
        assertEquals("Judul baru yang panjang", renamed.getTitle());
        assertEquals("Judul baru yang panjang", useCase.getChallengeForUser(1, c.getId()).getTitle());
        assertThrows(ValidationException.class, () -> useCase.renameChallenge(1, c.getId(), "   "));
        assertThrows(ValidationException.class, () -> useCase.renameChallenge(1, c.getId(), null));
        assertThrows(ValidationException.class,
                () -> useCase.renameChallenge(1, c.getId(), "x".repeat(ChallengeUseCase.MAX_TITLE_LENGTH + 1)));
        assertThrows(EntityNotFoundException.class, () -> useCase.renameChallenge(2, c.getId(), "orang lain"));
    }

    @Test
    void generateFromDescription() throws Exception {
        Challenge c = useCase.generateFromDescription(1, "  Aku \"capek\" banget  ", Medium.ANY,
                Difficulty.EASY, "7", null);
        assertEquals("Aku capek banget", generator.last.description());
        assertEquals("7 Hari · Aku capek banget", c.getTitle());
        String longDescription = "x".repeat(60) + " " + "y".repeat(60);
        Challenge shortened = useCase.generateFromDescription(1, longDescription, Medium.ANY,
                Difficulty.EASY, "1", null);
        assertEquals(longDescription, shortened.getTheme());
        assertTrue(shortened.getTitle().endsWith("…"));
        // "Prompt Tunggal · " (17) + 32 karakter tema + "…" (1)
        assertTrue(shortened.getTitle().length() <= 50, shortened.getTitle());
        assertThrows(ValidationException.class,
                () -> useCase.generateFromDescription(1, "  ", Medium.ANY, Difficulty.EASY, "7", null));
        assertThrows(ValidationException.class,
                () -> useCase.generateFromDescription(1, null, Medium.ANY, Difficulty.EASY, "7", null));
        assertThrows(ValidationException.class,
                () -> useCase.generateFromDescription(1, "x".repeat(301), Medium.ANY, Difficulty.EASY, "7", null));
        assertThrows(ValidationException.class,
                () -> useCase.generateFromDescription(1, "ok", Medium.ANY, Difficulty.EASY, "3", null));
    }

    @Test
    void rollAndSaveRolled() throws Exception {
        LockedFields locks = new LockedFields("subjek kunci", null, null, null, null, null);
        GenerationResult result = useCase.roll("teh", null, Medium.ANY, Difficulty.EASY, locks);
        assertEquals(1, result.prompts().size());
        assertEquals(locks, generator.last.locked());
        assertEquals("teh", generator.last.theme());

        useCase.roll("teh", "  ", Medium.ANY, Difficulty.EASY, null);
        assertEquals(LockedFields.NONE, generator.last.locked());
        useCase.roll(null, "lagi senang", Medium.ANY, Difficulty.EASY, LockedFields.NONE);
        assertEquals("lagi senang", generator.last.description());
        assertThrows(ValidationException.class, () -> useCase.roll("", null, null, Difficulty.EASY, null));
        assertThrows(ValidationException.class, () -> useCase.roll("", null, Medium.ANY, null, null));

        Challenge saved = useCase.saveRolled(1, "teh", Medium.ANY, Difficulty.EASY, result, null);
        assertTrue(saved.isSingle());
        assertEquals(1, prompts.findByChallengeId(saved.getId()).size());
        assertThrows(ValidationException.class,
                () -> useCase.saveRolled(1, "teh", Medium.ANY, Difficulty.EASY, null, null));
        GenerationResult many = generator.generate(
                new GenerationRequest("x", Medium.ANY, Difficulty.EASY, 7));
        assertThrows(ValidationException.class,
                () -> useCase.saveRolled(1, "teh", Medium.ANY, Difficulty.EASY, many, null));
    }

    @Test
    void lockedPromptCannotBeChanged() throws Exception {
        Challenge c = useCase.generate(1, "", Medium.ANY, Difficulty.EASY, "7", null);
        int id = promptUseCase.listPrompts(1, c.getId()).get(0).getId();
        assertTrue(promptUseCase.setLocked(1, id, true).isLocked());
        assertThrows(ValidationException.class, () -> promptUseCase.reroll(1, id));
        assertThrows(ValidationException.class, () -> promptUseCase.addTwist(1, id));
        assertThrows(EntityNotFoundException.class, () -> promptUseCase.setLocked(2, id, false));
        assertFalse(promptUseCase.setLocked(1, id, false).isLocked());
        assertEquals("mood", promptUseCase.reroll(1, id).getMood());
    }

    @Test
    void lockedFieldsApplyOverGeneratorOutput() {
        GeneratedPrompt base = new GeneratedPrompt(1, "a", "m", "med", "komp",
                List.of(new PaletteColor("x", "#000000")), "t");
        assertTrue(LockedFields.NONE.isEmpty());
        assertEquals(base, LockedFields.NONE.applyTo(base));
        List<PaletteColor> palette = List.of(new PaletteColor("y", "#FFFFFF"));
        LockedFields all = new LockedFields("A", "M", "MED", "KOMP", palette, "T");
        assertFalse(all.isEmpty());
        GeneratedPrompt locked = all.applyTo(base);
        assertEquals("A", locked.text());
        assertEquals("M", locked.mood());
        assertEquals("MED", locked.medium());
        assertEquals("KOMP", locked.composition());
        assertEquals(palette, locked.palette());
        assertEquals("T", locked.twist());
        assertFalse(new LockedFields(null, "M", null, null, null, null).isEmpty());
    }
}
