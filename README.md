# Écran familial

Application Android plein écran qui transforme un téléphone posé en paysage (format ~20:9)
en écran d'informations familial : heure, date, agenda du jour, anniversaires, alerte pluie,
trains au départ de Golfe-Juan, température de la mer, post-it et verset du jour.

Toutes les données affichées sont réelles, sans aucune clé d'API : agendas du téléphone,
Open-Meteo (météo, pluie, mer), open data SNCF (trains), Bible Segond 1910 embarquée.

## Stack

Kotlin · Jetpack Compose (Material 3) · une seule Activity · MVVM (ViewModel + StateFlow) ·
coroutines · injection manuelle (`AppContainer`). minSdk 26.

## Installation

1. Ouvrir le dossier dans Android Studio (ou utiliser `./gradlew` avec le JDK d'Android Studio).
2. `local.properties` (jamais commité) ne contient que `sdk.dir=/chemin/vers/Android/sdk`
   (Android Studio le crée tout seul). Aucune clé d'API n'est nécessaire.
3. Construire l'APK : `./gradlew assembleRelease`
   (signé avec la clé de debug, pour une installation hors Play Store).
4. Installer : `adb install -r app/build/outputs/apk/release/app-release.apk`

Tests unitaires : `./gradlew testDebugUnitTest`

## Mise en place sur le téléphone (kiosque)

1. Au premier lancement, accepter **« Autoriser en arrière-plan »** (exemption d'optimisation
   de batterie).
   Accepter aussi **« Superposition aux autres applis »** (demandée une seule fois) : sans elle,
   Android peut refuser que l'écran revienne devant une autre fenêtre.
2. **Définir l'app comme application d'accueil** : Paramètres › Applications ›
   Applications par défaut › Application d'accueil › *Écran familial*.
   C'est ce qui garantit le redémarrage automatique : depuis Android 10, une app ne peut
   pas s'ouvrir seule au boot, mais l'écran d'accueil, si.
   Par adb : `adb shell cmd role add-role-holder android.app.role.HOME com.ivantorbey.ecran 0`
3. Sans verrouillage (Paramètres › Écran de verrouillage › Aucun) l'écran s'affiche
   directement ; sinon l'app s'affiche quand même par-dessus l'écran de verrouillage.
4. Pour revenir au lanceur Samsung : remettre *One UI Home* comme application d'accueil.

Comportement :
- écran toujours allumé, barres système masquées (un glissement depuis le bord les fait
  réapparaître brièvement), orientation paysage, bouton retour sans effet ;
- **rallumage automatique** : si le téléphone est verrouillé ou mis en veille (heures bloquées par
  Family Link, bouton marche/arrêt), l'écran se rallume sur le tableau de bord après environ une
  seconde. Au-delà de 3 fois en une minute, l'app attend une minute avant de réessayer. Le
  téléphone reste verrouillé, et l'app doit être toujours autorisée dans Family Link ;
- démarrage au boot et après mise à jour de l'APK (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`) ;
- **hors ligne** : météo, mer, horaires de trains et post-it sont gardés sur le téléphone ;
  après une coupure ou un redémarrage sans réseau, les dernières données restent affichées
  avec un indicateur discret « hors ligne » en bas à droite ;
- **batterie du téléphone** en bas à droite (pourcentage et petite pile) : gris en temps
  normal, vert en charge, rouge à 20 % ou moins hors charge ; masquée la nuit ;
- **mode nuit** de 23:00 à 06:30 (réglable dans les réglages) : fond noir,
  heure seule en gris très sombre, luminosité minimale, position décalée toutes les 10 min
  contre le marquage OLED, retour automatique au mode jour.

## Organisation du code

```
app/src/main/java/com/ivantorbey/ecran/
├── AppContainer.kt, EcranApp.kt   injection manuelle
├── MainActivity.kt
├── kiosk/                         fenêtre kiosque, démarrage au boot
├── data/                          dépôts : réglages, agenda, météo, mer, trains (GTFS / GTFS-RT),
│                                  verset, post-it, mode test, cache hors ligne
├── domain/                        modèles + logique pure testée (agenda, pluie, trains, nuit,
│                                  verset, post-it, formats FR)
└── ui/
    ├── dashboard/                 écran principal, composants, animation de pluie, aperçus
    ├── settings/                  écran de réglages (appui long 3 s sur l'heure)
    ├── icons/                     icônes en traits fins
    └── theme/                     couleurs, polices
```

## Réglages

Appui long de **3 secondes sur l'heure** (de jour comme de nuit) :
- **Post-it familial** : saisir un message (80 caractères max.), « Afficher » ou « Effacer »,
  durée d'affichage (12 h, 24 h, 48 h, 7 jours ; 24 h par défaut), « Message de test ».
  Un seul message à la fois : en écrire un nouveau remplace l'ancien.
- **Post-it à distance, par Google Agenda** : créer un agenda nommé « Post-it » (partagé avec la
  famille si besoin). Un événement de cet agenda devient le post-it **à son heure de début** (minuit
  pour un événement « toute la journée ») et reste affiché pendant la durée choisie ci-dessus ; son
  **titre** est le message. Supprimer l'événement efface le post-it. Si un message a aussi été
  saisi sur l'écran, c'est le plus récent qui s'affiche.
- **Météo** : chercher une ville (partout dans le monde) et la toucher pour afficher sa météo.
  La température, le ciel et l'alerte pluie suivent la ville choisie, dont le nom s'affiche à côté
  des minimales / maximales ; la mer et les trains restent à Golfe-Juan. Les heures de pluie sont
  toujours données à l'heure française.
- **Agendas** Famille, Anniversaires et Post-it (cases à cocher ; l'agenda Post-it n'apparaît pas
  dans « Aujourd'hui »).
- **Écran** : heures du mode nuit, couleur d'accent (6 teintes, orange par défaut), affichage
  ou non du verset, de la température de la mer et du post-it.
- **Tests** : « Tester la pluie » et « Tester un anniversaire » affichent des données fictives
  pendant 5 minutes (pastille, ligne d'agenda, animation de gouttes).
- Version de l'app (en haut à droite ; le numéro = nombre de commits).

Le post-it saisi sur l'écran est stocké localement (`PostItRepository`) : une petite page web
pourra plus tard écrire au même endroit.

## Sources de données

| Bloc | Source | Rafraîchissement |
|------|--------|------------------|
| Agenda, anniversaires | Agendas du téléphone (CalendarContract, permission « Agenda ») | à chaque modification + toutes les 5 min |
| Trains Golfe-Juan | Open data SNCF : horaires GTFS + temps réel GTFS-RT ([transport.data.gouv.fr](https://transport.data.gouv.fr/datasets/horaires-sncf)), sans clé | horaires : vérifiés toutes les 6 h ; temps réel : toutes les 6 min, de 6 h à 23 h |
| Température de la mer | [Open-Meteo Marine](https://open-meteo.com/en/docs/marine-weather-api) (sans clé), case marine la plus proche (baie de Golfe-Juan) | 4 h (nouvel essai 30 min après un échec) ; masquée si indisponible |
| Météo du jour, pluie | [Open-Meteo](https://open-meteo.com) (sans clé), Golfe-Juan (43.57 N / 7.07 E) ou la ville choisie | 30 min (nouvel essai 5 min après un échec) |
| Recherche de ville | [Open-Meteo Geocoding](https://open-meteo.com/en/docs/geocoding-api) (sans clé) | à la saisie, dans les réglages |

Seuls les événements à venir (ou en cours) s'affichent, 4 au maximum.

Agenda : au premier lancement, accepter l'accès à l'agenda. Les agendas Google synchronisés
sur le téléphone sont lus directement. Les agendas utilisés se choisissent dans les **réglages**
(plusieurs possibles pour chaque rôle, mémorisés par leur nom). Tant que rien n'est coché, le
choix est automatique :
- **Anniversaires** = le ou les agendas dont le nom contient « anniversaire » ou « birthday ».
  Les événements « toute la journée » du jour donnent une pastille : une bougie suivie du titre
  de l'événement, tel qu'il est écrit (plusieurs le même jour : réunis dans la même pastille).
  Créer les événements en récurrence annuelle.
- **Post-it** = le ou les agendas dont le nom contient « post-it » (voir Réglages).
- **Famille** = tous les agendas visibles sauf ceux des anniversaires et du post-it.

Les événements « toute la journée » de l'agenda Famille s'affichent en tête avec « Journée ».

Trains : l'app télécharge le fichier d'horaires SNCF (~5 Mo, seulement s'il a changé), en
extrait les départs de Golfe-Juan–Vallauris (UIC 87757641) pour 3 jours et les garde en cache.
Le flux temps réel (~150 Ko) donne retards et suppressions, rapprochés par numéro de train et
date. Il ne couvre que la prochaine heure : au-delà, l'heure est théorique (« prévu »).
Sens : destination à l'est de Golfe-Juan (Nice, Monaco, Menton, Vintimille…) = vers Nice ;
à l'ouest (Cannes, Grasse, Toulon, Marseille…) = vers Cannes.

Météo : icône, température actuelle, ciel (« Nuageux »…) et minimales / maximales du jour,
dans le même appel Open-Meteo que la pluie.

Pluie : une heure est pluvieuse si précipitations ≥ 0,2 mm **ou** probabilité ≥ 60 %.
L'alerte est le premier bloc d'heures pluvieuses consécutives restant aujourd'hui ; elle est
recalculée chaque minute (elle disparaît dès que l'averse prévue est passée). Si le réseau
tombe, les dernières prévisions restent affichées avec l'indicateur « hors ligne ».

## Sources et licences

- Polices **Space Grotesk** et **Inter** : SIL Open Font License 1.1 (voir `licenses/`).
- **Versets** : Bible Louis Segond 1910 (domaine public), Psaumes et Proverbes, texte obtenu via
  l'API [getBible](https://getbible.net) (traduction `ls1910`). Le fichier
  `app/src/main/assets/versets.json` est généré par `tools/build_versets.py`, qui garde les
  versets complets de 160 caractères au plus, sans les titres de psaumes, sans les versets qui
  dépendent du précédent ni les plus durs (liste de mots modifiable dans le script) :
  1 633 versets, soit plus de 4 ans sans répétition. Pour régénérer :
  ```sh
  curl -o 19.json https://api.getbible.net/v2/ls1910/19.json   # Psaumes
  curl -o 20.json https://api.getbible.net/v2/ls1910/20.json   # Proverbes
  python3 tools/build_versets.py 19.json 20.json > app/src/main/assets/versets.json
  ```
  Choix du jour : la liste est mélangée une fois dans un ordre fixe, le jour N affiche le
  N-ième verset de ce mélange (stable dans la journée, différent le lendemain).
