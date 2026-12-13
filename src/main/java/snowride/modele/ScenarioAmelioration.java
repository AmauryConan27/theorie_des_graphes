package snowride.modele;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stratégie d'amélioration de la capacité (livrable 3, 6.2, CU15) : nouveaux débits (augmenter, remplacer)
 * et remontées doublées par un arc parallèle.
 */
public class ScenarioAmelioration {
    private final String libelle;
    private final Map<RemonteeMecanique, Integer> nouveauxDebits = new LinkedHashMap<>();
    private final Map<RemonteeMecanique, Integer> doublements = new LinkedHashMap<>();

    public ScenarioAmelioration(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Augmenter ou remplacer : la remontée prend un nouveau débit (strictement positif). */
    public ScenarioAmelioration nouveauDebit(RemonteeMecanique r, int debit) {
        if (debit <= 0) {
            throw new IllegalArgumentException("Débit strictement positif attendu");
        }
        nouveauxDebits.put(r, debit);
        return this;
    }

    /** Doubler : une remontée parallèle de ce débit est ajoutée (arc parallèle du multigraphe). */
    public ScenarioAmelioration doubler(RemonteeMecanique r, int debit) {
        if (debit <= 0) {
            throw new IllegalArgumentException("Débit strictement positif attendu");
        }
        doublements.put(r, debit);
        return this;
    }

    public Map<RemonteeMecanique, Integer> getNouveauxDebits() {
        return Collections.unmodifiableMap(nouveauxDebits);
    }

    public Map<RemonteeMecanique, Integer> getDoublements() {
        return Collections.unmodifiableMap(doublements);
    }

    /** @return le débit de montée de la remontée dans ce scénario */
    public int debit(RemonteeMecanique r) {
        return nouveauxDebits.getOrDefault(r, r.getDebitMontee());
    }
}
