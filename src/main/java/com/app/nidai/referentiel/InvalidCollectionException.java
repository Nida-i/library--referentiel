package com.app.nidai.referentiel;

import java.util.List;

/** The collection cannot be used. Lists every problem found, so they can be fixed at once. */
public class InvalidCollectionException extends IllegalArgumentException {

    private final List<String> problems; // List.copyOf : sérialisable

    public InvalidCollectionException(List<String> problems) {
        super("Recueil invalide (" + problems.size() + " problème(s)) :\n- " + String.join("\n- ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}
