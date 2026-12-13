package snowride.persistance;

import snowride.modele.Borne;
import snowride.modele.DomaineSkiable;
import snowride.modele.Infrastructure;
import snowride.modele.Liaison;
import snowride.modele.Niveau;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.RemonteeMecanique;
import snowride.modele.Secteur;
import snowride.modele.TronconDePiste;
import snowride.modele.TypeInfrastructure;
import snowride.modele.TypePiste;
import snowride.modele.TypeRemontee;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lit un fichier de domaine (livrable 3, section 3.1) en deux passages et contrôle sa cohérence (EF-02).
 * <ol>
 *   <li>Lecture ligne à ligne : nombre de champs, nombres, valeurs connues et positives, identifiants uniques
 *   (E02, E03, E05).</li>
 *   <li>Résolution des références, dans un ordre libre (E04), contrôles physiques (E06 bloquant, E07
 *   avertissement), puis points inaccessibles ou sans sortie quand tout est ouvert (E08, avertissement).</li>
 * </ol>
 * Le chargeur ne s'arrête pas à la première erreur : il les rend toutes, avec leur ligne (livrable 3, 5.2).
 */
public class ChargeurDomaine {

    /** Ligne lue au premier passage. */
    private record Ligne(int numero, String[] champs) {
        String c(int i) {
            return champs[i];
        }
    }

    private static final Map<String, Integer> NB_CHAMPS = Map.of(
            "DOMAINE", 2, "SECTEUR", 3, "POINT", 6, "REMONTEE", 10,
            "PISTE", 5, "TRONCON", 6, "INFRA", 5, "BORNE", 3);

    private static final Map<String, String> FORMATS = Map.of(
            "DOMAINE", "DOMAINE;nom",
            "SECTEUR", "SECTEUR;identifiant;nom",
            "POINT", "POINT;identifiant;nom;altitude_m;secteur;front_de_neige(O/N)",
            "REMONTEE", "REMONTEE;identifiant;nom;type;gare_aval;gare_amont;longueur_m;duree_montee_min;"
                    + "debit_pers_h;descente_autorisee(O/N)",
            "PISTE", "PISTE;identifiant;nom;niveau;type",
            "TRONCON", "TRONCON;piste;rang;origine;extremite;longueur_m",
            "INFRA", "INFRA;identifiant;nom;type;point",
            "BORNE", "BORNE;identifiant;point");

    private final List<ErreurChargement> erreurs = new ArrayList<>();
    /** Objets dont la ligne a été rejetée : leurs références ne sont pas signalées une seconde fois. */
    private final java.util.Set<String> rejetes = new java.util.HashSet<>();
    private String nomFichier;

    /**
     * Charge un domaine.
     *
     * @param f chemin du fichier de domaine
     * @return le domaine, si aucune erreur bloquante n'a été trouvée
     * @throws ChargementRefuse si le fichier est absent ou illisible (E01) ou contient une erreur bloquante
     */
    public DomaineSkiable charger(Path f) throws ChargementRefuse {
        erreurs.clear();
        rejetes.clear();
        nomFichier = f.getFileName() == null ? f.toString() : f.getFileName().toString();
        List<String> texte;
        try {
            texte = Files.readAllLines(f, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            erreur(0, "E01", "fichier absent ou illisible : " + f.toAbsolutePath());
            throw new ChargementRefuse(erreurs);
        }
        List<Ligne> lignes = premierPassage(texte);
        DomaineSkiable d = secondPassage(lignes);
        if (erreurs.stream().anyMatch(ErreurChargement::isBloquante)) {
            throw new ChargementRefuse(erreurs);
        }
        controleAccessibilite(d);
        return d;
    }

    /** @return les erreurs et avertissements du dernier chargement */
    public List<ErreurChargement> erreurs() {
        return List.copyOf(erreurs);
    }

    /** @return les seuls avertissements (non bloquants) du dernier chargement */
    public List<ErreurChargement> avertissements() {
        return erreurs.stream().filter(e -> !e.isBloquante()).toList();
    }

    // ------------------------------------------------------------------ premier passage

    private List<Ligne> premierPassage(List<String> texte) {
        List<Ligne> res = new ArrayList<>();
        Map<String, Integer> vus = new HashMap<>();
        int numero = 0;
        for (String brut : texte) {
            numero++;
            String ligne = brut.strip();
            if (numero == 1 && ligne.startsWith("﻿")) {
                ligne = ligne.substring(1);
            }
            if (ligne.isEmpty() || ligne.startsWith("#")) {
                continue;
            }
            String[] c = ligne.split(";", -1);
            for (int i = 0; i < c.length; i++) {
                c[i] = c[i].strip();
            }
            Integer attendu = NB_CHAMPS.get(c[0]);
            if (attendu == null) {
                erreur(numero, "E02", "mot-clé inconnu « " + c[0] + " » ; attendus : " + NB_CHAMPS.keySet());
                continue;
            }
            if (c.length != attendu) {
                erreur(numero, "E02", c.length + " champs au lieu de " + attendu + " ; format attendu : "
                        + FORMATS.get(c[0]));
                rejeter(c);
                continue;
            }
            Ligne l = new Ligne(numero, c);
            if (!controlerValeurs(l)) {
                rejeter(c);
                continue;
            }
            String cle = switch (c[0]) {
                case "SECTEUR" -> "secteur " + c[1];
                case "POINT" -> "point " + c[1];
                case "REMONTEE", "PISTE", "INFRA" -> "élément " + c[1];
                case "BORNE" -> "borne " + c[1];
                case "TRONCON" -> "tronçon " + c[1] + " rang " + c[2];
                default -> "domaine";
            };
            Integer avant = vus.putIfAbsent(cle, numero);
            if (avant != null) {
                erreur(numero, "E03", (c[0].equals("DOMAINE") ? "ligne DOMAINE en double"
                        : "identifiant en double : " + cle) + " (lignes " + avant + " et " + numero + ")");
                continue;
            }
            res.add(l);
        }
        if (!vus.containsKey("domaine")) {
            erreur(0, "E02", "ligne DOMAINE absente ; format attendu : " + FORMATS.get("DOMAINE"));
        }
        return res;
    }

    /** Mémorise l'objet d'une ligne rejetée, pour ne pas signaler ensuite ses références (pas d'erreurs en cascade). */
    private void rejeter(String[] c) {
        if (c.length > 1) {
            String type = switch (c[0]) {
                case "SECTEUR" -> "secteur";
                case "POINT" -> "point";
                case "PISTE" -> "piste";
                case "TRONCON" -> "troncon";
                default -> "autre";
            };
            rejetes.add(type + " " + c[1]);
        }
    }

    /** Contrôles d'une ligne isolée : nombres (E02), valeurs connues et positives (E05). */
    private boolean controlerValeurs(Ligne l) {
        String[] c = l.champs();
        int n = l.numero();
        for (int i = 1; i < c.length; i++) {
            if (c[i].isEmpty()) {
                erreur(n, "E02", "champ " + (i + 1) + " vide ; format attendu : " + FORMATS.get(c[0]));
                return false;
            }
        }
        try {
            switch (c[0]) {
                case "POINT" -> {
                    entier(l, 3, "altitude");
                    return ouiNon(l, 5);
                }
                case "REMONTEE" -> {
                    boolean ok = enumeration(l, 3, TypeRemontee.class);
                    ok &= positif(l, 6, "longueur", "m");
                    ok &= positifDecimal(l, 7, "durée de montée", "min");
                    ok &= positif(l, 8, "débit", "p/h");
                    return ok & ouiNon(l, 9);
                }
                case "PISTE" -> {
                    return enumeration(l, 3, Niveau.class) & enumeration(l, 4, TypePiste.class);
                }
                case "TRONCON" -> {
                    return positif(l, 2, "rang", "") & positif(l, 5, "longueur", "m");
                }
                case "INFRA" -> {
                    return enumeration(l, 3, TypeInfrastructure.class);
                }
                default -> {
                    return true;
                }
            }
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private int entier(Ligne l, int i, String quoi) {
        try {
            return Integer.parseInt(l.c(i));
        } catch (NumberFormatException e) {
            erreur(l.numero(), "E02", quoi + " non numérique : « " + l.c(i) + " » ; format attendu : "
                    + FORMATS.get(l.c(0)));
            throw e;
        }
    }

    private boolean positif(Ligne l, int i, String quoi, String unite) {
        int v = entier(l, i, quoi);
        if (v <= 0) {
            erreur(l.numero(), "E05", quoi + " nulle ou négative : " + Format.entier(v)
                    + (unite.isEmpty() ? "" : " " + unite));
            return false;
        }
        return true;
    }

    /** Nombre décimal strictement positif (point ou virgule décimale), sinon E02 ou E05. */
    private boolean positifDecimal(Ligne l, int i, String quoi, String unite) {
        double v;
        try {
            v = decimal(l.c(i));
        } catch (NumberFormatException e) {
            erreur(l.numero(), "E02", quoi + " non numérique : « " + l.c(i) + " » ; format attendu : "
                    + FORMATS.get(l.c(0)));
            throw e;
        }
        if (v <= 0) {
            erreur(l.numero(), "E05", quoi + " nulle ou négative : " + l.c(i) + " " + unite);
            return false;
        }
        return true;
    }

    static double decimal(String s) {
        return Double.parseDouble(s.replace(',', '.'));
    }

    private boolean ouiNon(Ligne l, int i) {
        if (!l.c(i).equals("O") && !l.c(i).equals("N")) {
            erreur(l.numero(), "E02", "valeur « " + l.c(i) + " » au lieu de O ou N ; format attendu : "
                    + FORMATS.get(l.c(0)));
            return false;
        }
        return true;
    }

    private <E extends Enum<E>> boolean enumeration(Ligne l, int i, Class<E> type) {
        try {
            Enum.valueOf(type, l.c(i));
            return true;
        } catch (IllegalArgumentException e) {
            List<String> valeurs = new ArrayList<>();
            for (E v : type.getEnumConstants()) {
                valeurs.add(v.name());
            }
            erreur(l.numero(), "E05", "valeur inconnue « " + l.c(i) + " » ; valeurs possibles : " + valeurs);
            return false;
        }
    }

    // ------------------------------------------------------------------ second passage

    private DomaineSkiable secondPassage(List<Ligne> lignes) {
        String nom = lignes.stream().filter(l -> l.c(0).equals("DOMAINE")).map(l -> l.c(1)).findFirst()
                .orElse(nomFichier);
        DomaineSkiable d = new DomaineSkiable(nom);
        for (Ligne l : parType(lignes, "SECTEUR")) {
            d.ajouter(new Secteur(l.c(1), l.c(2)));
        }
        int indice = 0;
        for (Ligne l : parType(lignes, "POINT")) {
            Secteur s = d.secteur(l.c(4));
            if (s == null) {
                inconnu(l, "secteur", l.c(4));
                continue;
            }
            d.ajouter(new Point(l.c(1), l.c(2), Integer.parseInt(l.c(3)), s, l.c(5).equals("O"), indice++));
        }
        for (Ligne l : parType(lignes, "REMONTEE")) {
            Point aval = d.point(l.c(4));
            Point amont = d.point(l.c(5));
            if (aval == null || amont == null) {
                if (aval == null) {
                    inconnu(l, "point", l.c(4));
                }
                if (amont == null) {
                    inconnu(l, "point", l.c(5));
                }
                continue;
            }
            if (amont.getAltitude() <= aval.getAltitude()) {
                erreur(l.numero(), "E06", l.c(2) + " : gare amont " + amont.getNom() + " ("
                        + Format.entier(amont.getAltitude()) + " m) plus basse que la gare aval " + aval.getNom()
                        + " (" + Format.entier(aval.getAltitude()) + " m)");
                continue;
            }
            d.ajouter(new RemonteeMecanique(l.c(1), l.c(2), TypeRemontee.valueOf(l.c(3)), aval, amont,
                    Integer.parseInt(l.c(6)), decimal(l.c(7)), Integer.parseInt(l.c(8)), 0,
                    l.c(9).equals("O")));
        }
        Map<String, Integer> lignePiste = new HashMap<>();
        for (Ligne l : parType(lignes, "PISTE")) {
            d.ajouter(new Piste(l.c(1), l.c(2), Niveau.valueOf(l.c(3)), TypePiste.valueOf(l.c(4))));
            lignePiste.put(l.c(1), l.numero());
        }
        for (Ligne l : parType(lignes, "TRONCON")) {
            Piste p = d.piste(l.c(1));
            Point o = d.point(l.c(3));
            Point e = d.point(l.c(4));
            if (p == null) {
                inconnu(l, "piste", l.c(1));
            }
            if (o == null) {
                inconnu(l, "point", l.c(3));
            }
            if (e == null) {
                inconnu(l, "point", l.c(4));
            }
            if (p == null || o == null || e == null) {
                rejetes.add("tronconref " + l.c(1));
                continue;
            }
            if (o == e) {
                erreur(l.numero(), "E05", "tronçon de " + p.getNom() + " qui part et arrive au même point "
                        + o.getNom());
                continue;
            }
            if (e.getAltitude() > o.getAltitude()) {
                avertissement(l.numero(), "E07", p.getNom() + " monte de " + Format.entier(o.getAltitude())
                        + " à " + Format.entier(e.getAltitude()) + " m (faux plat ou erreur de saisie ?)");
            }
            p.ajouterTroncon(new TronconDePiste(p, Integer.parseInt(l.c(2)), o, e, Integer.parseInt(l.c(5))));
        }
        for (Piste p : d.getPistes()) {
            if (p.getTroncons().isEmpty() && !rejetes.contains("troncon " + p.getIdentifiant())
                    && !rejetes.contains("tronconref " + p.getIdentifiant())) {
                erreur(lignePiste.get(p.getIdentifiant()), "E04", "la piste " + p.getNom()
                        + " n'a aucun tronçon (ligne TRONCON manquante)");
            }
        }
        for (Ligne l : parType(lignes, "INFRA")) {
            Point p = d.point(l.c(4));
            if (p == null) {
                inconnu(l, "point", l.c(4));
                continue;
            }
            d.ajouter(new Infrastructure(l.c(1), l.c(2), TypeInfrastructure.valueOf(l.c(3)), p));
        }
        for (Ligne l : parType(lignes, "BORNE")) {
            Point p = d.point(l.c(2));
            if (p == null) {
                inconnu(l, "point", l.c(2));
                continue;
            }
            d.ajouter(new Borne(l.c(1), p));
        }
        if (!d.getPoints().isEmpty() && d.frontsDeNeige().isEmpty()) {
            erreur(0, "E05", "aucun point n'est déclaré front de neige (dernier champ de POINT à O)");
        }
        return d;
    }

    private static List<Ligne> parType(List<Ligne> lignes, String motCle) {
        return lignes.stream().filter(l -> l.c(0).equals(motCle)).toList();
    }

    private void inconnu(Ligne l, String quoi, String id) {
        if (rejetes.contains(quoi + " " + id)) {
            return;
        }
        erreur(l.numero(), "E04", quoi + " " + id + " inconnu (référence citée par la ligne " + l.c(0) + ")");
    }

    // ------------------------------------------------------------------ contrôle E08

    /**
     * E08 : points inaccessibles depuis les fronts de neige ou sans aucune sortie, tout étant ouvert.
     * Parcours en largeur sur les liaisons du domaine (la couche persistance ne dépend pas du paquetage graphe).
     */
    private void controleAccessibilite(DomaineSkiable d) {
        List<Point> pts = d.getPoints();
        List<List<Point>> succ = new ArrayList<>();
        for (int i = 0; i < pts.size(); i++) {
            succ.add(new ArrayList<>());
        }
        boolean[] aUneSortie = new boolean[pts.size()];
        for (Liaison l : d.liaisons()) {
            succ.get(l.getOrigine().getIndice()).add(l.getExtremite());
            aUneSortie[l.getOrigine().getIndice()] = true;
        }
        boolean[] vu = new boolean[pts.size()];
        Deque<Point> file = new ArrayDeque<>();
        for (Point f : d.frontsDeNeige()) {
            vu[f.getIndice()] = true;
            file.add(f);
        }
        while (!file.isEmpty()) {
            for (Point v : succ.get(file.poll().getIndice())) {
                if (!vu[v.getIndice()]) {
                    vu[v.getIndice()] = true;
                    file.add(v);
                }
            }
        }
        for (Point p : pts) {
            boolean inaccessible = !vu[p.getIndice()];
            boolean sansSortie = !aUneSortie[p.getIndice()];
            if (inaccessible || sansSortie) {
                String cause = inaccessible && sansSortie ? "inaccessible depuis le front de neige et sans sortie"
                        : inaccessible ? "inaccessible depuis le front de neige" : "sans aucune sortie";
                avertissement(0, "E08", p.getNom() + " " + cause + " alors que tout est ouvert");
            }
        }
    }

    private void erreur(int ligne, String code, String message) {
        erreurs.add(new ErreurChargement(nomFichier, ligne, code, message, true));
    }

    private void avertissement(int ligne, String code, String message) {
        erreurs.add(new ErreurChargement(nomFichier, ligne, code, message, false));
    }
}
