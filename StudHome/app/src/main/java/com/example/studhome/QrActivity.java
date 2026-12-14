package com.example.studhome;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

public class QrActivity extends AppCompatActivity {

    private String token;
    private TextView txtStatutQr;
    private ImageView imgQr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr);

        token = getIntent().getStringExtra("token");
        String titre = getIntent().getStringExtra("titre");
        String date = getIntent().getStringExtra("date");

        ((TextView) findViewById(R.id.txtTitre)).setText(titre);
        ((TextView) findViewById(R.id.txtDate)).setText("Entrée le " + date);
        ((TextView) findViewById(R.id.txtCode)).setText(token);
        txtStatutQr = findViewById(R.id.txtStatutQr);
        imgQr = findViewById(R.id.imgQr);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Génère le QR code
        try {
            Bitmap bmp = new BarcodeEncoder().encodeBitmap(
                    "STUDENTHOME:" + token, BarcodeFormat.QR_CODE, 800, 800);
            imgQr.setImageBitmap(bmp);
        } catch (Exception e) {
            // QR impossible : le code à 6 chiffres reste affiché
        }
    }

    // À chaque retour : on demande au serveur si la visite a été confirmée
    @Override
    protected void onResume() {
        super.onResume();
        majStatut(false);
        ReservationStore.charger(this, false, (ok, erreur) -> {
            if (ok) {
                Reservation r = ReservationStore.trouverParCode(token);
                majStatut(r != null && r.statut.equals("Confirmée"));
            }
        });
    }

    private void majStatut(boolean effectuee) {
        if (effectuee) {
            txtStatutQr.setText("✓ Visite effectuée");
            imgQr.setAlpha(0.25f);
        } else {
            txtStatutQr.setText("Prête à être scannée");
            imgQr.setAlpha(1f);
        }
    }
}