package org.delcom.ifs25030springbootartchallenge.adapter.presenter;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;

import java.time.LocalDate;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

/** Presenter: semua format teks dan pemilihan warna ada di sini, bebas dari Vaadin. */
public class ChallengePresenter {

    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", ID);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", ID);

    public String formatDate(LocalDate date) {
        return DATE.format(date);
    }

    public String formatCreatedAt(LocalDateTime time) {
        return DATE_TIME.format(time);
    }

    public String formatProgress(Challenge challenge) {
        return challenge.getDonePrompts() + "/" + challenge.getTotalPrompts()
                + " (" + challenge.progressPercent() + "%)";
    }

    /** [id] judul | N hari | selesai/total (persen%) | [AI/Template]. */
    public String formatChallengeLine(Challenge challenge) {
        return "[" + challenge.getId() + "] " + challenge.getTitle() + " | "
                + challenge.getDurationDays() + " hari | " + formatProgress(challenge)
                + " | [" + challenge.getSource().label() + "]";
    }

    /** Hari 03 (Sen, 17 Nov 2026): teks | Palet: a, b | Twist: t. */
    public String formatPromptLine(Challenge challenge, Prompt prompt) {
        StringBuilder line = new StringBuilder(String.format(ID, "Hari %02d (%s): %s",
                prompt.getDayNumber(), formatDate(challenge.dateOf(prompt.getDayNumber())), prompt.getText()));
        if (!prompt.getPalette().isEmpty()) {
            line.append(" | Palet: ").append(prompt.getPalette().stream()
                    .map(PaletteColor::name).collect(Collectors.joining(", ")));
        }
        if (prompt.getTwist() != null) {
            line.append(" | Twist: ").append(prompt.getTwist());
        }
        return line.toString();
    }

    public String formatDayTitle(Challenge challenge, Prompt prompt) {
        if (challenge.isSingle()) {
            return formatDate(challenge.dateOf(prompt.getDayNumber()));
        }
        return String.format(ID, "Hari %02d · %s", prompt.getDayNumber(),
                formatDate(challenge.dateOf(prompt.getDayNumber())));
    }

    /** Hitam atau putih, mana yang kontrasnya lebih besar terhadap latar hex. */
    public String readableTextColor(String hex) {
        double luminance = luminance(hex);
        double contrastWithWhite = 1.05 / (luminance + 0.05);
        double contrastWithBlack = (luminance + 0.05) / 0.05;
        return contrastWithWhite >= contrastWithBlack ? "#FFFFFF" : "#000000";
    }

    private static double luminance(String hex) {
        double r = linear(Integer.parseInt(hex.substring(1, 3), 16));
        double g = linear(Integer.parseInt(hex.substring(3, 5), 16));
        double b = linear(Integer.parseInt(hex.substring(5, 7), 16));
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    /** Teks multibaris untuk disalin ke clipboard. */
    public String copyText(String subject, String mood, String medium, String composition,
                           List<PaletteColor> palette, String twist) {
        StringBuilder text = new StringBuilder(subject);
        append(text, "Mood", mood);
        append(text, "Medium", medium);
        append(text, "Komposisi", composition);
        if (palette != null && !palette.isEmpty()) {
            append(text, "Palet", palette.stream()
                    .map(color -> color.name() + " " + color.hex()).collect(Collectors.joining(", ")));
        }
        append(text, "Twist", twist);
        return text.toString();
    }

    public String copyText(Prompt prompt) {
        return copyText(prompt.getText(), prompt.getMood(), prompt.getMedium(), prompt.getComposition(),
                prompt.getPalette(), prompt.getTwist());
    }

    private static void append(StringBuilder text, String label, String value) {
        if (value != null && !value.isBlank()) {
            text.append('\n').append(label).append(": ").append(value);
        }
    }

    public String showLockSuccess(boolean locked) {
        return locked ? "Prompt dikunci" : "Kunci prompt dibuka";
    }

    public String showRollSaved() {
        return "Prompt disimpan sebagai challenge";
    }

    public String showAiFallback() {
        return "AI sedang tidak bisa dihubungi, hasil dibuat oleh generator template";
    }

    public String showGenerateSuccess(Challenge challenge) {
        return "Challenge dibuat (" + challenge.getSource().label() + "): " + challenge.getTitle();
    }

    public String showRemoveSuccess() {
        return "Challenge berhasil dihapus";
    }

    public String showRemoveFailed(int id) {
        return "Challenge dengan ID " + id + " tidak ditemukan";
    }

    public String showRerollSuccess(int day) {
        return "Prompt hari ke-" + day + " diganti";
    }

    public String showTwistSuccess(int day) {
        return "Twist ditambahkan ke hari ke-" + day;
    }

    public String showDoneSuccess(boolean done) {
        return done ? "Ditandai selesai" : "Tanda selesai dibatalkan";
    }

    public String showArtworkSuccess() {
        return "Karya berhasil diunggah";
    }

    public String showValidationError(String message) {
        return "Gagal: " + message;
    }
}
