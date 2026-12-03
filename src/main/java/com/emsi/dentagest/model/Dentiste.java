package com.emsi.dentagest.model;

import jakarta.persistence.*;

@Entity
@Table(name = "dentistes")
public class Dentiste extends Utilisateur {

    @Column(length = 100)
    private String specialite;

    @Column(name = "numero_ordre", length = 50)
    private String numeroOrdre;

    public Dentiste() {
        super();
        setRole(Role.DENTISTE);
    }

    public Dentiste(int id, String login, String motDePasseHash, String nom, String prenom,
            boolean actif, String specialite, String numeroOrdre) {
        super(id, login, motDePasseHash, Role.DENTISTE, nom, prenom, actif);
        this.specialite = specialite;
        this.numeroOrdre = numeroOrdre;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public String getNumeroOrdre() {
        return numeroOrdre;
    }

    public void setNumeroOrdre(String numeroOrdre) {
        this.numeroOrdre = numeroOrdre;
    }
}