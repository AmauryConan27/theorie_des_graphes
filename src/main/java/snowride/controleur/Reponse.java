package snowride.controleur;

import snowride.modele.ElementExploitable;
import snowride.modele.Itineraire;

import java.util.ArrayList;
import java.util.List;

/**
 * Réponse d'un contrôleur à une recherche : le résultat s'il existe, sinon la cause de son absence et ce que
 * l'on peut proposer (EF-15). Les messages sont prêts à afficher ; la vue ne fait que les mettre en forme.
 *
 * @param <T> type du résultat (Itineraire, Parcours)
 */
public final class Reponse<T> {

    /** Issue d'une recherche, avec la règle du livrable 1 (section 5) qui s'applique. */
    public enum Statut {
        OK,
        /** E12. */
        DEJA_A_DESTINATION,
        /** E13. */
        DUREE_HORS_BORNES,
        /** E14. */
        CONFLIT,
        /** E15. */
        AUCUN_ELEMENT_OUVERT_AU_DEPART,
        /** E16. */
        FERMETURE,
        /** E17. */
        PROFIL,
        /** E18. */
        DUREE_INSUFFISANTE,
        /** E19 : aucun service de ce type n'est ouvert, ou aucun n'est atteignable. */
        AUCUN_SERVICE,
        /** Arrivée inaccessible même tout ouvert (point isolé) ou à cause des éléments évités. */
        INACCESSIBLE
    }

    private final Statut statut;
    private final T resultat;
    private final List<String> messages = new ArrayList<>();
    private final List<ElementExploitable> elementsEnCause = new ArrayList<>();
    private final List<String> propositions = new ArrayList<>();
    private Itineraire assouplissement;
    private int dureeMinimale = -1;

    private Reponse(Statut statut, T resultat) {
        this.statut = statut;
        this.resultat = resultat;
    }

    public static <T> Reponse<T> ok(T resultat) {
        return new Reponse<>(Statut.OK, resultat);
    }

    public static <T> Reponse<T> echec(Statut statut, String message) {
        Reponse<T> r = new Reponse<>(statut, null);
        r.messages.add(message);
        return r;
    }

    public Reponse<T> message(String m) {
        messages.add(m);
        return this;
    }

    public Reponse<T> enCause(List<? extends ElementExploitable> l) {
        elementsEnCause.addAll(l);
        return this;
    }

    public Reponse<T> proposer(String p) {
        if (!propositions.contains(p)) {
            propositions.add(p);
        }
        return this;
    }

    Reponse<T> assouplissement(Itineraire it) {
        this.assouplissement = it;
        return this;
    }

    Reponse<T> dureeMinimale(int d) {
        this.dureeMinimale = d;
        return this;
    }

    public boolean estOk() {
        return statut == Statut.OK;
    }

    public Statut getStatut() {
        return statut;
    }

    /** @return le résultat, ou null en cas d'échec */
    public T getResultat() {
        return resultat;
    }

    /** @return les messages (avertissements si le résultat existe, explication sinon) */
    public List<String> getMessages() {
        return messages;
    }

    /** @return les éléments fermés qui coupent l'accès (E15, E16) */
    public List<ElementExploitable> getElementsEnCause() {
        return elementsEnCause;
    }

    /** @return les assouplissements proposés (E17), du plus au moins utile */
    public List<String> getPropositions() {
        return propositions;
    }

    /** @return l'itinéraire obtenu en relâchant le profil (E17), ou null */
    public Itineraire getAssouplissement() {
        return assouplissement;
    }

    /** @return la durée minimale en minutes d'un parcours possible (E18), ou -1 */
    public int getDureeMinimale() {
        return dureeMinimale;
    }
}
