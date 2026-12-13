# Méribel, secteur Chaudanne, Saulire, Tougnète : données et sources

Ce document accompagne `donnees/meribel_chaudanne.txt` (relevé du 13/12/2026). Il dit d'où vient chaque valeur, ce qui est sûr, ce qui est estimé, et ce qui corrige le Google Doc de saisie ou le livrable 3.

## 1. En bref

- **Le fichier est complet et chargeable** : 41 points, 8 remontées, 26 pistes et 58 tronçons. Il respecte le format du livrable 3, section 3.1.
- **Contrôles** (mêmes règles que le chargeur, E02 à E08) : aucune erreur. Un seul avertissement E07 : un faux plat de 1 m sur la Biche, juste avant la gare intermédiaire de Saulire Express. C'est un vrai raccord vers la gare, et non une erreur de saisie.
- Chaque point est atteignable depuis la Chaudanne, et la Chaudanne est atteignable depuis chaque point (pas d'avertissement E08).
- Quelques itinéraires calculés (vitesse fictive de 25 km/h sur les pistes, durées de montée réelles) :

| Trajet | Résultat |
| --- | --- |
| Chaudanne → Saulire | Saulire Express 1 puis 2, 10,3 min |
| Saulire → Chaudanne | Couloir Tournier, Chamois, Rhodos, Bourbon, Tara, Doron, 10,8 min |
| Tougnète → Chaudanne | Combe de Tougnète, Perdrix, Lièvre, 9,0 min |
| Chaudanne → Tougnète | Tougnète 1 puis 2, 10,1 min |

## 2. Méthode

1. **Tracés des pistes** : données OpenStreetMap (API officielle, zone 45,37–45,43 N, 6,53–6,65 E), lues le 13/12/2026. On garde les pistes de descente nommées (pas les zones de piste, pas le hors-piste) entièrement comprises dans le secteur.
2. **Points du graphe** :
   - chaque gare des 8 remontées ;
   - chaque nœud OSM partagé par deux pistes (croisement) ;
   - chaque extrémité de piste.

   Deux points à moins de 30 m l'un de l'autre sont fusionnés, et une piste qui passe à moins de 60 m d'une gare y est rattachée. Les points de simple passage (une piste qui continue sans croiser) sont supprimés.
3. **Élagage** : on ne garde que les points atteignables depuis la Chaudanne et d'où l'on peut y revenir. Cela retire les pistes qui partent vers Mottaret, Courchevel ou le Roc de Fer (voir section 6).
4. **Altitudes** :
   - gares : fiches techniques ;
   - croisements : modèle numérique de terrain EU-DEM 25 m (service opentopodata.org). La précision est de l'ordre de 10 à 20 m, et un peu moins bonne sur les crêtes.
5. **Longueur d'un tronçon** : longueur du tracé OSM, corrigée de la pente (√(horizontale² + dénivelé²)) et arrondie à 10 m. OSM donne des longueurs horizontales. La correction est vérifiée sur Saulire Express 2 : 1 846 m à plat dans OSM donnent 1 948 m avec la pente, exactement la longueur de la fiche technique.
6. **Niveau des pistes** : celui d'OSM (novice = verte, easy = bleue, intermediate = rouge, advanced = noire). Quand une piste a plusieurs tracés de niveaux différents, on prend le niveau le plus fréquent.

**Licence** : les données OpenStreetMap sont sous licence ODbL. Le rapport doit citer « © contributeurs OpenStreetMap » dans les références.

## 3. Remontées

| Id | Remontée | Gares | Longueur (m) | Durée (min) | Débit (p/h) | Descente | Sources |
| --- | --- | --- | --- | --- | --- | --- | --- |
| R_SE1 | Saulire Express 1 (TC8) | CHAUDANNE → SE_INTER | 1 748 | 4,9 | 2 800 | O | lift-world (débit maximal 2 800, trajet 4,87 min) |
| R_SE2 | Saulire Express 2 (TC8) | SE_INTER → SAULIRE | 1 948 | 5,4 | 2 800 | O | lift-world (longueur) ; débit « prévu » de 2 800 (forum remontees-mecaniques.net) ; durée OSM |
| R_RHODOS1 | Rhodos 1 (TC12) | CHAUDANNE → ROND_POINT | 666 | 2,5 | 2 025 | O | débit : remontees-mecaniques.net ; longueur : OSM corrigée de la pente ; durée : 5 min 38 réparties au prorata des longueurs |
| R_RHODOS2 | Rhodos 2 (TC12) | ROND_POINT → RHODOS_HAUT | 854 | 3,2 | 2 025 | O | idem |
| R_ADRET | Adret (TSD6) | ADRET_BAS → ADRET_HAUT | 2 027 | 6,8 | 2 400 | N | remontees-mecaniques.net (fiche de 2008) |
| R_TOUGNETE1 | Tougnète 1 (TC) | CHAUDANNE → TOUGNETE_INTER | 1 637 | 5,4 | 1 500 | O | débit et durée : lift-world ; longueur : OSM corrigée de la pente |
| R_TOUGNETE2 | Tougnète 2 (TSD6B) | TOUGNETE_INTER → TOUGNETE | 1 549 | 4,7 | 3 000 | N | remontees-mecaniques.net |
| R_LEGENDS | Legends (TSD6B) | CHAUDANNE → LEGENDS_HAUT | 1 650 | 4,6 | 3 600 | O | remontees-mecaniques.net (1 200 p/h à la descente) |

**Durées** : ce sont les temps de trajet des fiches techniques. Le plan piétons des 3 Vallées, utilisé dans le Google Doc, donne des temps plus longs (6 min 40 pour Saulire Express 1 contre 4 min 52 sur la fiche) : il compte sans doute l'embarquement. Une seule source a été gardée pour toutes les remontées, afin que les durées restent comparables.

## 4. Points

Les gares :

| Id | Nom | Altitude (m) | Source |
| --- | --- | --- | --- |
| CHAUDANNE | La Chaudanne (front de neige) | 1 445 | gares entre 1 435 et 1 448 m (fiches) |
| ROND_POINT | Rond-Point des pistes, gare intermédiaire des Rhodos | 1 697 | **EU-DEM, aucune fiche** |
| RHODOS_HAUT | Sommet des Rhodos | 1 912 | remontees-mecaniques.net |
| ADRET_BAS | Départ de l'Adret | 1 584 | remontees-mecaniques.net |
| ADRET_HAUT | Sommet de l'Adret | 2 190 | 1 584 + 606 m de dénivelé (fiche) |
| SE_INTER | Gare intermédiaire Saulire Express | 2 077 | lift-world |
| SAULIRE | Saulire, gare d'arrivée de Saulire Express 2 | 2 701 | lift-world (le sommet est à 2 738 m) |
| TOUGNETE_INTER | Arrivée de Tougnète 1, départ de Tougnète 2 | 1 919 | lift-world (le départ de Tougnète 2 est à 1 909 m, à 60 m de là) |
| TOUGNETE | Tougnète, gare d'arrivée de Tougnète 2 | 2 400 | remontees-mecaniques.net |
| LEGENDS_HAUT | Sommet de Legends | 2 017 | livrable 3 (la fiche actuelle donne 2 019 m) |

Les 31 autres points sont des croisements, nommés d'après les pistes qui s'y rejoignent (par exemple `X_BICHE_CHAMOIS`). Leur altitude vient d'EU-DEM. Les noms `X_BOURBON`, `X_BOURBON_2` et `X_BOURBON_3` désignent des embranchements de la Bourbon, qui a plusieurs variantes sur la carte.

**Secteurs** : CHAUDANNE (le front de neige), SAULIRE (tout ce qui est à l'est de la Chaudanne) et TOUGNETE (tout ce qui est à l'ouest).

## 5. Pistes du fichier

| Piste | Niveau | Type | Départ | Arrivée | Tronçons | Longueur totale (m) |
| --- | --- | --- | --- | --- | --- | --- |
| Biche | bleue | damée | X_BICHE_MARCASSIN | SE_INTER, X_BICHE_MARMOTTE | 8 | 2 590 |
| Blaireau | rouge | damée | X_BLAIREAU_FAON | X_BLAIREAU_BUMPY_RUN_GRIVE | 1 | 1 280 |
| Blanchot | verte | damée | SE_INTER | X_BLANCHOT_GEAI_2 | 4 | 950 |
| Bosses | noire | bosses | X_BOSSES_ETERLOU | X_BOSSES_LIEVRE | 1 | 980 |
| Bourbon | bleue | damée | X_BOURBON_RHODOS | CHAUDANNE | 9 | 1 570 |
| Bumpy Run | bleue | bosses | X_BUMPY_RUN_SPEEDY_RUN | X_BLAIREAU_BUMPY_RUN_GRIVE | 1 | 450 |
| Chamois | rouge | damée | X_BICHE_CHAMOIS | X_CHAMOIS_RHODOS | 3 | 2 560 |
| Chardonneret | bleue | damée | X_CHARDONNERET_MAUDUIT | X_BICHE_CHARDONNERET_LIAISON_DE_L_ADRET | 1 | 430 |
| Combe de la Saulire | rouge | damée | SAULIRE | X_COMBE_DE_LA_SAULIRE_CREUX | 1 | 230 |
| Combe de Tougnète | rouge | damée | TOUGNETE | TOUGNETE_INTER | 1 | 1 680 |
| Couloir Tournier | noire | damée | SAULIRE | X_CHAMOIS_COULOIR_TOURNIER | 1 | 720 |
| Creux | bleue | damée | X_COMBE_DE_LA_SAULIRE_CREUX | X_CREUX_MARCASSIN | 1 | 410 |
| Doron | bleue | damée | X_BOURBON_DORON | CHAUDANNE | 1 | 340 |
| Éterlou | rouge | damée | LEGENDS_HAUT | X_LIEVRE_ETERLOU | 2 | 1 110 |
| Faon | bleue | damée | TOUGNETE | TOUGNETE_INTER | 2 | 2 180 |
| Geai | bleue | damée | X_BLANCHOT_GEAI | RHODOS_HAUT | 2 | 340 |
| Grive | bleue | damée | LEGENDS_HAUT | TOUGNETE_INTER | 3 | 720 |
| Liaison de l'Adret | rouge | liaison | ADRET_HAUT | X_BICHE_CHARDONNERET_LIAISON_DE_L_ADRET | 1 | 370 |
| Lièvre | bleue | damée | X_LIEVRE_PERDRIX | CHAUDANNE | 3 | 1 920 |
| Marcassin | rouge | damée | X_CREUX_MARCASSIN | X_BICHE_MARCASSIN | 1 | 210 |
| Marmotte | bleue | damée | X_BICHE_MARMOTTE | X_MARMOTTE_RHODOS | 2 | 900 |
| Mauduit | rouge | damée | X_BICHE_MAUDUIT | CHAUDANNE | 2 | 3 670 |
| Perdrix | verte | damée | TOUGNETE_INTER | X_LIEVRE_PERDRIX | 1 | 150 |
| Rhodos | verte | damée | RHODOS_HAUT | X_BOURBON_RHODOS | 4 | 1 330 |
| Speedy Run | bleue | damée | X_GRIVE_SPEEDY_RUN | X_BUMPY_RUN_SPEEDY_RUN | 1 | 80 |
| Tara | bleue | damée | ADRET_BAS | X_BOURBON_TARA | 1 | 260 |

Seule la partie de chaque piste comprise dans le secteur est saisie. Par exemple, la Perdrix continue vers Mottaret, mais seuls ses 150 premiers mètres, qui mènent au départ de la Lièvre, sont dans le fichier.

## 6. Pistes du Google Doc absentes du fichier

| Piste | Raison |
| --- | --- |
| Plamotte, Hulotte, Dahu | Aucune piste de ce nom dans OSM sur le secteur. Ces noms ont sans doute été mal lus sur la capture floue. À chercher sur le plan officiel ; sinon, à abandonner. |
| Stade | « Stade » est un téléski. La piste voisine s'appelle « Stade de compétition », et elle part du côté du Roc de Fer, hors du secteur. |
| Forêt | Elle part de l'Altiport, hors du secteur. Seuls 12 m de tracé tombaient dans la zone. |
| Truite | Elle vient de Mottaret (Pas du Lac), une remontée hors du secteur. |
| Gélinotte | Elle part du Roc de Fer et des Caves, hors du secteur. |
| Renard, haut de Geai | Leur départ commun (vers 2 300 m) n'est relié à aucune piste dans OSM, seulement à une zone de piste. Le bas de Geai est gardé. |
| Escargot | Elle part du sommet de Legends vers les Caves et Cherferie, hors du secteur. |

## 7. Ce qui est estimé, et à vérifier si vous avez cinq minutes

1. **Le haut de la Faon** : dans OSM, son tracé commence à 318 m de la gare de Tougnète, sans tracé qui l'y relie. On a ajouté un raccord de 318 m, inclus dans son premier tronçon (620 m). C'est à vérifier sur le plan : est-ce bien la Faon qu'on prend au sommet de Tougnète ?
2. **Le départ de Blaireau** a été rattaché à la Faon, à 38 m de son tracé.
3. **La Liaison de l'Adret** (370 m) entre le sommet de l'Adret et la Biche reprend deux tracés OSM sans nom, classés rouge et bleue. Elle est notée rouge par prudence.
4. **L'altitude du Rond-Point** (1 697 m) vient du modèle de terrain, sans fiche technique.
5. **Les débits** : celui de Saulire Express 2 est le débit « prévu » à la construction. Pour les Rhodos, on a gardé les 2 025 p/h du livrable 3, alors qu'OSM indique 2 400.
6. **Les niveaux** viennent d'OSM. Le plan officiel peut différer : par exemple, Legends classe Escargot en bleue alors qu'OSM la note verte (elle n'est de toute façon pas dans le fichier).

## 8. Corrections à ajouter à ERRATA.md

| # | Où | Ancienne valeur | Valeur corrigée | Source |
| --- | --- | --- | --- | --- |
| A7 | Google Doc, point ROND_POINT | environ 1 590 m | 1 697 m | EU-DEM |
| A8 | Google Doc, remontée Adret | part du Rond-Point | part de ADRET_BAS (1 584 m), à environ 400 m du Rond-Point | OSM, remontees-mecaniques.net |
| A9 | Livrable 3, §4.1, Legends | 1 558 m | 1 650 m (longueur développée) | remontees-mecaniques.net, confirmé par OSM avec la pente |
| A10 | Google Doc, Tougnète 2 | débit 3 300 p/h | 3 000 p/h en service (3 300 = débit dimensionné) | remontees-mecaniques.net |
| A11 | Google Doc, point TOUGNETE | 2 437 m (plan) | 2 400 m pour la gare d'arrivée | remontees-mecaniques.net (même problème que A1) |
| A12 | Google Doc, durées de montée | plan piétons des 3 Vallées | temps de trajet des fiches techniques, pour toutes les remontées | voir section 3 |
| A13 | Google Doc, liste des pistes | Plamotte, Hulotte, Dahu, Stade | introuvables ou hors secteur | voir section 6 |

## 9. Sources

- Données OpenStreetMap, © contributeurs OpenStreetMap, licence ODbL : api.openstreetmap.org, lues le 13/12/2026.
- Altitudes : EU-DEM 25 m, via opentopodata.org.
- Saulire Express 1 : lift-world.info/fr/lifts/16006/datas.htm.
- Saulire Express 2 : lift-world.info/fr/lifts/15533/datas.htm ; forum remontees-mecaniques.net, sujet « Construction TCD8 Saulire Express 2 (2011) ».
- Rhodos : remontees-mecaniques.net/bdd/reportage-2133.html.
- Adret : remontees-mecaniques.net/bdd/reportage-1867.html.
- Tougnète 1 : lift-world.info/fr/lifts/13619.
- Tougnète 2 : remontees-mecaniques.net/bdd/reportage-2150.html.
- Legends : remontees-mecaniques.net/bdd/reportage-tsd6b-legends-poma-7036.html.
- Plan piétons des 3 Vallées 2025-26 (durées, comparaison) : ski.valthorens.com.
