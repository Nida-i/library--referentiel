package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PoemCollectionTest {

    private static final List<Poem> POEMS = List.of(new Poem(1, "A", 9), new Poem(2, "B", 9));
    // Chapitre 1 : 1:1 à 1:9, deux vers dans la partie 8. Chapitre 2 : 2:1 à 2:9, deux vers dans la partie 1.
    private static final Chapter CHAPTER_1 = new Chapter(1, "Un", starts(1, 1, 2, 3, 4, 5, 6, 7, 8));
    private static final Chapter CHAPTER_2 = new Chapter(2, "Deux", starts(2, 1, 3, 4, 5, 6, 7, 8, 9));

    private final PoemCollection collection = new PoemCollection("1", POEMS, List.of(CHAPTER_1, CHAPTER_2));

    @Test
    void learnsChaptersFromLastToFirstAndVersesInOrder() {
        List<Verse> order = collection.learningOrder();
        assertEquals(18, order.size());
        assertEquals(new Verse(ref(2, 1), new ChapterPart(2, 1), 1, false), order.get(0));
        assertEquals(new Verse(ref(2, 2), new ChapterPart(2, 1), 2, false), order.get(1));
        assertEquals(new Verse(ref(2, 3), new ChapterPart(2, 2), 3, false), order.get(2));
        assertEquals(new Verse(ref(2, 9), new ChapterPart(2, 8), 9, true), order.get(8));
        assertEquals(new Verse(ref(1, 1), new ChapterPart(1, 1), 10, false), order.get(9));
        assertEquals(new Verse(ref(1, 8), new ChapterPart(1, 8), 17, false), order.get(16));
        assertEquals(new Verse(ref(1, 9), new ChapterPart(1, 8), 18, true), order.get(17));
        assertEquals(ref(2, 1), collection.first().reference());
    }

    @Test
    void groupsPartsIntoHalves() {
        assertEquals(1, new ChapterPart(1, 4).half());
        assertEquals(2, new ChapterPart(1, 5).half());
    }

    @Test
    void findsAVerseByReference() {
        assertEquals(new ChapterPart(1, 5), collection.find(ref(1, 5)).orElseThrow().chapterPart());
        assertEquals(Optional.empty(), collection.find(ref(1, 10)));
    }

    @Test
    void givesTheNextVerseToLearn() {
        assertEquals(ref(1, 1), collection.next(ref(2, 9)).orElseThrow().reference());
        assertEquals(Optional.empty(), collection.next(ref(1, 9)));
        VerseReference unknown = ref(3, 1);
        assertThrows(IllegalArgumentException.class, () -> collection.next(unknown));
    }

    @Test
    void listsARangeInCollectionOrder() {
        // Ces vers se suivent dans le recueil, mais pas dans le parcours
        assertEquals(List.of(ref(1, 8), ref(1, 9), ref(2, 1), ref(2, 2)),
                collection.range(ref(1, 8), ref(2, 2)).stream().map(Verse::reference).toList());
        assertEquals(1, collection.range(ref(1, 1), ref(1, 1)).size());
    }

    @Test
    void rejectsAnInvalidRange() {
        VerseReference first = ref(1, 1);
        VerseReference last = ref(1, 2);
        VerseReference unknown = ref(1, 10);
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
                        List.of(CHAPTER_1, new Chapter(3, "Trois", CHAPTER_2.partStarts()))),
                Arguments.of("premier vers du recueil", POEMS,
                        List.of(new Chapter(1, "Un", starts(1, 2, 3, 4, 5, 6, 7, 8, 9)))),
                Arguments.of("vers inconnu : poème 1, vers 10", POEMS,
                        List.of(new Chapter(1, "Un", starts(1, 1, 2, 3, 4, 5, 6, 7, 10)))),
                Arguments.of("vers inconnu : poème 3, vers 1", POEMS,
                        List.of(CHAPTER_1, new Chapter(2, "Deux", starts(3, 1, 2, 3, 4, 5, 6, 7, 8)))),
                Arguments.of("Chapitre 2 : il doit commencer après", POEMS,
                        List.of(CHAPTER_1, new Chapter(2, "Deux", starts(1, 2, 3, 4, 5, 6, 7, 8, 9)))));
    }

    @ParameterizedTest
    @MethodSource("inconsistentCollections")
    void rejectsAnInconsistentCollection(String message, List<Poem> poems, List<Chapter> chapters) {
        var error = assertThrows(InvalidCollectionException.class, () -> new PoemCollection("1", poems, chapters));
        assertTrue(error.getMessage().contains(message), error.getMessage());
    }

    @Test
    void reportsEveryProblemAtOnce() {
        var poems = List.of(new Poem(1, "A", 9), new Poem(3, "C", 4), new Poem(4, "D", 1));
        var chapters = List.of(new Chapter(1, "Un", starts(1, 2, 3, 4, 5, 6, 7, 8, 12)));
        var error = assertThrows(InvalidCollectionException.class, () -> new PoemCollection(" ", poems, chapters));
        assertEquals(List.of(
                "La version du recueil est obligatoire",
                "Poème 2 attendu, 3 trouvé",
                "Chapitre 1 : vers inconnu : poème 1, vers 12",
                "Chapitre 1 : il doit commencer au premier vers du recueil"), error.problems());
    }

    private static VerseReference ref(int poem, int verse) {
        return new VerseReference(poem, verse);
    }

    private static List<VerseReference> starts(int poem, int... verses) {
        return Arrays.stream(verses).mapToObj(verse -> ref(poem, verse)).toList();
    }
}
