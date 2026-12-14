package com.example.studhome;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AddAnnonceActivity extends AppCompatActivity {

    private String type = "Chambre";
    private File photoLocale = null;        // nouvelle photo choisie (à envoyer au serveur)
    private String photoDistante = null;    // photo déjà enregistrée sur le serveur
    private int idEdition = -1;             // -1 = nouvelle annonce

    private TextView chipChambre, chipStudio, chipColoc, txtPlaceholder;
    private ImageView imgApercu;
    private ChipGroup chipsEquip;

    // Ouvre la galerie
    private final ActivityResultLauncher<String> choisirPhoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                File copie = copierPhoto(uri);
                if (copie == null) {
                    Toast.makeText(this, "Impossible de charger cette photo", Toast.LENGTH_SHORT).show();
                    return;
                }
                photoLocale = copie;
                afficherApercu();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_annonce);

        TextInputLayout layoutTitre = findViewById(R.id.layoutTitre);
        TextInputLayout layoutLieu = findViewById(R.id.layoutLieu);
        TextInputLayout layoutAdresse = findViewById(R.id.layoutAdresse);
        TextInputLayout layoutPrix = findViewById(R.id.layoutPrix);
        TextInputEditText editTitre = findViewById(R.id.editTitre);
        TextInputEditText editLieu = findViewById(R.id.editLieu);
        TextInputEditText editAdresse = findViewById(R.id.editAdresse);
        TextInputEditText editPrix = findViewById(R.id.editPrix);
        TextInputEditText editDesc = findViewById(R.id.editDesc);

        chipChambre = findViewById(R.id.chipChambre);
        chipStudio = findViewById(R.id.chipStudio);
        chipColoc = findViewById(R.id.chipColoc);
        imgApercu = findViewById(R.id.imgApercu);
        txtPlaceholder = findViewById(R.id.txtPlaceholder);
        chipsEquip = findViewById(R.id.chipsEquip);

        TextView txtTitrePage = findViewById(R.id.txtTitrePage);
        TextView btnPublier = findViewById(R.id.btnPublier);

        // Mode modification : on pré-remplit avec l'annonce existante
        List<String> equipementsChoisis = new ArrayList<>();
        idEdition = getIntent().getIntExtra("id", -1);
        if (idEdition != -1) {
            Annonce a = AnnonceStore.trouver(idEdition);
            if (a != null) {
                txtTitrePage.setText("Modifier l'annonce");
                btnPublier.setText("Enregistrer les modifications");
                editTitre.setText(a.titre);
                editLieu.setText(a.quartier);
                editAdresse.setText(a.adresse);
                editPrix.setText(String.valueOf(a.prix));
                editDesc.setText(a.description);
                photoDistante = a.photoUri;
                equipementsChoisis = Equipements.liste(a.equipements);
                choisirType(a.type);
                afficherApercu();
            } else {
                idEdition = -1;
            }
        }
        final String texteBouton = btnPublier.getText().toString();

        // Les chips d'équipements
        for (String nom : Equipements.TOUS) {
            chipsEquip.addView(Equipements.creer(this, nom, true, equipementsChoisis.contains(nom)));
        }

        // Retour
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Photo
        findViewById(R.id.cardPhoto).setOnClickListener(v -> choisirPhoto.launch("image/*"));

        // Choix du type
        chipChambre.setOnClickListener(v -> choisirType("Chambre"));
        chipStudio.setOnClickListener(v -> choisirType("Studio"));
        chipColoc.setOnClickListener(v -> choisirType("Colocation"));

        // Publier / Enregistrer
        btnPublier.setOnClickListener(v -> {
            String titre = editTitre.getText().toString().trim();
            String lieu = editLieu.getText().toString().trim();
            String adresse = editAdresse.getText().toString().trim();
            String prixTexte = editPrix.getText().toString().trim();
            String description = editDesc.getText().toString().trim();

            layoutTitre.setError(null);
            layoutLieu.setError(null);
            layoutAdresse.setError(null);
            layoutPrix.setError(null);

            if (titre.isEmpty()) {
                layoutTitre.setError("Entre un titre");
                return;
            }
            if (lieu.isEmpty()) {
                layoutLieu.setError("Entre le quartier ou la ville");
                return;
            }
            if (adresse.isEmpty()) {
                layoutAdresse.setError("Entre l'adresse du logement");
                return;
            }

            int prix;
            try {
                prix = Integer.parseInt(prixTexte);
            } catch (NumberFormatException e) {
                prix = 0;
            }
            if (prix <= 0) {
                layoutPrix.setError("Entre un loyer valide");
                return;
            }

            // Envoi au serveur (la photo n'est envoyée que si on en a choisi une nouvelle)
            Map<String, String> champs = new LinkedHashMap<>();
            champs.put("titre", titre);
            champs.put("quartier", lieu);
            champs.put("adresse", adresse);
            champs.put("prix", String.valueOf(prix));
            champs.put("type", type);
            champs.put("equipements", equipementsCoches());
            champs.put("description", description);

            String methode = idEdition == -1 ? "POST" : "PUT";
            String chemin = idEdition == -1 ? "/annonces" : "/annonces/" + idEdition;

            btnPublier.setEnabled(false);
            btnPublier.setText("Envoi en cours...");

            Api.formulaire(methode, chemin, champs, photoLocale, Api.token(this), (code, json) -> {
                btnPublier.setEnabled(true);
                btnPublier.setText(texteBouton);

                if (json.optBoolean("ok")) {
                    Toast.makeText(this,
                            idEdition == -1 ? "Annonce publiée !" : "Annonce modifiée !",
                            Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, json.optString("erreur", "Erreur"), Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    // "Wifi,Climatisation,..." : les équipements cochés
    private String equipementsCoches() {
        List<String> coches = new ArrayList<>();
        for (int i = 0; i < chipsEquip.getChildCount(); i++) {
            Chip chip = (Chip) chipsEquip.getChildAt(i);
            if (chip.isChecked()) {
                coches.add(chip.getText().toString());
            }
        }
        return TextUtils.join(",", coches);
    }

    private void afficherApercu() {
        if (photoLocale != null) {
            imgApercu.setImageURI(Uri.fromFile(photoLocale));
            txtPlaceholder.setVisibility(View.GONE);
        } else if (photoDistante != null) {
            ImageLoader.afficher(imgApercu, photoDistante, R.drawable.maison);
            txtPlaceholder.setVisibility(View.GONE);
        } else {
            imgApercu.setImageDrawable(null);
            txtPlaceholder.setVisibility(View.VISIBLE);
        }
    }

    // Copie la photo dans un fichier de l'app (réduite à 1600 px max)
    private File copierPhoto(Uri source) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(source)) {
                BitmapFactory.decodeStream(in, null, o);
            }

            int sample = 1;
            while (o.outWidth / sample > 1600 || o.outHeight / sample > 1600) {
                sample *= 2;
            }

            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in2 = getContentResolver().openInputStream(source)) {
                bmp = BitmapFactory.decodeStream(in2, null, o2);
            }
            if (bmp == null) return null;

            File dossier = new File(getFilesDir(), "photos");
            dossier.mkdirs();
            File f = new File(dossier, "photo_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream out = new FileOutputStream(f)) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
            return f;
        } catch (Exception e) {
            return null;
        }
    }

    private void choisirType(String nouveau) {
        type = nouveau;
        style(chipChambre, nouveau.equals("Chambre"));
        style(chipStudio, nouveau.equals("Studio"));
        style(chipColoc, nouveau.equals("Colocation"));
    }

    private void style(TextView chip, boolean actif) {
        chip.setBackgroundResource(actif ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        chip.setTextColor(getResources().getColor(actif ? R.color.blanc : R.color.texte, getTheme()));
    }
}