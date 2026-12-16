package com.emsi.dentagest.ui;

import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;
import com.emsi.dentagest.ui.patient.PatientPanel;
import com.emsi.dentagest.ui.rdv.AlerteRendezVous;
import com.emsi.dentagest.ui.rdv.RendezVousPanel;

import javax.swing.*;

/**
 * Point d'intégration unique des modules M2 (Patients) et M3 (Rendez-vous) dans MainFrame.
 *
 * <pre>
 * // dans MainFrame, après la connexion :
 * AlerteRendezVous alertes = ModulePatientsRdv.integrer(this, onglets, utilisateurConnecte);
 * // à la déconnexion :
 * alertes.arreter();
 * </pre>
 */
public final class ModulePatientsRdv {

    private ModulePatientsRdv() {
    }

    /**
     * Ajoute les onglets « Rendez-vous » et « Patients », affiche les RDV du jour (EF-13)
     * et démarre les alertes 15 minutes avant chaque RDV.
     */
    public static AlerteRendezVous integrer(JFrame fenetre, JTabbedPane onglets, Utilisateur utilisateur) {
        PatientService patientService = new PatientService();
        RendezVousService rendezVousService = new RendezVousService();

        onglets.addTab("Rendez-vous", new RendezVousPanel(rendezVousService, patientService, utilisateur));
        onglets.addTab("Patients", new PatientPanel(patientService, rendezVousService, utilisateur));

        SwingUtilities.invokeLater(() ->
                AlerteRendezVous.afficherRendezVousDuJour(fenetre, rendezVousService, utilisateur));
        return AlerteRendezVous.demarrer(fenetre, rendezVousService, utilisateur);
    }
}
