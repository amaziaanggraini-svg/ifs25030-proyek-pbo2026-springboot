package org.delcom.ifs25030springbootartchallenge.domain.entity;

/** Asal prompt: dibuat AI, generator template, atau ditulis sendiri oleh pengguna. */
public enum GenerationSource {
    AI("AI"), TEMPLATE("Template"), MANUAL("Manual");

    private final String label;

    GenerationSource(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
