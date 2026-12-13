package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Descente balisée, composée de tronçons ordonnés (H02). Une fermeture porte sur la piste entière (H27). */
public class Piste extends ElementExploitable {
    private final Niveau niveau;
    private final TypePiste type;
    private final List<TronconDePiste> troncons = new ArrayList<>();

    /**
     * @param identifiant identifiant unique
     * @param nom         nom affiché
     * @param niveau      couleur
     * @param type        type de piste
     */
    public Piste(String identifiant, String nom, Niveau niveau, TypePiste type) {
        super(identifiant, nom);
        this.niveau = niveau;
        this.type = type;
    }

    public Niveau getNiveau() {
        return niveau;
    }

    public TypePiste getType() {
        return type;
    }

    /** Ajoute un tronçon et garde la liste triée par rang. */
    public void ajouterTroncon(TronconDePiste troncon) {
        troncons.add(troncon);
        troncons.sort(Comparator.comparingInt(TronconDePiste::getRang));
    }

    /** @return les tronçons, par rang croissant */
    public List<TronconDePiste> getTroncons() {
        return Collections.unmodifiableList(troncons);
    }

    /** @return le point de départ (origine du premier tronçon), ou null sans tronçon */
    public Point depart() {
        return troncons.isEmpty() ? null : troncons.get(0).getOrigine();
    }

    /** @return le point d'arrivée (extrémité du dernier tronçon), ou null sans tronçon */
    public Point arrivee() {
        return troncons.isEmpty() ? null : troncons.get(troncons.size() - 1).getExtremite();
    }

    /** @return la longueur totale en mètres */
    public int longueur() {
        return troncons.stream().mapToInt(Liaison::getLongueur).sum();
    }

    /** @return le dénivelé en mètres : altitude du départ moins altitude de l'arrivée */
    public int denivele() {
        return troncons.isEmpty() ? 0 : depart().getAltitude() - arrivee().getAltitude();
    }

    @Override
    public String categorie() {
        return "piste";
    }
}
