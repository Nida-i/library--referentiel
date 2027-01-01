package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class SampleCollectionTest {

    private final PoemCollection sample = SampleCollection.create();

    @Test
    void hasSixtyChaptersOfEightPartsAndTwoEqualHalves() {
        var parts = sample.learningOrder().stream().map(Verse::chapterPart).distinct().toList();
        var halves = sample.learningOrder().stream().collect(Collectors.groupingBy(
                verse -> List.of(verse.chapterPart().chapter(), verse.chapterPart().half()), Collectors.counting()));
        assertEquals(60, sample.chapters().size());
        assertEquals(480, parts.size());
        assertEquals(120, halves.size());
        assertTrue(halves.values().stream().allMatch(size -> size == 5));
        assertEquals(600, sample.learningOrder().size());
    }

    @Test
    void startsWithTheLastChapter() {
        assertEquals(new ChapterPart(60, 1), sample.first().chapterPart());
        assertEquals(60, sample.learningOrder().stream().filter(Verse::lastOfChapter).count());
    }

    @Test
    void containsAPoemSpanningTwoChapters() {
        var chapters = sample.range(new VerseReference(2, 1), new VerseReference(2, 11)).stream()
                .map(verse -> verse.chapterPart().chapter())
                .distinct()
                .toList();
        assertEquals(List.of(1, 2), chapters);
    }
}
