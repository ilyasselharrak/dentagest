package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;

import java.util.List;
import java.util.Map;

/**
 * Lectures seules pour l'historique complet d'un patient (EF-07).
 * Ces requêtes lisent les tables des modules Consultations et Facturation
 * sans jamais les modifier : chaque module reste maître de ses propres écritures.
 */
public interface HistoriquePatientDao {

    List<Consultation> listerConsultations(int patientId);

    List<ActeRealise> listerActesRealises(int patientId);

    List<Facture> listerFactures(int patientId);

    long compterConsultations(int patientId);

    long compterFactures(int patientId);

    /** Total déjà payé pour chaque facture du patient : id facture → montant payé. */
    Map<Integer, Double> totauxPayesParFacture(int patientId);
}
