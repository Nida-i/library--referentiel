package com.app.nidai.referentiel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Read-only collection of poems, cut into chapters, and its learning order:
 * chapters from last to first, verses in order within a chapter.
 * Immutable, so it can be shared between threads.
 */
public final class PoemCollection {

    private final String version;
    private final List<Poem> poems;
    private final List<Chapter> chapters;
    private final List<Verse> learningOrder;
    private final NavigableMap<VerseReference, Verse> versesByReference = new TreeMap<>();

    /**
     * @param version  version of the data, to check that every service uses the same one
     * @param poems    all poems, numbered from 1 without gap
     * @param chapters all chapters, numbered from 1 without gap, covering every verse
     * @throws InvalidCollectionException if the collection is inconsistent
     */
    public PoemCollection(String version, List<Poem> poems, List<Chapter> chapters) {
        this.version = version;
        this.poems = List.copyOf(poems);
        this.chapters = List.copyOf(chapters);
        List<String> problems = findProblems();
        if (!problems.isEmpty()) {
            throw new InvalidCollectionException(problems);
        }

        List<Verse> verses = new ArrayList<>();
        for (Chapter chapter : this.chapters.reversed()) {
            addVerses(chapter, verses);
        }
        this.learningOrder = List.copyOf(verses);
        learningOrder.forEach(verse -> versesByReference.put(verse.reference(), verse));
    }

    public String version() {
        return version;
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

    private List<String> findProblems() {
        List<String> problems = new ArrayList<>();
        if (version == null || version.isBlank()) {
            problems.add("La version du recueil est obligatoire");
        }
        checkNumbers("Poème", poems.stream().map(Poem::number).toList(), problems);
        checkNumbers("Chapitre", chapters.stream().map(Chapter::number).toList(), problems);
        checkStarts(problems);
        return problems;
    }

    /** Only reports the breaks, not every number that follows one. */
    private static void checkNumbers(String type, List<Integer> numbers, List<String> problems) {
        if (numbers.isEmpty()) {
            problems.add(type + " : il en faut au moins un");
        }
        int expected = 1;
        for (int number : numbers) {
            if (number != expected) {
                problems.add(type + " " + expected + " attendu, " + number + " trouvé");
            }
            expected = number + 1;
        }
    }

    private void checkStarts(List<String> problems) {
        Map<Integer, Integer> verseCounts = new HashMap<>();
        poems.forEach(poem -> verseCounts.put(poem.number(), poem.verseCount()));

        Chapter previous = null;
        for (Chapter chapter : chapters) {
            String label = "Chapitre " + chapter.number() + " : ";
            for (VerseReference start : chapter.partStarts()) {
                if (start.verse() > verseCounts.getOrDefault(start.poem(), 0)) {
                    problems.add(label + "vers inconnu : " + start);
                }
            }
            if (previous == null && !chapter.start().equals(new VerseReference(1, 1))) {
                problems.add(label + "il doit commencer au premier vers du recueil");
            }
            if (previous != null && chapter.start().compareTo(previous.partStarts().getLast()) <= 0) {
                problems.add(label + "il doit commencer après la dernière partie du précédent");
            }
            previous = chapter;
        }
    }

    private void addVerses(Chapter chapter, List<Verse> verses) {
        // Les numéros commencent à 1 : chapters.get(number) est donc le chapitre suivant
        VerseReference end = chapter.number() < chapters.size()
                ? chapters.get(chapter.number()).start()
                : null;
        List<VerseReference> partStarts = chapter.partStarts();
        VerseReference current = chapter.start();
        int part = 1;
        while (current != null && !current.equals(end)) {
            VerseReference following = following(current);
            if (part < partStarts.size() && current.equals(partStarts.get(part))) {
                part++;
            }
            boolean lastOfChapter = following == null || following.equals(end);
            verses.add(new Verse(current, new ChapterPart(chapter.number(), part), verses.size() + 1, lastOfChapter));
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
