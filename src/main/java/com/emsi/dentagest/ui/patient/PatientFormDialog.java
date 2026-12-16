package com.emsi.dentagest.ui.patient;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.service.PatientService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Formulaire de création / modification d'un patient.
 * Usage : {@code Patient p = PatientFormDialog.afficher(parent, service, null, true);}
 * Les champs médicaux (antécédents, allergies) ne sont visibles que si {@code afficherMedical} est vrai
 * (dentiste) ; sinon ils sont conservés tels quels lors de l'enregistrement.
 */
public class PatientFormDialog extends JDialog {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final PatientService patientService;
    private final Patient patientExistant;
    private final boolean afficherMedical;
    private Patient resultat;

    private final JTextField champNom = new JTextField(20);
    private final JTextField champPrenom = new JTextField(20);
    private final JTextField champCin = new JTextField(12);
    private final JTextField champDateNaissance = new JTextField(10);
    private final JComboBox<String> comboSexe = new JComboBox<>(new String[]{"", "Homme", "Femme"});
    private final JTextField champTelephone = new JTextField(14);
    private final JTextField champAdresse = new JTextField(30);
    private final JTextArea zoneAntecedents = new JTextArea(4, 30);
    private final JTextArea zoneAllergies = new JTextArea(3, 30);

    private PatientFormDialog(Window parent, PatientService patientService, Patient patientExistant,
                              boolean afficherMedical) {
        super(parent, patientExistant == null ? "Nouveau patient"
                : "Modifier le patient " + patientExistant.getNumeroDossier(), ModalityType.APPLICATION_MODAL);
        this.patientService = patientService;
        this.patientExistant = patientExistant;
        this.afficherMedical = afficherMedical;

        construireInterface();
        if (patientExistant != null) {
            remplir(patientExistant);
        }
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(parent);
    }

    /** Ouvre le formulaire et renvoie le patient enregistré, ou null si l'utilisateur a annulé. */
    public static Patient afficher(Component parent, PatientService service, Patient patientExistant,
                                   boolean afficherMedical) {
        Window fenetre = parent == null ? null
                : parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent);
        PatientFormDialog dialog = new PatientFormDialog(fenetre, service, patientExistant, afficherMedical);
        dialog.setVisible(true);
        return dialog.resultat;
    }

    private void construireInterface() {
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        int ligne = 0;
        ajouterLigne(formulaire, c, ligne++, "Nom *", champNom);
        ajouterLigne(formulaire, c, ligne++, "Prénom *", champPrenom);
        ajouterLigne(formulaire, c, ligne++, "CIN", champCin);
        ajouterLigne(formulaire, c, ligne++, "Date de naissance (jj/mm/aaaa)", champDateNaissance);
        ajouterLigne(formulaire, c, ligne++, "Sexe", comboSexe);
        ajouterLigne(formulaire, c, ligne++, "Téléphone *", champTelephone);
        ajouterLigne(formulaire, c, ligne++, "Adresse", champAdresse);

        if (afficherMedical) {
            zoneAllergies.setLineWrap(true);
            zoneAllergies.setWrapStyleWord(true);
            zoneAllergies.setBackground(new Color(255, 235, 238)); // rouge clair : information critique
            JLabel labelAllergies = ajouterLigne(formulaire, c, ligne++, "⚠ Allergies",
                    new JScrollPane(zoneAllergies));
            labelAllergies.setForeground(new Color(183, 28, 28));

            zoneAntecedents.setLineWrap(true);
            zoneAntecedents.setWrapStyleWord(true);
            ajouterLigne(formulaire, c, ligne, "Antécédents médicaux", new JScrollPane(zoneAntecedents));
        }

        JButton boutonEnregistrer = new JButton("Enregistrer");
        JButton boutonAnnuler = new JButton("Annuler");
        boutonEnregistrer.addActionListener(e -> enregistrer());
        boutonAnnuler.addActionListener(e -> dispose());

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.add(boutonAnnuler);
        boutons.add(boutonEnregistrer);

        JLabel note = new JLabel("  * champs obligatoires");
        note.setFont(note.getFont().deriveFont(Font.ITALIC, 11f));
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(note, BorderLayout.WEST);
        bas.add(boutons, BorderLayout.EAST);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(formulaire, BorderLayout.CENTER);
        getContentPane().add(bas, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(boutonEnregistrer);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private JLabel ajouterLigne(JPanel panel, GridBagConstraints c, int ligne, String libelle, JComponent champ) {
        JLabel label = new JLabel(libelle);
        c.gridx = 0;
        c.gridy = ligne;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = champ instanceof JScrollPane ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        panel.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(champ, c);
        return label;
    }

    private void remplir(Patient p) {
        champNom.setText(p.getNom());
        champPrenom.setText(p.getPrenom());
        champCin.setText(p.getCin());
        champDateNaissance.setText(p.getDateNaissance() == null ? "" : p.getDateNaissance().format(FORMAT_DATE));
        comboSexe.setSelectedItem(p.getSexe() == null ? "" : p.getSexe());
        champTelephone.setText(p.getTelephone());
        champAdresse.setText(p.getAdresse());
        zoneAntecedents.setText(p.getAntecedents());
        zoneAllergies.setText(p.getAllergies());
    }

    private void enregistrer() {
        try {
            // On travaille sur une copie : si la validation échoue, l'objet affiché dans la liste reste intact.
            Patient p = new Patient();
            if (patientExistant != null) {
                p.setId(patientExistant.getId());
                p.setNumeroDossier(patientExistant.getNumeroDossier());
                p.setArchive(patientExistant.isArchive());
            }
            p.setNom(champNom.getText());
            p.setPrenom(champPrenom.getText());
            p.setCin(champCin.getText());
            p.setDateNaissance(lireDate(champDateNaissance.getText()));
            String sexe = (String) comboSexe.getSelectedItem();
            p.setSexe(sexe == null || sexe.isEmpty() ? null : sexe);
            p.setTelephone(champTelephone.getText());
            p.setAdresse(champAdresse.getText());
            if (afficherMedical) {
                p.setAntecedents(videEnNull(zoneAntecedents.getText()));
                p.setAllergies(videEnNull(zoneAllergies.getText()));
            } else if (patientExistant != null) {
                // Profil sans accès médical : on ne doit ni voir ni effacer ces données.
                p.setAntecedents(patientExistant.getAntecedents());
                p.setAllergies(patientExistant.getAllergies());
            }

            resultat = patientExistant == null ? patientService.creer(p) : patientService.modifier(p);
            dispose();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Saisie invalide", JOptionPane.WARNING_MESSAGE);
        } catch (DentaGestException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static LocalDate lireDate(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim(), FORMAT_DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Date de naissance invalide. Format attendu : jj/mm/aaaa (ex. 25/03/1990).");
        }
    }

    private static String videEnNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
