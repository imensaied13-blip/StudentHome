package com.example.studhome;

public class Logement {
    public int id;
    public String titre;
    public String lieu;          // "Quartier · Type"
    public String prix;          // "380 DT"
    public int photo;            // photo par défaut (drawable)
    public String photoUri;      // photo choisie par le propriétaire (null = photo par défaut)
    public String type;          // "Chambre", "Studio" ou "Colocation"
    public double lat;
    public double lng;
    public String adresse;
    public String equipements;   // ex: "Wifi,Climatisation,Meublé"
    public String description;

    public Logement(int id, String titre, String lieu, String prix, int photo, String photoUri,
                    String type, double lat, double lng, String adresse,
                    String equipements, String description) {
        this.id = id;
        this.titre = titre;
        this.lieu = lieu;
        this.prix = prix;
        this.photo = photo;
        this.photoUri = photoUri;
        this.type = type;
        this.lat = lat;
        this.lng = lng;
        this.adresse = adresse;
        this.equipements = equipements;
        this.description = description;
    }
}