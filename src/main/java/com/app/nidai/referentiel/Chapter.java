package com.app.nidai.referentiel;

import java.util.List;

/**
 * A chapter, defined by the first verse of each of its 8 parts.
 * It ends where the next chapter starts, or at the end of the collection.
 */
public record Chapter(int number, String title, List<VerseReference> partStarts) {

    public Chapter {
        if (number < 1) {
            throw new IllegalArgumentException("Numéro de chapitre invalide : " + number);
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Chapitre " + number + " : titre obligatoire");
        }
        partStarts = List.copyOf(partStarts);
        if (partStarts.size() != ChapterPart.COUNT) {
            throw new IllegalArgumentException("Chapitre " + number + " : " + ChapterPart.COUNT
                    + " parties attendues, " + partStarts.size() + " trouvée(s)");
        }
        for (int i = 1; i < partStarts.size(); i++) {
            if (partStarts.get(i).compareTo(partStarts.get(i - 1)) <= 0) {
                throw new IllegalArgumentException("Chapitre " + number + " : la partie " + (i + 1)
                        + " doit commencer après la partie " + i);
            }
        }
    }

    public VerseReference start() {
        return partStarts.getFirst();
    }
}
