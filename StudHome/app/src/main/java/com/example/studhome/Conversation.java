package com.example.studhome;

import java.util.ArrayList;
import java.util.List;

public class Conversation {
    public int id;
    public int logementId;
    public String logementTitre;
    public String etudiantEmail;
    public String etudiantNom;
    public String proprietaireEmail;
    public String proprietaireNom;
    public List<Message> messages = new ArrayList<>();

    public Conversation(int id, int logementId, String logementTitre,
                        String etudiantEmail, String etudiantNom,
                        String proprietaireEmail, String proprietaireNom) {
        this.id = id;
        this.logementId = logementId;
        this.logementTitre = logementTitre;
        this.etudiantEmail = etudiantEmail;
        this.etudiantNom = etudiantNom;
        this.proprietaireEmail = proprietaireEmail;
        this.proprietaireNom = proprietaireNom;
    }

    public Message dernier() {
        return messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }
}