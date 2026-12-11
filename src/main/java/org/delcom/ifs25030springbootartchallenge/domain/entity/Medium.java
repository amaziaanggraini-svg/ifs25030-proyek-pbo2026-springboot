package org.delcom.ifs25030springbootartchallenge.domain.entity;

/** Medium menggambar. */
public enum Medium {
    DIGITAL("Digital"), TRADITIONAL("Tradisional"), ANY("Bebas");

    private final String label;

    Medium(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
