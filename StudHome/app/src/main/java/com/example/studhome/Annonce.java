package com.example.studhome;

import org.json.JSONObject;

public class Annonce {
    public int id;
    public String titre = "";
    public String quartier = "";
    public String adresse = "";
    public int prix;                      // en DT
    public String type = "Chambre";       // "Chambre", "Studio" ou "Colocation"
    public String statut = "Active";
    public String photoUri;               // adresse complète de la photo sur le serveur (null = aucune)
    public String equipements = "";       // ex: "Wifi,Climatisation"
    public String description = "";
    public String proprietaireEmail = "";
    public String proprietaireNom = "";
    public String proprietaireTel = "";
    public long proprietaireDepuis;

    // Construit une annonce à partir de la réponse du serveur
    public static Annonce depuisJson(JSONObject o) {
        Annonce a = new Annonce();
        a.id = o.optInt("id");
        a.titre = o.optString("titre", "");
        a.quartier = o.optString("quartier", "");
        a.adresse = o.optString("adresse", "");
        a.prix = o.optInt("prix");
        a.type = o.optString("type", "Chambre");
        a.statut = o.optString("statut", "Active");
        a.equipements = o.optString("equipements", "");
        a.description = o.optString("description", "");
        a.photoUri = o.isNull("photo") ? null : Api.BASE_URL + o.optString("photo");

        JSONObject p = o.optJSONObject("proprietaire");
        if (p != null) {
            a.proprietaireEmail = p.optString("email", "");
            a.proprietaireNom = p.optString("nom", "");
            a.proprietaireTel = p.optString("tel", "");
            a.proprietaireDepuis = p.optLong("depuis");
        }
        return a;
    }
}