package org.delcom.ifs25030springbootartchallenge.usecase;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IChallengeRepository;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IPromptRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Use case prompt: selesai, karya, reroll, twist, galeri. */
public class PromptUseCase {

    private final IChallengeRepository challengeRepository;
    private final IPromptRepository promptRepository;
    private final IPromptGenerator generator;
    private final Clock clock;

    public PromptUseCase(IChallengeRepository challengeRepository,
                         IPromptRepository promptRepository,
                         IPromptGenerator generator,
                         Clock clock) {
        this.challengeRepository = challengeRepository;
        this.promptRepository = promptRepository;
        this.generator = generator;
        this.clock = clock;
    }

    /** Prompt challenge milik pengguna, urut menurut nomor hari. */
    public List<Prompt> listPrompts(int userId, int challengeId) throws EntityNotFoundException {
        challengeOf(userId, challengeId);
        return promptRepository.findByChallengeId(challengeId).stream()
                .sorted(Comparator.comparingInt(Prompt::getDayNumber))
                .toList();
    }

    /** Prompt untuk admin (read-only), tanpa cek kepemilikan. */
    public List<Prompt> listPromptsForAdmin(int challengeId) {
        return promptRepository.findByChallengeId(challengeId).stream()
                .sorted(Comparator.comparingInt(Prompt::getDayNumber))
                .toList();
    }

    public Prompt setDone(int userId, int promptId, boolean done) throws EntityNotFoundException {
        Prompt prompt = ownedPrompt(userId, promptId);
        if (done) {
            prompt.markDone(LocalDateTime.now(clock));
        } else {
            prompt.markUndone();
        }
        promptRepository.update(prompt);
        return prompt;
    }

    public Prompt attachArtwork(int userId, int promptId, String path) throws EntityNotFoundException {
        Prompt prompt = ownedPrompt(userId, promptId);
        prompt.changeArtworkPath(path);
        promptRepository.update(prompt);
        return prompt;
    }

    /** Menghapus karya dari prompt; mengembalikan path file lama agar pemanggil bisa menghapus file-nya. */
    public String removeArtwork(int userId, int promptId) throws EntityNotFoundException, ValidationException {
        Prompt prompt = ownedPrompt(userId, promptId);
        String old = prompt.getArtworkPath();
        if (old == null || old.isBlank()) {
            throw new ValidationException("Prompt ini belum punya karya");
        }
        prompt.changeArtworkPath(null);
        promptRepository.update(prompt);
        return old;
    }

    public Prompt reroll(int userId, int promptId)
            throws EntityNotFoundException, ValidationException, GenerationException {
        Prompt prompt = ownedPrompt(userId, promptId);
        if (prompt.isLocked()) {
            throw new ValidationException("Prompt terkunci. Buka kuncinya dulu untuk menggantinya");
        }
        if (prompt.isDone()) {
            throw new ValidationException("Prompt yang sudah selesai tidak bisa diganti");
        }
        Challenge challenge = challengeOf(userId, prompt.getChallengeId());
        if (challenge.getSource() == GenerationSource.MANUAL) {
            throw new ValidationException("Prompt manual tidak bisa diganti otomatis");
        }
        GeneratedPrompt fresh = generator.generate(new GenerationRequest(
                challenge.getTheme(), challenge.getMedium(), challenge.getDifficulty(), 1))
                .prompts().get(0);
        prompt.replaceContent(fresh.text(), fresh.mood(), fresh.medium(), fresh.composition(),
                fresh.palette(), fresh.twist());
        promptRepository.update(prompt);
        return prompt;
    }

    /** Mengunci/membuka kunci prompt: prompt terkunci tidak bisa diganti atau diberi twist baru. */
    public Prompt setLocked(int userId, int promptId, boolean locked) throws EntityNotFoundException {
        Prompt prompt = ownedPrompt(userId, promptId);
        prompt.setLocked(locked);
        promptRepository.update(prompt);
        return prompt;
    }

    public Prompt addTwist(int userId, int promptId)
            throws EntityNotFoundException, ValidationException, GenerationException {
        Prompt prompt = ownedPrompt(userId, promptId);
        if (prompt.isLocked()) {
            throw new ValidationException("Prompt terkunci. Buka kuncinya dulu untuk mengubah twist");
        }
        Challenge challenge = challengeOf(userId, prompt.getChallengeId());
        if (challenge.getSource() == GenerationSource.MANUAL) {
            throw new ValidationException("Prompt manual tidak diberi twist otomatis");
        }
        prompt.changeTwist(generator.twistFor(prompt.getText(), challenge.getDifficulty()));
        promptRepository.update(prompt);
        return prompt;
    }

    /** Semua prompt milik pengguna yang sudah punya karya, untuk galeri. */
    public List<Prompt> listArtworks(int userId) {
        return challengeRepository.findByUserId(userId).stream()
                .flatMap(c -> promptRepository.findByChallengeId(c.getId()).stream())
                .filter(p -> p.getArtworkPath() != null && !p.getArtworkPath().isBlank())
                .sorted(Comparator.comparingInt(Prompt::getChallengeId).thenComparingInt(Prompt::getDayNumber))
                .toList();
    }

    private Challenge challengeOf(int userId, int challengeId) throws EntityNotFoundException {
        return challengeRepository.findById(challengeId)
                .filter(c -> c.getUserId() == userId)
                .orElseThrow(() -> new EntityNotFoundException("Challenge", challengeId));
    }

    private Prompt ownedPrompt(int userId, int promptId) throws EntityNotFoundException {
        Prompt prompt = promptRepository.findById(promptId)
                .orElseThrow(() -> new EntityNotFoundException("Prompt", promptId));
        challengeOf(userId, prompt.getChallengeId());
        return prompt;
    }
}
