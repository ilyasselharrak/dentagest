package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.StatutFacture;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FactureDao {

    Optional<Facture> trouverParId(int id);

    Optional<Facture> trouverParNumero(String numero);

    Optional<Facture> trouverActiveParConsultationId(int consultationId);

    List<Facture> trouverTous();

    List<Facture> trouverParPatientId(int patientId);

    List<Facture> trouverParStatut(StatutFacture statut);

    List<Facture> rechercher(String motCle, StatutFacture statut, LocalDate dateDebut, LocalDate dateFin);

    void enregistrer(Facture facture);

    void modifier(Facture facture);

    void supprimer(int id);

    String genererProchainNumero();

    Optional<Consultation> trouverConsultationParId(int consultationId);

    List<Consultation> trouverConsultationsNonFacturees();

    List<ActeRealise> trouverActesRealisesParConsultation(int consultationId);
}
