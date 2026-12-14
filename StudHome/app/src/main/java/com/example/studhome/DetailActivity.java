package com.example.studhome;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.ChipGroup;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {

    private MapView map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuration d'osmdroid (avant setContentView)
        Configuration.getInstance().setUserAgentValue("StudentHome/1.0 (projet etudiant)");
        File base = new File(getCacheDir(), "osmdroid3");
        Configuration.getInstance().setOsmdroidBasePath(base);
        Configuration.getInstance().setOsmdroidTileCache(new File(base, "tiles"));

        setContentView(R.layout.activity_detail);

        // Données reçues depuis la liste
        int logementId = getIntent().getIntExtra("id", -1);
        String titre = getIntent().getStringExtra("titre");
        String lieu = getIntent().getStringExtra("lieu");
        String prix = getIntent().getStringExtra("prix");
        int photo = getIntent().getIntExtra("photo", R.drawable.maison);
        String photoUri = getIntent().getStringExtra("photoUri");
        String adresse = getIntent().getStringExtra("adresse");
        double lat = getIntent().getDoubleExtra("lat", 0);
        double lng = getIntent().getDoubleExtra("lng", 0);
        String equipements = getIntent().getStringExtra("equipements");
        String description = getIntent().getStringExtra("description");

        if (adresse == null || adresse.isEmpty()) adresse = lieu;
        if (titre == null) titre = "";
        final String adresseFinale = adresse;
        final String titreFinal = titre;

        ((TextView) findViewById(R.id.txtTitre)).setText(titre);
        ((TextView) findViewById(R.id.txtLieu)).setText(lieu);
        ((TextView) findViewById(R.id.txtPrix)).setText(prix);
        ((TextView) findViewById(R.id.txtAdresse)).setText(adresse);

        // Photo
        ImageView imgPhoto = findViewById(R.id.imgPhoto);
        ImageLoader.afficher(imgPhoto, photoUri, photo);

        // Équipements choisis par le propriétaire
        ChipGroup chipsEquip = findViewById(R.id.chipsEquip);
        List<String> listeEquip = Equipements.liste(equipements);
        if (listeEquip.isEmpty()) {
            findViewById(R.id.sectionEquip).setVisibility(View.GONE);
        } else {
            for (String nom : listeEquip) {
                chipsEquip.addView(Equipements.creer(this, nom, false, false));
            }
        }

        // Description écrite par le propriétaire
        TextView txtDescription = findViewById(R.id.txtDescription);
        if (description == null || description.trim().isEmpty()) {
            txtDescription.setText("Le propriétaire n'a pas ajouté de description.");
        } else {
            txtDescription.setText(description);
        }

        // Propriétaire : nom et détails
        Annonce annonce = AnnonceStore.trouver(logementId);
        afficherProprietaire(annonce);

        // Retour
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Envoyer un message au propriétaire -> chat
        findViewById(R.id.btnMessage).setOnClickListener(v -> {
            if (annonce == null) {
                Toast.makeText(this, "Propriétaire introuvable", Toast.LENGTH_SHORT).show();
                return;
            }
            // Le serveur trouve ou crée la conversation, puis on ouvre le chat
            MessageStore.ouvrir(this, logementId, (conv, erreur) -> {
                if (conv == null) {
                    Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                    return;
                }
                Intent i = new Intent(this, ChatActivity.class);
                i.putExtra("conversationId", conv.id);
                startActivity(i);
            });
        });

        // Mini-carte
        initialiserCarte(adresseFinale, lat, lng);

        // Clic sur la carte -> Google Maps sur l'adresse
        findViewById(R.id.mapClick).setOnClickListener(v ->
                ouvrirMaps(adresseFinale, lat, lng, false));

        // Itinéraire -> Google Maps en mode navigation
        findViewById(R.id.btnItineraire).setOnClickListener(v ->
                ouvrirMaps(adresseFinale, lat, lng, true));

        // Réserver -> écran Réservation
        findViewById(R.id.btnReserver).setOnClickListener(v -> {
            Intent i = new Intent(this, ReservationActivity.class);
            i.putExtra("logementId", logementId);
            i.putExtra("titre", titreFinal);
            i.putExtra("lieu", lieu);
            i.putExtra("prix", prix);
            startActivity(i);
        });
    }

    // Affiche le nom et les détails du propriétaire de l'annonce
    private void afficherProprietaire(Annonce annonce) {
        if (annonce == null) {
            findViewById(R.id.sectionProprio).setVisibility(View.GONE);
            return;
        }

        User u = UserStore.trouver(this, annonce.proprietaireEmail);
        String nom = u != null ? u.nom : "Propriétaire";

        ((TextView) findViewById(R.id.txtProprioInitiale)).setText(
                nom.isEmpty() ? "?" : nom.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.txtProprioNom)).setText(nom);

        // Membre depuis
        TextView txtDepuis = findViewById(R.id.txtProprioDepuis);
        if (u != null && u.depuis > 0) {
            String date = new SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(new Date(u.depuis));
            date = date.substring(0, 1).toUpperCase() + date.substring(1);
            txtDepuis.setText("Profil vérifié · Membre depuis " + date);
        } else {
            txtDepuis.setText("Profil vérifié");
        }

        // Email
        ((TextView) findViewById(R.id.txtProprioEmail)).setText("✉  " + annonce.proprietaireEmail);

        // Téléphone (touche pour appeler)
        TextView txtTel = findViewById(R.id.txtProprioTel);
        if (u != null && !u.tel.isEmpty()) {
            txtTel.setText("📞  " + u.tel);
            txtTel.setOnClickListener(v -> {
                Intent i = new Intent(Intent.ACTION_DIAL,
                        Uri.parse("tel:" + u.tel.replaceAll("[^0-9+]", "")));
                startActivity(i);
            });
        } else {
            txtTel.setVisibility(View.GONE);
        }

        // Nombre d'annonces de ce propriétaire
        int nb = 0;
        for (Annonce a : AnnonceStore.liste) {
            if (a.proprietaireEmail.equalsIgnoreCase(annonce.proprietaireEmail)) nb++;
        }
        ((TextView) findViewById(R.id.txtProprioAnnonces)).setText(
                "🏠  " + nb + (nb > 1 ? " annonces publiées" : " annonce publiée"));
    }

    // Affiche la mini-carte et place le pin sur l'adresse
    private void initialiserCarte(String adresse, double lat, double lng) {
        map = findViewById(R.id.miniMap);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(false);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);

        if (lat != 0 || lng != 0) {
            placer(new GeoPoint(lat, lng));
        } else {
            map.getController().setZoom(11.0);
            map.getController().setCenter(new GeoPoint(36.8065, 10.1815));
        }

        // On cherche l'adresse (en arrière-plan) pour placer le pin exactement
        new Thread(() -> {
            GeoPoint p = chercher(adresse);
            if (p != null) {
                runOnUiThread(() -> placer(p));
            }
        }).start();
    }

    private void placer(GeoPoint p) {
        map.getOverlays().clear();
        map.getController().setZoom(16.0);
        map.getController().setCenter(p);

        Marker marker = new Marker(map);
        marker.setPosition(p);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        map.getOverlays().add(marker);
        map.invalidate();
    }

    // Cherche une adresse avec OpenStreetMap (Nominatim, gratuit, sans clé)
    private GeoPoint chercher(String adresse) {
        try {
            String q = adresse.trim();
            String bas = q.toLowerCase();
            if (!bas.contains("tunisie") && !bas.contains("tunisia")) {
                q = q + ", Tunisie";
            }
            URL url = new URL("https://nominatim.openstreetmap.org/search?format=json&limit=1&q="
                    + URLEncoder.encode(q, "UTF-8"));
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            c.setRequestProperty("User-Agent", "StudentHome/1.0");
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);

            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String ligne;
            while ((ligne = r.readLine()) != null) sb.append(ligne);
            r.close();

            JSONArray arr = new JSONArray(sb.toString());
            if (arr.length() > 0) {
                JSONObject o = arr.getJSONObject(0);
                return new GeoPoint(
                        Double.parseDouble(o.getString("lat")),
                        Double.parseDouble(o.getString("lon")));
            }
        } catch (Exception e) {
            // Adresse introuvable ou pas d'internet : la carte reste sur Tunis
        }
        return null;
    }

    // Ouvre Google Maps sur l'ADRESSE (Maps la trouve lui-même)
    private void ouvrirMaps(String adresse, double lat, double lng, boolean itineraire) {
        String cible;
        if (adresse != null && !adresse.trim().isEmpty()) {
            String a = adresse.trim();
            String bas = a.toLowerCase();
            if (!bas.contains("tunisie") && !bas.contains("tunisia")) {
                a = a + ", Tunisie";
            }
            cible = Uri.encode(a);
        } else {
            cible = lat + "," + lng;
        }

        Uri uri = itineraire
                ? Uri.parse("google.navigation:q=" + cible)
                : Uri.parse("geo:0,0?q=" + cible);

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Uri web = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + cible);
            startActivity(new Intent(Intent.ACTION_VIEW, web));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (map != null) map.onPause();
    }
}