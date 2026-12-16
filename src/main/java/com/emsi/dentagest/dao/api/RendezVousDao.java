package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RendezVousDao {

    RendezVous sauvegarder(RendezVous rendezVous);

    RendezVous modifier(RendezVous rendezVous);

    Optional<RendezVous> trouverParId(int id);

    /** Rendez-vous dont le début est dans [debut, fin[, triés par date. dentisteId null = tous les dentistes. */
    List<RendezVous> listerEntre(LocalDateTime debut, LocalDateTime fin, Integer dentisteId);

    List<RendezVous> listerParPatient(int patientId);

    /**
     * Rendez-vous actifs (ni annulés ni absents) d'un dentiste qui commencent dans [debutMin, finMax[.
     * Sert de pré-filtre à la détection de chevauchement (le test exact est fait dans le service).
     */
    List<RendezVous> listerActifsDentiste(int dentisteId, LocalDateTime debutMin, LocalDateTime finMax, int idAExclure);

    /** Même chose pour un patient (un patient ne peut pas être à deux endroits en même temps). */
    List<RendezVous> listerActifsPatient(int patientId, LocalDateTime debutMin, LocalDateTime finMax, int idAExclure);

    /** Nombre de rendez-vous dans [debut, fin[. statut null = tous les statuts. */
    long compterEntre(LocalDateTime debut, LocalDateTime fin, StatutRendezVous statut);

    /**
     * Dentistes actifs, pour les listes déroulantes du planning.
     * (À remplacer par UtilisateurDao quand le module Utilisateurs sera prêt.)
     */
    List<Dentiste> listerDentistesActifs();
}
