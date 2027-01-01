package com.app.nidai.referentiel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Fictional collection for demos and tests: 60 chapters of 10 verses, 60 poems. */
public final class SampleCollection {

    private static final int CHAPTERS = 60;
    private static final int VERSES_PER_CHAPTER = 10;
    // Position du premier vers de chaque partie dans le chapitre : deux moitiés de 5 vers
    private static final int[] PART_OFFSETS = {0, 1, 2, 3, 5, 6, 7, 8};
    // Trois poèmes pour trois chapitres : le premier tient dans un chapitre, les deux autres en chevauchent deux
    private static final int[] POEM_LENGTHS = {4, 11, 15};

    private SampleCollection() {
    }

    public static PoemCollection create() {
        List<Poem> poems = new ArrayList<>();
        List<VerseReference> references = new ArrayList<>();
        for (int number = 1; number <= CHAPTERS; number++) {
            int verseCount = POEM_LENGTHS[(number - 1) % POEM_LENGTHS.length];
            poems.add(new Poem(number, "Poème " + number, verseCount));
            for (int verse = 1; verse <= verseCount; verse++) {
                references.add(new VerseReference(number, verse));
            }
        }

        List<Chapter> chapters = new ArrayList<>();
        for (int number = 1; number <= CHAPTERS; number++) {
            int start = (number - 1) * VERSES_PER_CHAPTER;
            List<VerseReference> partStarts = Arrays.stream(PART_OFFSETS)
                    .mapToObj(offset -> references.get(start + offset))
                    .toList();
            chapters.add(new Chapter(number, "Chapitre " + number, partStarts));
        }
        return new PoemCollection("sample", poems, chapters);
    }
}
