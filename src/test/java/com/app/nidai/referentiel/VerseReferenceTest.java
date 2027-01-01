package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VerseReferenceTest {

    @Test
    void identifiesAVerse() {
        assertEquals(new VerseReference(12, 5), new VerseReference(12, 5));
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "1, 0", "-3, 2"})
    void rejectsNumbersBelowOne(int poem, int verse) {
        assertThrows(IllegalArgumentException.class, () -> new VerseReference(poem, verse));
    }
}
