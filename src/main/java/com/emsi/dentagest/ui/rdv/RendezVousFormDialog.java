package com.emsi.dentagest.ui.rdv;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.exception.RendezVousChevauchementException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

/**
 * Formulaire de planification / déplacement d'un rendez-vous.
 * Le contrôle de chevauchement est fait par le service ; en cas de conflit,
 * le message indique le rendez-vous en conflit et le formulaire reste ouvert.
 */
public class RendezVousFormDialog extends JDialog {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Integer[] DUREES = {15, 20, 30, 45, 60, 90, 120, 180};

    private final RendezVousService rendezVousService;
    private final RendezVous existant;
    private final List<Patient> tousLesPatients;
    private final boolean accesMedical;
    private RendezVous resultat;

    private final JTextField champFiltrePatient = new JTextField(14);
    private final JComboBox<Patient> comboPatient = new JComboBox<>();
    private final JComboBox<Dentiste> comboDentiste = new JComboBox<>();
    private final JTextField champDate = new JTextField(10);
    private final JComboBox<LocalTime> comboHeure = new JComboBox<>();
    private final JComboBox<Integer> comboDuree = new JComboBox<>(DUREES);
    private final JTextField champMotif = new JTextField(28);
    private final JLabel labelAllergies = new JLabel(" ");

    private RendezVousFormDialog(Window parent, RendezVousService rendezVousService, PatientService patientService,
                                 RendezVous existant, LocalDateTime creneauPropose, Integer dentisteParDefaut,
                                 boolean verrouillerDentiste, boolean accesMedical) {
        super(parent, existant == null ? "Nouveau rendez-vous" : "Modifier le rendez-vous",
                ModalityType.APPLICATION_MODAL);
        this.rendezVousService = rendezVousService;
        this.existant = existant;
        this.tousLesPatients = patientService.listerActifs();
        this.accesMedical = accesMedical;

        construireInterface(rendezVousService.listerDentistes());
        initialiserValeurs(creneauPropose, dentisteParDefaut);
        if (verrouillerDentiste) {
            comboDentiste.setEnabled(false); // un dentiste ne gère que son agenda
        }
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(parent);
    }

    /**
     * Ouvre le formulaire. Renvoie le RDV enregistré, ou null si annulé.
     *
     * @param existant          RDV à modifier, ou null pour une création
     * @param creneauPropose    date/heure pré-remplie (double-clic dans le planning), peut être null
     * @param dentisteParDefaut   id du dentiste pré-sélectionné, peut être null
     * @param verrouillerDentiste vrai pour un dentiste connecté : il ne peut planifier que dans son agenda
     * @param accesMedical        vrai si le profil peut voir les allergies (dentiste)
     */
    public static RendezVous afficher(Component parent, RendezVousService rdvService, PatientService patientService,
                                      RendezVous existant, LocalDateTime creneauPropose, Integer dentisteParDefaut,
                                      boolean verrouillerDentiste, boolean accesMedical) {
        Window fenetre = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        RendezVousFormDialog dialog = new RendezVousFormDialog(fenetre, rdvService, patientService,
                existant, creneauPropose, dentisteParDefaut, verrouillerDentiste, accesMedical);
        dialog.setVisible(true);
        return dialog.resultat;
    }

    private void construireInterface(List<Dentiste> dentistes) {
        for (Dentiste d : dentistes) {
            comboDentiste.addItem(d);
        }
        comboDentiste.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Dentiste d = (Dentiste) v;
                String texte = d == null ? "" : "Dr " + d.getNom() + " " + d.getPrenom()
                        + (d.getSpecialite() == null ? "" : " (" + d.getSpecialite() + ")");
                return super.getListCellRendererComponent(l, texte, i, s, f);
            }
        });

        for (LocalTime t = RendezVousService.HEURE_OUVERTURE;
             t.isBefore(RendezVousService.HEURE_FERMETURE); t = t.plusMinutes(15)) {
            comboHeure.addItem(t);
        }
        comboDuree.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v == null ? "" : v + " min", i, s, f);
            }
        });

        filtrerPatients("");
        champFiltrePatient.setToolTipText("Tapez un nom, un n° de dossier ou un téléphone pour filtrer la liste");
        champFiltrePatient.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrerPatients(champFiltrePatient.getText()); }
            public void removeUpdate(DocumentEvent e) { filtrerPatients(champFiltrePatient.getText()); }
            public void changedUpdate(DocumentEvent e) { filtrerPatients(champFiltrePatient.getText()); }
        });
        comboPatient.addActionListener(e -> afficherAllergies());
        labelAllergies.setForeground(new Color(191, 54, 12));

        JPanel lignePatient = new JPanel(new BorderLayout(6, 0));
        lignePatient.add(champFiltrePatient, BorderLayout.WEST);
        lignePatient.add(comboPatient, BorderLayout.CENTER);

        JPanel ligneDate = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        ligneDate.add(champDate);
        ligneDate.add(new JLabel("à"));
        ligneDate.add(comboHeure);
        ligneDate.add(new JLabel("durée"));
        ligneDate.add(comboDuree);

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        int ligne = 0;
        ajouterLigne(formulaire, c, ligne++, "Patient *", lignePatient);
        ajouterLigne(formulaire, c, ligne++, "", labelAllergies);
        ajouterLigne(formulaire, c, ligne++, "Dentiste *", comboDentiste);
        ajouterLigne(formulaire, c, ligne++, "Date (jj/mm/aaaa) *", ligneDate);
        ajouterLigne(formulaire, c, ligne, "Motif", champMotif);

        JButton boutonEnregistrer = new JButton(existant == null ? "Planifier" : "Enregistrer");
        JButton boutonAnnuler = new JButton("Fermer");
        boutonEnregistrer.addActionListener(e -> enregistrer());
        boutonAnnuler.addActionListener(e -> dispose());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.add(boutonAnnuler);
        boutons.add(boutonEnregistrer);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(formulaire, BorderLayout.CENTER);
        getContentPane().add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(boutonEnregistrer);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void ajouterLigne(JPanel panel, GridBagConstraints c, int ligne, String libelle, JComponent champ) {
        c.gridx = 0;
        c.gridy = ligne;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(libelle), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(champ, c);
    }

    private void initialiserValeurs(LocalDateTime creneauPropose, Integer dentisteParDefaut) {
        if (existant != null) {
            selectionnerPatient(existant.getPatient());
            selectionnerDentiste(existant.getDentiste().getId());
            champDate.setText(existant.getDateHeure().toLocalDate().format(FORMAT_DATE));
            comboHeure.setSelectedItem(existant.getDateHeure().toLocalTime());
            comboDuree.setSelectedItem(existant.getDuree());
            if (comboDuree.getSelectedItem() == null || !comboDuree.getSelectedItem().equals(existant.getDuree())) {
                comboDuree.addItem(existant.getDuree());
                comboDuree.setSelectedItem(existant.getDuree());
            }
            champMotif.setText(existant.getMotif());
        } else {
            LocalDateTime proposition = creneauPropose != null ? creneauPropose : prochainQuartDHeure();
            champDate.setText(proposition.toLocalDate().format(FORMAT_DATE));
            comboHeure.setSelectedItem(proposition.toLocalTime());
            comboDuree.setSelectedItem(30); // RG-02 : durée par défaut 30 minutes
            if (dentisteParDefaut != null) {
                selectionnerDentiste(dentisteParDefaut);
            }
        }
        afficherAllergies();
    }

    private void enregistrer() {
        try {
            Patient patient = (Patient) comboPatient.getSelectedItem();
            Dentiste dentiste = (Dentiste) comboDentiste.getSelectedItem();
            LocalTime heure = (LocalTime) comboHeure.getSelectedItem();
            Integer duree = (Integer) comboDuree.getSelectedItem();
            if (heure == null || duree == null) {
                throw new ValidationException("Veuillez choisir l'heure et la durée.");
            }

            // Nouvel objet : l'original affiché dans le planning n'est pas modifié si l'enregistrement échoue.
            RendezVous rdv = new RendezVous();
            if (existant != null) {
                rdv.setId(existant.getId());
            }
            rdv.setPatient(patient);
            rdv.setDentiste(dentiste);
            rdv.setDateHeure(lireDate(champDate.getText()).atTime(heure));
            rdv.setDuree(duree);
            String motif = champMotif.getText();
            rdv.setMotif(motif == null || motif.isBlank() ? null : motif.trim());

            resultat = existant == null ? rendezVousService.planifier(rdv) : rendezVousService.modifier(rdv);
            dispose();
        } catch (RendezVousChevauchementException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage() + "\nChoisissez un autre créneau.",
                    "Créneau déjà occupé", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Saisie invalide", JOptionPane.WARNING_MESSAGE);
        } catch (DentaGestException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private void filtrerPatients(String filtre) {
        Patient selection = (Patient) comboPatient.getSelectedItem();
        String f = filtre == null ? "" : filtre.trim().toLowerCase();
        DefaultComboBoxModel<Patient> modele = new DefaultComboBoxModel<>();
        for (Patient p : tousLesPatients) {
            String texte = (p.getNom() + " " + p.getPrenom() + " " + p.getPrenom() + " " + p.getNom() + " "
                    + p.getNumeroDossier() + " " + (p.getTelephone() == null ? "" : p.getTelephone())
                    + " " + (p.getCin() == null ? "" : p.getCin())).toLowerCase();
            if (f.isEmpty() || texte.contains(f)) {
                modele.addElement(p);
            }
        }
        comboPatient.setModel(modele);
        if (selection != null && modele.getIndexOf(selection) >= 0) {
            comboPatient.setSelectedItem(selection);
        }
        afficherAllergies();
    }

    private void selectionnerPatient(Patient patient) {
        DefaultComboBoxModel<Patient> modele = (DefaultComboBoxModel<Patient>) comboPatient.getModel();
        if (modele.getIndexOf(patient) < 0) {
            modele.addElement(patient); // ex. patient archivé depuis : on l'affiche quand même
        }
        comboPatient.setSelectedItem(patient);
    }

    private void selectionnerDentiste(int id) {
        for (int i = 0; i < comboDentiste.getItemCount(); i++) {
            if (comboDentiste.getItemAt(i).getId() == id) {
                comboDentiste.setSelectedIndex(i);
                return;
            }
        }
    }

    private void afficherAllergies() {
        if (!accesMedical) {
            return; // données médicales non visibles pour ce profil
        }
        Patient p = (Patient) comboPatient.getSelectedItem();
        String allergies = p == null ? null : p.getAllergies();
        labelAllergies.setText(allergies == null || allergies.isBlank() ? " " : "⚠ Allergies : " + allergies);
    }

    private static LocalDate lireDate(String texte) {
        try {
            return LocalDate.parse(texte.trim(), FORMAT_DATE);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new ValidationException("Date invalide. Format attendu : jj/mm/aaaa.");
        }
    }

    private static LocalDateTime prochainQuartDHeure() {
        LocalDateTime t = LocalDateTime.now().withSecond(0).withNano(0);
        t = t.plusMinutes(15 - t.getMinute() % 15);
        if (t.toLocalTime().isBefore(RendezVousService.HEURE_OUVERTURE)) {
            t = t.toLocalDate().atTime(RendezVousService.HEURE_OUVERTURE);
        } else if (!t.toLocalTime().isBefore(RendezVousService.HEURE_FERMETURE)) {
            t = t.toLocalDate().plusDays(1).atTime(RendezVousService.HEURE_OUVERTURE);
        }
        return t;
    }
}
