package com.app.nidai.referentiel;

import java.util.Comparator;

/**
 * Identifies a verse by its poem number and its number in that poem, both starting at 1.
 * Services store and exchange this reference, never a technical identifier.
 * The natural order is the order of the collection, not the learning order.
 */
public record VerseReference(int poem, int verse) implements Comparable<VerseReference> {

    private static final Comparator<VerseReference> COLLECTION_ORDER =
            Comparator.comparingInt(VerseReference::poem).thenComparingInt(VerseReference::verse);

    public VerseReference {
        if (poem < 1 || verse < 1) {
            throw new IllegalArgumentException("Référence de vers invalide : poème " + poem + ", vers " + verse);
        }
    }

    @Override
    public int compareTo(VerseReference other) {
        return COLLECTION_ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return "poème " + poem + ", vers " + verse;
    }
}
