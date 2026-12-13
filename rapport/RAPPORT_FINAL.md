# SnowRide : rapport final

Projet de Théorie des graphes, ING2 semestre 1 2026-2027, ECE Paris.
Équipe Ing2-TD5 : Hadrien Billonneau, Amaury Conan, Ion Stavila.
Décembre 2026.

## Objet du document

Ce rapport accompagne le code source de SnowRide. Il fait le lien entre ce qui a été réalisé et les livrables 1 à 4, que l'on n'a pas modifiés. Il contient ce que demande le sujet pour le rendu final.

| Attendu du sujet | Section |
| --- | --- |
| Code source, fonctionnalités réalisées, extension | 1, 2 et 3 |
| Fichiers de données | 4 |
| Résultats des tests, en tableaux, avec captures légendées | 5 et `RESULTATS_TESTS.md` |
| Historique Git, répartition réelle des tâches | 6 |
| Analyse critique et pistes d'amélioration | 7 |
| Corrections depuis les livrables | 8 |
| Références | 9 |
| IA utilisées et captures des principaux prompts | 10 |

Les identifiants (EF, ENF, H, E, CU, P, L et identifiants de tests) sont ceux des livrables. Rien n'a été renommé ni renuméroté. Les écarts avec les livrables sont listés à la section 8.

---

## 1. Ce qui a été réalisé

### 1.1 Exigences fonctionnelles

| Exigence | Priorité | État | Tests |
| --- | --- | --- | --- |
| EF-01 Charger un domaine (liste du dossier, choix) | P1 | Réalisée | F-01, R-01 |
| EF-02 Contrôler les données | P1 | Réalisée (E01 à E09) | F-02, R-01 à R-08 |
| EF-03 Changer de domaine | P2 | Réalisée (menu gestion 7) | F-03, R-29 |
| EF-04 Conserver l'état | P2 | Réalisée | F-44, R-08, R-27 |
| EF-05 Export DOT | P3 | **Non réalisée** | — |
| EF-06 à EF-08 Pistes, remontées, fiche | P1 | Réalisées | F-04 à F-07 |
| EF-09, EF-10 Infrastructures, synthèse | P2 | Réalisées | F-08 |
| EF-11 à EF-14 Itinéraire, critère, contraintes, présentation | P1 (EF-13 : P1, P2) | Réalisées | F-10 à F-17, U-05 à U-10 |
| EF-15 Expliquer l'absence de résultat | P2 | Réalisée (E15 à E17) | F-18, F-19, R-16 à R-19 |
| EF-16 Service le plus proche | P2 | Réalisée | F-25 à F-27, F-46 |
| EF-17 à EF-19 Parcours : durée, objectif, fin | P1, P2 | Réalisées | F-30 à F-35 |
| EF-20 Pistes imposées dans un parcours | P3 | **Non réalisée** | — |
| EF-21 à EF-24 Authentification, ouvrir et fermer | P1, P2 | Réalisées | F-40 à F-42, F-46, R-23, R-24 |
| EF-25 Temps d'attente | P3 | Réalisée | F-43, U-10 |
| EF-26 à EF-28 Accessibilité, simulation, alerte | P1, P2 | Réalisées | F-50 à F-53, R-25, R-26 |
| EF-29 Journal | P3 | Réalisée (historique du fichier d'état, menu gestion 9) | F-45 |
| EF-30, EF-31 Postes, état partagé | P1 | Réalisées | F-18, R-28 |
| EF-32 Rejouer un scénario | P3 | **Partielle** : l'entrée de la console peut être un fichier de saisies (`snowride.Main --echo < fichier`) ; il n'y a pas de format de commandes dédié | Captures 01 à 08 |

**Toutes les exigences P1 et P2 sont réalisées.** Pour les P3 :
- EF-25 et EF-29 sont réalisées ;
- EF-32 est partielle ;
- EF-05 et EF-20 ne sont pas réalisées. Le livrable 4 ne les testait pas non plus (section 9).

### 1.2 Nouveau besoin du 25/11 et extension

- **Capacité et goulots (CU14, CU15, lot L17).** Intégrés dans `algo` : `ReseauCapacite` et `AnalyseurCapacite`. Ils reprennent le modèle du prototype : source virtuelle, pistes de capacité infinie, une remontée = un arc. Le gestionnaire y accède par le menu 8 « Capacité et goulots » : analyse de la situation actuelle, puis simulation des stratégies augmenter, remplacer ou doubler. La perte de débit s'affiche aussi avant chaque fermeture.
- **Extension EXT-1, recherche multicritère.** C'est l'extension présentée comme telle, prévue au livrable 3 (ERRATA B6). Classe `CalculateurMulticritere`, étiquetage de Martins.
  - Elle donne le **front de Pareto** des itinéraires sur trois critères : durée, difficulté (niveau de la piste la plus difficile) et nombre de remontées.
  - L'usager choisit ensuite un **compromis réglable** : le nombre de minutes qu'il accepte de perdre pour éviter un niveau de difficulté.
  - Accès : option 4 du critère d'optimisation, sur la borne (capture 05).
- **EXT-2 (postes de secours)** n'a pas été réalisée. Le livrable 3 l'avait déjà abandonnée (lot L14).

---

## 2. Architecture et code

### 2.1 Paquetages (livrable 3, section 5 ; ENF-01, ENF-02)

Architecture MVC en six paquetages. Chaque couche n'appelle que celles du dessous, et le modèle et les algorithmes n'importent rien de la console.

| Paquetage | Classes | Rôle |
| --- | --- | --- |
| `snowride.modele` | Classes du livrable 2 : `DomaineSkiable`, `Secteur`, `Point`, `Liaison`, `TronconDePiste`, `TrajetRemontee`, `Piste`, `RemonteeMecanique`, `Infrastructure`, `Borne`, `Profil`, `Gestionnaire`, `ChangementEtat`, `Chemin`, `Itineraire`, `Parcours`, `Recherche` et ses sous-classes, `SessionBorne`, `AnalyseAccessibilite`, `SimulationFermeture`, `AnalyseCapacite`, `ScenarioAmelioration`, `TableVitesses`, énumérations | Données du domaine et résultats |
| `snowride.persistance` | `ChargeurDomaine`, `ChargeurVitesses`, `DepotEtat`, `DepotComptes`, `ErreurChargement`, `ChargementRefuse`, `GenerateurDomaine` | Fichiers texte (livrable 3, section 3) |
| `snowride.graphe` | `GrapheDomaine`, `Cout`, `FiltreLiaison`, `IdentifiantInconnu` | Listes d'adjacence sortantes et entrantes, graphe partiel par filtre |
| `snowride.algo` | `CalculateurItineraire`, `AnalyseurAccessibilite`, `GenerateurParcours`, `ReseauCapacite`, `AnalyseurCapacite`, `CalculateurMulticritere` | Algorithmes de graphes |
| `snowride.controleur` | `ControleurUsager`, `ControleurGestionnaire`, `Authentification`, `Contexte`, `Reponse`, `Designation`, `ImpactFermeture` | Construction des filtres, appel des algorithmes, règles E10 à E27 |
| `snowride.vue` | `VueConsole`, `MenuUsager`, `MenuGestionnaire`, `AffichageResultat` | Menus console (livrable 1, §6.1) et mise en forme (ENF-07) |

**Classes ajoutées.** Les classes ajoutées par rapport au diagramme du livrable 3 sont listées dans ERRATA A2 et A15 :
- `ChargementRefuse` : exception qui porte toutes les erreurs d'un chargement ;
- `CalculateurMulticritere` : EXT-1 ;
- `Contexte` : un domaine chargé avec ses vitesses, ses comptes et son état, partagé par tous les postes ;
- `Reponse` : un résultat, ou la cause de son absence et les propositions ;
- `Designation` : un point, une piste, une remontée ou un service désigné par son nom ;
- `ImpactFermeture` : l'analyse affichée avant une fermeture ;
- `GenerateurDomaine` : le générateur du grand domaine.

Aucune classe du livrable 3 n'a été renommée.

### 2.2 Choix de mise en œuvre

- **Un seul graphe en mémoire.** Fermetures, profil, éléments évités et fermetures simulées passent par des `Predicate<Liaison>` combinés (`FiltreLiaison`). Le graphe n'est jamais recopié.
- **Coût lexicographique.** `Cout` compare des vecteurs de réels avec une tolérance de 1e-9. Le départage fixe (H21) se fait par l'identifiant de liaison le plus petit, ce que vérifie F-20.
- **État partagé (EF-31).** Les bornes et le poste de gestion utilisent le même `Contexte`. Une fermeture modifie l'élément en mémoire, puis le fichier d'état est réécrit en entier (H26). Une recherche déjà affichée n'est pas recalculée : chaque `Chemin` garde l'heure de l'état utilisé (E26).
- **Journal (EF-29).** Le fichier `etat_<domaine>.txt` garde toutes les lignes ETAT dans l'ordre. Rejouées au chargement, elles redonnent l'état final, et elles servent aussi de journal horodaté (menu gestion 9).
- **Robustesse (ENF-04).** Les saisies passent par des lectures contrôlées (E10). Une fin de fichier d'entrée arrête proprement le programme. Les erreurs de chargement sont rassemblées dans `ChargementRefuse`, sans exception non rattrapée.

### 2.3 Lancer le programme

```bash
mvn compile
mvn exec:java -Dexec.mainClass=snowride.Main                                   # liste des domaines de donnees/
mvn exec:java -Dexec.mainClass=snowride.Main -Dexec.args="donnees/les_arolles.txt"
mvn test                                                                        # 128 tests JUnit 5
java -cp target/classes snowride.persistance.GenerateurDomaine                  # régénère donnees/grand_domaine.txt
rapport/captures/rejouer.sh                                                     # régénère les captures console
```

Compte de test du poste de gestion : `gest.pistes` / `neige2026`.

### 2.4 Découpage du code par partie, pour les commits

Le dépôt n'a pas d'historique fabriqué. Pour que chacun commite sa partie avec son compte, voici le découpage proposé, aligné sur les lots du livrable 1 (section 12) et sur la répartition du livrable 3 (section 7). **L'équipe l'ajuste à ce qui s'est réellement passé** (section 6).

| Partie | Fichiers | Lots, responsable prévu |
| --- | --- | --- |
| 1. Modèle et chargement | `modele/` (sauf les classes des parties 3 à 5), `persistance/ChargeurDomaine`, `ChargeurVitesses`, `ErreurChargement`, `ChargementRefuse`, `Format`, `graphe/GrapheDomaine`, `IdentifiantInconnu` ; tests `ModeleTest`, `ChargeurDomaineTest`, `GrapheTest` (U-01 à U-04), `Donnees` ; `donnees/` | L4, L5, L7 : Ion et Hadrien |
| 2. Itinéraires | `graphe/Cout`, `FiltreLiaison`, `algo/CalculateurItineraire`, `CalculateurMulticritere` (EXT-1), `modele/Chemin`, `Itineraire`, `Critere`, `Profil`, `Recherche`, `RechercheItineraire`, `RechercheService`, `controleur/ControleurUsager`, `Reponse`, `Designation` ; tests `ItineraireTest`, `MulticritereTest`, `GrapheTest` (U-05 à U-10) | L8, L13 : Hadrien |
| 3. État et accessibilité | `persistance/DepotEtat`, `DepotComptes`, `algo/AnalyseurAccessibilite`, `modele/ChangementEtat`, `Gestionnaire`, `MotifFermeture`, `AnalyseAccessibilite`, `ResultatPoint`, `ResultatSecteur`, `SimulationFermeture`, `StatutAcces`, `controleur/ControleurGestionnaire`, `Authentification`, `Contexte`, `ImpactFermeture` ; tests `DepotEtatTest`, `AccessibiliteTest`, `ControleurTest` | L10, L11 : Amaury |
| 4. Parcours | `algo/GenerateurParcours`, `modele/Parcours`, `RechercheParcours`, `ObjectifParcours`, `FinParcours` ; test `ParcoursTest` | L9 : Ion |
| 5. Capacité | `algo/ReseauCapacite`, `AnalyseurCapacite`, `modele/AnalyseCapacite`, `ScenarioAmelioration`, `persistance/GenerateurDomaine` ; tests `CapaciteTest`, `PerformanceTest` | L17 : Amaury |
| 6. Vues | `vue/`, `Main` ; test `VueTest` ; `rapport/captures/` | L6 : Ion |

---

## 3. Algorithmes (livrable 3, section 2)

Les algorithmes sont ceux du livrable 3, avec leurs complexités. Les sources sont détaillées à la section 9.

| Problème | Algorithme, classe | Complexité | Remarque de réalisation |
| --- | --- | --- | --- |
| P1 itinéraire, P2 service, P3 assouplissement | Dijkstra avec tas binaire (`PriorityQueue`) et coût lexicographique, `CalculateurItineraire` | O((n + m) log n) | P2 s'arrête au premier point extrait qui porte un service ouvert du type demandé. P3 ajoute en tête du coût le nombre de liaisons hors profil |
| P5 accessibilité, P6 simulation, contrôle E08 | Parcours en largeur sur le graphe et sur le transposé, `AnalyseurAccessibilite` | O(n + m) | E16 : un élément fermé est cité si sa réouverture seule rend l'arrivée atteignable |
| P4 parcours | Programmation dynamique sur (temps, point, en descente), `GenerateurParcours.optimal` | O(D × m), D ≤ 480 | L'indicateur « en descente » (2 valeurs) applique la définition des descentes du livrable 2 (ERRATA A21) |
| P4 « pistes variées » | Heuristique gloutonne avec garde-fou de retour, puis insertion de petites boucles, `GenerateurParcours.varie` | Polynomiale | Règle complétée quand le meilleur rapport est nul (ERRATA A22). Recherche exhaustive écrite pour mesurer l'écart (F-33, F-34) |
| Capacité | Edmonds-Karp, coupe minimale côté source, criticité, `ReseauCapacite`, `AnalyseurCapacite` | O(n × m²) par flot | Un doublement ajoute un arc parallèle. Le théorème flot maximal = coupe minimale est vérifié sur 48 analyses (C-09) |
| EXT-1 | Étiquetage de Martins (label-setting), `CalculateurMulticritere` | Exponentielle au pire, faible en pratique | La difficulté ne prend que 5 valeurs, ce qui limite la taille du front |

---

## 4. Données

| Fichier | Contenu | Origine |
| --- | --- | --- |
| `les_arolles.txt`, `etat_les_arolles.txt` | Domaine fictif principal : 5 points, 3 remontées, 7 pistes ; état d'exemple (TSD du Lac fermé, Mélèzes fermée, 4 min d'attente au TC) | Livrables 3 et 4, inchangés |
| `cas_limites.txt`, `egalite.txt`, `erreurs/` | Cas limites, départage, fichiers volontairement erronés (E02 à E06, E09) | Livrable 4, inchangés |
| `comptes.txt`, `vitesses.txt` | Compte `gest.pistes` (empreinte SHA-256), 16 vitesses fictives | Livrable 3, inchangés |
| `meribel_chaudanne.txt` | Méribel, secteur Chaudanne, Saulire, Tougnète : 41 points, 8 remontées, 26 pistes, 58 tronçons | Relevé de l'équipe du 13/12/2026, décrit dans `Meribel_donnees_et_sources.md` |
| `grand_domaine.txt` | Grand domaine fictif : 200 points, 400 tronçons, 25 remontées, graine 20261207 | Produit par `GenerateurDomaine` (ERRATA B4) |

**Méribel (ERRATA B1).** Les données de Méribel viennent du document `donnees/Meribel_donnees_et_sources.md`. Ce document cite la source de chaque valeur et sépare ce qui est sourcé de ce qui est estimé :
- **tracés et niveaux** : OpenStreetMap ;
- **altitudes des croisements** : modèle de terrain EU-DEM ;
- **remontées** : fiches techniques (lift-world.info, remontees-mecaniques.net) ;
- **valeurs estimées** (§7) : altitude du Rond-Point, raccord du haut de la Faon, niveau de la Liaison de l'Adret, débit « prévu » de Saulire Express 2.

Le chargeur a vérifié la cohérence du fichier : aucune erreur, un seul avertissement E07 (faux plat de 1 m sur la Biche), aucun point isolé. Les sources web elles-mêmes n'ont pas été revérifiées pendant l'écriture du code.

**Les vitesses de piste sont fictives.** La table `vitesses.txt` est celle du livrable 3. Les durées de piste calculées à Méribel ne sont donc pas des temps réels. Les durées de montée, elles, viennent des fiches techniques.

**Grand domaine.** Le générateur garantit par construction que le graphe est fortement connexe :
- chaque point hors front de neige a un tronçon vers un point plus bas ;
- chaque point est la gare amont d'une remontée, ou l'extrémité d'un tronçon venant d'un point plus haut.

Le chargeur le confirme : aucun avertissement E08. La même graine produit toujours le même fichier (ENF-08), et un test le vérifie.

---

## 5. Résultats des tests

Le tableau complet, test par test (objectif, attendu, obtenu, verdict, explication de l'écart, preuve), est dans **`rapport/RESULTATS_TESTS.md`**. La sortie complète de `mvn clean test` est dans `rapport/captures/00_mvn_test.txt`.

### 5.1 Synthèse

| Famille | Nombre | Conformes | Conformes après correction | Écart noté |
| --- | --- | --- | --- | --- |
| Unitaires U-01 à U-15 | 15 | 15 | 0 | 0 |
| Fonctionnels F-01 à F-53 | 39 | 38 | 0 | 1 (F-34) |
| Robustesse R-01 à R-29 | 28 | 25 | 3 (R-02, R-04, R-05) | 0 |
| Capacité C-01 à C-09 | 9 | 9 | 0 | 0 |
| Performance P-01 à P-04 | 4 | 4 | 0 | 0 |
| **Total** | **95** | **91** | **3** | **1** |

`mvn clean test` du 13/12/2026 : **128 tests JUnit, 0 échec, 0 erreur, 0 ignoré**. Cela comprend les 95 tests du livrable 4 et des contrôles ajoutés : EXT-1, égalité programmation dynamique = recherche exhaustive, générateur, scénarios console.

**Écarts expliqués :**
- **R-02, R-04, R-05.** À la première exécution, une erreur de chargement en provoquait d'autres : les lignes qui citaient l'élément refusé déclenchaient des E04 en cascade (12, 2 et 2 erreurs au lieu d'une). Le chargeur mémorise maintenant les identifiants refusés et ne signale plus leurs références : une seule erreur est affichée, celle attendue.
- **F-34.** L'heuristique trouve 1 descente, l'optimum exhaustif en trouve 2 : c'est l'écart que le test demandait de mesurer (voir 7.2).
- **F-33 et C-05, C-08.** Ils étaient non chiffrés ou « à exécuter » au livrable 4 (ERRATA B2, B3) : ils ont été exécutés et sont conformes. F-33 donne 10 100 m skiés, valeur confirmée par la recherche exhaustive.

### 5.2 Captures console

Les captures sont des sorties réelles de `snowride.Main`. Elles sont produites par `rapport/captures/rejouer.sh`, qui rejoue les fichiers de saisies de `rapport/captures/scenarios/` sur une copie de `donnees/`. Avec l'option `--echo`, chaque saisie est réaffichée après son invite. Les extraits ci-dessous sont copiés sans retouche ; les fichiers complets sont dans `rapport/captures/`.

**Capture 1 : itinéraire le plus rapide, FN → La Bergerie (F-10, F-17).** Extrait de `03_borne_B1_itineraires.txt`.

```text
Itinéraire Front de neige -> Point La Bergerie (durée)
  #   Élément                  Type                  Niveau   Longueur      Durée
  1   TK du Plan               téléski               -          1,1 km    6,0 min
  2   TSD du Lac               télésiège débrayable  -          1,3 km    5,0 min
  3   Edelweiss                piste                 verte      1,6 km    5,3 min
  Total : 16,3 min | 4,0 km dont 1,6 km de glisse | 2 remontée(s) | 1 descente(s) | 230 m de dénivelé | niveau max : verte
```

**Capture 2 : aucun itinéraire dans le profil, assouplissement proposé (F-19, E17).** Profil débutant à la borne B2. Extrait de `05_borne_B2_service_profil_ext1.txt`.

```text
Itinéraire Col des Crêtes -> Point Front de neige (durée)
Aucun itinéraire vers Front de neige avec votre profil (débutant, ski, pistes jusqu'aux vertes, téléskis acceptés).
Proposition la moins coûteuse : descendre en remontée (TC de l'Aiguille)
Que voulez-vous faire ?
  1. Voir l'itinéraire assoupli : descendre en remontée (TC de l'Aiguille) (9,0 min)
  2. Modifier la recherche
  0. Retour
```

**Capture 3 : parcours de glisse de 60 min (F-30) et option « pistes variées » (F-34).** Extrait de `04_borne_B1_parcours.txt`.

```text
Parcours de glisse depuis Front de neige en 60 min au plus :
  ...
  8   Mélèzes                  piste                 bleue      1,7 km    6,8 min
  Total : 51,2 min | 11,2 km dont 6,8 km de glisse | 4 remontée(s) | 4 descente(s) | 1000 m de dénivelé | niveau max : bleue
  Objectif : nombre de descentes = 4 | durée planifiée (minutes entières) : 52 min
```

**Capture 4 : fermeture du TSD du Lac au poste de gestion (F-42, E24).** Les conséquences s'affichent avant la confirmation, débit compris. Extrait de `06_gestion_puis_borne.txt`.

```text
Conséquences de la fermeture de TSD du Lac :
  Secteur Crête du Lac : inaccessible depuis le front de neige
  Points devenus inaccessibles : Crête du Lac, La Bergerie
  Points sans retour           : aucun
  Débit maximal depuis les fronts de neige :
    Crête du Lac                  2 400 p/h -> 0 p/h
    La Bergerie                   2 400 p/h -> 0 p/h
Confirmer la fermeture ? (o/N) : o
TSD du Lac : fermé (panne). État enregistré. Toutes les bornes utilisent ce nouvel état.
```

**Capture 5 : alerte avant la fermeture de Mélèzes (F-52, E23).** La fermeture est refusée. Même fichier.

```text
Conséquences de la fermeture de Mélèzes :
  Points devenus inaccessibles : aucun
  Points sans retour           : Plan du Lac, Crête du Lac, La Bergerie
  !!! ALERTE : 3 point(s) n'auraient plus de retour vers le front de neige : Plan du Lac, Crête du Lac, La Bergerie !!!
Confirmer EXPLICITEMENT la fermeture malgré l'alerte ? (o/N) : n
Fermeture annulée ; aucune modification.
```

**Capture 6 : effet immédiat sur la borne B1 après les fermetures (R-17, R-28, F-46).** Même fichier.

```text
Itinéraire Front de neige -> Point La Bergerie (durée)
La Bergerie est inaccessible à cause des fermetures.
Élément(s) fermé(s) qui coupent l'accès :
  - TSD du Lac (remontée) : panne
...
Aucun service « restaurant » n'est ouvert actuellement.
  - Restaurant La Bergerie (La Bergerie) : fermé
```

**Capture 7 : capacité, stratégie « remplacer le TSD du Lac » (C-04).** Extrait de `07_capacite.txt`.

```text
Capacité avec le scénario « TSD du Lac à 3000 p/h »
  Point                           Débit max  Goulots (coupe minimale)
  Col des Crêtes                  1 800 p/h  TC de l'Aiguille
  Plan du Lac                     2 700 p/h  TC de l'Aiguille, TK du Plan
  Crête du Lac                    2 700 p/h  TC de l'Aiguille, TK du Plan
  La Bergerie                     2 700 p/h  TC de l'Aiguille, TK du Plan
  ...
Comparaison avec la situation actuelle :
  Crête du Lac                    2 400 p/h -> 2 700 p/h
  La Bergerie                     2 400 p/h -> 2 700 p/h
```

**Capture 8 : EXT-1, front de Pareto et compromis.** Expert, de CC au front de neige. Extrait de `05_borne_B2_service_profil_ext1.txt`.

```text
Itinéraires non dominés vers Point Front de neige (durée, difficulté, remontées) :
  #        Durée Niveau max    Remontées  Éléments
  1      6,2 min rouge                 0  Chamois
  2      8,1 min bleue                 0  Les Marmottes → Mélèzes
Minutes que vous acceptez de perdre pour éviter un niveau de difficulté [3] :
Meilleur compromis (3 min par niveau) :
```

**Capture 9 : erreurs de chargement et retour à la liste des domaines (R-01, R-02).** Extrait de `09_chargements.txt`.

```text
Chargement refusé :
  ERREUR E01 - absent.txt : fichier absent ou illisible : <dossier temporaire>/donnees/absent.txt
Domaines disponibles dans donnees :
  1. cas_limites.txt  (Cas limites)
  ...
  4. les_arolles.txt  (Les Arolles)
...
  ERREUR E02 - err_E02_ligne_mal_formee.txt, ligne 14 : altitude non numérique : « mille neuf cents » ; format attendu : POINT;identifiant;nom;altitude_m;secteur;front_de_neige(O/N)
```

**Capture 10 : tests de performance (P-01 à P-04).** Extrait de `00_mvn_test.txt`, Intel Core i5-7500, JDK 17.

```text
P-01 : 200 points, 431 arcs ; 100 itinéraires (100 trouvés) ; moyenne 0,18 ms, maximum 1,41 ms (premier appel compris)
P-02 : programmation dynamique, nombre de descentes, 240 min : 18,45 ms ; gain 22, 47 liaisons, 236 min
P-02 : heuristique « pistes variées », 240 min : 11,91 ms ; 11 descentes, 236 min
P-03 : analyse complète (198 points + 5 secteurs, soit 203 flots maximaux) : 52,52 ms ; réseau n = 202, m = 433, n × m² = 3,79e+07 par flot
P-04 : 41 points, 72 arcs ; 100 itinéraires (100 trouvés) ; moyenne 0,02 ms, maximum 0,08 ms (premier appel compris)
```

---

## 6. Historique Git et répartition réelle des tâches

> **À compléter par l'équipe.** Cette section doit décrire ce qui s'est réellement passé (CONTEXTE §9 et §10), même si cela diffère du plan.

**Historique Git.** Le dépôt ne contient pas d'historique fabriqué. Le découpage de la section 2.4 permet à chacun de commiter sa partie avec son propre compte (`CONTRIBUTING.md`). Ajoutez ici :
- le lien du dépôt ;
- une capture du graphe des commits ou des statistiques des contributeurs.

**Répartition prévue et réelle.** La colonne « prévu » reprend le livrable 1 (section 12), le livrable 3 (section 7) et le livrable 4 (section 10). La colonne « réel » est à remplir par l'équipe.

| Membre | Prévu (code) | Prévu (tests) | Réel (à compléter) | Heures prévues | Heures réelles |
| --- | --- | --- | --- | --- | --- |
| Ion Stavila | Modèle et chargement (avec Hadrien), vues console, parcours de glisse | U-01 à U-04, U-13, F-01 à F-08, F-30 à F-35, R-01 à R-12 | … | 46 | … |
| Hadrien Billonneau | Dijkstra et itinéraires, extension multicritère | U-05 à U-10, F-10 à F-27, R-13 à R-22, P-01, P-02 | … | 46 | … |
| Amaury Conan | État, accessibilité, simulation, capacité | U-11, U-12, U-14, U-15, F-40 à F-53, R-23 à R-29, C-01 à C-09, P-03, P-04 | … | 47 | … |

**Rôle de l'IA dans le rendu final.** Le code, les tests JUnit, le générateur de domaine, les captures et une première version de ce rapport ont été produits avec l'assistant Claude (section 10), à partir des livrables 1 à 4 et du dossier de passation. Indiquez ici, pour chaque partie :
- qui a relu le code ;
- qui l'a exécuté et testé ;
- qui l'a modifié ;
- qui saura l'expliquer en soutenance (CONTEXTE §10).

---

## 7. Analyse critique et pistes d'amélioration

### 7.1 Ce qui fonctionne bien

- **Résultats attendus confirmés.** Les 95 tests du livrable 4 passent. Les résultats attendus, calculés à la main au livrable 4 et vérifiés alors par un Dijkstra indépendant, sont tous retrouvés par l'application.
- **Le modèle du livrable 2 a tenu.** Le multigraphe orienté, les filtres et le graphe partiel ont suffi pour tous les problèmes, P1 à P6 et la capacité. Les trois points de vue (usager, gestion, capacité) partagent un seul graphe.
- **La programmation dynamique de P4 est exacte.** Elle égale la recherche exhaustive sur les 27 combinaisons testées (objectif × fin × durée). Elle reste très rapide : environ 18 ms pour 240 min sur le grand domaine.
- **Temps de réponse.** Les itinéraires prennent moins de 2 ms sur 200 points, et les 203 flots maximaux du grand domaine environ 50 ms. ENF-06 est respectée avec une large marge.

### 7.2 Limites constatées

1. **Heuristique « pistes variées » (F-34, ERRATA A22).**
   - Sur Les Arolles, elle trouve 1 descente au lieu de 2. Le choix glouton commence par le TK du Plan, au meilleur rapport, ce qui ferme Mélèzes, la seule autre descente vers le front de neige.
   - Sur le grand domaine, elle s'arrêtait au début après une seule descente. La règle du livrable 3 a dû être complétée : quand aucune piste libre n'est à un pas, rejoindre la plus proche.
   - À Méribel, elle s'arrête à 3 descentes en 36 min. Depuis la Chaudanne, peu de pistes différentes ramènent au départ, et la contrainte « jamais deux fois la même piste » épuise vite ces retours. Faute d'une recherche exhaustive possible à cette taille, on ne sait pas si l'optimum fait mieux.
2. **Faiblesse du jeu Les Arolles (F-53, ERRATA B5).** Un débutant ne peut revenir au front de neige depuis aucun point. Toute descente vers FN passe par une bleue, une rouge ou la descente en télécabine, qu'un profil débutant n'accepte pas par défaut. Les données n'ont pas été modifiées, car d'autres tests en dépendent. Un vrai domaine aurait une verte de retour.
3. **Méribel est réel, mais pas les temps de piste.** Les vitesses sont fictives (livrable 3), et certaines valeurs sont estimées (section 4). Les itinéraires de Méribel servent à valider le modèle et les performances, pas à guider un skieur.
4. **Durées arrondies dans P4.** La programmation dynamique arrondit chaque durée à la minute supérieure (livrable 3). Un parcours affiché à « 52 min » dure en réalité 51,2 min. L'arrondi est sûr (on ne dépasse jamais D), mais il peut écarter un parcours qui tiendrait de justesse.
5. **Capacité en régime permanent (H28 à H30).** Les pistes ont une capacité infinie et les files d'attente ne sont pas modélisées. Le flot maximal est un débit horaire théorique : il ne prévoit ni la saturation d'une piste ni l'attente réelle. L'analyse recalcule un flot par point (203 flots sur le grand domaine). Cela reste rapide ici, mais ne passerait pas à l'échelle d'un domaine de plusieurs milliers de points.
6. **Simulation multi-postes dans un seul processus.** Les bornes et le poste de gestion partagent la mémoire d'un même programme : il n'y a pas d'accès concurrent réel au fichier d'état. C'est l'hypothèse du livrable 1, mais il faudrait un verrou ou un serveur pour plusieurs vrais postes.
7. **Exigences P3 non réalisées.** EF-05 (export DOT) et EF-20 (pistes imposées dans un parcours) ne sont pas faites. EF-32 n'est que partielle (fichier de saisies au lieu d'un format de commandes).

### 7.3 Choix discutables, gardés pour rester cohérents avec les livrables

- **Nombre de descentes (ERRATA A21).** Le livrable 2 et le livrable 3 le définissent différemment. Nous avons suivi le livrable 2, qui est celui d'EF-18 ; la définition du livrable 3 donnerait d'autres parcours dès qu'on enchaîne deux remontées.
- **Durée d'une descente en remontée.** Elle vaut durée de montée + attente, comme une montée. Le livrable 3 ne précise pas ce cas ; l'attente à la descente est en réalité souvent nulle.
- **R-24 (élément déjà fermé).** La console ne propose que l'ouverture d'un élément fermé, donc le cas E22 n'arrive pas par les menus. Il est vérifié au niveau du contrôleur.
- **Désignation par le nom (EF-11).** Désigner une piste comme arrivée mène à son point de départ. Désigner une piste comme étape oblige à la descendre en entier.

### 7.4 Pistes d'amélioration

- **Pistes variées :**
  - essayer plusieurs départs gloutons (chaque premier arc possible) et garder le meilleur ;
  - ajouter une recherche locale (retrait et réinsertion de boucles) ;
  - ou, sur un petit domaine, une recherche exacte par séparation et évaluation (branch and bound) bornée par la programmation dynamique sans la contrainte de variété.
- **Capacité :**
  - un seul calcul par secteur, ou un arbre de Gomory-Hu sur le graphe non orienté associé, pour éviter de recalculer un flot par point ;
  - modéliser la capacité des pistes (arcs à capacité finie) ;
  - modéliser les files d'attente (attente fonction du flot).
- **Itinéraires :** une attente qui dépend de l'heure (plus forte le matin au pied des remontées), ce qui demande un Dijkstra dépendant du temps.
- **Exigences P3 :**
  - export DOT d'un itinéraire (EF-05), pour la soutenance ;
  - un format de commandes rejouables (EF-32) ;
  - les pistes imposées dans un parcours (EF-20), par une programmation dynamique dont l'état porte en plus l'ensemble des pistes imposées déjà faites.
- **Données :** une verte de retour dans Les Arolles (nouveau jeu `les_arolles_v2.txt`, pour ne pas casser les tests existants) ; des vitesses calibrées ; une vérification des valeurs estimées de Méribel sur le plan officiel.
- **Interface :** une vue graphique (EXT-4) branchée sur les mêmes contrôleurs, ce que l'architecture MVC permet sans toucher au modèle (ENF-02).

---

## 8. Corrections depuis les livrables

Les livrables 1 à 4 déposés ne sont pas modifiés. Chaque correction est faite dans le code, les données ou ce rapport. La liste complète, avec le détail, est dans `ERRATA.md`.

### 8.1 Coquilles et incohérences corrigées (ERRATA, partie A)

| # | Livrable concerné | Correction |
| --- | --- | --- |
| A1 | L3 §4.1 : trois altitudes pour la Saulire | Le point du graphe est la gare d'arrivée de Saulire Express 2, à 2 701 m ; 2 738 m est l'altitude du sommet |
| A2 | L3 §5 : `AnalyseCapacite` et `ScenarioAmelioration` absents du paquetage modele | Classes créées dans `snowride.modele` |
| A3 | Google Doc Méribel : « trois pistes décrites » | Il y en a cinq ; à corriger dans le Google Doc par l'équipe, sans effet sur le code |
| A4 | Noms de pistes de Méribel lus sur une capture floue | Le fichier ne garde que les pistes trouvées dans OpenStreetMap ; les noms incertains (Plamotte, Hulotte, Dahu, Stade) n'y sont pas |
| A5 | Nom du domaine réel | `DOMAINE;Méribel – secteur Chaudanne, Saulire, Tougnète` |
| A6 | Version du livrable 1 | Les identifiants utilisés sont ceux de la version de `livrables/` ; aucun écart rencontré |
| A7 à A13 | Google Doc de saisie de Méribel | Rond-Point à 1 697 m ; Adret part de ADRET_BAS ; Legends 1 650 m ; Tougnète 2 à 3 000 p/h ; gare de Tougnète à 2 400 m ; durées des fiches techniques ; pistes introuvables retirées |
| A14 | L3 §6.2 : `debitDescente` sans champ dans le format | Format inchangé ; `debitDescente` = 0 ; la capacité n'utilise que les montées |
| A15 | L3 §5 : classes du livrable 2 absentes du diagramme | Créées sous les noms du livrable 2 ; classes ajoutées listées (section 2.1) |
| A16 | L3 §5.1 : `optimal(s, duree, objectif)` sans fin de parcours | Signature gardée, plus une surcharge avec la fin et le point d'arrivée (EF-19) |
| A17 | L4 : numérotation avec des trous (pas de R-09, etc.) | Pas de renumérotation ; le total de 95 tests est juste |
| A18 | L3 §3.1 : type de `duree_montee_min` non précisé | Nombre décimal accepté (Méribel : 4,9 min) |
| A19 | `cas_limites.txt` : commentaire « seule sortie : une noire » faux | Données inchangées ; R-19 reste juste (front ouest F2) |
| A20 | L2 vue 1 : « tronçons ordonnés » | Pistes à embranchements de Méribel (Biche, Bourbon) acceptées, chaque tronçon reste un arc |
| A21 | L2 §6 contre L3 §2.3 : définition du nombre de descentes | Définition du L2 (EF-18), avec un indicateur « en descente » dans l'état de la programmation dynamique |
| A22 | L3 §2.4 : heuristique bloquée quand le meilleur rapport est nul | Règle complétée : rejoindre la piste libre la plus proche (grand domaine : 1 → 11 descentes) |

**Autres corrections faites pendant le codage.** La première est un défaut du code lui-même : la cascade d'erreurs E04 du chargeur, corrigée (R-02, R-04, R-05).

Les autres sont des précisions d'interprétation, sans incohérence entre livrables :
- une piste sans tronçon est refusée par une erreur E04 ;
- le journal EF-29 est l'historique du fichier d'état ;
- le contrôle E08 est fait par le chargeur.

### 8.2 Points ouverts traités (ERRATA, partie B)

| # | Point | Traitement |
| --- | --- | --- |
| B1 | Données de Méribel | Le fichier est complet : relevé de l'équipe, sources et estimations dans `Meribel_donnees_et_sources.md`. Rien n'a été inventé ; les valeurs estimées sont signalées comme telles (section 4). Le jeu ne sert donc plus seulement à la capacité : P-04 et EXT-1 l'utilisent |
| B2 | F-33 et F-34 non chiffrés | Recherche exhaustive écrite. F-33 : 10 100 m, égal à la programmation dynamique. F-34 : écart d'une descente, noté |
| B3 | C-05 et C-08 non exécutés | Exécutés sur `AnalyseurCapacite` : conformes |
| B4 | Générateur de grand domaine | `GenerateurDomaine` : 200 points, 400 tronçons, fortement connexe, graine fixe ; P-01 à P-03 exécutés |
| B5 | Les Arolles : pas de retour pour un débutant | Données inchangées ; signalé à la section 7.2 |
| B6 | Extension | EXT-1 réalisée (section 1.2) ; la capacité (L17) est présentée comme fonctionnalité du nouveau besoin |

---

## 9. Références

**Algorithmes**
- E. W. Dijkstra, « A note on two problems in connexion with graphs », *Numerische Mathematik* 1, 1959, p. 269-271. P1, P2, P3.
- T. H. Cormen, C. E. Leiserson, R. L. Rivest, C. Stein, *Introduction to Algorithms*, MIT Press, 3e éd., 2009 : parcours en largeur (chap. 22), plus courts chemins (chap. 24), flot maximal (chap. 26).
- R. Bellman, *Dynamic Programming*, Princeton University Press, 1957. P4.
- B. L. Golden, L. Levy, R. Vohra, « The orienteering problem », *Naval Research Logistics* 34(3), 1987, p. 307-318. Heuristique « pistes variées ».
- P. Vansteenwegen, W. Souffriau, D. Van Oudheusden, « The orienteering problem: A survey », *European Journal of Operational Research* 209(1), 2011, p. 1-10.
- L. R. Ford, D. R. Fulkerson, « Maximal flow through a network », *Canadian Journal of Mathematics* 8, 1956, p. 399-404.
- J. Edmonds, R. M. Karp, « Theoretical improvements in algorithmic efficiency for network flow problems », *Journal of the ACM* 19(2), 1972, p. 248-264.
- E. Q. V. Martins, « On a multicriteria shortest path problem », *European Journal of Operational Research* 16(2), 1984, p. 236-245. EXT-1.

**Données**
- Données OpenStreetMap, **© contributeurs OpenStreetMap**, licence ODbL (openstreetmap.org/copyright) : tracés et niveaux des pistes de Méribel, lus le 13/12/2026.
- Altitudes : modèle numérique de terrain EU-DEM 25 m (programme Copernicus), via opentopodata.org.
- Fiches techniques des remontées : lift-world.info, remontees-mecaniques.net (détail par remontée dans `donnees/Meribel_donnees_et_sources.md`, §9).
- Plan des pistes de Méribel et plan piétons des 3 Vallées 2025-26 (comparaison des durées).

**Outils et projet**
- Oracle, *Java SE 17 API Specification* (`PriorityQueue`, `MessageDigest`, `java.nio.file`).
- JUnit 5 User Guide, junit.org/junit5. Apache Maven, maven.apache.org.
- Sujet du projet de Théorie des graphes, ING2 2026-2027, ECE Paris, et message de J. Palasi du 25/11/2026 (nouveau besoin de capacité).
- Livrables 1 à 4 du projet SnowRide.

---

## 10. IA utilisées

Le sujet demande de déclarer les IA utilisées et de fournir des captures des principaux prompts (ENF-11).

| IA | Éditeur | Utilisation | Parties concernées |
| --- | --- | --- | --- |
| Claude (Claude Code, modèle Claude Opus 5.5) | Anthropic | Écriture du code Java à partir des livrables 1 à 4 et du dossier de passation, couche par couche (modèle, persistance, graphe, algorithmes, contrôleurs, vues, Main) ; tests JUnit ; générateur de grand domaine ; exécution des tests et des captures ; première version de ce rapport et de `RESULTATS_TESTS.md` ; ajout des erratas A14 à A22 | Toutes les parties du code du rendu final |
| *À compléter par l'équipe* | | *Autres IA éventuellement utilisées pendant les livrables 1 à 4 (rédaction, recherche de sources, relevé de Méribel, etc.)* | |

**Ce que l'IA n'a pas fait :**
- inventer des données : les valeurs de Méribel viennent du relevé de l'équipe et de ses sources ;
- inventer des résultats de tests : tous les résultats de ce rapport viennent d'exécutions réelles, archivées dans `rapport/captures/` ;
- créer des commits.

**Ce qui reste de la responsabilité de l'équipe :** relire le code, vérifier qu'il correspond à ce qu'elle a conçu, et être capable de l'expliquer en soutenance.

### Captures des principaux prompts

> **À insérer par l'équipe** : captures d'écran des principaux prompts et des réponses, dans l'ordre chronologique.

| # | Prompt (résumé) | Capture |
| --- | --- | --- |
| 1 | Prompt initial : rendu final complet à partir du dossier de passation (`message.txt`), étapes dans l'ordre des couches, règles de cohérence et d'honnêteté | *[capture à insérer]* |
| 2 | Fourniture d'`ERRATA.md` | *[capture à insérer]* |
| 3 | Fourniture de `meribel_chaudanne.txt` et de `Meribel_donnees_et_sources.md` | *[capture à insérer]* |
| 4 | « continue » : étapes 4 (algorithmes), 5 (contrôleurs), 6 (vues), 7 (Main, générateur, résultats, rapport) | *[capture à insérer]* |
| 5 | *Autres prompts de l'équipe (livrables 1 à 4)* | *[capture à insérer]* |
