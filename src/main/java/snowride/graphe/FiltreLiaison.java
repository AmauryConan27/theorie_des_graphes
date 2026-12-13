package snowride.graphe;

import snowride.modele.ElementExploitable;
import snowride.modele.Liaison;
import snowride.modele.Profil;
import snowride.modele.SensTrajet;
import snowride.modele.TrajetRemontee;
import snowride.modele.TronconDePiste;
import snowride.modele.TypeRemontee;

import java.util.Collection;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Fabrique des prédicats qui définissent le graphe de travail (graphe partiel), combinés par and :
 * « ouverte », « autorisée par le profil », « non évitée » (livrable 3, section 1). Chaque test est en O(1)
 * (les collections passées doivent être des ensembles pour garder cette complexité).
 */
public final class FiltreLiaison {
    private FiltreLiaison() {
    }

    /** @return le filtre qui accepte toutes les liaisons (graphe complet, tout ouvert) */
    public static Predicate<Liaison> toutes() {
        return l -> true;
    }

    /** @return les liaisons dont l'élément est ouvert dans l'état courant */
    public static Predicate<Liaison> ouvertes() {
        return Liaison::isOuverte;
    }

    /**
     * État de travail d'une simulation (P6) : l'état courant plus des fermetures simulées.
     *
     * @param etat éléments fermés en plus de l'état courant (fermetures simulées)
     * @return les liaisons ouvertes dans cet état de travail
     */
    public static Predicate<Liaison> ouvertes(Collection<? extends ElementExploitable> etat) {
        Set<ElementExploitable> fermes = Set.copyOf(etat);
        return l -> l.isOuverte() && !fermes.contains(l.getElement());
    }

    /**
     * Liaisons autorisées par le profil : piste au plus du niveau maximal et d'un type non exclu ; remontée d'un
     * type non exclu, sans téléski si l'usager les évite (H14) ; descente en remontée seulement si l'usager
     * l'accepte (H15).
     */
    public static Predicate<Liaison> autorisees(Profil profil) {
        Profil p = profil.copie();
        return l -> {
            if (l instanceof TronconDePiste t) {
                return t.getPiste().getNiveau().compareTo(p.getNiveauMaxPiste()) <= 0
                        && !p.getTypesExclus().contains(t.getPiste().getType());
            }
            TrajetRemontee tr = (TrajetRemontee) l;
            TypeRemontee type = tr.getRemontee().getType();
            if (p.getTypesExclus().contains(type) || (p.isEviteTeleski() && type == TypeRemontee.TELESKI)) {
                return false;
            }
            return tr.getSens() == SensTrajet.MONTEE || p.isAccepteDescenteRemontee();
        };
    }

    /** @return les liaisons dont l'élément n'est pas à éviter (EF-13) */
    public static Predicate<Liaison> sauf(Collection<? extends ElementExploitable> evites) {
        Set<ElementExploitable> e = Set.copyOf(evites);
        return l -> !e.contains(l.getElement());
    }
}
