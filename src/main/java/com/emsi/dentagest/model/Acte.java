package com.emsi.dentagest.model;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "actes")
public class Acte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(nullable = false)
    private double tarif;

    public Acte() {
    }

    public Acte(int id, String code, String libelle, double tarif) {
        this.id = id;
        this.code = code;
        this.libelle = libelle;
        this.tarif = tarif;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public double getTarif() {
        return tarif;
    }

    public void setTarif(double tarif) {
        this.tarif = tarif;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Acte acte))
            return false;
        return id == acte.id && Objects.equals(code, acte.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, code);
    }

    @Override
    public String toString() {
        return code + " - " + libelle + " (" + tarif + " DH)";
    }
}