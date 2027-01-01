package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;

import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ModelValidationTest {

    private static final VerseReference START = new VerseReference(1, 1);
    private static final VerseReference MIDDLE = new VerseReference(1, 2);

    static Stream<Executable> invalidValues() {
        return Stream.of(
                () -> new Poem(0, "A", 1),
                () -> new Poem(1, " ", 1),
                () -> new Poem(1, null, 1),
                () -> new Poem(1, "A", 0),
                () -> new Chapter(0, "Un", START, MIDDLE),
                () -> new Chapter(1, "", START, MIDDLE),
                () -> new Chapter(1, null, START, MIDDLE),
                () -> new Chapter(1, "Un", MIDDLE, MIDDLE),
                () -> new HalfChapter(0, 1),
                () -> new HalfChapter(1, 0),
                () -> new HalfChapter(1, 3));
    }

    @ParameterizedTest
    @MethodSource("invalidValues")
    void rejectsInvalidValues(Executable creation) {
        assertThrows(IllegalArgumentException.class, creation);
    }
}
