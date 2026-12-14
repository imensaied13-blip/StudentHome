// Transfère les annonces de démonstration vers un vrai compte propriétaire
const mysql = require('mysql2/promise');

const NOUVEL_EMAIL = 'warteniemna1@gmail.com';
const ANCIEN_EMAIL = 'demo@studenthome.tn';

(async () => {
  const db = await mysql.createConnection({
    host: '127.0.0.1',
    user: 'root',
    password: '',
    database: 'studenthome'
  });

  const [users] = await db.query('SELECT id, nom, email, role, tel FROM users');
  console.table(users);

  const [nouveau] = await db.query('SELECT id, role FROM users WHERE email = ?', [NOUVEL_EMAIL]);
  const [ancien] = await db.query('SELECT id FROM users WHERE email = ?', [ANCIEN_EMAIL]);

  if (nouveau.length === 0) {
    console.log('Compte introuvable : ' + NOUVEL_EMAIL);
    process.exit(1);
  }
  if (nouveau[0].role !== 'proprio') {
    console.log('Ce compte n\'est pas propriétaire (role = ' + nouveau[0].role + ')');
    process.exit(1);
  }
  if (ancien.length === 0) {
    console.log('Compte demo introuvable (déjà supprimé ?)');
    process.exit(1);
  }

  const [r] = await db.query(
    'UPDATE annonces SET proprietaire_id = ? WHERE proprietaire_id = ?',
    [nouveau[0].id, ancien[0].id]);
  console.log(r.affectedRows + ' annonce(s) transférée(s) vers ' + NOUVEL_EMAIL);

  await db.end();
})().catch(e => {
  console.error('Erreur :', e.message);
  process.exit(1);
});