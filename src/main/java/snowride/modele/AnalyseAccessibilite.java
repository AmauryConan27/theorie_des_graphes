package snowride.modele;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Résultat de l'analyse d'accessibilité (P5, CU11) : pour chaque point, accessible depuis la référence et
 * retour possible ; pour chaque secteur, son statut. Le niveau est null pour l'analyse « tous niveaux ».
 */
public class AnalyseAccessibilite {
    private final LocalDateTime heure;
    private final NiveauUsager niveau;
    private final List<Point> references;
    private final List<ResultatPoint> points;
    private final List<ResultatSecteur> secteurs;

    public AnalyseAccessibilite(LocalDateTime heure, NiveauUsager niveau, List<Point> references,
                                List<ResultatPoint> points, List<ResultatSecteur> secteurs) {
        this.heure = heure;
        this.niveau = niveau;
        this.references = List.copyOf(references);
        this.points = List.copyOf(points);
        this.secteurs = List.copyOf(secteurs);
    }

    public LocalDateTime getHeure() {
        return heure;
    }

    /** @return le niveau d'usager analysé, ou null pour « tous niveaux » */
    public NiveauUsager getNiveau() {
        return niveau;
    }

    public List<Point> getReferences() {
        return references;
    }

    public List<ResultatPoint> getPoints() {
        return points;
    }

    public List<ResultatSecteur> getSecteurs() {
        return secteurs;
    }

    /** @return les points non atteints depuis la référence */
    public List<Point> pointsInaccessibles() {
        return points.stream().filter(r -> !r.isAccessible()).map(ResultatPoint::getPoint).toList();
    }

    /** @return les points d'où l'on ne peut pas revenir à la référence */
    public List<Point> pointsSansRetour() {
        return points.stream().filter(r -> !r.isRetourPossible()).map(ResultatPoint::getPoint).toList();
    }

    /** @return le résultat d'un point */
    public ResultatPoint resultat(Point p) {
        return points.stream().filter(r -> r.getPoint() == p).findFirst().orElseThrow();
    }

    /** @return le statut d'un secteur */
    public StatutAcces statut(Secteur s) {
        return secteurs.stream().filter(r -> r.getSecteur() == s).map(ResultatSecteur::getStatut)
                .findFirst().orElseThrow();
    }
}
