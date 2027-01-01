# library--referentiel

Read-only model of the poem collection and its learning order, shared by the services. Plain Java 21 with Jackson to read files: no framework, no database. The collection is kept in memory.

## Model

| Type | Role |
|---|---|
| `VerseReference` | Poem number + verse number. The only identifier services store and exchange |
| `Poem` | Number, title, number of verses. May span several chapters |
| `Chapter` | Number, title, first verse of each half |
| `HalfChapter` | Chapter number + half (1 or 2): the unit of reviews |
| `Verse` | Reference, half chapter, rank in the learning order |
| `PoemCollection` | The whole collection, checked when it is created |

Learning order: chapters from last to first, verses in order within a chapter.

```java
PoemCollection collection = SampleCollection.create();   // fictional collection
Verse first = collection.first();
Optional<Verse> next = collection.next(first.reference());
List<Verse> passage = collection.range(new VerseReference(2, 1), new VerseReference(2, 5));
```

## Collection file

```java
PoemCollection collection = CollectionReader.read(Path.of("collection.json"));
```

JSON, encoded in UTF-8:

```json
{
  "formatVersion": 1,
  "collectionVersion": "1",
  "poems": [
    { "number": 1, "title": "Poème 1", "verseCount": 3 },
    { "number": 2, "title": "Poème 2", "verseCount": 4 }
  ],
  "chapters": [
    { "number": 1, "title": "Chapitre 1", "firstHalf": "1:1", "secondHalf": "1:3" },
    { "number": 2, "title": "Chapitre 2", "firstHalf": "2:2", "secondHalf": "2:3" }
  ]
}
```

- `formatVersion`: version of this format, always `1` today.
- `collectionVersion`: free text identifying the data, available as `collection.version()`.
- `firstHalf`, `secondHalf`: first verse of each half, written `poem:verse`. A chapter ends where the next one starts.
- Poems and chapters are numbered from 1, without gap and in order. Chapter 1 starts at `1:1`.

Every field is required and unknown fields are rejected, to catch typos. An invalid file raises an `InvalidCollectionException` that lists the problems: first those of each entry, then, once all entries are readable, those of the collection as a whole.

The library never replaces a missing file with the sample: a service that wants the fictional collection calls `SampleCollection` explicitly.

**Never commit a club's real collection to a public repository.**

## Changing the library

Increase the version in `pom.xml` (`X.Y.Z`). Merging into `main` publishes it to GitHub Packages.
