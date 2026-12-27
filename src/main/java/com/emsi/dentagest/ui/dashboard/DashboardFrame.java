
package com.emsi.dentagest.ui.dashboard;

import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;

import com.emsi.dentagest.ui.auth.LoginFrame;
import com.emsi.dentagest.ui.dashboard.components.NavbarPanel;
import com.emsi.dentagest.ui.dashboard.components.SidebarPanel;
import com.emsi.dentagest.ui.dashboard.pages.AccueilPanel;
import com.emsi.dentagest.ui.utilisateur.UtilisateursPanel;
import com.emsi.dentagest.util.SessionUtilisateur;
import com.emsi.dentagest.ui.dentiste.DentistesPanel;
import com.emsi.dentagest.ui.facturation.FacturationPanel;
import com.emsi.dentagest.service.DroitsConsultations;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;
import com.emsi.dentagest.ui.consultation.ConsultationPanel;
import com.emsi.dentagest.ui.document.DocumentsPanel;
import com.emsi.dentagest.ui.dossier.DossiersMedicauxPanel;
import com.emsi.dentagest.ui.patient.PatientPanel;
import com.emsi.dentagest.ui.rdv.AlerteRendezVous;
import com.emsi.dentagest.ui.rdv.RendezVousPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class DashboardFrame extends JFrame {

    private final Color BACKGROUND = new Color(246, 248, 247);

    private final Utilisateur utilisateur;

    private JPanel contentPanel;
    private NavbarPanel navbarPanel;

    private SidebarPanel sidebar;

    // Modules Patients + Rendez-vous
    private final PatientService patientService = new PatientService();
    private final RendezVousService rendezVousService = new RendezVousService();
    private AlerteRendezVous alertesRendezVous;
    private boolean sidebarVisible = true;

    public DashboardFrame() {

        utilisateur = SessionUtilisateur.getUtilisateurConnecte();

        if (utilisateur == null) {

            dispose();

            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));

            return;
        }

        initialiserFenetre();
        construireInterface();
        demarrerAlertesRendezVous();
    }

    /** RDV du jour a la connexion + alerte 15 minutes avant chaque RDV (EF-13). */
    private void demarrerAlertesRendezVous() {
        SwingUtilities.invokeLater(() ->
                AlerteRendezVous.afficherRendezVousDuJour(this, rendezVousService, utilisateur));
        alertesRendezVous = AlerteRendezVous.demarrer(this, rendezVousService, utilisateur);
    }

    private void initialiserFenetre() {

        setTitle("DentaGest | Gestion du cabinet dentaire");

        setSize(1250, 780);

        setMinimumSize(new Dimension(1050, 650));

        setLocationRelativeTo(null);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    private void construireInterface() {

        setLayout(new BorderLayout());

        sidebar = new SidebarPanel(
                utilisateur.getRole(),
                this::afficherSection,
                this::deconnecter);

        add(sidebar, BorderLayout.WEST);

        JPanel mainPanel = new JPanel(new BorderLayout());

        mainPanel.setBackground(BACKGROUND);

        navbarPanel = new NavbarPanel(
                utilisateur,
                this::basculerSidebar);
        mainPanel.add(navbarPanel, BorderLayout.NORTH);

        contentPanel = new JPanel(new BorderLayout());

        contentPanel.setBackground(BACKGROUND);

        contentPanel.setBorder(
                new EmptyBorder(28, 30, 28, 30));

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        afficherSection("Accueil");
    }

    private void afficherSection(String section) {

        contentPanel.removeAll();

        switch (section) {

            case "Accueil":

                contentPanel.add(new AccueilPanel(utilisateur), BorderLayout.CENTER);

                break;

            case "Utilisateurs":

                if (utilisateur.getRole() != Role.ADMINISTRATEUR) {
                    afficherAccesRefuse();
                    return;
                }

                contentPanel.add(new UtilisateursPanel(), BorderLayout.CENTER);

                break;
            case "Dentistes":
                if (utilisateur.getRole() != Role.ADMINISTRATEUR) {
                    afficherAccesRefuse();
                    return;
                }
                contentPanel.add(new DentistesPanel(), BorderLayout.CENTER);
                break;
            case "Patients":

                contentPanel.add(new PatientPanel(patientService, rendezVousService, utilisateur), BorderLayout.CENTER);

                break;

            case "Rendez-vous":

                contentPanel.add(new RendezVousPanel(rendezVousService, patientService, utilisateur), BorderLayout.CENTER);

                break;

            case "Consultations":

                if (!DroitsConsultations.peutVoirCatalogue(utilisateur)) {
                    afficherAccesRefuse();
                    return;
                }
                contentPanel.add(new ConsultationPanel(utilisateur), BorderLayout.CENTER);

                break;

            case "Facturation":
                if (utilisateur.getRole() != Role.ADMINISTRATEUR
                        && utilisateur.getRole() != Role.SECRETAIRE) {
                    afficherAccesRefuse();
                    return;
                }
                contentPanel.add(new FacturationPanel(), BorderLayout.CENTER);
                break;

            case "Dossiers médicaux":

                if (!DroitsConsultations.peutVoirDossiers(utilisateur)) {
                    afficherAccesRefuse();
                    return;
                }
                contentPanel.add(new DossiersMedicauxPanel(utilisateur), BorderLayout.CENTER);

                break;

            case "Documents":

                if (!DroitsConsultations.peutImprimerDocuments(utilisateur)) {
                    afficherAccesRefuse();
                    return;
                }
                contentPanel.add(new DocumentsPanel(utilisateur), BorderLayout.CENTER);

                break;

            default:

                afficherPageEnConstruction(section);

                break;
        }

        navbarPanel.changerTitre(section);

        rafraichirContenu();
    }

    private void afficherPageEnConstruction(String titre) {

        JPanel panel = new JPanel(new GridBagLayout());

        panel.setBackground(Color.WHITE);

        JLabel label = new JLabel(
                titre + " - Module en construction");

        label.setFont(
                new Font("Segoe UI", Font.BOLD, 20));

        label.setForeground(new Color(13, 75, 62));

        panel.add(label);

        contentPanel.add(panel, BorderLayout.CENTER);
    }

    private void afficherAccesRefuse() {

        afficherPageEnConstruction("Accès refusé : vous n'avez pas les autorisations nécessaires.");

        navbarPanel.changerTitre("Accès refusé");

        rafraichirContenu();
    }

    private void rafraichirContenu() {

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void deconnecter() {

        int choix = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous vraiment vous déconnecter ?",
                "Déconnexion",
                JOptionPane.YES_NO_OPTION);

        if (choix == JOptionPane.YES_OPTION) {

            if (alertesRendezVous != null) {
                alertesRendezVous.arreter();
            }

            SessionUtilisateur.deconnecter();

            dispose();

            SwingUtilities.invokeLater(() -> {

                LoginFrame login = new LoginFrame();

                login.setVisible(true);
            });
        }
    }

    private void basculerSidebar() {

        sidebarVisible = !sidebarVisible;

        sidebar.setVisible(sidebarVisible);

        revalidate();
        repaint();
    }
}
