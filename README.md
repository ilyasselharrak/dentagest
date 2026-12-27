# DentaGest

Application de bureau Java pour gérer un cabinet dentaire : patients, rendez-vous, consultations, dossiers médicaux, ordonnances et facturation.

Projet Java réalisé en équipe, 4IIR, EMSI Rabat.

![Dossier médical d'un patient](docs/captures/dossier-medical.png)

## Fonctionnalités

- **Utilisateurs** : connexion, mots de passe hachés avec BCrypt, trois profils avec leurs propres menus
- **Patients** : fiche, allergies et antécédents, recherche, archivage
- **Rendez-vous** : planning de la semaine, statuts, contrôle des chevauchements
- **Consultations** : observations, rendez-vous associé, actes réalisés avec la dent et le prix
- **Dossiers médicaux** : consultations, actes et documents d'un patient au même endroit
- **Ordonnances et certificats** : rédaction, export PDF et impression
- **Facturation** : factures, paiements partiels, remboursements, reçus PDF, export Excel, tableau de bord

## Technologies

| Couche | Choix |
|---|---|
| Langage | Java 17, Maven |
| Interface | Swing, icônes FontAwesome (Ikonli) |
| Base de données | MySQL, Hibernate 6.5 |
| Sécurité | jBCrypt |
| Tests | JUnit 4 |

## Installation

Il faut un JDK 17 ou plus récent, Maven et un serveur MySQL démarré sur le port 3306.

1. Récupérer le projet :

   ```bash
   git clone https://github.com/ilyasselharrak/dentagest.git
   cd dentagest
   ```

2. Adapter l'utilisateur et le mot de passe MySQL dans `src/main/resources/hibernate.cfg.xml`. Ne pas committer son mot de passe.

3. Lancer la classe `com.emsi.dentagest.App` depuis l'IDE, ou en ligne de commande :

   ```bash
   mvn compile exec:java -Dexec.mainClass=com.emsi.dentagest.App
   ```

La base `dentagest` et ses tables sont créées au premier lancement, avec trois comptes et huit actes d'exemple dans le catalogue.

**Sous Linux**, la compilation échoue tant que deux fichiers n'ont pas exactement le nom de leur classe : renommer `UtilisateurDao.java` en `UtilisateurDAO.java` et `UtilisateurDaoImpl.java` en `UtilisateurDAOImpl.java`.

## Comptes de démonstration

| Profil | Identifiant | Mot de passe |
|---|---|---|
| Administrateur | `admin` | `admin123` |
| Dentiste | `dentiste` | `dentiste123` |
| Secrétaire | `secretaire` | `secretaire123` |

Ces comptes servent aux essais : changer les mots de passe avant toute utilisation réelle.

## Qui peut faire quoi

| Fonction | Administrateur | Dentiste | Secrétaire |
|---|---|---|---|
| Utilisateurs et dentistes | gestion | - | - |
| Patients | lecture | gestion | gestion |
| Rendez-vous | lecture | son agenda | gestion |
| Consultations et actes | - | les siennes | - |
| Dossiers médicaux | - | oui | - |
| Ordonnances et certificats | - | rédaction | impression |
| Catalogue des actes | gestion | lecture | - |
| Écran Facturation | oui | - | oui |

## Organisation du code

```
src/main/java/com/emsi/dentagest/
  model/       entités Hibernate et énumérations
  dao/api/     interfaces d'accès aux données
  dao/impl/    implémentations Hibernate
  service/     règles métier et droits d'accès
  ui/          écrans Swing, un dossier par module
  util/        Hibernate, PDF, Excel, impression
  exception/   erreurs métier
```

Un écran appelle un service, le service vérifie les règles, puis le DAO lit ou écrit dans la base.

Quelques règles importantes :

- le prix d'un acte est copié au moment de la consultation : changer le tarif ne modifie pas les anciennes ;
- les actes d'une consultation facturée ne sont plus modifiables ;
- un paiement ne peut pas dépasser le reste à payer.

## Tests

```bash
mvn test
```

Les tests utilisent des DAO en mémoire : MySQL n'est pas nécessaire.

## Captures

| Consultations | Tableau de bord financier |
|---|---|
| ![Consultations](docs/captures/consultations.png) | ![Tableau de bord](docs/captures/tableau-de-bord.png) |

<img src="docs/captures/ordonnance-pdf.png" alt="Ordonnance en PDF" width="360">

## Équipe

Ilyass, Ismail, Walid et Fayssal.
