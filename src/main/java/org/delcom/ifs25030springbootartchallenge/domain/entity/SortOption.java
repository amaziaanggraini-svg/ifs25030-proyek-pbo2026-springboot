package org.delcom.ifs25030springbootartchallenge.domain.entity;

import java.util.Comparator;

/** Opsi pengurutan daftar challenge; tiap opsi membawa Comparator. */
public enum SortOption {
    NEWEST("Terbaru", Comparator.comparing(Challenge::getCreatedAt).reversed()),
    OLDEST("Terlama", Comparator.comparing(Challenge::getCreatedAt)),
    DURATION_ASC("Durasi terpendek", Comparator.comparingInt(Challenge::getDurationDays)),
    DURATION_DESC("Durasi terpanjang", Comparator.comparingInt(Challenge::getDurationDays).reversed()),
    PROGRESS_DESC("Progres tertinggi", Comparator.comparingInt(Challenge::progressPercent).reversed());

    private final String label;
    private final Comparator<Challenge> comparator;

    SortOption(String label, Comparator<Challenge> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<Challenge> comparator() {
        return comparator;
    }
}
