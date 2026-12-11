package org.delcom.ifs25030springbootartchallenge.domain.generation;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;

/**
 * Permintaan pembuatan prompt. description (boleh null) adalah deskripsi perasaan atau keinginan
 * pengguna yang harus diterjemahkan menjadi challenge. locked adalah bagian yang dikunci.
 */
public record GenerationRequest(String theme, String description, Medium medium, Difficulty difficulty,
                                int days, LockedFields locked) {

    public GenerationRequest {
        if (locked == null) {
            locked = LockedFields.NONE;
        }
    }

    public GenerationRequest(String theme, Medium medium, Difficulty difficulty, int days) {
        this(theme, null, medium, difficulty, days, LockedFields.NONE);
    }

    public boolean hasDescription() {
        return description != null && !description.isBlank();
    }
}
