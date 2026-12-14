# Écran familial

Application Android plein écran qui transforme un téléphone posé en paysage (format ~20:9)
en écran d'informations familial : heure, date, agenda du jour, anniversaires, alerte pluie,
trains au départ de Golfe-Juan, température de la mer, post-it et verset du jour.

> État actuel : **étape 1** — squelette du projet et écran principal avec des **données factices**.

## Stack

Kotlin · Jetpack Compose (Material 3) · une seule Activity · MVVM (ViewModel + StateFlow) ·
coroutines · injection manuelle (`AppContainer`). minSdk 26.

## Installation

1. Ouvrir le dossier dans Android Studio (ou utiliser `./gradlew` avec le JDK d'Android Studio).
2. Créer/compléter `local.properties` (jamais commité) :
   ```properties
   sdk.dir=/chemin/vers/Android/sdk
   SNCF_API_KEY=votre-clé-api-sncf
   ```
3. Construire l'APK : `./gradlew assembleRelease`
   (signé avec la clé de debug, pour une installation hors Play Store).
4. Installer : `adb install -r app/build/outputs/apk/release/app-release.apk`

Tests unitaires : `./gradlew testDebugUnitTest`

## Organisation du code

```
app/src/main/java/com/ivantorbey/ecran/
├── AppContainer.kt, EcranApp.kt   injection manuelle
├── MainActivity.kt
├── data/                          dépôts (factice pour l'instant)
├── domain/                        modèles + logique pure testée (agenda, formats FR)
└── ui/
    ├── dashboard/                 écran principal, composants, animation de pluie
    ├── icons/                     icônes en traits fins
    └── theme/                     couleurs, polices
```

## Sources et licences

- Polices **Space Grotesk** et **Inter** : SIL Open Font License 1.1 (voir `licenses/`).
- Versets : Louis Segond 1910 (domaine public) — fichier `assets/versets.json` ajouté à l'étape 7.
