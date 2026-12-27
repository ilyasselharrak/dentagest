package com.emsi.dentagest.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "certificats_medicaux")
public class CertificatMedical extends DocumentMedical {

    @Column(name = "duree_repos_jours", nullable = false)
    private int dureeReposJours;

    @Column(length = 150)
    private String motif;

    public CertificatMedical() {
    }

    public CertificatMedical(int id, LocalDateTime date, String contenu,
            Consultation consultation, int dureeReposJours) {
        super(id, date, contenu, consultation);
        this.dureeReposJours = dureeReposJours;
    }

    public int getDureeReposJours() {
        return dureeReposJours;
    }

    public void setDureeReposJours(int dureeReposJours) {
        this.dureeReposJours = dureeReposJours;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }
}
