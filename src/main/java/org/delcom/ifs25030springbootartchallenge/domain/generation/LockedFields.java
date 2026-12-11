package org.delcom.ifs25030springbootartchallenge.domain.generation;

import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;

import java.util.List;

/**
 * Bagian prompt yang dikunci pengguna (null = tidak dikunci). Saat prompt dibuat ulang,
 * bagian terkunci dipertahankan dan hanya sisanya yang diganti.
 */
public record LockedFields(String subject, String mood, String medium, String composition,
                           List<PaletteColor> palette, String constraint) {

    public static final LockedFields NONE = new LockedFields(null, null, null, null, null, null);

    public boolean isEmpty() {
        return subject == null && mood == null && medium == null && composition == null
                && palette == null && constraint == null;
    }

    /** Menimpa bagian hasil generator dengan bagian yang dikunci. */
    public GeneratedPrompt applyTo(GeneratedPrompt prompt) {
        return new GeneratedPrompt(
                prompt.day(),
                subject != null ? subject : prompt.text(),
                mood != null ? mood : prompt.mood(),
                medium != null ? medium : prompt.medium(),
                composition != null ? composition : prompt.composition(),
                palette != null ? palette : prompt.palette(),
                constraint != null ? constraint : prompt.twist());
    }
}
