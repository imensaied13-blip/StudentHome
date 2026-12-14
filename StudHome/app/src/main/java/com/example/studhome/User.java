package com.example.studhome;

public class User {
    public String nom;
    public String email;
    public String mdp;
    public String role;      // "etudiant" ou "proprio"
    public String tel;
    public long depuis;      // date d'inscription

    public User(String nom, String email, String mdp, String role, String tel, long depuis) {
        this.nom = nom;
        this.email = email;
        this.mdp = mdp;
        this.role = role;
        this.tel = tel;
        this.depuis = depuis;
    }
}