package com.app.nidai.referentiel;

/** One half (1 or 2) of a chapter: the unit of reviews. */
public record HalfChapter(int chapter, int half) {

    public HalfChapter {
        if (chapter < 1 || half < 1 || half > 2) {
            throw new IllegalArgumentException("Demi-chapitre invalide : chapitre " + chapter + ", moitié " + half);
        }
    }
}
