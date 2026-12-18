# BUDGET PRO Android — édition professionnelle 2.0

Projet source Android natif en Kotlin + Jetpack Compose. Interface sombre, accents dorés/verts, montants en DZD.

## Rubriques
- Tableau de bord mensuel : salaire, revenus complémentaires, dépenses, solde et aperçu des catégories.
- Opérations : enregistrer revenus et dépenses, consulter et supprimer les opérations.
- Budgets : modifier les limites de 12 catégories.
- Objectifs : créer des objectifs d'épargne et suivre le montant épargné.
- Factures récurrentes : enregistrer les factures, échéance et statut payé/à payer.
- Rapports : synthèse mensuelle et dépenses par catégorie.
- Historique complet et paramètres.
- Sauvegarde locale hors ligne.

## Compilation APK
1. Installer Android Studio (version récente) sur un ordinateur.
2. Ouvrir ce dossier dans Android Studio.
3. Synchroniser Gradle.
4. Choisir Build > Build Bundle(s) / APK(s) > Build APK(s).
5. L'APK debug sera dans `app/build/outputs/apk/debug/app-debug.apk`.

## Limites à connaître
- Ce dépôt est le projet source, pas un APK déjà compilé.
- La sélection de mois utilise le format AAAA-MM dans le tableau de bord.
- Les données sont locales à l'appareil ; aucune synchronisation cloud ni sauvegarde externe n'est incluse.
- Le code PIN de base est stocké localement et ne constitue pas un coffre-fort cryptographique. Pour des données sensibles, une version durcie avec Android Keystore et chiffrement doit être développée.
- Les factures récurrentes sont suivies manuellement ; elles ne sont pas débitées automatiquement.
