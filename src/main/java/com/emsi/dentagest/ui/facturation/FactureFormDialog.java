package com.emsi.dentagest.ui.facturation;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.service.FacturationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

public class FactureFormDialog extends JDialog {

    private static final Color VERT_FONCE = new Color(13, 75, 62);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color TEXTE_CLAIR = new Color(115, 130, 125);
    private static final Color BORDURE = new Color(220, 228, 224);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final FacturationService service;
    private final Facture factureExistante;
    private final List<Consultation> consultationsDisponibles;

    private final JComboBox<ConsultationItem> consultationCombo = new JComboBox<>();
    private final JTextArea detailActesArea = new JTextArea(4, 30);
    private final JTextField montantField = new JTextField();
    private final JTextField echeanceField = new JTextField();
    private final JTextArea notesArea = new JTextArea(3, 30);

    private boolean valide = false;
    private int consultationIdResultat;
    private double montantResultat;
    private LocalDate echeanceResultat;
    private String notesResultat;

    public FactureFormDialog(Window parent, FacturationService service, Facture factureExistante) {
        super(parent,
                factureExistante == null ? "Facturer une consultation" : "Modifier la facture " + factureExistante.getNumero(),
                Dialog.ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.factureExistante = factureExistante;
        this.consultationsDisponibles = factureExistante == null
                ? service.obtenirConsultationsNonFacturees()
                : List.of();

        construireInterface();
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void construireInterface() {
        boolean creation = factureExistante == null;

        JPanel principal = new JPanel(new BorderLayout(0, 16)) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(530, d.height);
            }
        };
        principal.setBackground(Color.WHITE);
        principal.setBorder(new EmptyBorder(24, 28, 22, 28));

        JPanel entete = new JPanel();
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.setOpaque(false);

        JLabel titre = new JLabel(creation ? "Nouvelle facture" : "Modifier la facture " + factureExistante.getNumero());
        titre.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titre.setForeground(VERT_FONCE);

        JLabel sousTitre = new JLabel(creation
                ? "Sélectionnez une consultation pour calculer automatiquement le montant des actes."
                : "Ajustez le montant total, l'échéance ou les notes de la facture.");
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sousTitre.setForeground(TEXTE_CLAIR);

        entete.add(titre);
        entete.add(Box.createVerticalStrut(4));
        entete.add(sousTitre);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        if (creation) {
            for (Consultation c : consultationsDisponibles) {
                consultationCombo.addItem(new ConsultationItem(c));
            }
            consultationCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            consultationCombo.setBackground(Color.WHITE);
            consultationCombo.setPreferredSize(new Dimension(0, 38));
            consultationCombo.addActionListener(e -> chargerActesConsultationSelectionnee());

            form.add(creerGroupe("Consultation à facturer *", consultationCombo));
            form.add(Box.createVerticalStrut(12));

            detailActesArea.setEditable(false);
            detailActesArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            detailActesArea.setBackground(new Color(245, 249, 247));
            detailActesArea.setForeground(TEXTE);
            detailActesArea.setBorder(new EmptyBorder(8, 10, 8, 10));
            JScrollPane scrollActes = new JScrollPane(detailActesArea);
            scrollActes.setBorder(BorderFactory.createLineBorder(BORDURE));
            scrollActes.setAlignmentX(Component.LEFT_ALIGNMENT);

            form.add(creerGroupe("Actes réalisés détectés", scrollActes));
            form.add(Box.createVerticalStrut(12));

            echeanceField.setText(LocalDate.now().plusDays(30).format(DATE_FMT));
        } else {
            Patient pat = factureExistante.getConsultation() != null ? factureExistante.getConsultation().getPatient() : null;
            String infoPatient = pat != null ? pat.getNom().toUpperCase(Locale.FRENCH) + " " + pat.getPrenom() : "-";
            JLabel patLabel = new JLabel("Patient : " + infoPatient);
            patLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            patLabel.setForeground(VERT_FONCE);
            patLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            form.add(patLabel);
            form.add(Box.createVerticalStrut(12));

            montantField.setText(String.format(Locale.US, "%.2f", factureExistante.getMontantTotal()));
            echeanceField.setText(factureExistante.getDateEcheance() != null
                    ? factureExistante.getDateEcheance().format(DATE_FMT)
                    : LocalDate.now().plusDays(30).format(DATE_FMT));
            notesArea.setText(factureExistante.getNotes() != null ? factureExistante.getNotes() : "");
        }

        styliserChamp(montantField);
        form.add(creerGroupe("Montant total (DH) *", montantField));
        form.add(Box.createVerticalStrut(12));

        styliserChamp(echeanceField);
        form.add(creerGroupe("Date d'échéance (JJ/MM/AAAA) *", echeanceField));
        form.add(Box.createVerticalStrut(12));

        notesArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane scrollNotes = new JScrollPane(notesArea);
        scrollNotes.setBorder(BorderFactory.createLineBorder(BORDURE));
        scrollNotes.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(creerGroupe("Notes / Observations", scrollNotes));

        if (creation) {
            chargerActesConsultationSelectionnee();
        }

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);

        JButton btnAnnuler = creerBouton("Annuler", new Color(232, 238, 235), VERT_FONCE);
        btnAnnuler.addActionListener(e -> dispose());

        JButton btnValider = creerBouton(creation ? "Créer la facture" : "Enregistrer", VERT, Color.WHITE);
        btnValider.addActionListener(e -> valider(creation));

        boutons.add(btnAnnuler);
        boutons.add(btnValider);

        principal.add(entete, BorderLayout.NORTH);
        principal.add(form, BorderLayout.CENTER);
        principal.add(boutons, BorderLayout.SOUTH);

        setContentPane(principal);
        pack();
    }

    private void chargerActesConsultationSelectionnee() {
        ConsultationItem item = (ConsultationItem) consultationCombo.getSelectedItem();
        if (item == null) {
            detailActesArea.setText("Aucune consultation non facturée disponible.");
            montantField.setText("0.00");
            return;
        }
        List<ActeRealise> actes = service.obtenirActesConsultation(item.consultation.getId());
        if (actes.isEmpty()) {
            detailActesArea.setText("Aucun acte réalisé attaché à cette consultation.\nVous pouvez saisir manuellement le montant ci-dessous.");
            montantField.setText("");
            return;
        }
        StringBuilder sb = new StringBuilder();
        double total = 0.0;
        for (ActeRealise ar : actes) {
            String lib = ar.getActe() != null ? ar.getActe().getLibelle() : "Acte";
            String dent = ar.getDent() != null && !ar.getDent().isBlank() ? " (Dent " + ar.getDent() + ")" : "";
            sb.append("• ").append(lib).append(dent).append(" : ")
              .append(String.format(Locale.FRANCE, "%.2f DH", ar.getPrixApplique())).append("\n");
            total += ar.getPrixApplique();
        }
        detailActesArea.setText(sb.toString().trim());
        montantField.setText(String.format(Locale.US, "%.2f", total));
    }

    private void valider(boolean creation) {
        try {
            if (creation) {
                ConsultationItem item = (ConsultationItem) consultationCombo.getSelectedItem();
                if (item == null) {
                    throw new IllegalArgumentException("Aucune consultation sélectionnée.");
                }
                consultationIdResultat = item.consultation.getId();
            }

            double montant = Double.parseDouble(montantField.getText().trim().replace(',', '.'));
            if (montant <= 0) {
                throw new IllegalArgumentException("Le montant doit être supérieur à 0 DH.");
            }

            LocalDate echeance;
            try {
                echeance = LocalDate.parse(echeanceField.getText().trim(), DATE_FMT);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Date d'échéance invalide (format JJ/MM/AAAA).");
            }

            this.montantResultat = montant;
            this.echeanceResultat = echeance;
            this.notesResultat = notesArea.getText().trim();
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

    private JButton creerBouton(String texte, Color fond, Color fg) {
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
    public int getConsultationIdResultat() { return consultationIdResultat; }
    public double getMontantResultat() { return montantResultat; }
    public LocalDate getEcheanceResultat() { return echeanceResultat; }
    public String getNotesResultat() { return notesResultat; }

    private static class ConsultationItem {
        final Consultation consultation;

        ConsultationItem(Consultation consultation) {
            this.consultation = consultation;
        }

        @Override
        public String toString() {
            String date = consultation.getDate() != null ? consultation.getDate().format(DATETIME_FMT) : "-";
            Patient p = consultation.getPatient();
            String pat = p != null ? p.getNom().toUpperCase(Locale.FRENCH) + " " + p.getPrenom() : "Patient";
            String dent = consultation.getDentiste() != null
                    ? "Dr. " + consultation.getDentiste().getNom()
                    : "";
            return "[" + date + "] " + pat + (dent.isEmpty() ? "" : " — " + dent);
        }
    }
}
