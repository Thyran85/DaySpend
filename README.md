# DaySpend

DaySpend est une application Android de gestion des finances personnelles. Elle permet de suivre les transactions, de consulter des statistiques et de définir des budgets mensuels par catégorie.

## Fonctionnalités

- Ajout, modification, suppression et recherche de transactions.
- Consultation des revenus, dépenses et du solde.
- Statistiques avec graphiques et regroupements par catégorie et par période.
- Budgets mensuels par catégorie de dépense, avec suivi des montants dépensés et restants.
- Préférences de langue, de devise et d'apparence.
- Interface disponible en français et en anglais.

Les données sont stockées localement dans SQLite. L'application n'utilise pas de backend.

## Technologies

- Java 11 et vues Android XML.
- SQLite pour le stockage local.
- AndroidX et Material Components.
- `minSdk` : 23.

## Construire et tester

Depuis la racine du projet, avec le SDK Android configuré :

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Pour compiler l'APK des tests instrumentés :

```bash
./gradlew :app:assembleDebugAndroidTest
```

Les tests instrumentés nécessitent un émulateur ou un appareil connecté pour être exécutés.
