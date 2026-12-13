# Coquilles et points ouverts connus au 13/12

Les livrables 1 à 4 sont déposés : on ne les modifie pas. Chaque correction ci-dessous est faite dans le code, les données ou le rapport final, puis listée dans une section « Corrections depuis les livrables » du rapport.

## A. À corriger

| # | Où | Problème | Correction attendue |
| --- | --- | --- | --- |
| A1 | Livrable 3, section 4.1 | L'altitude de la Saulire apparaît avec trois valeurs : 2 738 m (source seemeribel), 2 740 m (plan des pistes), 2 701 m (gare d'arrivée de Saulire Express 2) | Distinguer sommet et gare : le point du graphe est la gare d'arrivée, 2 701 m ; citer 2 738 m seulement comme altitude du sommet |
| A2 | Livrable 3, section 5, diagramme des paquetages | La liste du paquetage modele oublie AnalyseCapacite et ScenarioAmelioration (citées en section 6.2) | Les créer dans le code et les mentionner dans le rapport |
| A3 | Google Doc de saisie de Méribel | La phrase « Trois pistes sont déjà décrites par une source » est fausse : il y en a cinq (Mauduit, Rhodos, Forêt, Grive, Lièvre) | À corriger dans le Google Doc (l'équipe) ; sans effet sur le code |
| A4 | Noms des pistes de Méribel | Les noms Blanchot, Plamotte, Geai, Renard, Chamois, Hulotte, Doron, Truite, Dahu, Faon, Blaireau, Gélinotte, Stade ont été lus sur une capture en basse résolution (`donnees/plan_meribel_capture.png`) | Vérifier chaque nom et son orthographe sur la capture ; ne garder dans le fichier que les noms lisibles avec certitude ; signaler les autres comme « à confirmer » |
| A5 | Nom du domaine réel | Le livrable 3 parle de « Méribel » ; le fichier prévu s'appelle `meribel_chaudanne.txt` | Dans le fichier : `DOMAINE;Méribel – secteur Chaudanne, Saulire, Tougnète`. Orthographe : Tougnète (pas « Tougète »), Chaudanne, Saulire |
| A6 | Livrable 1 dans `livrables/` | C'est la version d'origine d'où viennent les identifiants ; la version déposée par l'équipe a pu être raccourcie | Si un identifiant diffère, la version déposée fait foi ; demander à l'utilisateur en cas de doute |
| A7 | Google Doc, point ROND_POINT | Altitude « environ 1 590 m » | 1 697 m (EU-DEM), voir `donnees/Meribel_donnees_et_sources.md` §8 |
| A8 | Google Doc, remontée Adret | « part du Rond-Point » | Part de ADRET_BAS (1 584 m), à environ 400 m du Rond-Point |
| A9 | Livrable 3, §4.1, Legends | Longueur 1 558 m | 1 650 m (longueur développée, remontees-mecaniques.net, confirmée par OSM avec la pente) |
| A10 | Google Doc, Tougnète 2 | Débit 3 300 p/h | 3 000 p/h en service (3 300 = débit dimensionné) |
| A11 | Google Doc, point TOUGNETE | 2 437 m (sommet, plan) | 2 400 m pour la gare d'arrivée (même problème que A1) |
| A12 | Google Doc, durées de montée | Plan piétons des 3 Vallées | Temps de trajet des fiches techniques pour toutes les remontées |
| A13 | Google Doc, liste des pistes | Plamotte, Hulotte, Dahu, Stade | Introuvables ou hors secteur (règle aussi A4 : ces noms ne sont pas dans le fichier) |
| A14 | Livrable 3, §6.2 et §3.1 | `RemonteeMecanique` reçoit `debitDescente`, mais le format REMONTEE n'a qu'un champ débit | Format inchangé : `debitDescente` vaut 0 (non renseigné) ; la capacité n'utilise que les montées (L3 §6.2 : « un arc par trajet de montée ») |
| A15 | Livrable 3, §5, diagramme des paquetages | Le paquetage modele oublie aussi `Itineraire`, `SessionBorne`, `Recherche` et ses trois sous-classes, `AnalyseAccessibilite`, `ResultatPoint`, `ResultatSecteur`, `SimulationFermeture` (livrable 2, vues 2 et 3) | Classes créées dans `snowride.modele` sous les noms du livrable 2. Classes ajoutées hors livrables, sans renommer les autres : `ChargementRefuse` (persistance), `CalculateurMulticritere` (algo, EXT-1), `Contexte`, `Reponse`, `Designation`, `ImpactFermeture` (controleur : chargement d'un domaine complet pour E27, résultat d'une recherche avec sa cause d'échec, désignation par le nom pour EF-11, analyse avant fermeture) |
| A16 | Livrable 3, §5.1, `GenerateurParcours.optimal(s, duree, objectif)` | Pas de paramètre pour la fin du parcours, alors qu'EF-19 (retour, point imposé, libre) est P1/P2 | Signature du livrable gardée, plus une surcharge qui reçoit la fin et le point d'arrivée |
| A17 | Livrable 4, §6 | Les identifiants passent de R-08 à R-10 (pas de R-09) ; de même F-09, F-21 à F-24, F-28, F-29, F-36 à F-39, F-47 à F-49 n'existent pas | Aucune renumérotation ; le total de 95 tests est juste |
| A18 | Livrable 3, §3.1, champ `duree_montee_min` | Type non précisé ; les exemples sont entiers, `meribel_chaudanne.txt` utilise des décimales (4.9) | Le chargeur accepte un nombre décimal strictement positif (point ou virgule) |
| A19 | `donnees/cas_limites.txt`, commentaire | « Seule sortie de la cuvette : une noire » : faux, le tronçon 2 de Nord (bleue) sort aussi de la Cuvette vers F1 | Données inchangées ; R-19 reste juste car il vise le front ouest F2, joignable seulement par Le Mur |
| A20 | Livrable 2, vue 1 (« tronçons ordonnés ») | Dans `meribel_chaudanne.txt`, Biche et Bourbon ont des embranchements (deux tronçons partent du même point) | Accepté : chaque tronçon reste un arc ; la fiche de la piste affiche le départ du premier tronçon et l'arrivée du dernier |
| A21 | Livrable 3, §2.3 (« Gain : 1 par trajet de remontée ») et livrable 2, §6 (« nombre de suites de tronçons séparées par une remontée ») | Les deux définitions du nombre de descentes diffèrent : TK du Plan puis TSD du Lac puis une seule descente compte 2 selon le L3 et 1 selon le L2 | Définition du L2 (celle de l'exigence EF-18) ; l'état de la programmation dynamique porte un indicateur « en descente » à 2 valeurs, la complexité reste O(D × m). Les trajets de descente en remontée ne sont pas utilisés dans un parcours. Sans effet sur F-30 à F-32 (boucles TK du Plan + Mélèzes) |
| A22 | Livrable 3, §2.4, heuristique « pistes variées » | La règle « liaison de meilleur rapport gain/durée » donne un rapport nul à toute remontée : dès qu'aucune piste libre n'est à un pas, la recherche s'arrête. Mesuré sur le grand domaine : 1 descente en 31 min sur 240 | Règle complétée pour le seul cas du rapport nul : plus court chemin vers la piste libre la plus proche qui laisse le temps de revenir. Grand domaine : 11 descentes en 236 min. Les Arolles (F-34) : inchangé, 1 descente contre 2 pour l'optimum |

## B. Points ouverts à traiter honnêtement

| # | Point | Ce qu'il faut faire |
| --- | --- | --- |
| B1 | Méribel : tracé des pistes, croisements et longueurs non relevés ; débits de Saulire Express 1 et 2 et de l'Adret inconnus ; altitude du Rond-Point estimée (~1 590 m) ; découpage Rhodos 1 / Rhodos 2 inconnu | Écrire `meribel_chaudanne.txt` avec ce qui est sourcé (points et remontées, voir livrable 3 section 4.1). **Ne pas inventer** de tracé ni de débit : les pistes ne sont ajoutées que si l'équipe fournit le relevé ; sinon le rapport dit que le jeu Méribel est partiel et ne sert qu'à la capacité des remontées |
| B2 | Tests F-33 et F-34 (livrable 4) : résultat attendu non chiffré, « vérifié par recherche exhaustive » | Écrire la recherche exhaustive sur Les Arolles, calculer la valeur, puis comparer |
| B3 | Tests C-05 (doubler une remontée) et C-08 (fermeture) non exécutés | Les exécuter avec AnalyseurCapacite |
| B4 | Tests P-01 à P-03 : générateur de grand domaine non écrit | Écrire un générateur (200 points, 400 tronçons, connexe, graine fixe pour la reproductibilité) |
| B5 | Les Arolles : un débutant ne peut revenir au front de neige depuis aucun point (test F-53) | Ne pas modifier les données (d'autres tests en dépendent) ; le signaler dans l'analyse critique comme défaut du jeu de test |
| B6 | Extension obligatoire | Le livrable 3 prévoit EXT-1, la recherche multicritère (Hadrien), « si le temps le permet » ; la capacité (L17) peut aussi être présentée comme fonctionnalité supplémentaire. Faire au moins EXT-1 ou dire clairement laquelle compte comme extension |
