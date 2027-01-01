package com.app.nidai.referentiel;

/**
 * A verse located in the collection.
 *
 * @param learningIndex rank in the learning order, from 1
 * @param lastOfChapter whether learning this verse completes its chapter
 */
public record Verse(VerseReference reference, HalfChapter halfChapter, int learningIndex, boolean lastOfChapter) {
}
