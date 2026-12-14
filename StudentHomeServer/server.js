const express = require('express');
const mysql = require('mysql2/promise');
const cors = require('cors');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const multer = require('multer');
const crypto = require('crypto');
const path = require('path');
const fs = require('fs');
require('dotenv').config();
const nodemailer = require('nodemailer');

const app = express();
app.use(cors());
app.use(express.json());

// Clé de signature des tokens : à mettre dans .env (JWT_SECRET)
const SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');
if (!process.env.JWT_SECRET) {
  console.warn('JWT_SECRET absent du .env : clé temporaire (reconnexion obligatoire à chaque redémarrage)');
}

// Dossier où les photos des annonces sont enregistrées
const DOSSIER_PHOTOS = path.join(__dirname, 'uploads');
if (!fs.existsSync(DOSSIER_PHOTOS)) fs.mkdirSync(DOSSIER_PHOTOS);
app.use('/uploads', express.static(DOSSIER_PHOTOS));

// Connexion à MySQL (XAMPP : root, sans mot de passe)
const db = mysql.createPool({
  host: '127.0.0.1',
  port: 3306,
  user: 'root',
  password: '',
  database: 'studenthome'
});

// ---------- Tables ----------

async function initDb() {
  await db.query(`
    CREATE TABLE IF NOT EXISTS users (
      id INT AUTO_INCREMENT PRIMARY KEY,
      nom VARCHAR(100) NOT NULL,
      email VARCHAR(150) NOT NULL UNIQUE,
      mdp_hash VARCHAR(255) NOT NULL DEFAULT '',
      role ENUM('etudiant','proprio') NOT NULL,
      tel VARCHAR(30) NOT NULL DEFAULT '',
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci
  `);

  await db.query(`
    CREATE TABLE IF NOT EXISTS annonces (
      id INT AUTO_INCREMENT PRIMARY KEY,
      proprietaire_id INT NOT NULL,
      titre VARCHAR(150) NOT NULL,
      quartier VARCHAR(100) NOT NULL,
      adresse VARCHAR(255) NOT NULL,
      prix INT NOT NULL,
      type ENUM('Chambre','Studio','Colocation') NOT NULL,
      statut VARCHAR(20) NOT NULL DEFAULT 'Active',
      equipements TEXT,
      description TEXT,
      photo VARCHAR(255) NULL,
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      FOREIGN KEY (proprietaire_id) REFERENCES users(id) ON DELETE CASCADE
    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci
  `);
    await db.query(`
    CREATE TABLE IF NOT EXISTS reservations (
      id INT AUTO_INCREMENT PRIMARY KEY,
      annonce_id INT NOT NULL,
      etudiant_id INT NOT NULL,
      date_entree VARCHAR(10) NOT NULL,
      duree INT NOT NULL,
      loyer INT NOT NULL,
      statut VARCHAR(20) NOT NULL DEFAULT 'En attente',
      code VARCHAR(6) NOT NULL UNIQUE,
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      FOREIGN KEY (annonce_id) REFERENCES annonces(id) ON DELETE CASCADE,
      FOREIGN KEY (etudiant_id) REFERENCES users(id) ON DELETE CASCADE
    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci
  `);
    // Messages : une conversation par (annonce + étudiant)
  await db.query(`
    CREATE TABLE IF NOT EXISTS conversations (
      id INT AUTO_INCREMENT PRIMARY KEY,
      annonce_id INT NOT NULL,
      etudiant_id INT NOT NULL,
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      UNIQUE KEY une_conv (annonce_id, etudiant_id),
      FOREIGN KEY (annonce_id) REFERENCES annonces(id) ON DELETE CASCADE,
      FOREIGN KEY (etudiant_id) REFERENCES users(id) ON DELETE CASCADE
    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci
  `);
  await db.query(`
    CREATE TABLE IF NOT EXISTS messages (
      id INT AUTO_INCREMENT PRIMARY KEY,
      conversation_id INT NOT NULL,
      expediteur_id INT NOT NULL,
      texte TEXT NOT NULL,
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
      FOREIGN KEY (expediteur_id) REFERENCES users(id) ON DELETE CASCADE
    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci
  `);

  // Annonces de démonstration (une seule fois, si la table est vide)
  const [n] = await db.query('SELECT COUNT(*) AS c FROM annonces');
  if (n[0].c === 0) {
    const hash = await bcrypt.hash(crypto.randomBytes(16).toString('hex'), 10);
    await db.query(
      'INSERT IGNORE INTO users (nom, email, mdp_hash, role, tel) VALUES (?, ?, ?, ?, ?)',
      ['Karim Ben Salah', 'demo@studenthome.tn', hash, 'proprio', '+216 22 345 678']
    );
    const [d] = await db.query('SELECT id FROM users WHERE email = ?', ['demo@studenthome.tn']);
    const demoId = d[0].id;

    const demos = [
      ['Studio près de l\'ISG', 'Le Bardo', 'Institut Supérieur de Gestion de Tunis', 380, 'Studio',
        'Wifi,Meublé,Charges incluses,Climatisation',
        'Studio calme et lumineux, idéal pour un étudiant. Coin cuisine, bureau et placard.'],
      ['Chambre en colocation', 'El Manar', 'Faculté des Sciences de Tunis', 240, 'Colocation',
        'Wifi,Cuisine équipée,Machine à laver',
        'Chambre dans une colocation de 3 étudiants, ambiance conviviale.'],
      ['Studio près de l\'ISI', 'Ariana', 'Institut Supérieur d\'Informatique', 320, 'Studio',
        'Wifi,Meublé,Chauffage',
        'Studio moderne à 10 minutes à pied de l\'ISI.'],
      ['Chambre calme', 'La Marsa', 'Gare TGM La Marsa Plage', 260, 'Chambre',
        'Wifi,Proche transport',
        'Chambre calme à côté de la gare TGM.']
    ];
    for (const a of demos) {
      await db.query(
        `INSERT INTO annonces (proprietaire_id, titre, quartier, adresse, prix, type, equipements, description)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        [demoId, ...a]
      );
    }
    console.log('Annonces de démonstration ajoutées');
  }
  console.log('Tables OK');
}

// ---------- Outils ----------

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const TYPES = ['Chambre', 'Studio', 'Colocation'];

function chiffres(texte) {
  return String(texte || '').replace(/[^0-9]/g, '');
}

// Ce que l'application a le droit de voir (jamais le mot de passe)
function publicUser(u) {
  return {
    id: u.id,
    nom: u.nom,
    email: u.email,
    role: u.role,
    tel: u.tel,
    depuis: new Date(u.created_at).getTime()
  };
}

function creerToken(u) {
  return jwt.sign({ id: u.id, email: u.email, role: u.role }, SECRET, { expiresIn: '30d' });
}

// Vérifie le token envoyé par l'application
function auth(req, res, next) {
  const h = req.headers.authorization || '';
  const token = h.startsWith('Bearer ') ? h.slice(7) : null;
  if (!token) return res.status(401).json({ ok: false, erreur: 'Non connecté' });
  try {
    req.user = jwt.verify(token, SECRET);
    next();
  } catch (e) {
    res.status(401).json({ ok: false, erreur: 'Session expirée, reconnecte-toi' });
  }
}

// ---------- Photos ----------

const upload = multer({
  storage: multer.diskStorage({
    destination: (req, file, cb) => cb(null, DOSSIER_PHOTOS),
    filename: (req, file, cb) => {
      const e = path.extname(file.originalname || '').toLowerCase();
      const ext = ['.jpg', '.jpeg', '.png', '.webp'].includes(e) ? e : '.jpg';
      cb(null, 'photo_' + Date.now() + '_' + Math.round(Math.random() * 1e6) + ext);
    }
  }),
  limits: { fileSize: 5 * 1024 * 1024 },
  fileFilter: (req, file, cb) => {
    if (/^image\//.test(file.mimetype)) cb(null, true);
    else cb(new Error('Fichier image uniquement'));
  }
});

// Champ "photo" (facultatif), erreurs renvoyées proprement
function uploadPhoto(req, res, next) {
  upload.single('photo')(req, res, (err) => {
    if (err) {
      const message = err.code === 'LIMIT_FILE_SIZE' ? 'Photo trop lourde (5 Mo maximum)' : err.message;
      return res.status(400).json({ ok: false, erreur: message });
    }
    next();
  });
}

function supprimerFichier(nom) {
  if (!nom) return;
  fs.unlink(path.join(DOSSIER_PHOTOS, nom), () => { });
}

// ---------- Annonces : outils ----------

const SELECT_ANNONCES = `
  SELECT a.*,
         u.nom AS proprio_nom, u.email AS proprio_email, u.tel AS proprio_tel,
         u.created_at AS proprio_depuis,
         (SELECT COUNT(*) FROM annonces x WHERE x.proprietaire_id = a.proprietaire_id) AS proprio_nb
  FROM annonces a
  JOIN users u ON u.id = a.proprietaire_id`;

function formatAnnonce(a) {
  return {
    id: a.id,
    titre: a.titre,
    quartier: a.quartier,
    adresse: a.adresse,
    prix: a.prix,
    type: a.type,
    statut: a.statut,
    equipements: a.equipements || '',
    description: a.description || '',
    photo: a.photo ? '/uploads/' + a.photo : null,
    proprietaire: {
      id: a.proprietaire_id,
      nom: a.proprio_nom,
      email: a.proprio_email,
      tel: a.proprio_tel,
      depuis: new Date(a.proprio_depuis).getTime(),
      nbAnnonces: a.proprio_nb
    }
  };
}

// Lit et vérifie les champs d'une annonce
function lireAnnonce(body) {
  const titre = String(body.titre || '').trim();
  const quartier = String(body.quartier || '').trim();
  const adresse = String(body.adresse || '').trim();
  const prix = parseInt(body.prix, 10);
  const type = body.type;
  const equipements = String(body.equipements || '').trim();
  const description = String(body.description || '').trim();

  if (!titre) return { erreur: 'Entre un titre' };
  if (!quartier) return { erreur: 'Entre le quartier ou la ville' };
  if (!adresse) return { erreur: 'Entre l\'adresse du logement' };
  if (!(prix > 0)) return { erreur: 'Entre un loyer valide' };
  if (!TYPES.includes(type)) return { erreur: 'Type de logement invalide' };

  return { data: { titre, quartier, adresse, prix, type, equipements, description } };
}

// ---------- Routes : test ----------

app.get('/', (req, res) => {
  res.send('StudentHome API : serveur en marche');
});

app.get('/ping', async (req, res) => {
  try {
    const [rows] = await db.query('SELECT 1 + 1 AS resultat');
    res.json({ ok: true, message: 'Serveur et base de données OK', resultat: rows[0].resultat });
  } catch (e) {
    res.status(500).json({ ok: false, erreur: e.message });
  }
});

// ---------- Routes : comptes ----------

app.post('/register', async (req, res) => {
  try {
    const nom = String(req.body.nom || '').trim();
    const email = String(req.body.email || '').trim().toLowerCase();
    const mdp = String(req.body.mdp || '');
    const role = req.body.role;
    const tel = String(req.body.tel || '').trim();

    if (!nom) return res.status(400).json({ ok: false, erreur: 'Entre ton nom' });
    if (!EMAIL_REGEX.test(email)) return res.status(400).json({ ok: false, erreur: 'Email invalide' });
    if (mdp.length < 6) return res.status(400).json({ ok: false, erreur: '6 caractères minimum' });
    if (role !== 'etudiant' && role !== 'proprio') {
      return res.status(400).json({ ok: false, erreur: 'Rôle invalide' });
    }
    if (role === 'proprio' && chiffres(tel).length < 8) {
      return res.status(400).json({ ok: false, erreur: 'Le téléphone est obligatoire pour un propriétaire' });
    }
    if (tel && chiffres(tel).length < 8) {
      return res.status(400).json({ ok: false, erreur: 'Numéro invalide' });
    }

    const [existe] = await db.query('SELECT id FROM users WHERE email = ?', [email]);
    if (existe.length > 0) {
      return res.status(409).json({ ok: false, erreur: 'Cet email est déjà utilisé' });
    }

    const hash = await bcrypt.hash(mdp, 10);
    const [r] = await db.query(
      'INSERT INTO users (nom, email, mdp_hash, role, tel) VALUES (?, ?, ?, ?, ?)',
      [nom, email, hash, role, tel]
    );
    const [rows] = await db.query('SELECT * FROM users WHERE id = ?', [r.insertId]);
    const u = rows[0];

    res.status(201).json({ ok: true, token: creerToken(u), user: publicUser(u) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

app.post('/login', async (req, res) => {
  try {
    const email = String(req.body.email || '').trim().toLowerCase();
    const mdp = String(req.body.mdp || '');

    if (!email) return res.status(400).json({ ok: false, champ: 'email', erreur: 'Entre ton email' });
    if (!mdp) return res.status(400).json({ ok: false, champ: 'mdp', erreur: 'Entre ton mot de passe' });

    const [rows] = await db.query('SELECT * FROM users WHERE email = ?', [email]);
    if (rows.length === 0) {
      return res.status(401).json({
        ok: false, champ: 'email',
        erreur: 'Aucun compte avec cet email. Inscris-toi d\'abord'
      });
    }
    const u = rows[0];

    if (!u.mdp_hash) {
      return res.status(401).json({
        ok: false, champ: 'email',
        erreur: 'Ce compte utilise Google. Touche « Continuer avec Google »'
      });
    }
    const bon = await bcrypt.compare(mdp, u.mdp_hash);
    if (!bon) {
      return res.status(401).json({ ok: false, champ: 'mdp', erreur: 'Mot de passe incorrect' });
    }

    res.json({ ok: true, token: creerToken(u), user: publicUser(u) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Connexion Google (version démo : pas de mot de passe)


app.get('/me', auth, async (req, res) => {
  try {
    const [rows] = await db.query('SELECT * FROM users WHERE id = ?', [req.user.id]);
    if (rows.length === 0) return res.status(404).json({ ok: false, erreur: 'Compte introuvable' });
    res.json({ ok: true, user: publicUser(rows[0]) });
  } catch (e) {
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// ---------- Routes : annonces ----------

// Toutes les annonces (pour les étudiants). Filtres facultatifs : ?type=Studio&q=bardo
app.get('/annonces', async (req, res) => {
  try {
    const conds = [];
    const params = [];
    if (req.query.type && TYPES.includes(req.query.type)) {
      conds.push('a.type = ?');
      params.push(req.query.type);
    }
    if (req.query.q) {
      conds.push('(a.titre LIKE ? OR a.quartier LIKE ? OR a.adresse LIKE ?)');
      const l = '%' + req.query.q + '%';
      params.push(l, l, l);
    }
    const where = conds.length ? ' WHERE ' + conds.join(' AND ') : '';
    const [rows] = await db.query(SELECT_ANNONCES + where + ' ORDER BY a.id DESC', params);
    res.json({ ok: true, annonces: rows.map(formatAnnonce) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Une annonce
app.get('/annonces/:id', async (req, res) => {
  try {
    const [rows] = await db.query(SELECT_ANNONCES + ' WHERE a.id = ?', [req.params.id]);
    if (rows.length === 0) return res.status(404).json({ ok: false, erreur: 'Annonce introuvable' });
    res.json({ ok: true, annonce: formatAnnonce(rows[0]) });
  } catch (e) {
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Mes annonces (propriétaire connecté)
app.get('/mes-annonces', auth, async (req, res) => {
  try {
    const [rows] = await db.query(
      SELECT_ANNONCES + ' WHERE a.proprietaire_id = ? ORDER BY a.id DESC', [req.user.id]);
    res.json({ ok: true, annonces: rows.map(formatAnnonce) });
  } catch (e) {
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Publier une annonce (champ "photo" facultatif)
app.post('/annonces', auth, uploadPhoto, async (req, res) => {
  try {
    if (req.user.role !== 'proprio') {
      if (req.file) supprimerFichier(req.file.filename);
      return res.status(403).json({ ok: false, erreur: 'Réservé aux propriétaires' });
    }

    const { erreur, data } = lireAnnonce(req.body);
    if (erreur) {
      if (req.file) supprimerFichier(req.file.filename);
      return res.status(400).json({ ok: false, erreur });
    }

    const [r] = await db.query(
      `INSERT INTO annonces (proprietaire_id, titre, quartier, adresse, prix, type, equipements, description, photo)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.id, data.titre, data.quartier, data.adresse, data.prix, data.type,
        data.equipements, data.description, req.file ? req.file.filename : null]
    );
    const [rows] = await db.query(SELECT_ANNONCES + ' WHERE a.id = ?', [r.insertId]);
    res.status(201).json({ ok: true, annonce: formatAnnonce(rows[0]) });
  } catch (e) {
    console.error(e);
    if (req.file) supprimerFichier(req.file.filename);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Modifier une annonce (seulement la sienne). Photo : nouveau fichier, ou supprimerPhoto=1
app.put('/annonces/:id', auth, uploadPhoto, async (req, res) => {
  try {
    const [rows] = await db.query('SELECT * FROM annonces WHERE id = ?', [req.params.id]);
    if (rows.length === 0) {
      if (req.file) supprimerFichier(req.file.filename);
      return res.status(404).json({ ok: false, erreur: 'Annonce introuvable' });
    }
    const ancienne = rows[0];
    if (ancienne.proprietaire_id !== req.user.id) {
      if (req.file) supprimerFichier(req.file.filename);
      return res.status(403).json({ ok: false, erreur: 'Ce n\'est pas ton annonce' });
    }

    const { erreur, data } = lireAnnonce(req.body);
    if (erreur) {
      if (req.file) supprimerFichier(req.file.filename);
      return res.status(400).json({ ok: false, erreur });
    }

    let photo = ancienne.photo;
    if (req.file) {
      supprimerFichier(ancienne.photo);
      photo = req.file.filename;
    } else if (req.body.supprimerPhoto === '1') {
      supprimerFichier(ancienne.photo);
      photo = null;
    }

    await db.query(
      `UPDATE annonces SET titre = ?, quartier = ?, adresse = ?, prix = ?, type = ?,
              equipements = ?, description = ?, photo = ? WHERE id = ?`,
      [data.titre, data.quartier, data.adresse, data.prix, data.type,
        data.equipements, data.description, photo, ancienne.id]
    );
    const [maj] = await db.query(SELECT_ANNONCES + ' WHERE a.id = ?', [ancienne.id]);
    res.json({ ok: true, annonce: formatAnnonce(maj[0]) });
  } catch (e) {
    console.error(e);
    if (req.file) supprimerFichier(req.file.filename);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Supprimer une annonce (seulement la sienne)
app.delete('/annonces/:id', auth, async (req, res) => {
  try {
    const [rows] = await db.query('SELECT * FROM annonces WHERE id = ?', [req.params.id]);
    if (rows.length === 0) return res.status(404).json({ ok: false, erreur: 'Annonce introuvable' });
    if (rows[0].proprietaire_id !== req.user.id) {
      return res.status(403).json({ ok: false, erreur: 'Ce n\'est pas ton annonce' });
    }
    await db.query('DELETE FROM annonces WHERE id = ?', [rows[0].id]);
    supprimerFichier(rows[0].photo);
    res.json({ ok: true });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});
// ---------- Routes : réservations ----------

const DEMO_EMAIL = 'demo@studenthome.tn';

const SELECT_RESERVATIONS = `
  SELECT r.*, a.titre, a.quartier, a.type, a.proprietaire_id,
         uo.email AS proprio_email,
         ue.nom AS etudiant_nom, ue.email AS etudiant_email, ue.tel AS etudiant_tel
  FROM reservations r
  JOIN annonces a ON a.id = r.annonce_id
  JOIN users uo ON uo.id = a.proprietaire_id
  JOIN users ue ON ue.id = r.etudiant_id`;

// Le code du QR n'est donné qu'à l'étudiant, et seulement une fois la demande acceptée
function formatReservation(r, montrerCode) {
  const accepte = r.statut === 'Acceptée' || r.statut === 'Confirmée';
  return {
    id: r.id,
    annonceId: r.annonce_id,
    titre: r.titre,
    lieu: r.quartier + ' · ' + r.type,
    date: r.date_entree,
    duree: r.duree,
    loyer: r.loyer,
    statut: r.statut,
    code: (montrerCode && accepte) ? r.code : null,
    etudiant: { nom: r.etudiant_nom, email: r.etudiant_email, tel: r.etudiant_tel }
  };
}

// Un propriétaire gère les réservations de ses annonces
// (les annonces de démonstration sont gérables par tous les propriétaires)
function estProprietaire(user, r) {
  return user.role === 'proprio' &&
    (r.proprietaire_id === user.id || r.proprio_email === DEMO_EMAIL);
}

async function genererCode() {
  for (let i = 0; i < 20; i++) {
    const code = String(100000 + Math.floor(Math.random() * 900000));
    const [x] = await db.query('SELECT id FROM reservations WHERE code = ?', [code]);
    if (x.length === 0) return code;
  }
  throw new Error('Impossible de générer un code');
}

// Envoyer une demande (étudiant)
app.post('/reservations', auth, async (req, res) => {
  try {
    if (req.user.role !== 'etudiant') {
      return res.status(403).json({ ok: false, erreur: 'Réservé aux étudiants' });
    }
    const annonceId = parseInt(req.body.annonceId, 10);
    const date = String(req.body.date || '').trim();
    const duree = parseInt(req.body.duree, 10);

    if (!/^\d{2}\/\d{2}\/\d{4}$/.test(date)) {
      return res.status(400).json({ ok: false, erreur: 'Choisis une date d\'entrée' });
    }
    if (!(duree >= 1 && duree <= 12)) {
      return res.status(400).json({ ok: false, erreur: 'Durée invalide' });
    }

    const [a] = await db.query('SELECT * FROM annonces WHERE id = ?', [annonceId]);
    if (a.length === 0) {
      return res.status(404).json({ ok: false, erreur: 'Annonce introuvable' });
    }

    const [deja] = await db.query(
      `SELECT id FROM reservations
       WHERE annonce_id = ? AND etudiant_id = ? AND statut IN ('En attente','Acceptée')`,
      [annonceId, req.user.id]);
    if (deja.length > 0) {
      return res.status(409).json({ ok: false, erreur: 'Tu as déjà une demande en cours pour ce logement' });
    }

    const code = await genererCode();
    const [r] = await db.query(
      `INSERT INTO reservations (annonce_id, etudiant_id, date_entree, duree, loyer, code)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [annonceId, req.user.id, date, duree, a[0].prix, code]);

    const [rows] = await db.query(SELECT_RESERVATIONS + ' WHERE r.id = ?', [r.insertId]);
    res.status(201).json({ ok: true, reservation: formatReservation(rows[0], true) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Mes réservations (étudiant)
app.get('/mes-reservations', auth, async (req, res) => {
  try {
    const [rows] = await db.query(
      SELECT_RESERVATIONS + ' WHERE r.etudiant_id = ? ORDER BY r.id DESC', [req.user.id]);
    res.json({ ok: true, reservations: rows.map(r => formatReservation(r, true)) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Demandes reçues (propriétaire)
app.get('/demandes', auth, async (req, res) => {
  try {
    if (req.user.role !== 'proprio') {
      return res.status(403).json({ ok: false, erreur: 'Réservé aux propriétaires' });
    }
    const [rows] = await db.query(
      SELECT_RESERVATIONS + ' WHERE (a.proprietaire_id = ? OR uo.email = ?) ORDER BY r.id DESC',
      [req.user.id, DEMO_EMAIL]);
    res.json({ ok: true, reservations: rows.map(r => formatReservation(r, false)) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Accepter ou refuser une demande (propriétaire)
app.put('/reservations/:id/statut', auth, async (req, res) => {
  try {
    const statut = req.body.statut;
    if (statut !== 'Acceptée' && statut !== 'Refusée') {
      return res.status(400).json({ ok: false, erreur: 'Statut invalide' });
    }
    const [rows] = await db.query(SELECT_RESERVATIONS + ' WHERE r.id = ?', [req.params.id]);
    if (rows.length === 0) {
      return res.status(404).json({ ok: false, erreur: 'Demande introuvable' });
    }
    const r = rows[0];
    if (!estProprietaire(req.user, r)) {
      return res.status(403).json({ ok: false, erreur: 'Ce n\'est pas ta demande' });
    }
    if (r.statut !== 'En attente') {
      return res.status(409).json({ ok: false, erreur: 'Cette demande a déjà été traitée' });
    }
    await db.query('UPDATE reservations SET statut = ? WHERE id = ?', [statut, r.id]);
    res.json({ ok: true });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Vérifie un code scanné. Retourne la réservation, ou null si le code est refusé
async function reservationPourScan(req, res) {
  if (req.user.role !== 'proprio') {
    res.status(403).json({ ok: false, erreur: 'Réservé aux propriétaires' });
    return null;
  }
  const code = String(req.body.code || '').replace('STUDENTHOME:', '').trim();
  const [rows] = await db.query(SELECT_RESERVATIONS + ' WHERE r.code = ?', [code]);

  if (rows.length === 0 || !estProprietaire(req.user, rows[0])) {
    res.status(404).json({ ok: false, erreur: 'Code invalide' });
    return null;
  }
  const r = rows[0];
  if (r.statut === 'Confirmée') {
    res.status(409).json({ ok: false, erreur: 'Cette visite est déjà confirmée' });
    return null;
  }
  if (r.statut !== 'Acceptée') {
    res.status(409).json({ ok: false, erreur: 'Cette réservation n\'est pas acceptée' });
    return null;
  }
  return r;
}

// Étape 1 du scan : montre les détails (sans rien confirmer)
app.post('/reservations/verifier', auth, async (req, res) => {
  try {
    const r = await reservationPourScan(req, res);
    if (!r) return;
    res.json({ ok: true, reservation: formatReservation(r, false) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Étape 2 du scan : confirme la visite
app.post('/reservations/confirmer', auth, async (req, res) => {
  try {
    const r = await reservationPourScan(req, res);
    if (!r) return;
    await db.query('UPDATE reservations SET statut = \'Confirmée\' WHERE id = ?', [r.id]);
    res.json({ ok: true });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});
// ---------- Routes : messages ----------

const SELECT_CONVERSATIONS = `
  SELECT c.id, c.annonce_id, c.etudiant_id, a.titre, a.proprietaire_id,
         ue.nom AS etudiant_nom, ue.email AS etudiant_email,
         uo.nom AS proprio_nom, uo.email AS proprio_email,
         (SELECT m.texte FROM messages m WHERE m.conversation_id = c.id
            ORDER BY m.id DESC LIMIT 1) AS dernier_texte,
         (SELECT m.created_at FROM messages m WHERE m.conversation_id = c.id
            ORDER BY m.id DESC LIMIT 1) AS dernier_date,
         (SELECT u.email FROM messages m JOIN users u ON u.id = m.expediteur_id
            WHERE m.conversation_id = c.id ORDER BY m.id DESC LIMIT 1) AS dernier_email
  FROM conversations c
  JOIN annonces a ON a.id = c.annonce_id
  JOIN users ue ON ue.id = c.etudiant_id
  JOIN users uo ON uo.id = a.proprietaire_id`;

function formatConversation(c) {
  return {
    id: c.id,
    annonceId: c.annonce_id,
    titre: c.titre,
    etudiant: { nom: c.etudiant_nom, email: c.etudiant_email },
    proprietaire: { nom: c.proprio_nom, email: c.proprio_email },
    dernier: c.dernier_texte ? {
      expediteurEmail: c.dernier_email,
      texte: c.dernier_texte,
      date: new Date(c.dernier_date).getTime()
    } : null
  };
}

function formatMessage(m) {
  return {
    id: m.id,
    expediteurEmail: m.email,
    texte: m.texte,
    date: new Date(m.created_at).getTime()
  };
}

// L'étudiant de la conversation, ou le propriétaire de l'annonce
function participe(user, c) {
  if (user.role === 'etudiant') return c.etudiant_id === user.id;
  return c.proprietaire_id === user.id || c.proprio_email === DEMO_EMAIL;
}

async function conversationAutorisee(req, res) {
  const [rows] = await db.query(SELECT_CONVERSATIONS + ' WHERE c.id = ?', [req.params.id]);
  if (rows.length === 0) {
    res.status(404).json({ ok: false, erreur: 'Conversation introuvable' });
    return null;
  }
  if (!participe(req.user, rows[0])) {
    res.status(403).json({ ok: false, erreur: 'Cette conversation n\'est pas à toi' });
    return null;
  }
  return rows[0];
}

// Ouvrir (ou créer) la conversation d'une annonce (étudiant)
app.post('/conversations', auth, async (req, res) => {
  try {
    if (req.user.role !== 'etudiant') {
      return res.status(403).json({ ok: false, erreur: 'Réservé aux étudiants' });
    }
    const annonceId = parseInt(req.body.annonceId, 10);
    const [a] = await db.query('SELECT id FROM annonces WHERE id = ?', [annonceId]);
    if (a.length === 0) {
      return res.status(404).json({ ok: false, erreur: 'Annonce introuvable' });
    }
    await db.query(
      'INSERT IGNORE INTO conversations (annonce_id, etudiant_id) VALUES (?, ?)',
      [annonceId, req.user.id]);
    const [rows] = await db.query(
      SELECT_CONVERSATIONS + ' WHERE c.annonce_id = ? AND c.etudiant_id = ?',
      [annonceId, req.user.id]);
    res.json({ ok: true, conversation: formatConversation(rows[0]) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Mes conversations (avec au moins un message), la plus récente en premier
app.get('/conversations', auth, async (req, res) => {
  try {
    let where;
    let params;
    if (req.user.role === 'etudiant') {
      where = ' WHERE c.etudiant_id = ?';
      params = [req.user.id];
    } else {
      where = ' WHERE (a.proprietaire_id = ? OR uo.email = ?)';
      params = [req.user.id, DEMO_EMAIL];
    }
    where += ' AND EXISTS (SELECT 1 FROM messages m WHERE m.conversation_id = c.id)';
    const [rows] = await db.query(
      SELECT_CONVERSATIONS + where +
      ' ORDER BY (SELECT MAX(m.id) FROM messages m WHERE m.conversation_id = c.id) DESC',
      params);
    res.json({ ok: true, conversations: rows.map(formatConversation) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Les messages d'une conversation
app.get('/conversations/:id/messages', auth, async (req, res) => {
  try {
    const c = await conversationAutorisee(req, res);
    if (!c) return;
    const [rows] = await db.query(
      `SELECT m.id, m.texte, m.created_at, u.email
       FROM messages m JOIN users u ON u.id = m.expediteur_id
       WHERE m.conversation_id = ? ORDER BY m.id ASC`, [c.id]);
    res.json({ ok: true, messages: rows.map(formatMessage) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Envoyer un message
app.post('/conversations/:id/messages', auth, async (req, res) => {
  try {
    const c = await conversationAutorisee(req, res);
    if (!c) return;
    const texte = String(req.body.texte || '').trim();
    if (!texte) return res.status(400).json({ ok: false, erreur: 'Message vide' });
    if (texte.length > 1000) {
      return res.status(400).json({ ok: false, erreur: 'Message trop long (1000 caractères maximum)' });
    }
    const [r] = await db.query(
      'INSERT INTO messages (conversation_id, expediteur_id, texte) VALUES (?, ?, ?)',
      [c.id, req.user.id, texte]);
    res.status(201).json({
      ok: true,
      message: { id: r.insertId, expediteurEmail: req.user.email, texte, date: Date.now() }
    });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});
// ---------- Routes : profil et mot de passe ----------

// Modifier mon profil (nom, téléphone, et mot de passe si demandé)
app.put('/me', auth, async (req, res) => {
  try {
    const [rows] = await db.query('SELECT * FROM users WHERE id = ?', [req.user.id]);
    if (rows.length === 0) return res.status(404).json({ ok: false, erreur: 'Compte introuvable' });
    const u = rows[0];

    const nom = String(req.body.nom || '').trim();
    const tel = String(req.body.tel || '').trim();

    if (!nom) return res.status(400).json({ ok: false, champ: 'nom', erreur: 'Entre ton nom' });
    if (u.role === 'proprio' && chiffres(tel).length < 8) {
      return res.status(400).json({ ok: false, champ: 'tel', erreur: 'Le téléphone est obligatoire pour un propriétaire' });
    }
    if (tel && chiffres(tel).length < 8) {
      return res.status(400).json({ ok: false, champ: 'tel', erreur: 'Numéro invalide' });
    }

    let hash = u.mdp_hash;
    const nouveau = String(req.body.nouveauMdp || '');
    if (nouveau) {
      const ancien = String(req.body.ancienMdp || '');
      if (u.mdp_hash && !(await bcrypt.compare(ancien, u.mdp_hash))) {
        return res.status(400).json({ ok: false, champ: 'ancien', erreur: 'Ancien mot de passe incorrect' });
      }
      if (nouveau.length < 6) {
        return res.status(400).json({ ok: false, champ: 'nouveau', erreur: '6 caractères minimum' });
      }
      hash = await bcrypt.hash(nouveau, 10);
    }

    await db.query('UPDATE users SET nom = ?, tel = ?, mdp_hash = ? WHERE id = ?',
      [nom, tel, hash, u.id]);
    const [maj] = await db.query('SELECT * FROM users WHERE id = ?', [u.id]);
    res.json({ ok: true, user: publicUser(maj[0]) });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Mot de passe oublié : codes en mémoire (email -> code, expiration, essais)
const codesReset = new Map();

// Email (Gmail). Si EMAIL_USER / EMAIL_PASS manquent dans .env, le code s'affiche dans le terminal
const EMAIL_CONFIGURE = !!(process.env.EMAIL_USER && process.env.EMAIL_PASS);
const transporteur = EMAIL_CONFIGURE
  ? nodemailer.createTransport({
      service: 'gmail',
      auth: { user: process.env.EMAIL_USER, pass: process.env.EMAIL_PASS }
    })
  : null;

// Étape 1 : génère un code à 6 chiffres et l'envoie par email
app.post('/mot-de-passe-oublie', async (req, res) => {
  try {
    const email = String(req.body.email || '').trim().toLowerCase();
    if (!email) return res.status(400).json({ ok: false, erreur: 'Entre ton email' });

    const [rows] = await db.query('SELECT nom, mdp_hash FROM users WHERE email = ?', [email]);
    if (rows.length === 0) {
      return res.status(404).json({ ok: false, erreur: 'Aucun compte avec cet email' });
    }
    if (!rows[0].mdp_hash) {
      return res.status(400).json({ ok: false, erreur: 'Ce compte utilise Google, il n\'a pas de mot de passe' });
    }

    const code = String(100000 + crypto.randomInt(900000));

    if (EMAIL_CONFIGURE) {
      try {
        await transporteur.sendMail({
          from: '"StudentHome" <' + process.env.EMAIL_USER + '>',
          to: email,
          subject: 'Ton code de vérification StudentHome',
          text: 'Bonjour ' + rows[0].nom + ',\n\nTon code de vérification est : ' + code +
                '\n\nIl est valable 10 minutes. Si tu n\'as pas demandé ce code, ignore ce message.',
          html: '<div style="font-family:Arial,sans-serif;font-size:16px;color:#1b2b21">' +
                '<p>Bonjour ' + rows[0].nom + ',</p>' +
                '<p>Ton code de vérification StudentHome est :</p>' +
                '<p style="font-size:32px;font-weight:bold;letter-spacing:6px;color:#2e7d4f">' + code + '</p>' +
                '<p>Il est valable 10 minutes. Si tu n\'as pas demandé ce code, ignore ce message.</p></div>'
        });
      } catch (err) {
        console.error('Envoi de l\'email impossible :', err.message);
        return res.status(500).json({ ok: false, erreur: 'Impossible d\'envoyer l\'email. Réessaie plus tard.' });
      }
    } else {
      console.log('[Email non configuré] ' + email + ' -> code : ' + code);
    }

    codesReset.set(email, { code, expire: Date.now() + 10 * 60 * 1000, essais: 0 });
    res.json({ ok: true });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});

// Étape 2 : vérifie le code et change le mot de passe
app.post('/reinitialiser-mdp', async (req, res) => {
  try {
    const email = String(req.body.email || '').trim().toLowerCase();
    const code = String(req.body.code || '').trim();
    const mdp = String(req.body.mdp || '');

    if (mdp.length < 6) return res.status(400).json({ ok: false, erreur: '6 caractères minimum' });

    const e = codesReset.get(email);
    if (!e || Date.now() > e.expire) {
      codesReset.delete(email);
      return res.status(400).json({ ok: false, erreur: 'Code expiré, recommence' });
    }
    if (e.essais >= 5) {
      codesReset.delete(email);
      return res.status(400).json({ ok: false, erreur: 'Trop d\'essais, recommence' });
    }
    if (e.code !== code) {
      e.essais++;
      return res.status(400).json({ ok: false, erreur: 'Code incorrect' });
    }

    const hash = await bcrypt.hash(mdp, 10);
    await db.query('UPDATE users SET mdp_hash = ? WHERE email = ?', [hash, email]);
    codesReset.delete(email);
    res.json({ ok: true });
  } catch (e) {
    console.error(e);
    res.status(500).json({ ok: false, erreur: 'Erreur du serveur' });
  }
});
// Vérifie seulement le code (sans changer le mot de passe)
app.post('/verifier-code', async (req, res) => {
  const email = String(req.body.email || '').trim().toLowerCase();
  const code = String(req.body.code || '').trim();

  const e = codesReset.get(email);
  if (!e || Date.now() > e.expire) {
    codesReset.delete(email);
    return res.status(400).json({ ok: false, erreur: 'Code expiré, recommence' });
  }
  if (e.essais >= 5) {
    codesReset.delete(email);
    return res.status(400).json({ ok: false, erreur: 'Trop d\'essais, recommence' });
  }
  if (e.code !== code) {
    e.essais++;
    return res.status(400).json({ ok: false, erreur: 'Code incorrect' });
  }
  res.json({ ok: true });
});

// ---------- Démarrage ----------
initDb()
  .then(() => {
    app.listen(3000, '0.0.0.0', () => {
      console.log('Serveur démarré sur http://localhost:3000');
    });
  })
  .catch((e) => {
    console.error('Impossible de démarrer :', e);
  });