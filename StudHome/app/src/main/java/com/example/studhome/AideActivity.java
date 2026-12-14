package com.example.studhome;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class AideActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_aide);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Écrire au support (ouvre l'application email)
        findViewById(R.id.btnMail).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@studenthome.tn"));
            i.putExtra(Intent.EXTRA_SUBJECT, "Aide StudentHome");
            try {
                startActivity(i);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "support@studenthome.tn", Toast.LENGTH_LONG).show();
            }
        });

        // Appeler le support (ouvre le numéroteur)
        findViewById(R.id.btnAppeler).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:+21671000000"))));
    }
}