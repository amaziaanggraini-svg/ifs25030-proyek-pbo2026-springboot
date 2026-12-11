package org.delcom.ifs25030springbootartchallenge.usecase;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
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
import org.delcom.ifs25030springbootartchallenge.domain.repository.IChallengeRepository;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IPromptRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Use case challenge: generate (lewat port IPromptGenerator), cari, urut, hapus, ringkasan.
 * Tidak tahu apakah AI, template, atau generator palsu yang dipakai.
 */
public class ChallengeUseCase {

    public static final int MIN_SERIES_DAYS = 7;
    public static final int MAX_DAYS = 31;
    private static final int MAX_THEME_LENGTH = 80;
    private static final int MAX_DESCRIPTION_LENGTH = 300;
    private static final int SHORT_THEME_LENGTH = 60;
    private static final int SHORT_TITLE_LENGTH = 32;
    public static final int MAX_MANUAL_TEXT = 500;
    public static final int MAX_MANUAL_COLORS = 5;
    public static final int MAX_TITLE_LENGTH = 120;
    private static final String DEFAULT_THEME = "bebas";

    private final IChallengeRepository challengeRepository;
    private final IPromptRepository promptRepository;
    private final IPromptGenerator generator;
    private final Clock clock;

    public ChallengeUseCase(IChallengeRepository challengeRepository,
                            IPromptRepository promptRepository,
                            IPromptGenerator generator,
                            Clock clock) {
        this.challengeRepository = challengeRepository;
        this.promptRepository = promptRepository;
        this.generator = generator;
        this.clock = clock;
    }

    /** Ringkasan angka untuk kartu ringkasan. */
    public record Summary(int totalChallenges, int totalPrompts, int donePrompts) {
        public int percent() {
            return totalPrompts == 0 ? 0 : donePrompts * 100 / totalPrompts;
        }
    }

    /** Challenge dari tema (opsional). */
    public Challenge generate(int userId, String theme, Medium medium, Difficulty difficulty,
                              String daysText, LocalDate startDate)
            throws ValidationException, GenerationException {
        String clean = cleanTheme(theme);
        return create(userId, clean, clean, null, medium, difficulty, daysText, startDate);
    }

    /** Challenge dari deskripsi perasaan/keinginan pengguna (diterjemahkan oleh AI). */
    public Challenge generateFromDescription(int userId, String description, Medium medium,
                                             Difficulty difficulty, String daysText, LocalDate startDate)
            throws ValidationException, GenerationException {
        String cleanDescription = cleanDescription(description);
        return create(userId, shortTheme(cleanDescription), cleanDescription, cleanDescription, medium,
                difficulty, daysText, startDate);
    }

    private Challenge create(int userId, String theme, String storedTheme, String description, Medium medium,
                             Difficulty difficulty, String daysText, LocalDate startDate)
            throws ValidationException, GenerationException {
        int days = parseDays(daysText);
        requireChoices(medium, difficulty);
        GenerationResult result = generator.generate(
                new GenerationRequest(theme, description, medium, difficulty, days, LockedFields.NONE));
        return store(userId, shortTitle(storedTheme), storedTheme, medium, difficulty, days, result, startDate);
    }

    /** Membuat SATU prompt untuk roller tanpa menyimpan; bagian terkunci dipertahankan. */
    public GenerationResult roll(String theme, String description, Medium medium, Difficulty difficulty,
                                 LockedFields locked) throws ValidationException, GenerationException {
        requireChoices(medium, difficulty);
        String cleanDescription = description == null || description.isBlank() ? null : cleanDescription(description);
        String cleanTheme = cleanDescription == null ? cleanTheme(theme) : shortTheme(cleanDescription);
        return generator.generate(new GenerationRequest(cleanTheme, cleanDescription, medium, difficulty,
                1, locked == null ? LockedFields.NONE : locked));
    }

    /** Menyimpan hasil roller sebagai challenge satu prompt. */
    public Challenge saveRolled(int userId, String theme, Medium medium, Difficulty difficulty,
                                GenerationResult rolled, LocalDate startDate) throws ValidationException {
        requireChoices(medium, difficulty);
        if (rolled == null || rolled.prompts().size() != 1) {
            throw new ValidationException("Belum ada prompt untuk disimpan");
        }
        String clean = cleanTheme(theme);
        return store(userId, shortTitle(clean), clean, medium, difficulty, 1, rolled, startDate);
    }

    private static void requireChoices(Medium medium, Difficulty difficulty) throws ValidationException {
        if (medium == null) {
            throw new ValidationException("Medium wajib dipilih");
        }
        if (difficulty == null) {
            throw new ValidationException("Tingkat kesulitan wajib dipilih");
        }
    }

    private Challenge store(int userId, String titlePart, String theme, Medium medium, Difficulty difficulty,
                            int days, GenerationResult result, LocalDate startDate) {
        LocalDate start = startDate == null ? LocalDate.now(clock) : startDate;
        Challenge challenge = challengeRepository.save(
                userId, buildTitle(titlePart, days), theme, medium, difficulty,
                days, result.source(), start);
        try {
            promptRepository.saveAll(challenge.getId(), result.prompts());
        } catch (RuntimeException ex) {
            // Kompensasi: jangan tinggalkan challenge tanpa prompt.
            challengeRepository.deleteById(challenge.getId());
            throw ex;
        }
        challenge.setProgress(result.prompts().size(), 0);
        return challenge;
    }

    /**
     * Prompt manual: pengguna menulis sendiri prompt-nya, palet warna opsional (maks 5).
     * Disimpan sebagai challenge satu prompt bersumber MANUAL agar progresnya ikut terlacak.
     */
    public Challenge createManual(int userId, String title, String promptText,
                                  List<PaletteColor> palette, LocalDate startDate) throws ValidationException {
        String text = cleanManualText(promptText);
        List<PaletteColor> colors = requireColors(palette);
        String cleanTitle = title == null ? ""
                : title.replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (cleanTitle.length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("Judul maksimal " + MAX_TITLE_LENGTH + " karakter");
        }
        if (cleanTitle.isEmpty()) {
            cleanTitle = "Challenge Manual · " + shortTitle(text.replace('\n', ' '));
        }
        GenerationResult result = new GenerationResult(
                List.of(new GeneratedPrompt(1, text, null, null, null, colors, null)), GenerationSource.MANUAL);
        LocalDate start = startDate == null ? LocalDate.now(clock) : startDate;
        Challenge challenge = challengeRepository.save(userId, cleanTitle, "manual", Medium.ANY,
                Difficulty.EASY, 1, GenerationSource.MANUAL, start);
        try {
            promptRepository.saveAll(challenge.getId(), result.prompts());
        } catch (RuntimeException ex) {
            challengeRepository.deleteById(challenge.getId());
            throw ex;
        }
        challenge.setProgress(1, 0);
        return challenge;
    }

    private static String cleanManualText(String promptText) throws ValidationException {
        String text = promptText == null ? ""
                : promptText.replaceAll("[\\p{Cntrl}&&[^\\n]]", " ").replaceAll("[ \\t]+", " ").trim();
        if (text.isEmpty()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        if (text.length() > MAX_MANUAL_TEXT) {
            throw new ValidationException("Prompt maksimal " + MAX_MANUAL_TEXT + " karakter");
        }
        return text;
    }

    private static List<PaletteColor> requireColors(List<PaletteColor> palette) throws ValidationException {
        List<PaletteColor> colors = palette == null ? List.of() : palette;
        if (colors.size() > MAX_MANUAL_COLORS) {
            throw new ValidationException("Palet maksimal " + MAX_MANUAL_COLORS + " warna");
        }
        return colors;
    }

    /**
     * Menambah satu prompt tulisan sendiri ke challenge manual yang sudah ada (menjadi hari berikutnya),
     * sehingga challenge manual tidak hanya berisi satu prompt.
     */
    public Challenge addManualPrompt(int userId, int challengeId, String promptText, List<PaletteColor> palette)
            throws EntityNotFoundException, ValidationException {
        Challenge challenge = getChallengeForUser(userId, challengeId);
        if (challenge.getSource() != GenerationSource.MANUAL) {
            throw new ValidationException("Challenge ini dibuat otomatis, tambahkan prompt otomatis");
        }
        String text = cleanManualText(promptText);
        List<PaletteColor> colors = requireColors(palette);
        requireRoom(challenge, 1);
        return append(challenge, List.of(
                new GeneratedPrompt(lastDay(challenge) + 1, text, null, null, null, colors, null)));
    }

    /**
     * Menambah beberapa prompt otomatis (template/AI) ke challenge yang sudah ada, memakai tema, medium,
     * dan kesulitan challenge tersebut. Nomor hari melanjutkan hari terakhir.
     */
    public Challenge addGeneratedPrompts(int userId, int challengeId, int count)
            throws EntityNotFoundException, ValidationException, GenerationException {
        Challenge challenge = getChallengeForUser(userId, challengeId);
        if (challenge.getSource() == GenerationSource.MANUAL) {
            throw new ValidationException("Challenge manual ditambah dengan prompt tulisanmu sendiri");
        }
        if (count < 1) {
            throw new ValidationException("Jumlah prompt tambahan minimal 1");
        }
        requireRoom(challenge, count);
        GenerationResult result = generator.generate(new GenerationRequest(
                challenge.getTheme(), challenge.getMedium(), challenge.getDifficulty(), count));
        int offset = lastDay(challenge);
        List<GeneratedPrompt> extra = result.prompts().stream()
                .map(p -> new GeneratedPrompt(offset + p.day(), p.text(), p.mood(), p.medium(),
                        p.composition(), p.palette(), p.twist()))
                .toList();
        return append(challenge, extra);
    }

    private Challenge append(Challenge challenge, List<GeneratedPrompt> extra) {
        promptRepository.saveAll(challenge.getId(), extra);
        List<Prompt> all = promptRepository.findByChallengeId(challenge.getId());
        int done = (int) all.stream().filter(Prompt::isDone).count();
        challenge.setDurationDays(all.size());
        challenge.setProgress(all.size(), done);
        challengeRepository.update(challenge);
        return challenge;
    }

    private int lastDay(Challenge challenge) {
        return promptRepository.findByChallengeId(challenge.getId()).stream()
                .mapToInt(Prompt::getDayNumber).max().orElse(0);
    }

    private void requireRoom(Challenge challenge, int adding) throws ValidationException {
        int current = promptRepository.findByChallengeId(challenge.getId()).size();
        if (current + adding > MAX_DAYS) {
            throw new ValidationException("Satu challenge maksimal " + MAX_DAYS + " prompt (sekarang "
                    + current + ")");
        }
    }

    /** Challenge milik pengguna; kata kunci mencari pada judul dan tema. */
    public List<Challenge> findChallenges(int userId, String keyword, SortOption sortOption) {
        String key = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        SortOption sort = sortOption == null ? SortOption.NEWEST : sortOption;
        return challengeRepository.findByUserId(userId).stream()
                .filter(c -> key.isEmpty()
                        || c.getTitle().toLowerCase(Locale.ROOT).contains(key)
                        || c.getTheme().toLowerCase(Locale.ROOT).contains(key))
                .sorted(sort.comparator())
                .toList();
    }

    /** Semua challenge satu pengguna (admin, read-only). */
    public List<Challenge> getChallengesByUser(int userId) {
        return challengeRepository.findByUserId(userId);
    }

    public Challenge getChallengeForUser(int userId, int challengeId) throws EntityNotFoundException {
        return challengeRepository.findById(challengeId)
                .filter(c -> c.getUserId() == userId)
                .orElseThrow(() -> new EntityNotFoundException("Challenge", challengeId));
    }

    /** Mengganti judul challenge milik pengguna. */
    public Challenge renameChallenge(int userId, int challengeId, String newTitle)
            throws ValidationException, EntityNotFoundException {
        Challenge challenge = getChallengeForUser(userId, challengeId);
        String clean = newTitle == null ? "" : newTitle.replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) {
            throw new ValidationException("Judul tidak boleh kosong");
        }
        if (clean.length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("Judul maksimal " + MAX_TITLE_LENGTH + " karakter");
        }
        challenge.setTitle(clean);
        challengeRepository.update(challenge);
        return challenge;
    }

    public void removeChallengeForUser(int userId, int challengeId) throws EntityNotFoundException {
        Challenge challenge = getChallengeForUser(userId, challengeId);
        challengeRepository.deleteById(challenge.getId());
    }

    public Summary getSummary(int userId) {
        List<Challenge> challenges = challengeRepository.findByUserId(userId);
        int total = challenges.stream().mapToInt(Challenge::getTotalPrompts).sum();
        int done = challenges.stream().mapToInt(Challenge::getDonePrompts).sum();
        return new Summary(challenges.size(), total, done);
    }

    static int parseDays(String text) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Durasi tidak boleh kosong");
        }
        int days;
        try {
            days = Integer.parseInt(text.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("Durasi harus berupa angka");
        }
        boolean single = days == 1;
        boolean series = days >= MIN_SERIES_DAYS && days <= MAX_DAYS;
        if (!single && !series) {
            throw new ValidationException("Durasi harus 1 (satu prompt) atau 7 sampai 31 hari");
        }
        return days;
    }

    static String cleanTheme(String theme) throws ValidationException {
        String clean = theme == null ? "" : theme.replaceAll("[\\p{Cntrl}\"]", " ").replaceAll("\\s+", " ").trim();
        if (clean.length() > MAX_THEME_LENGTH) {
            throw new ValidationException("Tema maksimal " + MAX_THEME_LENGTH + " karakter");
        }
        return clean.isEmpty() ? DEFAULT_THEME : clean;
    }

    static String cleanDescription(String description) throws ValidationException {
        String clean = description == null ? ""
                : description.replaceAll("[\\p{Cntrl}\"]", " ").replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) {
            throw new ValidationException("Deskripsi tidak boleh kosong");
        }
        if (clean.length() > MAX_DESCRIPTION_LENGTH) {
            throw new ValidationException("Deskripsi maksimal " + MAX_DESCRIPTION_LENGTH + " karakter");
        }
        return clean;
    }

    /** Tema pendek (untuk judul) dari deskripsi. */
    static String shortTheme(String description) {
        if (description.length() <= SHORT_THEME_LENGTH) {
            return description;
        }
        int cut = description.lastIndexOf(' ', SHORT_THEME_LENGTH);
        int end = cut > SHORT_THEME_LENGTH / 2 ? cut : SHORT_THEME_LENGTH;
        return description.substring(0, end).trim() + "…";
    }

    /** Bagian judul yang singkat (maks 32 karakter, dipotong di batas kata). */
    static String shortTitle(String text) {
        if (text.length() <= SHORT_TITLE_LENGTH) {
            return text;
        }
        int cut = text.lastIndexOf(' ', SHORT_TITLE_LENGTH);
        int end = cut > SHORT_TITLE_LENGTH / 2 ? cut : SHORT_TITLE_LENGTH;
        return text.substring(0, end).trim() + "…";
    }

    static String buildTitle(String theme, int days) {
        return (days == 1 ? "Prompt Tunggal" : days + " Hari") + " · " + theme;
    }
}
