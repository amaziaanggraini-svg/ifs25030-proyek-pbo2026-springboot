package org.delcom.ifs25030springbootartchallenge.domain.generation;

import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;

import java.util.List;

/**
 * Satu prompt hasil generator. text = subject (kalimat utama); twist = batasan opsional.
 * mood, medium, dan composition boleh null.
 */
public record GeneratedPrompt(int day, String text, String mood, String medium, String composition,
                              List<PaletteColor> palette, String twist) {
}
