# StudHome — logement étudiant en Tunisie

Application Android (Java) qui met en relation des **étudiants** et des **propriétaires** :
l'étudiant cherche un logement, le réserve et discute avec le propriétaire ; le propriétaire publie
ses annonces et gère les demandes.

## Fonctionnalités

- Inscription / connexion (rôle **étudiant** ou **propriétaire**), mot de passe oublié par **code envoyé par email**
- Liste des logements avec recherche et filtres, fiche détail avec photo, équipements et mini-carte
- « Ouvrir dans Maps » et « Itinéraire » (application Google Maps du téléphone)
- Favoris (♡)
- Demande de réservation, acceptation / refus par le propriétaire, **QR code** de confirmation
- Messagerie étudiant ↔ propriétaire (enregistrée sur le serveur)
- Propriétaire : ajouter, modifier, supprimer une annonce (avec photo)
- Profil modifiable (nom, téléphone, mot de passe)

## Architecture

```
Application Android (Java)  <-- HTTP / JSON -->  API Node.js (Express)  <-->  MySQL (XAMPP)
        StudHome/                                  StudentHomeServer/            base "studenthome"
```

## Prérequis

- Android Studio
- Node.js
- XAMPP (MySQL)

## 1. Lancer le serveur

1. Ouvrir **XAMPP** et démarrer **MySQL**.
2. Ouvrir **phpMyAdmin** (`http://localhost/phpmyadmin`) et créer une base de données nommée
   **`studenthome`** (interclassement `utf8mb4_general_ci`). Les tables se créent toutes seules au démarrage.
3. Dans le dossier `StudentHomeServer` :
   - copier `.env.example` en `.env` et remplir les valeurs (voir « Configuration » ci-dessous) ;
   - installer les dépendances : `npm install`
   - lancer : `npm start` (ou `npm run dev` pour redémarrer automatiquement à chaque modification)
4. Vérifier dans le navigateur : `http://localhost:3000/ping` doit afficher « Serveur et base de données OK ».

MySQL est configuré dans `server.js` : hôte `127.0.0.1`, utilisateur `root`, **sans mot de passe** (réglage par défaut de XAMPP).

## 2. Lancer l'application

1. Ouvrir le dossier `StudHome` avec Android Studio, attendre la synchronisation Gradle.
2. Dans `app/src/main/java/com/example/studhome/Api.java`, régler l'adresse du serveur (`BASE_URL`) :

| Appareil | `BASE_URL` | Remarque |
|---|---|---|
| Émulateur Android Studio | `http://10.0.2.2:3000` | `10.0.2.2` désigne le PC |
| Téléphone en USB | `http://localhost:3000` | lancer d'abord `adb reverse tcp:3000 tcp:3000` (à refaire à chaque branchement) |
| Téléphone en WiFi | `http://IP_DU_PC:3000` | même WiFi que le PC ; autoriser le port 3000 dans le pare-feu Windows |

3. Cliquer sur ▶ (Run).

## Configuration du serveur (`.env`)

| Variable | Rôle |
|---|---|
| `EMAIL_USER` | adresse Gmail qui envoie le code de réinitialisation |
| `EMAIL_PASS` | **mot de passe d'application** Gmail (validation en 2 étapes requise, page `myaccount.google.com/apppasswords`) |
| `JWT_SECRET` | clé secrète des connexions (générer avec `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`) |
| `SEED_DEMO` | `true` pour ajouter 4 annonces d'exemple au premier lancement (base vide) ; sinon laisser vide |

Si `EMAIL_USER` / `EMAIL_PASS` sont vides, le code de réinitialisation s'affiche dans le terminal du serveur
au lieu d'être envoyé par email.

## Scénario de test conseillé

1. Créer un compte **propriétaire** (téléphone obligatoire) et publier une annonce avec photo
   (ou mettre `SEED_DEMO=true` avant le premier lancement pour avoir des annonces d'exemple).
2. Créer un compte **étudiant**, ouvrir l'annonce, l'ajouter aux favoris, envoyer un message, faire une demande de réservation.
3. Se reconnecter en propriétaire : lire le message, répondre, accepter la demande.
4. Côté étudiant : ouvrir le QR code de la réservation acceptée ; côté propriétaire : le vérifier (scan ou saisie du code).
5. Tester « Mot de passe oublié » : email → code reçu par email → nouveau mot de passe.

## Limites connues

- La connexion avec Google n'est pas disponible dans cette version.
- Les favoris sont enregistrés sur l'appareil (ils ne sont pas partagés entre appareils).
- Les messages se mettent à jour toutes les 4 secondes (pas de notifications push).
- Les codes de réinitialisation sont gardés en mémoire (perdus si le serveur redémarre ; valables 10 minutes).