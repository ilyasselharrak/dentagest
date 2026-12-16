package com.emsi.dentagest.service;

import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;

/**
 * Droits d'accès des modules Patients et Rendez-vous, d'après la section 4 du cahier des charges :
 *
 * <pre>
 * Fonction                           Administrateur   Dentiste       Secrétaire
 * Gérer les patients (fiche admin.)  consultation     oui            oui
 * Consulter l'historique médical     —                oui            —
 * Gérer les rendez-vous / agendas    consultation     son agenda     oui
 * Facturation (consultation)         consultation     consultation   oui
 * </pre>
 *
 * Toutes les règles sont ici, pour que les écrans ne fassent qu'appeler ces méthodes.
 */
public final class DroitsPatientsRdv {

    private DroitsPatientsRdv() {
    }

    // ------------------------------------------------------------------ patients

    public static boolean peutConsulterPatients(Utilisateur u) {
        return u != null; // les trois profils
    }

    public static boolean peutModifierPatients(Utilisateur u) {
        return estRole(u, Role.DENTISTE) || estRole(u, Role.SECRETAIRE);
    }

    /** Antécédents, allergies, consultations et actes : réservés au dentiste. */
    public static boolean peutVoirDossierMedical(Utilisateur u) {
        return estRole(u, Role.DENTISTE);
    }

    public static boolean peutVoirFactures(Utilisateur u) {
        return u != null; // admin et dentiste en consultation, secrétaire en gestion
    }

    // ------------------------------------------------------------------ rendez-vous

    public static boolean peutGererRendezVous(Utilisateur u) {
        return estRole(u, Role.DENTISTE) || estRole(u, Role.SECRETAIRE);
    }

    /**
     * Agenda imposé : un dentiste ne voit et ne gère que son propre agenda.
     *
     * @return l'id du dentiste connecté, ou null si l'utilisateur peut voir tous les agendas
     */
    public static Integer agendaImpose(Utilisateur u) {
        return estRole(u, Role.DENTISTE) ? u.getId() : null;
    }

    public static boolean peutModifierRendezVous(Utilisateur u, RendezVous rdv) {
        if (!peutGererRendezVous(u) || rdv == null) {
            return false;
        }
        Integer agenda = agendaImpose(u);
        return agenda == null || rdv.getDentiste().getId() == agenda;
    }

    private static boolean estRole(Utilisateur u, Role role) {
        return u != null && u.isActif() && u.getRole() == role;
    }
}
