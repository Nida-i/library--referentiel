package com.app.nidai.referentiel;

/**
 * Identifies a verse by its poem number and its number in that poem, both starting at 1.
 * Services store and exchange this reference, never a technical identifier.
 */
public record VerseReference(int poem, int verse) {

    public VerseReference {
        if (poem < 1 || verse < 1) {
            throw new IllegalArgumentException("Référence de vers invalide : poème " + poem + ", vers " + verse);
        }
    }
}
