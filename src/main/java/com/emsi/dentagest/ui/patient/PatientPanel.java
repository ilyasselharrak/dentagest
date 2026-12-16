package com.emsi.dentagest.ui.patient;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DroitsPatientsRdv;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Écran « Patients » (module M2) :
 * <ul>
 *   <li>EF-04 création / modification / consultation de la fiche</li>
 *   <li>EF-05 recherche par nom, CIN, téléphone, n° de dossier ; filtre et tri</li>
 *   <li>EF-06 / EF-07 dossier avec alerte médicale et historique complet</li>
 *   <li>EF-08 / RG-07 suppression si le patient n'a ni consultation ni facture, archivage sinon</li>
 *   <li>EF-27 export CSV de la liste</li>
 * </ul>
 * Les actions disponibles dépendent du profil connecté (voir {@link DroitsPatientsRdv}).
 */
public class PatientPanel extends JPanel {

    private static final String TOUS = "Tous";

    private final PatientService patientService;
    private final RendezVousService rendezVousService;
    private final Utilisateur utilisateur;
    private final boolean accesMedical;
    private final boolean peutModifier;

    private final PatientTableModel modele;
    private final JTable table;
    private final JTextField champRecherche = new JTextField(22);
    private final JComboBox<String> comboSexe = new JComboBox<>(new String[]{TOUS, "Homme", "Femme"});
    private final JCheckBox caseArchives = new JCheckBox("Afficher les archivés");
    private final JLabel labelCompteur = new JLabel();
    private final JButton boutonModifier = new JButton("Modifier");
    private final JButton boutonArchiver = new JButton("Archiver");
    private final JButton boutonSupprimer = new JButton("Supprimer");
    private final JButton boutonDossier = new JButton("Ouvrir le dossier");
    private final Timer minuterieRecherche;

    public PatientPanel(Utilisateur utilisateur) {
        this(new PatientService(), new RendezVousService(), utilisateur);
    }

    public PatientPanel(PatientService patientService, RendezVousService rendezVousService, Utilisateur utilisateur) {
        this.patientService = patientService;
        this.rendezVousService = rendezVousService;
        this.utilisateur = utilisateur;
        this.accesMedical = DroitsPatientsRdv.peutVoirDossierMedical(utilisateur);
        this.peutModifier = DroitsPatientsRdv.peutModifierPatients(utilisateur);
        this.modele = new PatientTableModel(accesMedical);
        this.table = new JTable(modele);

        // Recherche « au fil de la frappe », avec un délai pour ne pas interroger la base à chaque touche.
        minuterieRecherche = new Timer(250, e -> actualiser());
        minuterieRecherche.setRepeats(false);

        construireInterface();
        actualiser();
    }

    private void construireInterface() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- recherche et filtres
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        haut.add(new JLabel("Rechercher :"));
        champRecherche.setToolTipText("Nom, prénom, n° de dossier, CIN ou téléphone");
        haut.add(champRecherche);
        haut.add(new JLabel("Sexe :"));
        haut.add(comboSexe);
        haut.add(caseArchives);
        haut.add(labelCompteur);
        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { minuterieRecherche.restart(); }
            public void removeUpdate(DocumentEvent e) { minuterieRecherche.restart(); }
            public void changedUpdate(DocumentEvent e) { minuterieRecherche.restart(); }
        });
        comboSexe.addActionListener(e -> actualiser());
        caseArchives.addActionListener(e -> actualiser());

        // --- tableau (clic sur un en-tête = tri)
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new RenduPatient());
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        table.getSelectionModel().addListSelectionListener(e -> mettreAJourBoutons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    ouvrirDossier();
                }
            }
        });

        // --- actions
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        if (peutModifier) {
            JButton boutonNouveau = new JButton("Nouveau patient");
            boutonNouveau.addActionListener(e -> creer());
            boutonModifier.addActionListener(e -> modifier());
            boutonArchiver.addActionListener(e -> archiverOuRestaurer());
            boutonSupprimer.addActionListener(e -> supprimer());
            bas.add(boutonNouveau);
            bas.add(boutonModifier);
            bas.add(boutonArchiver);
            bas.add(boutonSupprimer);
        }
        JButton boutonExport = new JButton("Exporter CSV");
        JButton boutonActualiser = new JButton("Actualiser");
        boutonDossier.addActionListener(e -> ouvrirDossier());
        boutonExport.addActionListener(e -> exporterCsv());
        boutonActualiser.addActionListener(e -> actualiser());
        bas.add(boutonDossier);
        bas.add(boutonExport);
        bas.add(boutonActualiser);
        if (!peutModifier) {
            JLabel lectureSeule = new JLabel("   Consultation seule");
            lectureSeule.setForeground(Color.GRAY);
            bas.add(lectureSeule);
        }

        add(haut, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    public void actualiser() {
        try {
            Patient selection = patientSelectionne();
            String sexe = (String) comboSexe.getSelectedItem();
            List<Patient> patients = new ArrayList<>(
                    patientService.rechercher(champRecherche.getText(), caseArchives.isSelected()));
            if (!TOUS.equals(sexe)) {
                patients.removeIf(p -> !sexe.equals(p.getSexe()));
            }
            modele.setPatients(patients);
            labelCompteur.setText(patients.size() + " patient(s)");
            if (selection != null) {
                reselectionner(selection.getId());
            }
        } catch (DentaGestException e) {
            erreur(e);
        }
        mettreAJourBoutons();
    }

    // ------------------------------------------------------------------ actions

    private void creer() {
        Patient nouveau = PatientFormDialog.afficher(this, patientService, null, accesMedical);
        if (nouveau != null) {
            champRecherche.setText("");
            actualiser();
            reselectionner(nouveau.getId());
        }
    }

    private void modifier() {
        Patient p = patientSelectionne();
        if (p != null && PatientFormDialog.afficher(this, patientService, p, accesMedical) != null) {
            actualiser();
        }
    }

    private void ouvrirDossier() {
        Patient p = patientSelectionne();
        if (p != null && PatientDossierDialog.afficher(this, patientService, rendezVousService, utilisateur, p)) {
            actualiser();
        }
    }

    private void archiverOuRestaurer() {
        Patient p = patientSelectionne();
        if (p == null) {
            return;
        }
        try {
            if (p.isArchive()) {
                patientService.restaurer(p.getId());
            } else {
                int choix = JOptionPane.showConfirmDialog(this,
                        "Archiver le patient " + p.getPrenom() + " " + p.getNom() + " ?\n"
                                + "Son dossier est conservé mais il n'apparaîtra plus dans les listes.",
                        "Confirmer l'archivage", JOptionPane.YES_NO_OPTION);
                if (choix != JOptionPane.YES_OPTION) {
                    return;
                }
                patientService.archiver(p.getId());
            }
            actualiser();
        } catch (DentaGestException e) {
            erreur(e);
        }
    }

    /** RG-07 : suppression si aucune consultation ni facture ; sinon on propose l'archivage. */
    private void supprimer() {
        Patient p = patientSelectionne();
        if (p == null) {
            return;
        }
        try {
            if (!patientService.peutEtreSupprime(p.getId())) {
                int choix = JOptionPane.showConfirmDialog(this,
                        p.getPrenom() + " " + p.getNom() + " a des consultations ou des factures :\n"
                                + "il ne peut pas être supprimé (RG-07).\n\nL'archiver à la place ?",
                        "Suppression impossible", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choix == JOptionPane.YES_OPTION && !p.isArchive()) {
                    patientService.archiver(p.getId());
                    actualiser();
                }
                return;
            }
            int choix = JOptionPane.showConfirmDialog(this,
                    "Supprimer définitivement " + p.getPrenom() + " " + p.getNom()
                            + " et ses rendez-vous ?\nCette action est irréversible.",
                    "Confirmer la suppression", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choix == JOptionPane.YES_OPTION) {
                patientService.supprimer(p.getId());
                actualiser();
            }
        } catch (DentaGestException e) {
            erreur(e);
        }
    }

    /** EF-27 : exporte la liste affichée (après recherche et filtres). */
    private void exporterCsv() {
        JFileChooser choix = new JFileChooser();
        choix.setSelectedFile(new File("patients-" + LocalDate.now() + ".csv"));
        choix.setFileFilter(new FileNameExtensionFilter("Fichier CSV", "csv"));
        if (choix.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = choix.getSelectedFile();
        if (!fichier.getName().toLowerCase().endsWith(".csv")) {
            fichier = new File(fichier.getParentFile(), fichier.getName() + ".csv");
        }
        try (Writer sortie = Files.newBufferedWriter(fichier.toPath(), StandardCharsets.UTF_8)) {
            patientService.exporterCsv(modele.tous(), sortie);
            JOptionPane.showMessageDialog(this, modele.getRowCount() + " patient(s) exporté(s) dans\n"
                    + fichier.getAbsolutePath(), "Export terminé", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Impossible d'écrire le fichier : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private Patient patientSelectionne() {
        int ligneVue = table.getSelectedRow();
        return ligneVue < 0 ? null : modele.get(table.convertRowIndexToModel(ligneVue));
    }

    private void reselectionner(int id) {
        for (int i = 0; i < modele.getRowCount(); i++) {
            if (modele.get(i).getId() == id) {
                int ligneVue = table.convertRowIndexToView(i);
                table.setRowSelectionInterval(ligneVue, ligneVue);
                table.scrollRectToVisible(table.getCellRect(ligneVue, 0, true));
                return;
            }
        }
    }

    private void mettreAJourBoutons() {
        Patient p = patientSelectionne();
        boutonModifier.setEnabled(p != null);
        boutonDossier.setEnabled(p != null);
        boutonArchiver.setEnabled(p != null);
        boutonSupprimer.setEnabled(p != null);
        boutonArchiver.setText(p != null && p.isArchive() ? "Restaurer" : "Archiver");
    }

    private void erreur(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------------ modèle et rendu du tableau

    private static class PatientTableModel extends AbstractTableModel {
        private final String[] colonnes;
        private final boolean accesMedical;
        private List<Patient> patients = new ArrayList<>();

        PatientTableModel(boolean accesMedical) {
            this.accesMedical = accesMedical;
            this.colonnes = accesMedical
                    ? new String[]{"N° dossier", "Nom", "Prénom", "CIN", "Téléphone", "Âge", "Statut", "Allergies"}
                    : new String[]{"N° dossier", "Nom", "Prénom", "CIN", "Téléphone", "Âge", "Statut"};
        }

        void setPatients(List<Patient> patients) {
            this.patients = new ArrayList<>(patients);
            fireTableDataChanged();
        }

        Patient get(int ligne) {
            return patients.get(ligne);
        }

        List<Patient> tous() {
            return List.copyOf(patients);
        }

        boolean estColonneAllergies(int col) {
            return accesMedical && col == 7;
        }

        @Override public int getRowCount() { return patients.size(); }
        @Override public int getColumnCount() { return colonnes.length; }
        @Override public String getColumnName(int col) { return colonnes[col]; }

        @Override
        public Class<?> getColumnClass(int col) {
            return col == 5 ? Integer.class : String.class;
        }

        @Override
        public Object getValueAt(int ligne, int col) {
            Patient p = patients.get(ligne);
            return switch (col) {
                case 0 -> p.getNumeroDossier();
                case 1 -> p.getNom().toUpperCase();
                case 2 -> p.getPrenom();
                case 3 -> p.getCin() == null ? "" : p.getCin();
                case 4 -> p.getTelephone() == null ? "" : p.getTelephone();
                case 5 -> PatientService.calculerAge(p.getDateNaissance());
                case 6 -> p.isArchive() ? "Archivé" : "Actif";
                case 7 -> p.getAllergies() == null || p.getAllergies().isBlank() ? "" : "⚠ " + p.getAllergies();
                default -> "";
            };
        }
    }

    /** Patients archivés en gris, allergies en rouge. */
    private class RenduPatient extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean selectionne,
                                                       boolean focus, int ligne, int col) {
            Component c = super.getTableCellRendererComponent(t, valeur, selectionne, focus, ligne, col);
            Patient p = modele.get(t.convertRowIndexToModel(ligne));
            if (!selectionne) {
                if (p.isArchive()) {
                    c.setForeground(Color.GRAY);
                } else if (modele.estColonneAllergies(t.convertColumnIndexToModel(col))) {
                    c.setForeground(new Color(183, 28, 28));
                } else {
                    c.setForeground(t.getForeground());
                }
            }
            return c;
        }
    }
}
