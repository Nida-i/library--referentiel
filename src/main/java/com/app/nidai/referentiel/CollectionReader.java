package com.app.nidai.referentiel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads a collection from a JSON file (format described in the README).
 * Never falls back to another collection: a missing or invalid file is an error.
 */
public final class CollectionReader {

    static final int FORMAT_VERSION = 2;

    private static final Pattern REFERENCE = Pattern.compile("(\\d{1,9}):(\\d{1,9})");
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    private final List<String> problems = new ArrayList<>();

    private CollectionReader() {
    }

    /**
     * @throws InvalidCollectionException if the file is missing, unreadable or invalid
     */
    public static PoemCollection read(Path file) {
        byte[] content;
        try {
            content = Files.readAllBytes(file);
        } catch (IOException e) {
            throw invalid("Fichier illisible ou absent : " + file, e);
        }
        return read(content);
    }

    /**
     * @param json content of the file, in UTF-8
     * @throws InvalidCollectionException if the content is invalid
     */
    public static PoemCollection read(byte[] json) {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (JacksonException e) {
            throw invalid("JSON invalide, ligne " + e.getLocation().getLineNr()
                    + ", colonne " + e.getLocation().getColumnNr() + " : " + e.getOriginalMessage(), e);
        }
        return new CollectionReader().convert(root);
    }

    private PoemCollection convert(JsonNode root) {
        if (!root.isObject()) {
            throw new InvalidCollectionException(List.of("Le fichier doit contenir un objet JSON"));
        }
        // Un autre format ne se lit pas avec ces règles : inutile d'aller plus loin
        int formatVersion = integer(root, "formatVersion", "Fichier").orElse(FORMAT_VERSION);
        if (formatVersion != FORMAT_VERSION) {
            throw new InvalidCollectionException(List.of(
                    "formatVersion " + formatVersion + " non pris en charge (attendu : " + FORMAT_VERSION + ")"));
        }
        checkFields(root, Set.of("formatVersion", "collectionVersion", "poems", "chapters"), "Fichier");
        Optional<String> version = text(root, "collectionVersion", "Fichier");
        List<Poem> poems = list(root, "poems", this::poem);
        List<Chapter> chapters = list(root, "chapters", this::chapter);
        // La cohérence d'ensemble n'a de sens qu'avec des éléments tous lisibles
        if (!problems.isEmpty()) {
            throw new InvalidCollectionException(problems);
        }
        return new PoemCollection(version.orElseThrow(), poems, chapters);
    }

    private Optional<Poem> poem(Entry entry) {
        checkFields(entry.node(), Set.of("number", "title", "verseCount"), entry.label());
        Optional<Integer> number = integer(entry.node(), "number", entry.label());
        Optional<String> title = text(entry.node(), "title", entry.label());
        Optional<Integer> verseCount = integer(entry.node(), "verseCount", entry.label());
        if (number.isEmpty() || title.isEmpty() || verseCount.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Poem(number.get(), title.get(), verseCount.get()));
    }

    private Optional<Chapter> chapter(Entry entry) {
        checkFields(entry.node(), Set.of("number", "title", "parts"), entry.label());
        Optional<Integer> number = integer(entry.node(), "number", entry.label());
        Optional<String> title = text(entry.node(), "title", entry.label());
        Optional<List<VerseReference>> parts = parts(entry);
        if (number.isEmpty() || title.isEmpty() || parts.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Chapter(number.get(), title.get(), parts.get()));
    }

    /** Element of a list and its position in the file, for error messages. */
    private record Entry(JsonNode node, String label) {
    }

    private <T> List<T> list(JsonNode root, String field, Function<Entry, Optional<T>> converter) {
        List<T> values = new ArrayList<>();
        JsonNode array = root.path(field);
        if (!array.isArray()) {
            problems.add("Fichier : liste \"" + field + "\" obligatoire");
            return values;
        }
        for (int i = 0; i < array.size(); i++) {
            Entry entry = new Entry(array.get(i), field + "[" + (i + 1) + "]");
            if (!entry.node().isObject()) {
                problems.add(entry.label() + " : objet attendu");
                continue;
            }
            try {
                converter.apply(entry).ifPresent(values::add);
            } catch (IllegalArgumentException e) {
                problems.add(entry.label() + " : " + e.getMessage());
            }
        }
        return values;
    }

    private void checkFields(JsonNode object, Set<String> expected, String label) {
        object.propertyNames().stream()
                .filter(name -> !expected.contains(name))
                .forEach(name -> problems.add(label + " : champ inconnu \"" + name + "\""));
    }

    private Optional<Integer> integer(JsonNode object, String field, String label) {
        JsonNode value = object.path(field);
        if (value.isIntegralNumber() && value.canConvertToInt()) {
            return Optional.of(value.intValue());
        }
        problems.add(label + " : nombre entier \"" + field + "\" obligatoire");
        return Optional.empty();
    }

    private Optional<String> text(JsonNode object, String field, String label) {
        JsonNode value = object.path(field);
        if (value.isString() && !value.stringValue().isBlank()) {
            return Optional.of(value.stringValue());
        }
        problems.add(label + " : texte \"" + field + "\" obligatoire");
        return Optional.empty();
    }

    private Optional<List<VerseReference>> parts(Entry chapter) {
        JsonNode array = chapter.node().path("parts");
        if (!array.isArray()) {
            problems.add(chapter.label() + " : liste \"parts\" obligatoire");
            return Optional.empty();
        }
        List<VerseReference> starts = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            reference(array.get(i), chapter.label() + ".parts[" + (i + 1) + "]").ifPresent(starts::add);
        }
        // Une partie illisible est déjà signalée : ne pas ajouter une erreur sur leur nombre
        return starts.size() == array.size() ? Optional.of(starts) : Optional.empty();
    }

    private Optional<VerseReference> reference(JsonNode value, String label) {
        Matcher matcher = REFERENCE.matcher(value.isString() ? value.stringValue() : "");
        if (matcher.matches()) {
            int poem = Integer.parseInt(matcher.group(1));
            int verse = Integer.parseInt(matcher.group(2));
            if (poem > 0 && verse > 0) {
                return Optional.of(new VerseReference(poem, verse));
            }
        }
        problems.add(label + " : doit s'écrire \"poème:vers\", par exemple \"12:5\"");
        return Optional.empty();
    }

    private static InvalidCollectionException invalid(String problem, Exception cause) {
        var exception = new InvalidCollectionException(List.of(problem));
        exception.initCause(cause);
        return exception;
    }
}
