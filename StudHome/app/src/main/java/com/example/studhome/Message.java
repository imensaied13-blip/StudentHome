package com.example.studhome;

public class Message {
    public String expediteurEmail;
    public String texte;
    public long date;

    public Message(String expediteurEmail, String texte, long date) {
        this.expediteurEmail = expediteurEmail;
        this.texte = texte;
        this.date = date;
    }
}