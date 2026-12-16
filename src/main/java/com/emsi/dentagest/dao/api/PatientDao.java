package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.Patient;

import java.util.List;
import java.util.Optional;

public interface PatientDao {

    Patient sauvegarder(Patient patient);

    Patient modifier(Patient patient);

    /** Supprime définitivement le patient et ses rendez-vous, dans une seule transaction (RG-07 vérifiée avant). */
    void supprimerAvecRendezVous(int id);

    Optional<Patient> trouverParId(int id);

    List<Patient> listerTous();

    /**
     * Recherche par nom, prénom, numéro de dossier, CIN ou téléphone.
     * Un mot-clé vide renvoie tous les patients.
     */
    List<Patient> rechercher(String motCle, boolean inclureArchives);

    /** Vrai si un autre patient (id différent de idAExclure) possède déjà ce CIN. */
    boolean cinExiste(String cin, int idAExclure);

    /** Plus grand numéro de dossier commençant par le préfixe donné (ex. "PAT-2026-"), ou null. */
    String dernierNumeroDossier(String prefixe);

    long compterActifs();
}
