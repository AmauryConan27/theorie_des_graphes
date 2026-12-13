# SnowRide : résultats des tests du livrable 4

Ce document remplit, pour chacun des **95 tests** du livrable 4, les deux colonnes prévues : **résultat obtenu** et **interprétation de l'écart**. Chaque résultat obtenu vient d'une exécution réelle. Les tests JUnit 5 sont dans `src/test/java/snowride/`, et chacun porte l'identifiant du livrable 4 dans son `@DisplayName`.

## Conditions d'exécution

| Élément | Valeur |
| --- | --- |
| Date | 13/12/2026 |
| Commande | `mvn clean test` (sortie complète : `rapport/captures/00_mvn_test.txt`) |
| Bilan | **128 tests JUnit exécutés, 0 échec, 0 erreur, 0 ignoré** (BUILD SUCCESS). Ils couvrent les 95 identifiants du livrable 4, plus des contrôles ajoutés |
| Environnement | OpenJDK 17.0.21.1 (Temurin), Maven 3.9.9, JUnit 5.10.2, Linux, Intel Core i5-7500 à 3,40 GHz |
| Captures console | `rapport/captures/01_…` à `09_…`, produites par `rapport/captures/rejouer.sh` avec la vraie application (`snowride.Main --echo`) et les saisies de `rapport/captures/scenarios/` |

**Conditions des tests.** Sauf mention contraire, les conditions sont celles du livrable 4 : Les Arolles, état vide (H07) et usager intermédiaire à ski. Les tests qui écrivent un fichier d'état travaillent sur une copie des données, dans un dossier temporaire. Le fichier `donnees/etat_les_arolles.txt` n'est donc jamais modifié.

**Verdicts.**
- **Conforme** : le résultat obtenu est égal au résultat attendu ; l'assertion JUnit le vérifie.
- **Conforme après correction** : le test a échoué une première fois, et le code a été corrigé ; l'écart est expliqué.
- **Écart noté** : le test lui-même demande de mesurer un écart ; ce n'est pas un échec.

## Synthèse

| Famille | Nombre | Conformes | Conformes après correction | Écart noté |
| --- | --- | --- | --- | --- |
| Unitaires U-01 à U-15 | 15 | 15 | 0 | 0 |
| Fonctionnels F-01 à F-53 | 39 | 38 | 0 | 1 (F-34) |
| Robustesse R-01 à R-29 (sans R-09, voir A17) | 28 | 25 | 3 (R-02, R-04, R-05) | 0 |
| Capacité C-01 à C-09 | 9 | 9 | 0 | 0 |
| Performance P-01 à P-04 | 4 | 4 | 0 | 0 |
| **Total** | **95** | **91** | **3** | **1** |

C-05 et C-08 étaient marqués « à exécuter » au livrable 4 (ERRATA B3) : ils ont été exécutés et sont conformes. F-33 et F-34 (ERRATA B2) sont maintenant chiffrés par une recherche exhaustive.

## 1. Tests unitaires (section 4 du livrable 4)

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| U-01 | Construire le graphe | 5 sommets, 11 arcs (7 tronçons, 3 montées, 1 descente) | 5 sommets, 11 arcs : 7 tronçons, 3 trajets de montée, 1 trajet de descente (TC de l'Aiguille) | Conforme | `GrapheTest`, `ModeleTest` |
| U-02 | Listes d'adjacence | Sortantes de FN : R_AIGUILLE, R_PLAN ; entrantes de PL : R_PLAN, Les Marmottes, Grand Couloir, Clairière | Mêmes listes | Conforme | Comparaison en ensembles, l'ordre de stockage n'étant pas spécifié. `GrapheTest` |
| U-03 | Indices | Indices uniques de 0 à 4 ; identifiant inconnu : exception dédiée | Indices 0 à 4 ; `IdentifiantInconnu` levée | Conforme | `GrapheTest` |
| U-04 | Multigraphe | Deux arcs distincts CL → BG | Edelweiss#1 et Bergerie#1, deux objets distincts | Conforme | `GrapheTest` |
| U-05 | Comparaison des coûts | (16,3 ; 2 ; 4 000) < (16,3 ; 2 ; 4 100) < (16,4 ; 1 ; 0) | Ordre vérifié | Conforme | `Cout.compareTo`, tolérance 1e-9 sur les réels. `GrapheTest` |
| U-06 | Filtre d'état | R_LAC fermé : PL → CL refusé, 10 autres arcs acceptés | 1 refusé, 10 acceptés | Conforme | `GrapheTest` |
| U-07 | Filtre de profil | Intermédiaire : Chamois et Grand Couloir refusés ; snowboard : R_PLAN refusé ; descente du TC refusée sans accord | Exactement ces refus | Conforme | `GrapheTest` |
| U-08 | Combinaison de filtres | Un arc passe seulement si les trois filtres l'acceptent | Vérifié sur les 11 arcs | Conforme | `GrapheTest` |
| U-09 | Durée d'un tronçon | Les Marmottes : intermédiaire 8,4 min ; expert 4,5 min | 8,4 min ; 4,5 min | Conforme | `GrapheTest` |
| U-10 | Durée d'une remontée | TC de l'Aiguille avec etat_les_arolles.txt : 9 + 4 = 13 min | 13 min | Conforme | `GrapheTest` |
| U-11 | Parcours en largeur direct | Depuis FN, tout ouvert : les 5 points | 5 points atteints | Conforme | `AccessibiliteTest` |
| U-12 | Parcours en largeur transposé | Les 5 points ont un retour vers FN | 5 points | Conforme | `AccessibiliteTest` |
| U-13 | Lecture d'une ligne REMONTEE | 10 champs lus ; « O » donne descente autorisée | 10 champs ; descente autorisée = vrai | Conforme | `ChargeurDomaineTest` |
| U-14 | Empreinte du mot de passe | SHA-256 de « neige2026 » = a2b998ad…a205, celle de comptes.txt | `a2b998ad63cef40a…5c0746ac7a205`, identique à comptes.txt | Conforme | `ControleurTest` |
| U-15 | Flot maximal | Les Arolles, cible CL : 2 400 p/h | 2 400 p/h | Conforme | `CapaciteTest` |

## 2. Tests fonctionnels (section 5)

### 2.1 Chargement et consultation

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| F-01 | Charger un domaine valide (EF-01) | Sans erreur ni avertissement ; bornes B1 (Front de neige), B2 (Col des Crêtes), poste de gestion | Liste des domaines du dossier, choix par numéro ; résumé « 4 secteurs, 5 points, 7 pistes, 3 remontées, 4 service(s), 2 borne(s) ; aucun élément fermé », sans avertissement ; bornes « 1. B1 Front de neige, 2. B2 Col des Crêtes » ; poste de gestion au menu principal | Conforme | `ChargeurDomaineTest`, `VueTest` ; captures 03 et 09 |
| F-02 | Avertissements non bloquants (E07, E08) | cas_limites.txt : deux avertissements (Liaison des fronts 1 480 → 1 500 m ; Refuge isolé) | Les deux avertissements, chargement réussi | Conforme | `ChargeurDomaineTest` ; capture 09 |
| F-03 | Changer de domaine (EF-03, E27) | Le menu ne propose plus que B1 (Front de neige est) et B2 (Cuvette) | Exactement ces deux bornes ; le fichier d'état des Arolles est inchangé | Conforme | `ControleurTest`, `VueTest` ; capture 08 |
| F-04 | Lister les pistes ouvertes | État etat_les_arolles.txt : 6 pistes, Mélèzes absente | 6 pistes ; Mélèzes absente | Conforme | `ControleurTest` ; capture 02 |
| F-05 | Filtrer par niveau | Bleues : Les Marmottes, Mélèzes, Bergerie | Les Marmottes, Mélèzes, Bergerie | Conforme | `ControleurTest` |
| F-06 | Lister les remontées | 3 remontées ; TSD du Lac fermé (panne) ; TC : 9 min + 4 min d'attente | Identique | Conforme | `ControleurTest` ; captures 02 et 09 |
| F-07 | Fiche d'une piste | Grand Couloir : noire, bosses, 1 500 m, dénivelé 380 m, de Crête du Lac à Plan du Lac, ouverte | Identique | Conforme | `ControleurTest` ; capture 02 |
| F-08 | Synthèse | 2 vertes, 3 bleues, 1 rouge, 1 noire ; 3 remontées ; 12,1 km | Identique | Conforme | `ControleurTest` ; capture 03 |

### 2.2 Itinéraires

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| F-10 | Itinéraire le plus rapide | TK du Plan → TSD du Lac → Edelweiss ; 16,3 min, 4,0 km, 2 remontées | Identique (16,33 min) | Conforme | `ItineraireTest` ; capture 03 |
| F-11 | Critère remontées | TK → TSD → Bergerie ; 2 remontées ; la distance départage (3,8 km) | Identique | Conforme | `ItineraireTest` ; capture 03 |
| F-12 | Critère distance | TK → TSD → Bergerie ; 3,8 km ; 16,6 min | Identique (16,60 min) | Conforme | `ItineraireTest` |
| F-13 | Le profil change le résultat | Intermédiaire : Les Marmottes → Mélèzes, 15,2 min ; expert : Chamois, 6,24 min | Identique | Conforme | `ItineraireTest` ; capture 05 |
| F-14 | Snowboard évite les téléskis | TC → Les Marmottes → TSD → Edelweiss ; 27,7 min ; pas de TK du Plan | Identique (27,73 min) | Conforme | `ItineraireTest` ; capture 03 |
| F-15 | Élément à éviter | Même résultat que F-14, 27,7 min | Identique | Conforme | `ItineraireTest` |
| F-16 | Étape obligatoire | Les Marmottes → TSD → Edelweiss, puis Clairière → Mélèzes ; 29,5 min, 1 remontée | Identique (29,53 min) | Conforme | `ItineraireTest` |
| F-17 | Présentation du résultat (EF-14) | Une ligne par étape (élément, niveau, longueur, durée) ; totaux ; niveau max : verte ; heure de l'état | 3 lignes, totaux, « niveau max : verte », « État du domaine utilisé : … » | Conforme | `ControleurTest` ; capture 03 |
| F-18 | Fermeture prise en compte (EF-31) | Les Marmottes fermée, B2, CC → FN : aucun itinéraire à ski pour un intermédiaire, assouplissement proposé | Cause : profil ; proposition : descendre en TC de l'Aiguille (9 min, 1 élément hors profil) | Conforme | La descente en TC passe devant Chamois (rouge, 13,0 min) : même nombre d'éléments hors profil, durée plus courte. `ControleurTest`, `VueTest` |
| F-19 | Assouplissement | Débutant, CC → FN : cause profil ; proposition : TC de l'Aiguille (1 hors profil, 9 min) | Identique | Conforme | `ItineraireTest`, `ControleurTest` ; capture 05 |
| F-20 | Départage fixe (H21) | egalite.txt, Haut → Bas : Piste A, même après 10 exécutions | Piste A aux 10 exécutions | Conforme | `ItineraireTest` |

### 2.3 Service le plus proche

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| F-25 | Restaurant depuis CC | La Bergerie : Les Marmottes → TSD → Edelweiss, 18,7 min | Identique (18,73 min) | Conforme | `ItineraireTest`, `VueTest` ; capture 05 |
| F-26 | Poste de secours depuis BG | Col des Crêtes : Clairière → Mélèzes → TC, 19,8 min | Identique | Conforme | `ItineraireTest` |
| F-27 | Sanitaires depuis PL | Front de neige : Mélèzes, 6,8 min | Identique | Conforme | `ItineraireTest` |

### 2.4 Parcours de glisse

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| F-30 | Nombre maximal de descentes | 60 min : 4 fois TK du Plan → Mélèzes ; 52 min | Identique (durée réelle 51,2 min) | Conforme | `ParcoursTest` ; capture 04 |
| F-31 | Durée respectée | 30 min : 2 descentes, 26 min | Identique | Conforme | `ParcoursTest` ; capture 04 |
| F-32 | Durée insuffisante (E18) | 10 min : aucun parcours ; durée minimale 13 min | Identique | Conforme | `ParcoursTest` ; capture 04 |
| F-33 | Objectif distance | Distance skiée maximale, vérifiée par une recherche exhaustive | **10 100 m** en 58 min : TK, puis 3 fois (TSD → Edelweiss → Clairière), puis Mélèzes. La recherche exhaustive (351 parcours examinés) donne la même valeur | Conforme | Valeur chiffrée ici pour la première fois (ERRATA B2). Un test ajouté vérifie aussi l'égalité programmation dynamique = recherche exhaustive sur 27 combinaisons (3 objectifs × 3 fins × 3 durées). `ParcoursTest` ; capture 04 |
| F-34 | Pistes variées | Aucune piste deux fois ; retour à FN ; gain comparé à l'optimum exhaustif, écart noté | Heuristique : **1 descente**, 28 min (TK → TSD → Bergerie → Clairière → Mélèzes). Optimum exhaustif (82 parcours examinés) : **2 descentes**, 40 min (TC → Les Marmottes, puis TSD → Edelweiss → Clairière → Mélèzes). **Écart : 1 descente** | Écart noté | Le parcours de l'heuristique est valide (aucune piste refaite, retour à FN, au plus 60 min). Il manque une descente parce que le choix glouton commence par le TK du Plan, au meilleur rapport, ce qui ferme la seule autre descente vers PL. Voir l'analyse critique. `ParcoursTest` ; capture 04 |
| F-35 | Fin libre | 20 min, fin libre : parcours valide, au plus 20 min | TK du Plan → Mélèzes, 13 min | Conforme | `ParcoursTest` ; capture 04 |

### 2.5 Gestion

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| F-40 | Authentification | gest.pistes / neige2026 : accès au menu de gestion | Accès accordé | Conforme | `ControleurTest` ; captures 06 et 07 |
| F-41 | Fermer une piste | Mélèzes fermée ; motif dans la fiche ; ligne ajoutée à l'état | Fermée, motif « enneigement insuffisant », ligne `ETAT;P_MELEZES;FERME;ENNEIGEMENT_INSUFFISANT;…` | Conforme | `ControleurTest` |
| F-42 | Fermer une remontée | TSD du Lac fermé ; analyse affichée avant confirmation | Analyse : secteur Crête du Lac inaccessible, CL et BG inaccessibles, débit 2 400 → 0 p/h ; puis fermé | Conforme | La perte de débit est un ajout (nouveau besoin du 25/11). `ControleurTest`, `VueTest` ; capture 06 |
| F-43 | Saisir une attente | FN → CC : 13 min au lieu de 9 | 9,0 min, puis 13,0 min (« dont 4 d'attente ») | Conforme | `ControleurTest` ; capture 06 |
| F-44 | Conserver l'état | Mélèzes toujours fermée après rechargement | Fermée, avec son motif | Conforme | `ControleurTest` |
| F-45 | Journal | Deux lignes horodatées avec gest.pistes | `ETAT;P_MELEZES;FERME;DAMAGE;2026-12-01T09:00;gest.pistes` et `ETAT;P_MELEZES;OUVERT;;2026-12-01T09:01;gest.pistes` | Conforme | Horloge fixée dans le test. `ControleurTest` ; capture 06 (menu 9) |
| F-46 | Infrastructure | Restaurant La Bergerie fermé : aucun restaurant ouvert (E19) | « Aucun service « restaurant » n'est ouvert actuellement », avec la liste des restaurants fermés | Conforme | `ControleurTest` ; capture 06 |
| F-50 | Accessibilité | Tout ouvert : tous accessibles avec retour ; 4 secteurs accessibles | Identique | Conforme | `AccessibiliteTest` |
| F-51 | Simulation de fermeture | TSD du Lac : CL et BG inaccessibles ; secteur Crête du Lac ; aucun point sans retour ; état réel inchangé | Identique | Conforme | `AccessibiliteTest` |
| F-52 | Alerte avant fermeture | Mélèzes : PL, CL et BG sans retour ; confirmation demandée | Alerte « !!! ALERTE : 3 point(s)… » ; « Confirmer EXPLICITEMENT » ; un refus ne ferme rien | Conforme | `AccessibiliteTest`, `VueTest` ; capture 06 |
| F-53 | Résultats par niveau | Débutant : tous accessibles, seul FN a un retour | Identique | Conforme | Faiblesse du jeu de test confirmée (ERRATA B5) : données non modifiées, voir l'analyse critique. `AccessibiliteTest` ; capture 06 |

## 3. Tests de robustesse (section 6)

| ID | Cas | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| R-01 | E01 | Message citant le chemin ; retour au choix du domaine | « ERREUR E01 - absent.txt : fichier absent ou illisible : <chemin> », puis la liste des domaines du dossier (EF-01, CU13 cas 3a) | Conforme | `ChargeurDomaineTest`, `VueTest` ; capture 09 |
| R-02 | E02 | Refusé ; ligne 14, altitude non numérique | « ligne 14 : altitude non numérique : « mille neuf cents » » | Conforme après correction | Première exécution : 12 erreurs au lieu d'une, car le point refusé faisait échouer en cascade (E04) toutes les lignes qui le citent. Corrigé : les identifiants refusés sont mémorisés et leurs références ne sont plus signalées. `ChargeurDomaineTest` ; capture 09 |
| R-03 | E03 | Refusé ; les deux lignes du point CC | « identifiant en double : point CC (lignes 13 et 50) » | Conforme | `ChargeurDomaineTest` ; capture 09 |
| R-04 | E04 | Refusé ; point XX inconnu, ligne 39 | « ligne 39 : point XX inconnu » | Conforme après correction | Même cause que R-02 (2 erreurs au lieu d'une : la piste du tronçon refusé était ensuite « sans tronçon ») ; même correction. Capture 09 |
| R-05 | E05 | Refusé ; longueur −1 400 m, ligne 37 | « ligne 37 : longueur nulle ou négative : -1 400 m » | Conforme après correction | Même cause et même correction que R-04. Capture 09 |
| R-06 | E06 | Refusé ; TK du Plan, gare amont 1 650 m plus basse que 1 900 m | Identique | Conforme | Capture 09 |
| R-07 | E07, E08 | Voir F-02 | Voir F-02 | Conforme | `ChargeurDomaineTest` |
| R-08 | E09 | R_FANTOME ignorée avec avertissement ; autres lignes appliquées | « ligne ignorée : élément inconnu du domaine : R_FANTOME » ; TSD du Lac fermé, attente du TC 4 min | Conforme | `DepotEtatTest` ; capture 09 |
| R-10 | E10 | « abc » puis « 99 » : message et nouvelle saisie, deux fois | « Saisie non numérique… », puis « Choix hors limites… » | Conforme | `VueTest` ; capture 01 |
| R-11 | E11 | « mele » : piste Mélèzes trouvée | « -> Piste Mélèzes (bleue) » | Conforme | `ControleurTest`, `VueTest` ; capture 03 |
| R-12 | E11 | « xyz » : aucune correspondance, nouvelle saisie | « Aucune correspondance pour « xyz ». Nouvelle saisie. » | Conforme | `ControleurTest`, `VueTest` ; capture 03 |
| R-13 | E12 | FN → FN : « Vous êtes déjà à destination » | Identique | Conforme | `ControleurTest` ; capture 03 |
| R-14 | E13 | 0, −5, 500 min : trois refus avec les bornes | Trois fois « Durées acceptées : de 1 à 480 min (8 h) » | Conforme | `ControleurTest`, `VueTest` ; capture 04 |
| R-15 | E14 | Étape Edelweiss et Edelweiss à éviter : conflit, retour aux critères | « Conflit : « Edelweiss » est à la fois une étape obligatoire et un élément à éviter », puis nouvelle saisie des critères | Conforme | `ControleurTest` ; capture 05 |
| R-16 | E15 | Chamois, Les Marmottes, TC fermés ; B2 : liste des trois éléments avec motif | « Aucun élément n'est ouvert au départ de Col des Crêtes », puis les 3 éléments avec leur motif | Conforme | `ControleurTest` |
| R-17 | E16 | TSD du Lac fermé, FN → BG : TSD du Lac cité | « La Bergerie est inaccessible à cause des fermetures » ; « TSD du Lac (remontée) : panne » | Conforme | `ItineraireTest`, `ControleurTest` ; capture 06 |
| R-18 | E17 | Snowboarder, F2 → Sommet sud : proposition « accepter les téléskis » | « accepter les téléskis (TK Sud) » | Conforme | `ItineraireTest`, `ControleurTest` |
| R-19 | E17 | Intermédiaire, Cuvette → front ouest : proposition « niveau supérieur » | « accepter un niveau supérieur : pistes noires (Le Mur) » | Conforme | `ItineraireTest`, `ControleurTest` |
| R-20 | E18 | Voir F-32 : 13 min | 13 min | Conforme | `ControleurTest` ; capture 04 |
| R-21 | E19 | Voir F-46 | Voir F-46 | Conforme | Cas voisin ajouté : un service désigné par son nom et fermé déclenche un avertissement, puis une recherche du même type. `ControleurTest` |
| R-22 | E20 | Voir F-20 | Piste A | Conforme | `ItineraireTest` |
| R-23 | E21 | Trois mots de passe faux : trois messages, retour au menu principal | 3 messages (« 2 essais restants », « 1 essai restant », « retour au menu principal ») | Conforme | `ControleurTest`, `VueTest` ; capture 06 |
| R-24 | E22 | Fermer TSD du Lac deux fois : « déjà fermé », état inchangé, pas de ligne de journal | « TSD du Lac : déjà fermé ; aucune modification. » ; motif et fichier inchangés | Conforme | Dans la console, un élément fermé ne propose plus que l'ouverture. Le cas est donc vérifié au niveau du contrôleur. `ControleurTest` |
| R-25 | E23 | Voir F-52 | Voir F-52 | Conforme | Capture 06 |
| R-26 | E24 | Voir F-51 : secteur Crête du Lac nommé | « Secteur Crête du Lac : inaccessible depuis le front de neige » | Conforme | `ControleurTest` ; capture 06 |
| R-27 | E25 | Fichier d'état en lecture seule : échec signalé, gardé en mémoire, enregistré à la modification suivante | « ÉCHEC de l'écriture du fichier d'état (accès refusé à …) : la modification est gardée en mémoire… » ; après remise des droits, la fermeture suivante écrit les deux lignes | Conforme | Test exécuté (non ignoré : la session n'est pas super-utilisateur). `ControleurTest` |
| R-28 | E26 | B1 FN → BG, puis fermeture du TSD ; premier résultat inchangé et daté ; nouvelle recherche en E16 | Premier itinéraire inchangé, avec son heure d'état ; nouvelle recherche : cause fermeture | Conforme | `ControleurTest` ; captures 03 puis 06 |
| R-29 | E27 | Voir F-03 | Voir F-03 | Conforme | Capture 08 |

## 4. Tests de capacité (section 7), rejoués sur `AnalyseurCapacite`

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| C-01 | Flot maximal et goulots | CC 1 800 (TC) ; PL 2 700 (TC + TK) ; CL et BG 2 400 (TSD) | Identique | Conforme | `CapaciteTest` ; capture 07 |
| C-02 | Criticité | TC et TSD limitent chacun 2 points sur 4 | TC 2, TSD 2, TK 1 | Conforme | `CapaciteTest` ; capture 07 |
| C-03 | Augmenter TK du Plan à 1 800 | PL 3 600 ; CL reste 2 400 | Identique | Conforme | `CapaciteTest` ; capture 07 |
| C-04 | Remplacer TSD du Lac (3 000) | CL 2 700 ; goulot TC + TK | Identique | Conforme | `CapaciteTest` ; capture 07 |
| C-05 | Doubler TSD du Lac | CL 2 700 ; même effet qu'une augmentation à 4 800 | CL 2 700 ; mêmes flots qu'à 4 800 pour les 4 points | Conforme | « À exécuter » au livrable 4 : exécuté (ERRATA B3). Le doublement ajoute un arc parallèle au réseau. `CapaciteTest` ; capture 07 |
| C-06 | Remontées parallèles | Sommet nord 3 600 p/h | 3 600 p/h | Conforme | `CapaciteTest` |
| C-07 | Point isolé | Refuge isolé 0 p/h | 0 p/h | Conforme | `CapaciteTest` |
| C-08 | Fermeture | TSD fermé : CL et BG 0 p/h | 0 p/h et 0 p/h | Conforme | « À exécuter » au livrable 4 : exécuté (ERRATA B3). `CapaciteTest` ; captures 06 et 07 |
| C-09 | Cohérence du théorème | Somme des débits de la coupe minimale = flot maximal | Vérifié sur 48 analyses (Les Arolles, cas limites, Méribel) | Conforme | `CapaciteTest` |

## 5. Tests de performance (section 8, ENF-06)

Les temps mesurés dépendent de la machine. Mesures du 13/12/2026 (environnement ci-dessus), lors de l'exécution de `00_mvn_test.txt`.

| ID | Objectif | Résultat attendu | Résultat obtenu | Verdict | Explication, preuve |
| --- | --- | --- | --- | --- | --- |
| P-01 | Itinéraires, domaine généré | 200 points, 400 tronçons, 100 itinéraires : moins d'une seconde chacun | 100 itinéraires trouvés ; moyenne 0,18 ms ; maximum 1,41 ms (premier appel compris) | Conforme | Domaine produit par `GenerateurDomaine` (ERRATA B4) : 200 points, 400 tronçons, 25 remontées, 431 arcs, graine fixe, fortement connexe. `PerformanceTest` |
| P-02 | Parcours, 240 min | Quelques secondes au plus | Programmation dynamique : 18 ms (descentes, gain 22), 14 ms (distance, 55 947 m), 13 ms (dénivelé, 12 763 m) ; heuristique « pistes variées » : 12 ms, 11 descentes en 236 min | Conforme | L'heuristique ne trouvait d'abord qu'une descente en 31 min sur ce domaine. Règle complétée (ERRATA A22). `PerformanceTest` |
| P-03 | Flot maximal, tous les points | Temps mesuré, comparé à O(n × m²) | 203 flots maximaux (198 points + 5 secteurs) en 53 ms. Réseau : n = 202 sommets, m = 433 arcs, soit n × m² ≈ 3,8 × 10⁷ par flot | Conforme | Le temps réel (environ 0,26 ms par flot) est très inférieur à ce que donnerait la borne. La borne O(n × m²) est un pire cas : O(n × m) augmentations de O(m) chacune. Ici, seuls les 25 arcs de remontée ont une capacité finie, ce qui limite en pratique le nombre de chemins augmentants. Ce nombre n'a pas été mesuré. `PerformanceTest` |
| P-04 | Domaine réel | meribel_chaudanne.txt : mêmes seuils que P-01 et P-02 | 41 points, 72 arcs ; 100 itinéraires, maximum 0,08 ms ; parcours de 240 min en 6 ms au plus ; heuristique : 3 descentes en 36 min (2 ms) | Conforme | Le livrable 4 attendait la fin de la saisie : le fichier est complet (ERRATA B1). La faiblesse de l'heuristique à Méribel est analysée dans le rapport. `PerformanceTest` |

## 6. Contrôles ajoutés hors livrable 4

| Contrôle | Résultat | Classe |
| --- | --- | --- |
| EXT-1 : front de Pareto CC → FN, expert | Chamois (rouge, 6,24 min) et Marmottes + Mélèzes (bleue, 8,14 min) ; le compromis change avec la pondération | `MulticritereTest` |
| EXT-1 : aucun itinéraire du front n'est dominé (Méribel, Saulire → Chaudanne) ; le plus rapide égale le Dijkstra durée | 5 itinéraires non dominés ; égalité vérifiée | `MulticritereTest` |
| Programmation dynamique = recherche exhaustive (27 combinaisons) | Égalité des gains | `ParcoursTest` |
| Générateur : même graine, même fichier ; graphe fortement connexe | Vérifié | `PerformanceTest` |
| Méribel : 41 points, 8 remontées, 26 pistes, 58 tronçons, un seul avertissement E07 | Vérifié | `ChargeurDomaineTest` |
| H07, H26, fichier d'état associé, comptes et vitesses | Vérifiés | `DepotEtatTest` |
| Étape désignée par une piste ; motifs par type d'élément ; capacité via le contrôleur ; scénarios du livrable 1 §6.2 à 6.4 rejoués dans la console ; fin des saisies sans exception | Vérifiés | `ControleurTest`, `VueTest` |
