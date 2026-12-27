package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ConsultationDao {

    /**
     * Enregistre la consultation et ses actes dans une seule transaction.
     * Le rendez-vous associé, s'il existe, passe à HONORE.
     */
    Consultation enregistrer(Consultation consultation, List<ActeRealise> actes);

    /** Met à jour la consultation et remplace la liste de ses actes, dans une seule transaction. */
    Consultation modifierAvecActes(Consultation consultation, List<ActeRealise> actes);

    /** Met à jour la date et les observations, sans toucher aux actes. */
    Consultation modifier(Consultation consultation);

    Optional<Consultation> trouverParId(int id);

    /**
     * Recherche par patient (nom, prénom, n° de dossier) dans [debut, fin[.
     * dentisteId, debut et fin peuvent être null (pas de filtre).
     */
    List<Consultation> rechercher(String motCle, LocalDateTime debut, LocalDateTime fin, Integer dentisteId);

    boolean existePourRendezVous(int rendezVousId);

    /** Vrai si la consultation a une facture non annulée. */
    boolean estFacturee(int consultationId);
}
