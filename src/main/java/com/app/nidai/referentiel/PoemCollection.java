package com.app.nidai.referentiel;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Read-only collection of poems, cut into chapters, and its learning order:
 * chapters from last to first, verses in order within a chapter.
 * Immutable, so it can be shared between threads.
 */
public final class PoemCollection {

    private final List<Poem> poems;
    private final List<Chapter> chapters;
    private final List<Verse> learningOrder;
    private final NavigableMap<VerseReference, Verse> versesByReference = new TreeMap<>();

    /**
     * @param poems    all poems, numbered from 1 without gap
     * @param chapters all chapters, numbered from 1 without gap, covering every verse
     * @throws IllegalArgumentException if the collection is inconsistent
     */
    public PoemCollection(List<Poem> poems, List<Chapter> chapters) {
        this.poems = List.copyOf(poems);
        this.chapters = List.copyOf(chapters);
        checkPoems();
        checkChapters();

        List<Verse> verses = new ArrayList<>();
        for (Chapter chapter : this.chapters.reversed()) {
            addVerses(chapter, verses);
        }
        this.learningOrder = List.copyOf(verses);
        learningOrder.forEach(verse -> versesByReference.put(verse.reference(), verse));
    }

    public List<Poem> poems() {
        return poems;
    }

    public List<Chapter> chapters() {
        return chapters;
    }

    /** All verses, in the order they are learned. */
    public List<Verse> learningOrder() {
        return learningOrder;
    }

    public Optional<Verse> find(VerseReference reference) {
        return Optional.ofNullable(versesByReference.get(reference));
    }

    /**
     * Verses between two references, both included, in the order of the collection.
     *
     * @throws IllegalArgumentException if a bound is unknown or if they are reversed
     */
    public List<Verse> range(VerseReference first, VerseReference last) {
        require(first);
        require(last);
        if (first.compareTo(last) > 0) {
            throw new IllegalArgumentException("Passage inversé : " + first + " est après " + last);
        }
        return List.copyOf(versesByReference.subMap(first, true, last, true).values());
    }

    /** First verse to learn. */
    public Verse first() {
        return learningOrder.getFirst();
    }

    /**
     * Verse to learn after the given one, empty at the end of the collection.
     *
     * @throws IllegalArgumentException if the reference is unknown
     */
    public Optional<Verse> next(VerseReference reference) {
        int nextPosition = require(reference).learningIndex(); // rang à partir de 1 = position du suivant
        return nextPosition < learningOrder.size() ? Optional.of(learningOrder.get(nextPosition)) : Optional.empty();
    }

    private Verse require(VerseReference reference) {
        return find(reference).orElseThrow(() -> new IllegalArgumentException("Vers inconnu : " + reference));
    }

    private void checkPoems() {
        if (poems.isEmpty()) {
            throw new IllegalArgumentException("Le recueil ne contient aucun poème");
        }
        for (int i = 0; i < poems.size(); i++) {
            if (poems.get(i).number() != i + 1) {
                throw new IllegalArgumentException(
                        "Poème " + (i + 1) + " attendu, poème " + poems.get(i).number() + " trouvé");
            }
        }
    }

    private void checkChapters() {
        if (chapters.isEmpty()) {
            throw new IllegalArgumentException("Le recueil ne contient aucun chapitre");
        }
        if (!chapters.getFirst().firstHalfStart().equals(new VerseReference(1, 1))) {
            throw new IllegalArgumentException("Le chapitre 1 doit commencer au premier vers du recueil");
        }
        for (int i = 0; i < chapters.size(); i++) {
            Chapter chapter = chapters.get(i);
            if (chapter.number() != i + 1) {
                throw new IllegalArgumentException(
                        "Chapitre " + (i + 1) + " attendu, chapitre " + chapter.number() + " trouvé");
            }
            checkExists(chapter, chapter.firstHalfStart());
            checkExists(chapter, chapter.secondHalfStart());
            if (i > 0 && chapter.firstHalfStart().compareTo(chapters.get(i - 1).secondHalfStart()) <= 0) {
                throw new IllegalArgumentException(
                        "Chapitre " + chapter.number() + " : il doit commencer après la seconde moitié du précédent");
            }
        }
    }

    private void checkExists(Chapter chapter, VerseReference start) {
        if (start.poem() > poems.size() || start.verse() > poems.get(start.poem() - 1).verseCount()) {
            throw new IllegalArgumentException("Chapitre " + chapter.number() + " : vers inconnu : " + start);
        }
    }

    private void addVerses(Chapter chapter, List<Verse> verses) {
        // Les numéros commencent à 1 : chapters.get(number) est donc le chapitre suivant
        VerseReference end = chapter.number() < chapters.size()
                ? chapters.get(chapter.number()).firstHalfStart()
                : null;
        VerseReference current = chapter.firstHalfStart();
        while (current != null && !current.equals(end)) {
            VerseReference following = following(current);
            int half = current.compareTo(chapter.secondHalfStart()) < 0 ? 1 : 2;
            boolean lastOfChapter = following == null || following.equals(end);
            verses.add(new Verse(current, new HalfChapter(chapter.number(), half), verses.size() + 1, lastOfChapter));
            current = following;
        }
    }

    /** Next verse in the order of the collection, null after the last one. */
    private VerseReference following(VerseReference reference) {
        if (reference.verse() < poems.get(reference.poem() - 1).verseCount()) {
            return new VerseReference(reference.poem(), reference.verse() + 1);
        }
        return reference.poem() < poems.size() ? new VerseReference(reference.poem() + 1, 1) : null;
    }
}
