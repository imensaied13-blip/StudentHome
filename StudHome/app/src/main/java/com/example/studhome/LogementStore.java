package com.example.studhome;

import java.util.ArrayList;
import java.util.List;

// Les logements vus par les étudiants : construits à partir des annonces du serveur
public class LogementStore {

    public static final List<Logement> liste = new ArrayList<>();

    public static void reconstruire() {
        liste.clear();
        for (Annonce a : AnnonceStore.liste) {
            liste.add(new Logement(a.id, a.titre, a.quartier + " · " + a.type, a.prix + " DT",
                    R.drawable.maison, a.photoUri, a.type, 0, 0,
                    a.adresse + ", " + a.quartier, a.equipements, a.description));
        }
    }
}