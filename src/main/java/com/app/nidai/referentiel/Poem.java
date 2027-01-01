package com.app.nidai.referentiel;

/** A poem of the collection. It may span several chapters. */
public record Poem(int number, String title, int verseCount) {

    public Poem {
        if (number < 1) {
            throw new IllegalArgumentException("Numéro de poème invalide : " + number);
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Poème " + number + " : titre obligatoire");
        }
        if (verseCount < 1) {
            throw new IllegalArgumentException("Poème " + number + " : nombre de vers invalide : " + verseCount);
        }
    }
}
