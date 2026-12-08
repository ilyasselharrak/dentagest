package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.ModePaiement;
import com.emsi.dentagest.model.Paiement;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PaiementDao {

    Optional<Paiement> trouverParId(int id);

    Optional<Paiement> trouverParNumeroRecu(String numeroRecu);

    List<Paiement> trouverTous();

    List<Paiement> trouverParFactureId(int factureId);

    List<Paiement> rechercher(String motCle, ModePaiement mode, LocalDate dateDebut, LocalDate dateFin);

    double calculerTotalNetPayePourFacture(int factureId);

    void enregistrer(Paiement paiement);

    void modifier(Paiement paiement);

    void supprimer(int id);

    String genererProchainNumeroRecu(boolean remboursement);
}
