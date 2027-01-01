package com.app.nidai.referentiel;

import java.util.Objects;

/**
 * A chapter, defined by the first verse of each of its halves.
 * It ends where the next chapter starts, or at the end of the collection.
 */
public record Chapter(int number, String title, VerseReference firstHalfStart, VerseReference secondHalfStart) {

    public Chapter {
        if (number < 1) {
            throw new IllegalArgumentException("Numéro de chapitre invalide : " + number);
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Chapitre " + number + " : titre obligatoire");
        }
        Objects.requireNonNull(firstHalfStart, "firstHalfStart");
        Objects.requireNonNull(secondHalfStart, "secondHalfStart");
        if (secondHalfStart.compareTo(firstHalfStart) <= 0) {
            throw new IllegalArgumentException(
                    "Chapitre " + number + " : la seconde moitié doit commencer après la première");
        }
    }
}
