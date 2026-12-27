package com.emsi.dentagest.ui.dossier;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.DocumentMedical;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.ConsultationService;
import com.emsi.dentagest.service.DocumentService;
import com.emsi.dentagest.service.DroitsConsultations;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.ui.consultation.Composants;
import com.emsi.dentagest.ui.consultation.ConsultationFormDialog;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import com.emsi.dentagest.ui.document.DocumentActions;
import com.emsi.dentagest.ui.document.DocumentFormDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Écran « Dossiers médicaux » du dentiste : la liste des patients à gauche, le dossier à droite
 * (allergies et antécédents en tête, consultations, actes, ordonnances et certificats).
 */
public class DossiersMedicauxPanel extends JPanel {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PatientService patientService = new PatientService();
    private final ConsultationService consultationService = new ConsultationService();
    private final DocumentService documentService = new DocumentService();
    private final Utilisateur utilisateur;

    private final JTextField recherche = Composants.champ(new JTextField());
    private final DefaultListModel<Patient> patients = new DefaultListModel<>();
    private final JList<Patient> liste = new JList<>(patients);
    private final JPanel dossier = new JPanel(new BorderLayout(0, 12));

    private Patient patient;
    private List<Consultation> consultations = new ArrayList<>();
    private List<DocumentMedical> documents = new ArrayList<>();
    private JTable tableConsultations;
    private JTable tableDocuments;
    private int ongletActif;

    public DossiersMedicauxPanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout(16, 0));
        setOpaque(false);

        liste.setFixedCellHeight(52);
        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setSelectionBackground(Composants.SELECTION);
        liste.setCellRenderer(new RenduPatient());
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && liste.getSelectedValue() != null) {
                patient = liste.getSelectedValue();
                afficherDossier();
            }
        });
        recherche.setToolTipText("Nom, CIN, téléphone ou n° de dossier");
        Composants.auChangement(recherche, this::chargerPatients);

        JPanel haut = new JPanel(new BorderLayout(0, 6));
        haut.setOpaque(false);
        haut.add(Composants.titreChamp("Rechercher un patient"), BorderLayout.NORTH);
        haut.add(recherche, BorderLayout.CENTER);

        DashboardUi.Carte gauche = new DashboardUi.Carte();
        gauche.setLayout(new BorderLayout(0, 12));
        gauche.setBorder(new EmptyBorder(16, 14, 14, 14));
        gauche.setPreferredSize(new Dimension(270, 0));
        gauche.add(haut, BorderLayout.NORTH);
        gauche.add(Composants.defilement(liste), BorderLayout.CENTER);

        DashboardUi.Carte droite = new DashboardUi.Carte();
        droite.setLayout(new BorderLayout());
        droite.setBorder(new EmptyBorder(16, 18, 14, 18));
        dossier.setOpaque(false);
        droite.add(dossier, BorderLayout.CENTER);

        add(gauche, BorderLayout.WEST);
        add(droite, BorderLayout.CENTER);
        afficherMessage("Choisissez un patient dans la liste.");
        chargerPatients();
    }

    private void chargerPatients() {
        try {
            patients.clear();
            for (Patient p : patientService.rechercher(recherche.getText(), true)) {
                patients.addElement(p);
            }
            if (patients.isEmpty()) {
                afficherMessage("Aucun patient trouvé.");
            } else {
                liste.setSelectedIndex(Math.max(0, patients.indexOf(patient)));
            }
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
    }

    private void afficherMessage(String message) {
        dossier.removeAll();
        JLabel label = DashboardUi.label(message, 14, Font.PLAIN, DashboardUi.TEXTE_CLAIR);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        dossier.add(label, BorderLayout.CENTER);
        dossier.revalidate();
        dossier.repaint();
    }

    private void afficherDossier() {
        try {
            consultations = patientService.consultations(patient.getId());
            documents = documentService.documentsPatient(utilisateur, patient.getId());
            List<ActeRealise> actes = patientService.actesRealises(patient.getId());

            dossier.removeAll();
            dossier.add(entete(), BorderLayout.NORTH);

            JTabbedPane onglets = new JTabbedPane();
            onglets.setFont(new Font(DashboardUi.POLICE, Font.BOLD, 13));
            onglets.addTab("Consultations (" + consultations.size() + ")", ongletConsultations());
            onglets.addTab("Actes (" + actes.size() + ")", ongletActes(actes));
            onglets.addTab("Documents (" + documents.size() + ")", ongletDocuments());
            onglets.setSelectedIndex(ongletActif);
            onglets.addChangeListener(e -> ongletActif = onglets.getSelectedIndex());
            dossier.add(onglets, BorderLayout.CENTER);
            dossier.revalidate();
            dossier.repaint();
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
    }

    /** Identité, puis allergies et antécédents toujours visibles (EF-06). */
    private JPanel entete() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        Integer age = PatientService.calculerAge(patient.getDateNaissance());
        panel.add(aGauche(DashboardUi.label(patient.getNom().toUpperCase() + " " + patient.getPrenom()
                + (patient.isArchive() ? " (archivé)" : ""), 21, Font.BOLD, DashboardUi.VERT_FONCE)));
        panel.add(Box.createVerticalStrut(4));
        panel.add(aGauche(DashboardUi.label(patient.getNumeroDossier() + "   |   "
                + (age == null ? "âge inconnu" : age + " ans") + "   |   Tél. "
                + Composants.texte(patient.getTelephone()), 13, Font.PLAIN, DashboardUi.TEXTE_CLAIR)));
        panel.add(Box.createVerticalStrut(10));

        boolean allergie = patient.getAllergies() != null && !patient.getAllergies().isBlank();
        JPanel alerte = new JPanel(new GridLayout(0, 1, 0, 3));
        alerte.setBackground(allergie ? new Color(255, 235, 238) : new Color(240, 246, 243));
        alerte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, allergie ? DashboardUi.ROUGE : DashboardUi.VERT),
                new EmptyBorder(8, 12, 8, 12)));
        alerte.add(DashboardUi.label(allergie ? "Allergies : " + patient.getAllergies() : "Aucune allergie signalée",
                13, Font.BOLD, allergie ? DashboardUi.ROUGE : DashboardUi.VERT_FONCE));
        alerte.add(DashboardUi.label("Antécédents : "
                        + Composants.texte(patient.getAntecedents()).replace('\n', ' '),
                13, Font.PLAIN, DashboardUi.TEXTE));
        panel.add(aGauche(alerte));
        return panel;
    }

    private static JComponent aGauche(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private JPanel ongletConsultations() {
        DefaultTableModel modele = Composants.modele("Date", "Dentiste", "Observations");
        for (Consultation c : consultations) {
            modele.addRow(new Object[]{c.getDate().format(DATE), "Dr " + c.getDentiste().getNom(),
                    Composants.texte(c.getObservations()).replace('\n', ' ')});
        }
        tableConsultations = Composants.table(modele);
        largeurs(tableConsultations, 90, 120, 380);

        JButton nouvelle = Composants.bouton("Nouvelle consultation", FontAwesomeSolid.PLUS, DashboardUi.VERT);
        JButton ouvrir = Composants.bouton("Ouvrir", FontAwesomeSolid.PEN, DashboardUi.BLEU);
        JButton ordonnance = Composants.bouton("Ordonnance", FontAwesomeSolid.PRESCRIPTION, DashboardUi.VERT_FONCE);
        JButton certificat = Composants.bouton("Certificat", FontAwesomeSolid.FILE_MEDICAL, DashboardUi.VERT_FONCE);
        nouvelle.setEnabled(!patient.isArchive());
        nouvelle.addActionListener(e -> recharger(
                ConsultationFormDialog.afficher(this, consultationService, utilisateur, null, patient)));
        ouvrir.addActionListener(e -> recharger(ConsultationFormDialog.afficher(this, consultationService,
                utilisateur, consultationChoisie(), null)));
        ordonnance.addActionListener(e -> recharger(
                DocumentFormDialog.ordonnance(this, utilisateur, consultationChoisie())));
        certificat.addActionListener(e -> recharger(
                DocumentFormDialog.certificat(this, utilisateur, consultationChoisie())));

        // un dentiste lit tout l'historique, mais n'écrit que dans ses propres consultations
        JButton[] surSelection = {ouvrir, ordonnance, certificat};
        Runnable maj = () -> {
            boolean possible = tableConsultations.getSelectedRow() >= 0
                    && DroitsConsultations.peutModifier(utilisateur, consultationChoisie());
            for (JButton b : surSelection) {
                b.setEnabled(possible);
            }
        };
        tableConsultations.getSelectionModel().addListSelectionListener(e -> maj.run());
        maj.run();
        return onglet(tableConsultations, nouvelle, ouvrir, ordonnance, certificat);
    }

    private JPanel ongletActes(List<ActeRealise> actes) {
        DefaultTableModel modele = Composants.modele("Date", "Acte", "Dent", "Dentiste", "Prix");
        for (ActeRealise a : actes) {
            modele.addRow(new Object[]{a.getConsultation().getDate().format(DATE), a.getActe().getLibelle(),
                    Composants.texte(a.getDent()), "Dr " + a.getConsultation().getDentiste().getNom(),
                    DashboardUi.formaterDh(a.getPrixApplique())});
        }
        JTable table = Composants.table(modele);
        largeurs(table, 90, 230, 60, 120, 100);
        return onglet(table);
    }

    private JPanel ongletDocuments() {
        DefaultTableModel modele = Composants.modele("Date", "Type", "Contenu");
        for (DocumentMedical d : documents) {
            modele.addRow(new Object[]{d.getDate().format(DATE), DocumentService.type(d),
                    d.getContenu().replaceAll("\\s+", " ")});
        }
        tableDocuments = Composants.table(modele);
        largeurs(tableDocuments, 90, 130, 370);

        JButton pdf = Composants.bouton("PDF", FontAwesomeSolid.FILE_PDF, DashboardUi.BLEU);
        JButton imprimer = Composants.bouton("Imprimer", FontAwesomeSolid.PRINT, DashboardUi.VERT);
        pdf.setEnabled(false);
        imprimer.setEnabled(false);
        pdf.addActionListener(e -> DocumentActions.exporterPdf(this, documents.get(tableDocuments.getSelectedRow())));
        imprimer.addActionListener(e -> DocumentActions.imprimer(this, documents.get(tableDocuments.getSelectedRow())));
        tableDocuments.getSelectionModel().addListSelectionListener(e -> {
            pdf.setEnabled(tableDocuments.getSelectedRow() >= 0);
            imprimer.setEnabled(tableDocuments.getSelectedRow() >= 0);
        });
        return onglet(tableDocuments, pdf, imprimer);
    }

    private JPanel onglet(JTable table, JButton... actions) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(10, 0, 0, 0));
        panel.add(Composants.defilement(table), BorderLayout.CENTER);
        if (actions.length > 0) {
            JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            bas.setOpaque(false);
            for (JButton b : actions) {
                bas.add(b);
            }
            panel.add(bas, BorderLayout.SOUTH);
        }
        return panel;
    }

    private static void largeurs(JTable table, int... largeurs) {
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
    }

    private Consultation consultationChoisie() {
        return consultations.get(tableConsultations.getSelectedRow());
    }

    private void recharger(Object resultat) {
        if (resultat != null) {
            afficherDossier();
        }
    }

    /** Nom en gras, numéro de dossier dessous, en rouge si le patient a une allergie. */
    private static class RenduPatient extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
            super.getListCellRendererComponent(l, "", i, s, false);
            Patient p = (Patient) v;
            boolean allergie = p.getAllergies() != null && !p.getAllergies().isBlank();
            setText("<html><b>" + echapper(p.getNom().toUpperCase() + " " + p.getPrenom()) + "</b><br>"
                    + "<font color='" + (allergie ? "#b93a3a" : "#828f89") + "'>" + p.getNumeroDossier()
                    + (allergie ? " - allergie" : "") + "</font></html>");
            setForeground(DashboardUi.TEXTE);
            setFont(new Font(DashboardUi.POLICE, Font.PLAIN, 13));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            return this;
        }

        private static String echapper(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;");
        }
    }
}
