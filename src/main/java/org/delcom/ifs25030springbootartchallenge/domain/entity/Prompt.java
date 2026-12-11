package org.delcom.ifs25030springbootartchallenge.domain.entity;

import java.time.LocalDateTime;
import java.util.List;

/** Satu prompt harian di dalam sebuah challenge. */
public class Prompt {
    private final int id;
    private final int challengeId;
    private final int dayNumber;
    private String text;
    private String mood;
    private String medium;
    private String composition;
    private boolean locked;
    private List<PaletteColor> palette;
    private String twist;
    private boolean done;
    private String artworkPath;
    private LocalDateTime doneAt;

    public Prompt(int id, int challengeId, int dayNumber, String text, List<PaletteColor> palette,
                  String twist, boolean done, String artworkPath, LocalDateTime doneAt) {
        this(id, challengeId, dayNumber, text, null, null, null, palette, twist, false, done, artworkPath, doneAt);
    }

    public Prompt(int id, int challengeId, int dayNumber, String text, String mood, String medium,
                  String composition, List<PaletteColor> palette, String twist, boolean locked,
                  boolean done, String artworkPath, LocalDateTime doneAt) {
        this.mood = mood;
        this.medium = medium;
        this.composition = composition;
        this.locked = locked;
        this.id = id;
        this.challengeId = challengeId;
        this.dayNumber = dayNumber;
        this.text = text;
        this.palette = palette;
        this.twist = twist;
        this.done = done;
        this.artworkPath = artworkPath;
        this.doneAt = doneAt;
    }

    public int getId() {
        return id;
    }

    public int getChallengeId() {
        return challengeId;
    }

    public int getDayNumber() {
        return dayNumber;
    }

    public String getText() {
        return text;
    }

    public String getMood() {
        return mood;
    }

    public String getMedium() {
        return medium;
    }

    public String getComposition() {
        return composition;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public List<PaletteColor> getPalette() {
        return palette;
    }

    public String getTwist() {
        return twist;
    }

    public boolean isDone() {
        return done;
    }

    public String getArtworkPath() {
        return artworkPath;
    }

    public LocalDateTime getDoneAt() {
        return doneAt;
    }

    public void markDone(LocalDateTime time) {
        this.done = true;
        this.doneAt = time;
    }

    public void markUndone() {
        this.done = false;
        this.doneAt = null;
    }

    public void replaceContent(String text, String mood, String medium, String composition,
                               List<PaletteColor> palette, String twist) {
        this.text = text;
        this.mood = mood;
        this.medium = medium;
        this.composition = composition;
        this.palette = palette;
        this.twist = twist;
    }

    public void changeTwist(String twist) {
        this.twist = twist;
    }

    public void changeArtworkPath(String artworkPath) {
        this.artworkPath = artworkPath;
    }
}
