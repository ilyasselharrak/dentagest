package com.emsi.dentagest.model;

public enum TypePaiement {
    PAIEMENT("Paiement"),
    REMBOURSEMENT("Remboursement");

    private final String libelle;

    TypePaiement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
