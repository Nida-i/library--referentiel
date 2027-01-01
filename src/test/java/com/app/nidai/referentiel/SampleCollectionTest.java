package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class SampleCollectionTest {

    private final PoemCollection sample = SampleCollection.create();

    @Test
    void hasSixtyChaptersOfTwoEqualHalves() {
        var sizes = sample.learningOrder().stream()
                .collect(Collectors.groupingBy(Verse::halfChapter, Collectors.counting()));
        assertEquals(60, sample.chapters().size());
        assertEquals(120, sizes.size());
        assertTrue(sizes.values().stream().allMatch(size -> size == 5));
        assertEquals(600, sample.learningOrder().size());
    }

    @Test
    void startsWithTheLastChapter() {
        assertEquals(new HalfChapter(60, 1), sample.first().halfChapter());
        assertEquals(60, sample.learningOrder().stream().filter(Verse::lastOfChapter).count());
    }

    @Test
    void containsAPoemSpanningTwoChapters() {
        var chapters = sample.range(new VerseReference(2, 1), new VerseReference(2, 11)).stream()
                .map(verse -> verse.halfChapter().chapter())
                .distinct()
                .toList();
        assertEquals(List.of(1, 2), chapters);
    }
}
