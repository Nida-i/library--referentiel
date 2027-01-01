# library--referentiel

Read-only model of the poem collection and its learning order, shared by the services. Plain Java 21: no framework, no database. The collection is kept in memory.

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

## Changing the library

Increase the version in `pom.xml` (`X.Y.Z`). Merging into `main` publishes it to GitHub Packages.
