package com.example.studhome;

import org.json.JSONObject;

public class Reservation {
    public int id;
    public int annonceId;
    public String titre = "";
    public String lieu = "";
    public String date = "";
    public int duree;
    public int loyer;
    public String statut = "En attente";   // En attente, Acceptée, Refusée, Confirmée
    public String token;                   // code du QR (null tant que la demande n'est pas acceptée)
    public String etudiantNom = "";
    public String etudiantEmail = "";
    public String etudiantTel = "";

    // Construit une réservation à partir de la réponse du serveur
    public static Reservation depuisJson(JSONObject o) {
        Reservation r = new Reservation();
        r.id = o.optInt("id");
        r.annonceId = o.optInt("annonceId");
        r.titre = o.optString("titre", "");
        r.lieu = o.optString("lieu", "");
        r.date = o.optString("date", "");
        r.duree = o.optInt("duree");
        r.loyer = o.optInt("loyer");
        r.statut = o.optString("statut", "En attente");
        r.token = o.isNull("code") ? null : o.optString("code");

        JSONObject e = o.optJSONObject("etudiant");
        if (e != null) {
            r.etudiantNom = e.optString("nom", "");
            r.etudiantEmail = e.optString("email", "");
            r.etudiantTel = e.optString("tel", "");
        }
        return r;
    }
}