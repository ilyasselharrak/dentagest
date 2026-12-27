package com.emsi.dentagest.service;

import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;

/**
 * Droits des modules Consultations et Documents (section 4 du cahier des charges) :
 *
 * <pre>
 * Fonction                              Administrateur   Dentiste       Secrétaire
 * Saisir les consultations et actes     -                oui            -
 * Consulter l'historique médical        -                oui            -
 * Ordonnances et certificats            -                oui            impression
 * Catalogue des actes et des tarifs     oui              consultation   -
 * </pre>
 */
public final class DroitsConsultations {

    private DroitsConsultations() {
    }

    public static boolean peutSaisirConsultations(Utilisateur u) {
        return estRole(u, Role.DENTISTE);
    }

    /** Un dentiste ne modifie que ses propres consultations. */
    public static boolean peutModifier(Utilisateur u, Consultation c) {
        return peutSaisirConsultations(u) && c != null && c.getDentiste() != null
                && c.getDentiste().getId() == u.getId();
    }

    public static boolean peutVoirDossiers(Utilisateur u) {
        return estRole(u, Role.DENTISTE);
    }

    public static boolean peutRedigerDocuments(Utilisateur u) {
        return estRole(u, Role.DENTISTE);
    }

    public static boolean peutImprimerDocuments(Utilisateur u) {
        return estRole(u, Role.DENTISTE) || estRole(u, Role.SECRETAIRE);
    }

    public static boolean peutVoirCatalogue(Utilisateur u) {
        return estRole(u, Role.ADMINISTRATEUR) || estRole(u, Role.DENTISTE);
    }

    public static boolean peutGererCatalogue(Utilisateur u) {
        return estRole(u, Role.ADMINISTRATEUR);
    }

    /** À appeler au début des opérations des services. */
    static void exiger(boolean autorise) {
        if (!autorise) {
            throw new ValidationException("Vous n'avez pas le droit de faire cette opération.");
        }
    }

    private static boolean estRole(Utilisateur u, Role role) {
        return u != null && u.isActif() && u.getRole() == role;
    }
}
