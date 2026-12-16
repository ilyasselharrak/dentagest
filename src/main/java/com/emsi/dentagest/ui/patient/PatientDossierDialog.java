package com.emsi.dentagest.ui.patient;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DroitsPatientsRdv;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.PatientService.FactureResume;
import com.emsi.dentagest.service.RendezVousService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Dossier d'un patient :
 * <ul>
 *   <li>EF-06 : antécédents et allergies affichés en tête du dossier (dentiste uniquement)</li>
 *   <li>EF-07 : historique complet — rendez-vous, consultations, actes, factures</li>
 * </ul>
 * Les onglets affichés dépendent du profil connecté (section 4 du cahier des charges).
 */
public class PatientDossierDialog extends JDialog {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color ROUGE_ALERTE = new Color(183, 28, 28);

    private final PatientService patientService;
    private final RendezVousService rendezVousService;
    private final Utilisateur utilisateur;
    private Patient patient;
    private boolean modifie;

    private PatientDossierDialog(Window parent, PatientService patientService, RendezVousService rendezVousService,
                                 Utilisateur utilisateur, Patient patient) {
        super(parent, "Dossier " + patient.getNumeroDossier(), ModalityType.APPLICATION_MODAL);
        this.patientService = patientService;
        this.rendezVousService = rendezVousService;
        this.utilisateur = utilisateur;
        this.patient = patient;
        construire();
        setSize(900, 620);
        setLocationRelativeTo(parent);
    }

    /** Ouvre le dossier. Renvoie true si le patient a été modifié depuis le dossier. */
    public static boolean afficher(Component parent, PatientService patientService,
                                   RendezVousService rendezVousService, Utilisateur utilisateur, Patient patient) {
        Window fenetre = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        PatientDossierDialog dialog = new PatientDossierDialog(fenetre, patientService, rendezVousService,
                utilisateur, patient);
        dialog.setVisible(true);
        return dialog.modifie;
    }

    private void construire() {
        getContentPane().removeAll();
        getContentPane().setLayout(new BorderLayout());

        JPanel entete = new JPanel();
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.add(construireIdentite());
        if (DroitsPatientsRdv.peutVoirDossierMedical(utilisateur)) {
            entete.add(construireAlerteMedicale());
        }
        getContentPane().add(entete, BorderLayout.NORTH);
        getContentPane().add(construireOnglets(), BorderLayout.CENTER);
        getContentPane().add(construireBoutons(), BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    private JPanel construireIdentite() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));
        JLabel nom = new JLabel(patient.getNom().toUpperCase() + " " + patient.getPrenom()
                + (patient.isArchive() ? "   (archivé)" : ""));
        nom.setFont(nom.getFont().deriveFont(Font.BOLD, 18f));
        Integer age = PatientService.calculerAge(patient.getDateNaissance());
        JLabel details = new JLabel(String.join("   ·   ",
                patient.getNumeroDossier(),
                age == null ? "âge inconnu" : age + " ans",
                patient.getSexe() == null ? "sexe non renseigné" : patient.getSexe(),
                "CIN : " + valeur(patient.getCin()),
                "Tél. : " + valeur(patient.getTelephone())));
        details.setForeground(Color.DARK_GRAY);
        panel.add(nom, BorderLayout.NORTH);
        panel.add(details, BorderLayout.CENTER);
        if (patient.getAdresse() != null) {
            panel.add(new JLabel(patient.getAdresse()), BorderLayout.SOUTH);
        }
        return panel;
    }

    /** EF-06 : informations médicales critiques en tête du dossier. */
    private JPanel construireAlerteMedicale() {
        boolean allergies = patient.getAllergies() != null && !patient.getAllergies().isBlank();
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 14, 8, 14),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 5, 0, 0, allergies ? ROUGE_ALERTE : Color.LIGHT_GRAY),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10))));
        panel.setBackground(allergies ? new Color(255, 235, 238) : new Color(245, 245, 245));
        panel.setOpaque(true);

        JLabel labelAllergies = new JLabel(allergies
                ? "⚠ ALLERGIES : " + patient.getAllergies()
                : "Aucune allergie connue");
        labelAllergies.setFont(labelAllergies.getFont().deriveFont(Font.BOLD, 13f));
        labelAllergies.setForeground(allergies ? ROUGE_ALERTE : Color.DARK_GRAY);
        panel.add(labelAllergies);
        panel.add(new JLabel("Antécédents : " + valeur(patient.getAntecedents()).replace('\n', ' ')));
        return panel;
    }

    private JTabbedPane construireOnglets() {
        JTabbedPane onglets = new JTabbedPane();
        try {
            onglets.addTab("Rendez-vous", ongletRendezVous());
            if (DroitsPatientsRdv.peutVoirDossierMedical(utilisateur)) {
                onglets.addTab("Consultations", ongletConsultations());
                onglets.addTab("Actes réalisés", ongletActes());
            }
            if (DroitsPatientsRdv.peutVoirFactures(utilisateur)) {
                onglets.addTab("Factures", ongletFactures());
            }
        } catch (DentaGestException e) {
            onglets.addTab("Erreur", new JLabel("  " + e.getMessage()));
        }
        return onglets;
    }

    private JComponent ongletRendezVous() {
        List<RendezVous> rdvs = rendezVousService.historiquePatient(patient.getId());
        DefaultTableModel m = modele("Date", "Durée", "Dentiste", "Motif", "Statut");
        for (RendezVous r : rdvs) {
            m.addRow(new Object[]{r.getDateHeure().format(FORMAT_DATE_HEURE), r.getDuree() + " min",
                    "Dr " + r.getDentiste().getNom(), valeur(r.getMotif()),
                    RendezVousService.libelle(r.getStatut())});
        }
        return tableau(m, "Aucun rendez-vous.");
    }

    private JComponent ongletConsultations() {
        List<Consultation> consultations = patientService.consultations(patient.getId());
        DefaultTableModel m = modele("Date", "Dentiste", "Observations");
        for (Consultation c : consultations) {
            m.addRow(new Object[]{c.getDate().format(FORMAT_DATE_HEURE), "Dr " + c.getDentiste().getNom(),
                    valeur(c.getObservations()).replace('\n', ' ')});
        }
        return tableau(m, "Aucune consultation.");
    }

    private JComponent ongletActes() {
        List<ActeRealise> actes = patientService.actesRealises(patient.getId());
        DefaultTableModel m = modele("Date", "Code", "Acte", "Dent", "Prix appliqué");
        for (ActeRealise a : actes) {
            m.addRow(new Object[]{a.getConsultation().getDate().format(FORMAT_DATE), a.getActe().getCode(),
                    a.getActe().getLibelle(), valeur(a.getDent()), montant(a.getPrixApplique())});
        }
        return tableau(m, "Aucun acte réalisé.");
    }

    private JComponent ongletFactures() {
        List<FactureResume> factures = patientService.factures(patient.getId());
        DefaultTableModel m = modele("N° facture", "Date", "Montant", "Payé", "Reste à payer", "Statut");
        double totalReste = 0;
        for (FactureResume f : factures) {
            totalReste += f.reste();
            m.addRow(new Object[]{f.facture().getNumero(), f.facture().getDate().format(FORMAT_DATE),
                    montant(f.facture().getMontantTotal()), montant(f.paye()), montant(f.reste()),
                    f.facture().getStatut() == null ? "" : f.facture().getStatut().name().replace('_', ' ')});
        }
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(tableau(m, "Aucune facture."), BorderLayout.CENTER);
        JLabel total = new JLabel("Total restant dû : " + montant(totalReste) + "  ");
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        total.setFont(total.getFont().deriveFont(Font.BOLD));
        if (totalReste > 0) {
            total.setForeground(ROUGE_ALERTE);
        }
        panel.add(total, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel construireBoutons() {
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        if (DroitsPatientsRdv.peutModifierPatients(utilisateur)) {
            JButton modifier = new JButton("Modifier la fiche");
            modifier.addActionListener(e -> {
                Patient maj = PatientFormDialog.afficher(this, patientService, patient,
                        DroitsPatientsRdv.peutVoirDossierMedical(utilisateur));
                if (maj != null) {
                    patient = maj;
                    modifie = true;
                    construire();
                }
            });
            boutons.add(modifier);
        }
        JButton fermer = new JButton("Fermer");
        fermer.addActionListener(e -> dispose());
        boutons.add(fermer);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        return boutons;
    }

    // ------------------------------------------------------------------ utilitaires

    private static DefaultTableModel modele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int ligne, int colonne) {
                return false;
            }
        };
    }

    private static JComponent tableau(DefaultTableModel modele, String siVide) {
        if (modele.getRowCount() == 0) {
            JLabel vide = new JLabel(siVide, SwingConstants.CENTER);
            vide.setForeground(Color.GRAY);
            return vide;
        }
        JTable table = new JTable(modele);
        table.setRowHeight(22);
        table.setAutoCreateRowSorter(true);
        return new JScrollPane(table);
    }

    private static String montant(double valeur) {
        return String.format(Locale.FRANCE, "%,.2f DH", valeur);
    }

    private static String valeur(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }
}
