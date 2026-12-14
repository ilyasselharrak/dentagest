package com.emsi.dentagest.model;

public enum StatutFacture {
    EN_ATTENTE("Non payée"),
    PARTIELLEMENT_PAYEE("Partiellement payée"),
    PAYEE("Payée"),
    EN_RETARD("En retard"),
    ANNULEE("Annulée");

    private final String libelle;

    StatutFacture(String libelle) {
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
