package com.emsi.dentagest.ui.facturation;

import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.ModePaiement;
import com.emsi.dentagest.model.Patient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public class PaiementDialog extends JDialog {

    private static final Color VERT_FONCE = new Color(13, 75, 62);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color ROUGE = new Color(185, 58, 58);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color TEXTE_CLAIR = new Color(115, 130, 125);
    private static final Color BORDURE = new Color(220, 228, 224);
    private static final Color FOND_CARTE = new Color(242, 248, 245);

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Facture facture;
    private final double dejaPaye;
    private final double resteAPayer;
    private final boolean remboursement;

    private final JTextField montantField = new JTextField();
    private final JComboBox<ModePaiement> modeCombo = new JComboBox<>(ModePaiement.values());
    private final JTextField dateField = new JTextField();
    private final JTextField referenceField = new JTextField();
    private final JCheckBox genererRecuCheckbox = new JCheckBox("Générer automatiquement le reçu PDF", true);

    private boolean valide = false;
    private double montantResultat;
    private ModePaiement modeResultat;
    private LocalDateTime dateResultat;
    private String referenceResultat;

    public PaiementDialog(Window parent, Facture facture, double dejaPaye, double resteAPayer, boolean remboursement) {
        super(parent,
                remboursement ? "Enregistrer un remboursement" : "Enregistrer un paiement",
                Dialog.ModalityType.APPLICATION_MODAL);
        this.facture = facture;
        this.dejaPaye = dejaPaye;
        this.resteAPayer = resteAPayer;
        this.remboursement = remboursement;

        construireInterface();
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void construireInterface() {
        JPanel principal = new JPanel(new BorderLayout(0, 18)) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(500, d.height);
            }
        };
        principal.setBackground(Color.WHITE);
        principal.setBorder(new EmptyBorder(24, 28, 22, 28));

        // En-tête
        JPanel entete = new JPanel();
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.setOpaque(false);

        JLabel titre = new JLabel(remboursement ? "Remboursement patient" : "Encaissement facture");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titre.setForeground(remboursement ? ROUGE : VERT_FONCE);

        JLabel sousTitre = new JLabel(remboursement
                ? "Enregistrez un remboursement total ou partiel sur cette facture."
                : "Saisissez un paiement total ou partiel (plusieurs versements possibles).");
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sousTitre.setForeground(TEXTE_CLAIR);

        entete.add(titre);
        entete.add(Box.createVerticalStrut(4));
        entete.add(sousTitre);

        // Carte résumé facture
        JPanel resume = new JPanel(new GridLayout(3, 2, 10, 6));
        resume.setBackground(FOND_CARTE);
        resume.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 228, 220)),
                new EmptyBorder(12, 14, 12, 14)));

        Patient pat = facture.getConsultation() != null ? facture.getConsultation().getPatient() : null;
        String nomPatient = pat != null ? pat.getNom().toUpperCase(Locale.FRENCH) + " " + pat.getPrenom() : "-";

        resume.add(infoLabel("Facture : " + facture.getNumero(), Font.BOLD, VERT_FONCE));
        resume.add(infoLabel("Patient : " + nomPatient, Font.PLAIN, TEXTE));
        resume.add(infoLabel(String.format(Locale.FRANCE, "Total : %.2f DH", facture.getMontantTotal()), Font.PLAIN, TEXTE));
        resume.add(infoLabel(String.format(Locale.FRANCE, "Déjà payé : %.2f DH", dejaPaye), Font.PLAIN, VERT));
        resume.add(infoLabel(String.format(Locale.FRANCE,
                remboursement ? "Max remboursable : %.2f DH" : "Reste à payer : %.2f DH",
                remboursement ? dejaPaye : resteAPayer),
                Font.BOLD, remboursement ? ROUGE : VERT_FONCE));
        resume.add(new JLabel(""));

        // Formulaire
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.add(resume);
        form.add(Box.createVerticalStrut(16));

        double valeurInit = remboursement ? dejaPaye : resteAPayer;
        montantField.setText(String.format(Locale.US, "%.2f", valeurInit));
        styliserChamp(montantField);

        JPanel montantLigne = new JPanel(new BorderLayout(8, 0));
        montantLigne.setOpaque(false);
        montantLigne.add(montantField, BorderLayout.CENTER);

        if (!remboursement) {
            JPanel raccourcis = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            raccourcis.setOpaque(false);
            JButton btnTotal = creerPetitBouton("Tout (" + String.format(Locale.FRANCE, "%.0f", resteAPayer) + ")");
            btnTotal.addActionListener(e -> montantField.setText(String.format(Locale.US, "%.2f", resteAPayer)));
            JButton btnMoitie = creerPetitBouton("50 %");
            btnMoitie.addActionListener(e -> montantField.setText(String.format(Locale.US, "%.2f", resteAPayer / 2.0)));
            raccourcis.add(btnMoitie);
            raccourcis.add(btnTotal);
            montantLigne.add(raccourcis, BorderLayout.EAST);
        }

        form.add(creerGroupe(remboursement ? "Montant à rembourser (DH) *" : "Montant encaissé (DH) *", montantLigne));
        form.add(Box.createVerticalStrut(12));

        modeCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        modeCombo.setBackground(Color.WHITE);
        modeCombo.setPreferredSize(new Dimension(0, 38));
        form.add(creerGroupe("Mode de paiement *", modeCombo));
        form.add(Box.createVerticalStrut(12));

        dateField.setText(LocalDateTime.now().format(DATETIME_FMT));
        styliserChamp(dateField);
        form.add(creerGroupe("Date et heure (JJ/MM/AAAA HH:mm) *", dateField));
        form.add(Box.createVerticalStrut(12));

        styliserChamp(referenceField);
        form.add(creerGroupe(remboursement ? "Motif du remboursement *" : "Référence (N° chèque, virement, remarque)",
                referenceField));
        form.add(Box.createVerticalStrut(10));

        genererRecuCheckbox.setOpaque(false);
        genererRecuCheckbox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        genererRecuCheckbox.setForeground(TEXTE);
        genererRecuCheckbox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(genererRecuCheckbox);

        // Boutons bas
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);

        JButton btnAnnuler = creerBoutonAction("Annuler", new Color(232, 238, 235), VERT_FONCE);
        btnAnnuler.addActionListener(e -> dispose());

        JButton btnValider = creerBoutonAction(
                remboursement ? "Confirmer le remboursement" : "Valider le paiement",
                remboursement ? ROUGE : VERT,
                Color.WHITE);
        btnValider.addActionListener(e -> valider());

        boutons.add(btnAnnuler);
        boutons.add(btnValider);

        principal.add(entete, BorderLayout.NORTH);
        principal.add(form, BorderLayout.CENTER);
        principal.add(boutons, BorderLayout.SOUTH);

        setContentPane(principal);
        pack();
    }

    private void valider() {
        try {
            String montantStr = montantField.getText().trim().replace(',', '.');
            double montant = Double.parseDouble(montantStr);
            if (montant <= 0) {
                throw new IllegalArgumentException("Le montant doit être supérieur à 0 DH.");
            }
            double plafond = remboursement ? dejaPaye : resteAPayer;
            if (montant > plafond + 0.005) {
                throw new IllegalArgumentException(String.format(
                        Locale.FRANCE,
                        "Le montant ne peut pas dépasser %.2f DH.", plafond));
            }

            LocalDateTime date;
            try {
                date = LocalDateTime.parse(dateField.getText().trim(), DATETIME_FMT);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Format de date invalide. Utilisez JJ/MM/AAAA HH:mm.");
            }

            String ref = referenceField.getText().trim();
            if (remboursement && ref.isEmpty()) {
                throw new IllegalArgumentException("Veuillez indiquer le motif du remboursement.");
            }

            this.montantResultat = montant;
            this.modeResultat = (ModePaiement) modeCombo.getSelectedItem();
            this.dateResultat = date;
            this.referenceResultat = ref;
            this.valide = true;
            dispose();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Veuillez saisir un montant numérique valide.",
                    "Montant invalide", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JPanel creerGroupe(String libelle, JComponent champ) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel l = new JLabel(libelle);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(TEXTE);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);

        champ.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(5));
        p.add(champ);
        return p;
    }

    private void styliserChamp(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXTE);
        field.setPreferredSize(new Dimension(0, 38));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                new EmptyBorder(6, 10, 6, 10)));
    }

    private JLabel infoLabel(String texte, int style, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font("Segoe UI", style, 12));
        l.setForeground(couleur);
        return l;
    }

    private JButton creerPetitBouton(String texte) {
        JButton b = new JButton(texte);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setBackground(new Color(224, 242, 235));
        b.setForeground(VERT_FONCE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6, 10, 6, 10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton creerBoutonAction(String texte, Color fond, Color fg) {
        JButton b = new JButton(texte);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setBackground(fond);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(10, 18, 10, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public boolean estValide() { return valide; }
    public double getMontantResultat() { return montantResultat; }
    public ModePaiement getModeResultat() { return modeResultat; }
    public LocalDateTime getDateResultat() { return dateResultat; }
    public String getReferenceResultat() { return referenceResultat; }
    public boolean isGenererRecuAuto() { return genererRecuCheckbox.isSelected(); }
}
