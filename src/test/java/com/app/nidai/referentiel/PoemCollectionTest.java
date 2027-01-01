package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PoemCollectionTest {

    private static final List<Poem> POEMS = List.of(new Poem(1, "A", 3), new Poem(2, "B", 4));
    private static final Chapter CHAPTER_1 = new Chapter(1, "Un", ref(1, 1), ref(1, 3));
    private static final Chapter CHAPTER_2 = new Chapter(2, "Deux", ref(2, 2), ref(2, 3));

    // Chapitre 1 : 1.1 1.2 | 1.3 2.1    Chapitre 2 : 2.2 | 2.3 2.4
    private final PoemCollection collection = new PoemCollection("1", POEMS, List.of(CHAPTER_1, CHAPTER_2));

    @Test
    void learnsChaptersFromLastToFirstAndVersesInOrder() {
        assertEquals(List.of(
                new Verse(ref(2, 2), new HalfChapter(2, 1), 1, false),
                new Verse(ref(2, 3), new HalfChapter(2, 2), 2, false),
                new Verse(ref(2, 4), new HalfChapter(2, 2), 3, true),
                new Verse(ref(1, 1), new HalfChapter(1, 1), 4, false),
                new Verse(ref(1, 2), new HalfChapter(1, 1), 5, false),
                new Verse(ref(1, 3), new HalfChapter(1, 2), 6, false),
                new Verse(ref(2, 1), new HalfChapter(1, 2), 7, true)), collection.learningOrder());
        assertEquals(ref(2, 2), collection.first().reference());
    }

    @Test
    void findsAVerseByReference() {
        assertEquals(new HalfChapter(1, 2), collection.find(ref(2, 1)).orElseThrow().halfChapter());
        assertEquals(Optional.empty(), collection.find(ref(1, 4)));
    }

    @Test
    void givesTheNextVerseToLearn() {
        assertEquals(ref(1, 1), collection.next(ref(2, 4)).orElseThrow().reference());
        assertEquals(Optional.empty(), collection.next(ref(2, 1)));
        VerseReference unknown = ref(3, 1);
        assertThrows(IllegalArgumentException.class, () -> collection.next(unknown));
    }

    @Test
    void listsARangeInCollectionOrder() {
        // 2.1 et 2.2 se suivent dans le poème, mais appartiennent à deux chapitres
        assertEquals(List.of(ref(1, 3), ref(2, 1), ref(2, 2)),
                collection.range(ref(1, 3), ref(2, 2)).stream().map(Verse::reference).toList());
        assertEquals(1, collection.range(ref(1, 1), ref(1, 1)).size());
    }

    @Test
    void rejectsAnInvalidRange() {
        VerseReference first = ref(1, 1);
        VerseReference last = ref(1, 2);
        VerseReference unknown = ref(1, 9);
        assertThrows(IllegalArgumentException.class, () -> collection.range(last, first));
        assertThrows(IllegalArgumentException.class, () -> collection.range(first, unknown));
    }

    @Test
    void cannotBeModified() {
        List<Verse> verses = collection.learningOrder();
        assertThrows(UnsupportedOperationException.class, verses::removeFirst);
    }

    static Stream<Arguments> inconsistentCollections() {
        return Stream.of(
                Arguments.of("Poème : il en faut au moins un", List.of(), List.of(CHAPTER_1)),
                Arguments.of("Chapitre : il en faut au moins un", POEMS, List.of()),
                Arguments.of("Poème 1 attendu", List.of(new Poem(2, "B", 4)), List.of(CHAPTER_1)),
                Arguments.of("Chapitre 2 attendu", POEMS,
                        List.of(CHAPTER_1, new Chapter(3, "Trois", ref(2, 2), ref(2, 3)))),
                Arguments.of("premier vers du recueil", POEMS,
                        List.of(new Chapter(1, "Un", ref(1, 2), ref(1, 3)))),
                Arguments.of("vers inconnu : poème 1, vers 4", POEMS,
                        List.of(new Chapter(1, "Un", ref(1, 1), ref(1, 4)))),
                Arguments.of("vers inconnu : poème 3, vers 1", POEMS,
                        List.of(new Chapter(1, "Un", ref(1, 1), ref(3, 1)))),
                Arguments.of("Chapitre 2 : il doit commencer après", POEMS,
                        List.of(CHAPTER_1, new Chapter(2, "Deux", ref(1, 3), ref(2, 3)))));
    }

    @ParameterizedTest
    @MethodSource("inconsistentCollections")
    void rejectsAnInconsistentCollection(String message, List<Poem> poems, List<Chapter> chapters) {
        var error = assertThrows(InvalidCollectionException.class, () -> new PoemCollection("1", poems, chapters));
        assertTrue(error.getMessage().contains(message), error.getMessage());
    }

    @Test
    void reportsEveryProblemAtOnce() {
        var poems = List.of(new Poem(1, "A", 3), new Poem(3, "C", 4), new Poem(4, "D", 1));
        var chapters = List.of(new Chapter(1, "Un", ref(1, 2), ref(1, 9)));
        var error = assertThrows(InvalidCollectionException.class, () -> new PoemCollection(" ", poems, chapters));
        assertEquals(List.of(
                "La version du recueil est obligatoire",
                "Poème 2 attendu, 3 trouvé",
                "Chapitre 1 : vers inconnu : poème 1, vers 9",
                "Chapitre 1 : il doit commencer au premier vers du recueil"), error.problems());
    }

    private static VerseReference ref(int poem, int verse) {
        return new VerseReference(poem, verse);
    }
}
