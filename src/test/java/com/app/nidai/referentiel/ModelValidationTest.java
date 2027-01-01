package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ModelValidationTest {

    private static final List<VerseReference> STARTS = IntStream.rangeClosed(1, 8)
            .mapToObj(verse -> new VerseReference(1, verse)).toList();

    static Stream<Executable> invalidValues() {
        return Stream.of(
                () -> new Poem(0, "A", 1),
                () -> new Poem(1, " ", 1),
                () -> new Poem(1, null, 1),
                () -> new Poem(1, "A", 0),
                () -> new Chapter(0, "Un", STARTS),
                () -> new Chapter(1, "", STARTS),
                () -> new Chapter(1, null, STARTS),
                () -> new Chapter(1, "Un", STARTS.subList(0, 7)),
                () -> new Chapter(1, "Un", STARTS.reversed()),
                () -> new Chapter(1, "Un", Collections.nCopies(8, STARTS.getFirst())),
                () -> new ChapterPart(0, 1),
                () -> new ChapterPart(1, 0),
                () -> new ChapterPart(1, 9));
    }

    @ParameterizedTest
    @MethodSource("invalidValues")
    void rejectsInvalidValues(Executable creation) {
        assertThrows(IllegalArgumentException.class, creation);
    }
}
