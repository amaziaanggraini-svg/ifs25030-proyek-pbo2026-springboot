package org.delcom.ifs25030springbootartchallenge.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Satu challenge (satu prompt tunggal atau seri harian) milik seorang pengguna. */
public class Challenge {
    private final int id;
    private final int userId;
    private String title;
    private final String theme;
    private final Medium medium;
    private final Difficulty difficulty;
    private int durationDays;
    private final GenerationSource source;
    private final LocalDate startDate;
    private final LocalDateTime createdAt;
    private int totalPrompts;
    private int donePrompts;

    public Challenge(int id, int userId, String title, String theme, Medium medium,
                     Difficulty difficulty, int durationDays, GenerationSource source,
                     LocalDate startDate, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.theme = theme;
        this.medium = medium;
        this.difficulty = difficulty;
        this.durationDays = durationDays;
        this.source = source;
        this.startDate = startDate;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTheme() {
        return theme;
    }

    public Medium getMedium() {
        return medium;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public GenerationSource getSource() {
        return source;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public int getTotalPrompts() {
        return totalPrompts;
    }

    public int getDonePrompts() {
        return donePrompts;
    }

    public void setProgress(int totalPrompts, int donePrompts) {
        this.totalPrompts = totalPrompts;
        this.donePrompts = donePrompts;
    }

    /** Jumlah hari berubah saat prompt ditambahkan ke challenge yang sudah ada. */
    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public boolean isSingle() {
        return durationDays == 1;
    }

    /** Persen selesai (bilangan bulat); 0 bila belum ada prompt. */
    public int progressPercent() {
        return totalPrompts == 0 ? 0 : donePrompts * 100 / totalPrompts;
    }

    /** Tanggal untuk hari ke-day (mulai dari 1). */
    public LocalDate dateOf(int day) {
        return startDate.plusDays(day - 1L);
    }
}
