package com.app.nidai.referentiel;

/** One of the 8 parts of a chapter: the finest unit of reviews. */
public record ChapterPart(int chapter, int part) {

    /** Number of parts in every chapter. */
    public static final int COUNT = 8;

    public ChapterPart {
        if (chapter < 1 || part < 1 || part > COUNT) {
            throw new IllegalArgumentException("Partie invalide : chapitre " + chapter + ", partie " + part);
        }
    }

    /** Half of the chapter containing this part: 1 or 2. */
    public int half() {
        return part <= COUNT / 2 ? 1 : 2;
    }
}
