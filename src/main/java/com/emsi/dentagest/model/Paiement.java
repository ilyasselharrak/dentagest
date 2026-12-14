package com.emsi.dentagest.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "paiements")
public class Paiement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "numero_recu", unique = true, length = 35)
    private String numeroRecu;

    @Column(nullable = false)
    private LocalDateTime date;

    @Column(nullable = false)
    private double montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModePaiement mode;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_transaction", length = 20)
    private TypePaiement type;

    @Column(length = 150)
    private String reference;

    @ManyToOne(optional = false)
    @JoinColumn(name = "facture_id", nullable = false)
    private Facture facture;

    public Paiement() {
        this.type = TypePaiement.PAIEMENT;
    }

    public Paiement(int id, LocalDateTime date, double montant, ModePaiement mode, Facture facture) {
        this.id = id;
        this.date = date;
        this.montant = montant;
        this.mode = mode;
        this.facture = facture;
        this.type = TypePaiement.PAIEMENT;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNumeroRecu() {
        return numeroRecu;
    }

    public void setNumeroRecu(String numeroRecu) {
        this.numeroRecu = numeroRecu;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public double getMontant() {
        return montant;
    }

    public void setMontant(double montant) {
        this.montant = montant;
    }

    public ModePaiement getMode() {
        return mode;
    }

    public void setMode(ModePaiement mode) {
        this.mode = mode;
    }

    public TypePaiement getType() {
        return type == null ? TypePaiement.PAIEMENT : type;
    }

    public void setType(TypePaiement type) {
        this.type = type == null ? TypePaiement.PAIEMENT : type;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Facture getFacture() {
        return facture;
    }

    public void setFacture(Facture facture) {
        this.facture = facture;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Paiement paiement))
            return false;
        return id == paiement.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
