package com.emsi.dentagest.model;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "actes_realises")
public class ActeRealise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(length = 10)
    private String dent;

    @Column(name = "prix_applique", nullable = false)
    private double prixApplique;

    @ManyToOne(optional = false)
    @JoinColumn(name = "consultation_id", nullable = false)
    private Consultation consultation;

    @ManyToOne(optional = false)
    @JoinColumn(name = "acte_id", nullable = false)
    private Acte acte;

    public ActeRealise() {
    }

    public ActeRealise(int id, String dent, double prixApplique, Consultation consultation, Acte acte) {
        this.id = id;
        this.dent = dent;
        this.prixApplique = prixApplique;
        this.consultation = consultation;
        this.acte = acte;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDent() {
        return dent;
    }

    public void setDent(String dent) {
        this.dent = dent;
    }

    public double getPrixApplique() {
        return prixApplique;
    }

    public void setPrixApplique(double prixApplique) {
        this.prixApplique = prixApplique;
    }

    public Consultation getConsultation() {
        return consultation;
    }

    public void setConsultation(Consultation consultation) {
        this.consultation = consultation;
    }

    public Acte getActe() {
        return acte;
    }

    public void setActe(Acte acte) {
        this.acte = acte;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof ActeRealise that))
            return false;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}