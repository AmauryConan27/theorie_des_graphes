#!/usr/bin/env bash
# Rejoue les scénarios de rapport/captures/scenarios avec la vraie application et écrit les sorties console
# dans rapport/captures/. Chaque scénario travaille sur une copie de donnees/ : les fichiers d'état du dépôt ne
# sont jamais modifiés. Prérequis : mvn compile (classes dans target/classes).
set -u
RACINE="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
CLASSES="$RACINE/target/classes"
SORTIE="$RACINE/rapport/captures"
copie() {           # copie() <avec_etat:0|1> -> dossier temporaire contenant donnees/
  local d; d="$(mktemp -d)"; mkdir "$d/donnees"
  cp "$RACINE"/donnees/*.txt "$d/donnees/"; cp -r "$RACINE/donnees/erreurs" "$d/donnees/"
  [ "$1" = 1 ] || rm -f "$d/donnees/etat_les_arolles.txt"
  echo "$d"
}
jouer() {           # jouer <scenario> <avec_etat> <domaine>
  local d; d="$(copie "$2")"
  ( cd "$d" && "$JAVA" -cp "$CLASSES" snowride.Main "$3" --echo < "$RACINE/rapport/captures/scenarios/$1.txt" ) \
    > "$SORTIE/$1.txt" 2>&1
  rm -rf "$d"
}
jouer 01_saisies_invalides 0 donnees/les_arolles.txt
jouer 02_consultation_etat_fichier 1 donnees/les_arolles.txt
jouer 03_borne_B1_itineraires 0 donnees/les_arolles.txt
jouer 04_borne_B1_parcours 0 donnees/les_arolles.txt
jouer 05_borne_B2_service_profil_ext1 0 donnees/les_arolles.txt
jouer 06_gestion_puis_borne 0 donnees/les_arolles.txt
jouer 07_capacite 0 donnees/les_arolles.txt
jouer 08_changer_domaine 0 donnees/les_arolles.txt
# Chargements (R-01 à R-08, F-01, F-02, P-04) : menu principal puis quitter
d="$(copie 0)"
{
  for f in les_arolles.txt cas_limites.txt meribel_chaudanne.txt grand_domaine.txt; do
    echo "\$ java snowride.Main donnees/$f"
    ( cd "$d" && echo 0 | "$JAVA" -cp "$CLASSES" snowride.Main "donnees/$f" ) 2>&1 | grep -v -e '^  [120]\. ' -e '^=== SnowRide' -e '^Votre choix' -e '^$'
    echo
  done
  for f in $(cd "$d/donnees" && ls erreurs/*.txt | grep -v E09); do
    echo "\$ java snowride.Main donnees/$f      (puis 0 : quitter)"
    ( cd "$d" && printf '0\n' | "$JAVA" -cp "$CLASSES" snowride.Main "donnees/$f" ) 2>&1
    echo
  done
  echo "\$ java snowride.Main donnees/absent.txt --echo      (R-01 ; puis choix 4 dans la liste, puis 0)"
  ( cd "$d" && printf '4\n0\n' | "$JAVA" -cp "$CLASSES" snowride.Main donnees/absent.txt --echo ) 2>&1
  echo
  cp "$d/donnees/erreurs/err_E09_etat_element_inconnu.txt" "$d/donnees/etat_les_arolles.txt"
  echo "\$ cp donnees/erreurs/err_E09_etat_element_inconnu.txt donnees/etat_les_arolles.txt"
  echo "\$ java snowride.Main donnees/les_arolles.txt   (puis borne B1, remontées, toutes)"
  ( cd "$d" && printf '1\n1\n1\n3\no\n0\n0\n0\n' | "$JAVA" -cp "$CLASSES" snowride.Main donnees/les_arolles.txt --echo ) 2>&1
} > "$SORTIE/09_chargements.txt"
rm -rf "$d"
echo "Captures écrites dans $SORTIE"
