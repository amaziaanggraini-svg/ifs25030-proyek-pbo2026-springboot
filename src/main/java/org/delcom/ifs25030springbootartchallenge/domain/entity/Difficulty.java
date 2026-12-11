package org.delcom.ifs25030springbootartchallenge.domain.entity;

/** Tingkat kesulitan challenge. */
public enum Difficulty {
    EASY("Mudah"), MEDIUM("Sedang"), HARD("Menantang");

    private final String label;

    Difficulty(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
