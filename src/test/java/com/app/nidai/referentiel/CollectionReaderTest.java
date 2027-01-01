package com.app.nidai.referentiel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CollectionReaderTest {

    /** The example of the README is the reference: it must stay valid. */
    private static String example() throws IOException {
        String readme = Files.readString(Path.of("README.md")).replace("\r\n", "\n");
        int start = readme.indexOf("```json\n") + "```json\n".length();
        return readme.substring(start, readme.indexOf("```", start));
    }

    @Test
    void readsTheDocumentedExample() throws IOException {
        PoemCollection collection = read(example());
        assertEquals("1", collection.version());
        assertEquals(List.of(new Poem(1, "Poème 1", 5), new Poem(2, "Poème 2", 12)), collection.poems());
        assertEquals(new VerseReference(2, 4), collection.first().reference());
        assertEquals(17, collection.learningOrder().size());
    }

    @Test
    void readsAFileSavedWithAByteOrderMark(@TempDir Path folder) throws IOException {
        Path file = Files.writeString(folder.resolve("collection.json"), "\uFEFF" + example());
        assertEquals("1", CollectionReader.read(file).version());
    }

    @Test
    void rejectsAMissingFile(@TempDir Path folder) {
        Path file = folder.resolve("absent.json");
        var error = assertThrows(InvalidCollectionException.class, () -> CollectionReader.read(file));
        assertTrue(error.getMessage().contains("absent.json"), error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "{", "null", "{\"a\": 1, \"a\": 2}"})
    void rejectsContentThatIsNotAJsonObject(String json) {
        assertEquals(1, problems(json).size());
    }

    @Test
    void locatesASyntaxError() {
        assertTrue(problems("{\n  \"formatVersion\": oops\n}").getFirst().startsWith("JSON invalide, ligne 2"));
    }

    @Test
    void rejectsAnotherFormatVersion() throws IOException {
        assertEquals(List.of("formatVersion 1 non pris en charge (attendu : 2)"),
                problems(example().replace("\"formatVersion\": 2", "\"formatVersion\": 1")));
    }

    @Test
    void reportsEveryInvalidEntryAtOnce() {
        assertEquals(List.of(
                "Fichier : nombre entier \"formatVersion\" obligatoire",
                "Fichier : champ inconnu \"extra\"",
                "Fichier : texte \"collectionVersion\" obligatoire",
                "poems[1] : champ inconnu \"verses\"",
                "poems[1] : nombre entier \"verseCount\" obligatoire",
                "poems[2] : Poème 2 : nombre de vers invalide : 0",
                "poems[3] : objet attendu",
                "chapters[1] : texte \"title\" obligatoire",
                "chapters[1].parts[2] : doit s'écrire \"poème:vers\", par exemple \"12:5\"",
                "chapters[2] : Chapitre 2 : 8 parties attendues, 2 trouvée(s)",
                "chapters[3] : liste \"parts\" obligatoire"),
                problems("""
                        { "extra": true,
                          "poems": [
                            { "number": 1, "title": "A", "verses": 3 },
                            { "number": 2, "title": "B", "verseCount": 0 },
                            "C" ],
                          "chapters": [
                            { "number": 1, "title": " ", "parts": ["1:1", "1-2"] },
                            { "number": 2, "title": "Deux", "parts": ["2:1", "2:2"] },
                            { "number": 3, "title": "Trois" } ] }
                        """));
    }

    @Test
    void requiresBothLists() {
        assertEquals(List.of("Fichier : liste \"poems\" obligatoire", "Fichier : liste \"chapters\" obligatoire"),
                problems("{ \"formatVersion\": 2, \"collectionVersion\": \"1\", \"poems\": {} }"));
    }

    @ParameterizedTest
    @CsvSource({"1.5", "99999999999", "'\"3\"'", "null"})
    void rejectsACountThatIsNotAnInteger(String value) throws IOException {
        assertEquals(List.of("poems[1] : nombre entier \"verseCount\" obligatoire"),
                problems(example().replace("\"verseCount\": 5", "\"verseCount\": " + value)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"0:1\"", "\"1:0\"", "\"1:99999999999\"", "13", "\"1:3 \""})
    void rejectsAnInvalidReference(String value) throws IOException {
        assertEquals(1, problems(example().replace("\"1:3\"", value)).size());
    }

    @Test
    void checksTheCollectionAsAWhole() throws IOException {
        assertEquals(List.of("Chapitre 2 : vers inconnu : poème 2, vers 13"),
                problems(example().replace("\"2:11\"", "\"2:13\"")));
    }

    private static List<String> problems(String json) {
        return assertThrows(InvalidCollectionException.class, () -> read(json)).problems();
    }

    private static PoemCollection read(String json) {
        return CollectionReader.read(json.getBytes(StandardCharsets.UTF_8));
    }
}
