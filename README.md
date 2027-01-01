# library--referentiel

Read-only model of the poem collection and its learning order, shared by the services. Plain Java 21 with Jackson to read files: no framework, no database. The collection is kept in memory.

## Model

| Type | Role |
|---|---|
| `VerseReference` | Poem number + verse number. The only identifier services store and exchange |
| `Poem` | Number, title, number of verses. May span several chapters |
| `Chapter` | Number, title, first verse of each of its 8 parts |
| `ChapterPart` | Chapter number + part (1 to 8), and the half it belongs to: the finest unit of reviews |
| `Verse` | Reference, chapter part, rank in the learning order |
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
  "formatVersion": 2,
  "collectionVersion": "1",
  "poems": [
    { "number": 1, "title": "Poème 1", "verseCount": 5 },
    { "number": 2, "title": "Poème 2", "verseCount": 12 }
  ],
  "chapters": [
    { "number": 1, "title": "Chapitre 1", "parts": ["1:1", "1:2", "1:3", "1:4", "1:5", "2:1", "2:2", "2:3"] },
    { "number": 2, "title": "Chapitre 2", "parts": ["2:4", "2:5", "2:6", "2:7", "2:8", "2:9", "2:10", "2:11"] }
  ]
}
```

- `formatVersion`: version of this format, `2` today. Version 1, which divided chapters into halves, is no longer read.
- `collectionVersion`: free text identifying the data, available as `collection.version()`.
- `parts`: first verse of each of the 8 parts, written `poem:verse`. A chapter ends where the next one starts.
- A verse belongs to a single part. When a printed edition starts a part in the middle of a verse, that verse stays in the part where it begins, and the new part starts at the next verse.
- Poems and chapters are numbered from 1, without gap and in order. Chapter 1 starts at `1:1`.

Every field is required and unknown fields are rejected, to catch typos. An invalid file raises an `InvalidCollectionException` that lists the problems: first those of each entry, then, once all entries are readable, those of the collection as a whole.

The library never replaces a missing file with the sample: a service that wants the fictional collection calls `SampleCollection` explicitly.

**Never commit a club's real collection to a public repository.**

## Changing the library

Increase the version in `pom.xml` (`X.Y.Z`). Merging into `main` publishes it to GitHub Packages.
