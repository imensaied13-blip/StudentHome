package com.example.studhome;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import com.google.android.material.chip.Chip;
import java.util.ArrayList;
import java.util.List;

// Liste des équipements proposés + création des "chips"
public class Equipements {

    public static final String[] TOUS = {
            "Wifi", "Climatisation", "Chauffage", "Meublé", "Charges incluses",
            "Cuisine équipée", "Machine à laver", "Réfrigérateur",
            "Parking", "Ascenseur", "Balcon", "Proche transport"
    };

    // "Wifi,Meublé" -> liste
    public static List<String> liste(String texte) {
        List<String> resultat = new ArrayList<>();
        if (texte == null || texte.trim().isEmpty()) return resultat;
        for (String s : texte.split(",")) {
            if (!s.trim().isEmpty()) resultat.add(s.trim());
        }
        return resultat;
    }

    // modifiable = true : chip à cocher (formulaire du propriétaire)
    // modifiable = false : simple étiquette (écran Détail)
    public static Chip creer(Context ctx, String texte, boolean modifiable, boolean coche) {
        Chip chip = new Chip(ctx);
        chip.setText(texte);
        chip.setTextSize(14);
        chip.setCheckable(modifiable);
        chip.setClickable(modifiable);
        chip.setFocusable(modifiable);
        chip.setCheckedIconVisible(false);
        chip.setChecked(coche);
        chip.setChipStrokeWidth(0);

        int[][] etats = {{android.R.attr.state_checked}, {}};
        chip.setChipBackgroundColor(new ColorStateList(etats,
                new int[]{Color.parseColor("#2E7D4F"), Color.WHITE}));
        chip.setTextColor(new ColorStateList(etats,
                new int[]{Color.WHITE, Color.parseColor("#12301F")}));
        return chip;
    }
}