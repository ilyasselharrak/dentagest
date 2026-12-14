package com.emsi.dentagest.ui.facturation;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.service.FacturationService;
import com.emsi.dentagest.util.ImpressionUtil;
import com.emsi.dentagest.util.PdfFacturationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class FactureDetailDialog extends JDialog {

    private static final Color VERT_FONCE = new Color(13, 75, 62);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color BLEU = new Color(49, 103, 151);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color BORDURE = new Color(220, 228, 224);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final FacturationService service;
    private final Facture facture;
    private List<ActeRealise> actes;
    private List<Paiement> paiements;
    private double montantPaye;

    private JTable paiementsTable;
    private DefaultTableModel paiementsModele;

    public FactureDetailDialog(Window parent, FacturationService service, Facture facture) {
        super(parent, "Détails de la facture " + facture.getNumero(), Dialog.ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.facture = facture;
        chargerDonnees();
        construireInterface();
        setLocationRelativeTo(parent);
    }

    private void chargerDonnees() {
        this.actes = facture.getConsultation() != null
                ? service.obtenirActesConsultation(facture.getConsultation().getId())
                : List.of();
        this.paiements = service.obtenirPaiementsPourFacture(facture.getId());
        this.montantPaye = service.calculerMontantPaye(facture.getId());
    }

    private void construireInterface() {
        JPanel principal = new JPanel(new BorderLayout(0, 16));
        principal.setBackground(Color.WHITE);
        principal.setBorder(new EmptyBorder(22, 26, 20, 26));
        principal.setPreferredSize(new Dimension(720, 560));

        // En-tête infos facture
        JPanel entete = new JPanel(new GridLayout(2, 3, 12, 8));
        entete.setBackground(new Color(242, 248, 245));
        entete.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                new EmptyBorder(14, 16, 14, 16)));

        Patient pat = facture.getConsultation() != null ? facture.getConsultation().getPatient() : null;
        String nomPat = pat != null ? pat.getNom().toUpperCase(Locale.FRENCH) + " " + pat.getPrenom() : "-";
        double reste = Math.max(0.0, facture.getMontantTotal() - montantPaye);

        entete.add(info("Facture : " + facture.getNumero(), true));
        entete.add(info("Patient : " + nomPat, false));
        entete.add(info("Statut : " + facture.getStatut().getLibelle(), true));
        entete.add(info("Date : " + (facture.getDate() != null ? facture.getDate().format(DATE_FMT) : "-"), false));
        entete.add(info(String.format(Locale.FRANCE, "Total : %.2f DH  |  Payé : %.2f DH",
                facture.getMontantTotal(), montantPaye), false));
        entete.add(info(String.format(Locale.FRANCE, "Reste à payer : %.2f DH", reste), true));

        // Centre : Actes + Paiements
        JPanel centre = new JPanel();
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        centre.setOpaque(false);

        JLabel actesTitre = sectionTitre("Actes réalisés");
        centre.add(actesTitre);
        centre.add(Box.createVerticalStrut(6));

        DefaultTableModel actesModele = new DefaultTableModel(new String[]{"Code", "Libellé", "Dent", "Prix (DH)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        if (actes.isEmpty()) {
            actesModele.addRow(new Object[]{"CONSULT", "Consultation et soins dentaires", "-",
                    String.format(Locale.FRANCE, "%.2f", facture.getMontantTotal())});
        } else {
            for (ActeRealise ar : actes) {
                actesModele.addRow(new Object[]{
                        ar.getActe() != null ? ar.getActe().getCode() : "-",
                        ar.getActe() != null ? ar.getActe().getLibelle() : "-",
                        ar.getDent() != null ? ar.getDent() : "-",
                        String.format(Locale.FRANCE, "%.2f", ar.getPrixApplique())
                });
            }
        }
        JTable actesTable = new JTable(actesModele);
        actesTable.setRowHeight(30);
        JScrollPane actesScroll = new JScrollPane(actesTable);
        actesScroll.setPreferredSize(new Dimension(0, 125));
        actesScroll.setBorder(BorderFactory.createLineBorder(BORDURE));
        actesScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        centre.add(actesScroll);

        centre.add(Box.createVerticalStrut(14));
        centre.add(sectionTitre("Paiements et remboursements enregistrés"));
        centre.add(Box.createVerticalStrut(6));

        paiementsModele = new DefaultTableModel(
                new String[]{"ID", "N° Reçu", "Date", "Type", "Mode", "Montant (DH)", "Référence"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Paiement pm : paiements) {
            paiementsModele.addRow(new Object[]{
                    pm.getId(),
                    pm.getNumeroRecu() != null ? pm.getNumeroRecu() : "-",
                    pm.getDate() != null ? pm.getDate().format(DATETIME_FMT) : "-",
                    pm.getType().getLibelle(),
                    pm.getMode() != null ? pm.getMode().getLibelle() : "-",
                    String.format(Locale.FRANCE, "%.2f", pm.getMontant()),
                    pm.getReference() != null ? pm.getReference() : "-"
            });
        }
        paiementsTable = new JTable(paiementsModele);
        paiementsTable.setRowHeight(30);
        paiementsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        paiementsTable.removeColumn(paiementsTable.getColumnModel().getColumn(0));
        JScrollPane paiementsScroll = new JScrollPane(paiementsTable);
        paiementsScroll.setPreferredSize(new Dimension(0, 160));
        paiementsScroll.setBorder(BorderFactory.createLineBorder(BORDURE));
        paiementsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        centre.add(paiementsScroll);

        // Bas : Boutons PDF / Impression
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        gauche.setOpaque(false);

        JButton btnFacturePdf = creerBouton("Facture PDF", VERT, Color.WHITE);
        btnFacturePdf.addActionListener(e -> genererFacturePdf());

        JButton btnImprimerFacture = creerBouton("Imprimer facture", BLEU, Color.WHITE);
        btnImprimerFacture.addActionListener(e -> imprimerFacture());

        JButton btnRecuPdf = creerBouton("Reçu PDF", new Color(16, 110, 88), Color.WHITE);
        btnRecuPdf.addActionListener(e -> genererRecuSelectionne());

        JButton btnImprimerRecu = creerBouton("Imprimer reçu", new Color(80, 95, 110), Color.WHITE);
        btnImprimerRecu.addActionListener(e -> imprimerRecuSelectionne());

        gauche.add(btnFacturePdf);
        gauche.add(btnImprimerFacture);
        gauche.add(btnRecuPdf);
        gauche.add(btnImprimerRecu);

        JButton btnFermer = creerBouton("Fermer", new Color(232, 238, 235), VERT_FONCE);
        btnFermer.addActionListener(e -> dispose());

        bas.add(gauche, BorderLayout.WEST);
        bas.add(btnFermer, BorderLayout.EAST);

        principal.add(entete, BorderLayout.NORTH);
        principal.add(centre, BorderLayout.CENTER);
        principal.add(bas, BorderLayout.SOUTH);

        setContentPane(principal);
        pack();
    }

    private Paiement obtenirPaiementSelectionne() {
        int row = paiementsTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez sélectionner une ligne de paiement.",
                    "Aucune sélection", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int id = (int) paiementsModele.getValueAt(row, 0);
        return paiements.stream().filter(p -> p.getId() == id).findFirst().orElse(null);
    }

    private void genererFacturePdf() {
        try {
            File pdf = PdfFacturationUtil.genererFacturePdf(facture, actes, paiements, montantPaye, null);
            ouvrirFichier(pdf, "Facture PDF générée : " + pdf.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur PDF : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void imprimerFacture() {
        try {
            ImpressionUtil.imprimerFacture(facture, actes, montantPaye, this);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur d'impression : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void genererRecuSelectionne() {
        Paiement pm = obtenirPaiementSelectionne();
        if (pm == null) return;
        try {
            double reste = Math.max(0.0, facture.getMontantTotal() - montantPaye);
            File pdf = PdfFacturationUtil.genererRecuPaiementPdf(pm, montantPaye, reste, null);
            ouvrirFichier(pdf, "Reçu PDF généré : " + pdf.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur PDF : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void imprimerRecuSelectionne() {
        Paiement pm = obtenirPaiementSelectionne();
        if (pm == null) return;
        try {
            double reste = Math.max(0.0, facture.getMontantTotal() - montantPaye);
            ImpressionUtil.imprimerRecu(pm, montantPaye, reste, this);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur d'impression : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ouvrirFichier(File file, String messageSucces) {
        if (Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().open(file);
                return;
            } catch (Exception ignored) {
            }
        }
        JOptionPane.showMessageDialog(this, messageSucces, "PDF généré", JOptionPane.INFORMATION_MESSAGE);
    }

    private JLabel info(String texte, boolean gras) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font("Segoe UI", gras ? Font.BOLD : Font.PLAIN, 12));
        l.setForeground(gras ? VERT_FONCE : TEXTE);
        return l;
    }

    private JLabel sectionTitre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(VERT_FONCE);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JButton creerBouton(String texte, Color fond, Color fg) {
        JButton b = new JButton(texte);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setBackground(fond);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 14, 9, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}
