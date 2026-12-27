package com.emsi.dentagest.ui.facturation;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.ModePaiement;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.StatutFacture;
import com.emsi.dentagest.model.TypePaiement;
import com.emsi.dentagest.service.FacturationService;
import com.emsi.dentagest.service.FacturationService.StatistiqueMensuelle;
import com.emsi.dentagest.service.FacturationService.StatistiquesFinancieres;
import com.emsi.dentagest.util.ExcelExportUtil;
import com.emsi.dentagest.util.ExcelExportUtil.LigneFactureExport;
import com.emsi.dentagest.util.ImpressionUtil;
import com.emsi.dentagest.util.PdfFacturationUtil;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FacturationPanel extends JPanel {

    private static final Color VERT_FONCE = new Color(13, 75, 62);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color BLEU = new Color(49, 103, 151);
    private static final Color ORANGE = new Color(190, 135, 40);
    private static final Color ROUGE = new Color(185, 58, 58);
    private static final Color FOND = new Color(244, 247, 246);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color TEXTE_CLAIR = new Color(120, 135, 130);
    private static final Color BORDURE = new Color(226, 233, 230);
    private static final Color SELECTION = new Color(224, 242, 235);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final int COL_FAC_ID = 0;
    private static final int COL_FAC_STATUT = 9;
    private static final int COL_TX_ID = 0;
    private static final int COL_TX_TYPE = 5;

    private final FacturationService service = new FacturationService();

    private BoutonModerne nouvelleFactureBtn;

    // Dashboard financier
    private JLabel kpiCaLabel, kpiRecuLabel, kpiImpayeLabel, kpiNbFacturesLabel, kpiDetailsStatutsLabel;
    private GraphiqueMensuelPanel graphiqueMensuel;
    private JPanel modesPaiementPanel;
    private DefaultTableModel statsMensuellesModele;

    // Onglet Factures
    private JTable facturesTable;
    private DefaultTableModel facturesModele;
    private ChampRecherche rechercheFactureField;
    private JComboBox<Object> statutFilterCombo;
    private JComboBox<String> periodeFacturesCombo;
    private JTextField dateDebutFacField, dateFinFacField;
    private JLabel compteurFacturesLabel;
    private BoutonModerne encaisserBtn, rembourserBtn, detailsBtn, pdfFactureBtn, imprimerFactureBtn, modifierBtn, annulerBtn;
    private List<Facture> facturesAffichees = new ArrayList<>();

    // Onglet Transactions
    private JTable transactionsTable;
    private DefaultTableModel transactionsModele;
    private ChampRecherche rechercheTxField;
    private JComboBox<Object> modeFilterCombo;
    private JComboBox<Object> typeFilterCombo;
    private JTextField dateDebutTxField, dateFinTxField;
    private JLabel compteurTxLabel;
    private BoutonModerne recuPdfBtn, imprimerRecuBtn;
    private List<Paiement> transactionsAffichees = new ArrayList<>();

    public FacturationPanel() {
        setLayout(new BorderLayout(0, 18));
        setBackground(FOND);
        setBorder(new EmptyBorder(4, 4, 4, 4));

        add(creerEntete(), BorderLayout.NORTH);
        add(creerOnglets(), BorderLayout.CENTER);

        rafraichirTout();
    }

    private JPanel creerEntete() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel titres = new JPanel();
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        titres.setOpaque(false);

        JLabel titre = label("Facturation & Paiements", 26, Font.BOLD, VERT_FONCE);
        JLabel sousTitre = label(
                "Factures automatiques, encaissements partiels ou totaux, reçus PDF et suivi financier.",
                14, Font.PLAIN, TEXTE_CLAIR);

        titres.add(titre);
        titres.add(Box.createVerticalStrut(4));
        titres.add(sousTitre);

        nouvelleFactureBtn = bouton(
                "Facturer une consultation", VERT, Color.WHITE,
                FontAwesomeSolid.FILE_INVOICE_DOLLAR, 15);
        nouvelleFactureBtn.addActionListener(e -> creerFactureDepuisConsultation());

        panel.add(titres, BorderLayout.WEST);
        panel.add(nouvelleFactureBtn, BorderLayout.EAST);
        return panel;
    }

    private JTabbedPane creerOnglets() {
        JTabbedPane onglets = new JTabbedPane();
        onglets.setFont(new Font("Segoe UI", Font.BOLD, 13));
        onglets.setBackground(Color.WHITE);
        onglets.setForeground(VERT_FONCE);

        onglets.addTab("Tableau de bord financier",
                FontIcon.of(FontAwesomeSolid.CHART_BAR, 14, VERT_FONCE),
                creerOngletDashboard());
        onglets.addTab("Factures",
                FontIcon.of(FontAwesomeSolid.FILE_INVOICE, 14, VERT_FONCE),
                creerOngletFactures());
        onglets.addTab("Historique des transactions & Reçus",
                FontIcon.of(FontAwesomeSolid.RECEIPT, 14, VERT_FONCE),
                creerOngletTransactions());

        return onglets;
    }

    // ==================== ONGLET 1 : DASHBOARD FINANCIER ====================

    private JPanel creerOngletDashboard() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(FOND);
        root.setBorder(new EmptyBorder(16, 0, 0, 0));

        // 4 KPI Cards
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));
        kpis.setAlignmentX(Component.LEFT_ALIGNMENT);

        kpiCaLabel = new JLabel("0,00 DH");
        kpiRecuLabel = new JLabel("0,00 DH");
        kpiImpayeLabel = new JLabel("0,00 DH");
        kpiNbFacturesLabel = new JLabel("0");
        kpiDetailsStatutsLabel = new JLabel("—");

        kpis.add(creerCarteKpi("Chiffre d'affaires total", kpiCaLabel, new JLabel("Factures actives émises"), VERT_FONCE));
        kpis.add(creerCarteKpi("Total paiements reçus", kpiRecuLabel, new JLabel("Encaissements nets"), VERT));
        kpis.add(creerCarteKpi("Total montants impayés", kpiImpayeLabel, new JLabel("Reste à recouvrer"), ROUGE));
        kpis.add(creerCarteKpi("Nombre de factures", kpiNbFacturesLabel, kpiDetailsStatutsLabel, BLEU));

        root.add(kpis);
        root.add(Box.createVerticalStrut(16));

        // Graphique + Répartition modes
        JPanel milieu = new JPanel(new GridBagLayout());
        milieu.setOpaque(false);
        milieu.setAlignmentX(Component.LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        CartePanel carteGraph = new CartePanel();
        carteGraph.setLayout(new BorderLayout(0, 10));
        carteGraph.setBorder(new EmptyBorder(16, 18, 14, 18));
        carteGraph.add(label("Statistiques mensuelles (CA facturé vs Encaissé)", 15, Font.BOLD, VERT_FONCE),
                BorderLayout.NORTH);
        graphiqueMensuel = new GraphiqueMensuelPanel();
        graphiqueMensuel.setPreferredSize(new Dimension(480, 210));
        carteGraph.add(graphiqueMensuel, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.66;
        gbc.insets = new Insets(0, 0, 0, 14);
        milieu.add(carteGraph, gbc);

        CartePanel carteModes = new CartePanel();
        carteModes.setLayout(new BorderLayout(0, 10));
        carteModes.setBorder(new EmptyBorder(16, 18, 16, 18));
        carteModes.add(label("Répartition par mode", 15, Font.BOLD, VERT_FONCE), BorderLayout.NORTH);
        modesPaiementPanel = new JPanel();
        modesPaiementPanel.setLayout(new BoxLayout(modesPaiementPanel, BoxLayout.Y_AXIS));
        modesPaiementPanel.setOpaque(false);
        carteModes.add(modesPaiementPanel, BorderLayout.CENTER);

        gbc.gridx = 1;
        gbc.weightx = 0.34;
        gbc.insets = new Insets(0, 0, 0, 0);
        milieu.add(carteModes, gbc);

        root.add(milieu);
        root.add(Box.createVerticalStrut(16));

        // Tableau mensuel
        CartePanel carteMensuelle = new CartePanel();
        carteMensuelle.setLayout(new BorderLayout(0, 10));
        carteMensuelle.setBorder(new EmptyBorder(16, 18, 14, 18));
        carteMensuelle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel topMensuel = new JPanel(new BorderLayout());
        topMensuel.setOpaque(false);
        topMensuel.add(label("Détail mensuel", 15, Font.BOLD, VERT_FONCE), BorderLayout.WEST);
        BoutonModerne refreshDash = bouton("Actualiser", new Color(232, 238, 235), VERT_FONCE,
                FontAwesomeSolid.SYNC_ALT, 13);
        refreshDash.addActionListener(e -> rafraichirTout());
        topMensuel.add(refreshDash, BorderLayout.EAST);

        statsMensuellesModele = new DefaultTableModel(
                new String[]{"Mois", "Factures", "Chiffre d'affaires", "Paiements reçus", "Impayés", "Recouvrement"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable statsTable = new JTable(statsMensuellesModele);
        styliserTableauSimple(statsTable, 38);
        JScrollPane scrollStats = new JScrollPane(statsTable);
        scrollStats.setBorder(BorderFactory.createLineBorder(BORDURE));
        scrollStats.setPreferredSize(new Dimension(0, 170));

        carteMensuelle.add(topMensuel, BorderLayout.NORTH);
        carteMensuelle.add(scrollStats, BorderLayout.CENTER);
        root.add(carteMensuelle);

        JScrollPane pageScroll = new JScrollPane(root);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(FOND);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(FOND);
        wrapper.add(pageScroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel creerCarteKpi(String titre, JLabel valeurLabel, JLabel sousLabel, Color accent) {
        CartePanel card = new CartePanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = label(titre, 12, Font.BOLD, TEXTE_CLAIR);
        valeurLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valeurLabel.setForeground(accent);
        sousLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sousLabel.setForeground(TEXTE_CLAIR);

        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(valeurLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(sousLabel);
        return card;
    }

    // ==================== ONGLET 2 : FACTURES ====================

    private JPanel creerOngletFactures() {
        CartePanel carte = new CartePanel();
        carte.setLayout(new BorderLayout(0, 14));
        carte.setBorder(new EmptyBorder(18, 18, 14, 18));

        // Barre filtres (ligne 1 : recherche, statut, raccourci période, export ; ligne 2 : dates Du/Au)
        JPanel filtres = new JPanel();
        filtres.setLayout(new BoxLayout(filtres, BoxLayout.Y_AXIS));
        filtres.setOpaque(false);

        JPanel filtresLigne1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filtresLigne1.setOpaque(false);
        filtresLigne1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel filtresLigne2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        filtresLigne2.setOpaque(false);
        filtresLigne2.setAlignmentX(Component.LEFT_ALIGNMENT);

        rechercheFactureField = new ChampRecherche("Patient, dossier, CIN ou N° facture…");
        rechercheFactureField.setPreferredSize(new Dimension(250, 38));
        rechercheFactureField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { chargerFactures(); }
            public void removeUpdate(DocumentEvent e) { chargerFactures(); }
            public void changedUpdate(DocumentEvent e) { chargerFactures(); }
        });

        statutFilterCombo = new JComboBox<>();
        statutFilterCombo.addItem("Tous les statuts");
        for (StatutFacture sf : StatutFacture.values()) {
            statutFilterCombo.addItem(sf);
        }
        statutFilterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statutFilterCombo.setBackground(Color.WHITE);
        statutFilterCombo.setPreferredSize(new Dimension(175, 38));
        statutFilterCombo.addActionListener(e -> chargerFactures());

        periodeFacturesCombo = new JComboBox<>(new String[]{
                "Toutes les dates", "Aujourd'hui", "7 derniers jours", "Ce mois-ci", "30 derniers jours"
        });
        periodeFacturesCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        periodeFacturesCombo.setBackground(Color.WHITE);
        periodeFacturesCombo.setPreferredSize(new Dimension(165, 38));
        periodeFacturesCombo.addActionListener(e -> appliquerRaccourciPeriodeFactures());

        dateDebutFacField = creerChampDate();
        dateFinFacField = creerChampDate();

        BoutonModerne filtrerDateBtn = bouton("Filtrer dates", new Color(232, 238, 235), VERT_FONCE,
                FontAwesomeSolid.FILTER, 13);
        filtrerDateBtn.addActionListener(e -> chargerFactures());

        BoutonModerne resetBtn = bouton("Réinitialiser", new Color(240, 243, 242), TEXTE,
                FontAwesomeSolid.TIMES, 12);
        resetBtn.addActionListener(e -> {
            rechercheFactureField.setText("");
            statutFilterCombo.setSelectedIndex(0);
            periodeFacturesCombo.setSelectedIndex(0);
            dateDebutFacField.setText("");
            dateFinFacField.setText("");
            chargerFactures();
        });

        BoutonModerne exportExcelBtn = bouton("Exporter Excel", new Color(27, 117, 68), Color.WHITE,
                FontAwesomeSolid.FILE_EXCEL, 14);
        exportExcelBtn.addActionListener(e -> exporterFacturesExcel());

        filtresLigne1.add(rechercheFactureField);
        filtresLigne1.add(statutFilterCombo);
        filtresLigne1.add(periodeFacturesCombo);
        filtresLigne1.add(exportExcelBtn);

        filtresLigne2.add(label("Du :", 12, Font.PLAIN, TEXTE_CLAIR));
        filtresLigne2.add(dateDebutFacField);
        filtresLigne2.add(label("Au :", 12, Font.PLAIN, TEXTE_CLAIR));
        filtresLigne2.add(dateFinFacField);
        filtresLigne2.add(filtrerDateBtn);
        filtresLigne2.add(resetBtn);

        filtres.add(filtresLigne1);
        filtres.add(filtresLigne2);

        // Tableau
        facturesModele = new DefaultTableModel(new String[]{
                "ID", "N° Facture", "Date", "Échéance", "Patient", "Dentiste",
                "Total (DH)", "Payé (DH)", "Reste (DH)", "Statut"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        facturesTable = new JTable(facturesModele);
        styliserTableauSimple(facturesTable, 46);
        facturesTable.getColumnModel().getColumn(COL_FAC_STATUT).setCellRenderer(new BadgeRenderer());

        int[] largeurs = {0, 115, 95, 95, 175, 145, 95, 95, 95, 140};
        for (int i = 1; i < largeurs.length; i++) {
            facturesTable.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        facturesTable.removeColumn(facturesTable.getColumnModel().getColumn(COL_FAC_ID));

        facturesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && facturesTable.getSelectedRow() != -1) {
                    ouvrirDetailsFacture();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(facturesTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDURE));
        scroll.getViewport().setBackground(Color.WHITE);

        // Barre d'actions
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        boutons.setOpaque(false);

        encaisserBtn = bouton("Encaisser", VERT, Color.WHITE, FontAwesomeSolid.MONEY_BILL_WAVE, 14);
        rembourserBtn = bouton("Rembourser", ORANGE, Color.WHITE, FontAwesomeSolid.UNDO_ALT, 13);
        detailsBtn = bouton("Détails", BLEU, Color.WHITE, FontAwesomeSolid.EYE, 14);
        pdfFactureBtn = bouton("Facture PDF", new Color(16, 110, 88), Color.WHITE, FontAwesomeSolid.FILE_PDF, 14);
        imprimerFactureBtn = bouton("Imprimer facture", new Color(80, 95, 110), Color.WHITE, FontAwesomeSolid.PRINT, 14);
        modifierBtn = bouton("Modifier", new Color(75, 110, 145), Color.WHITE, FontAwesomeSolid.EDIT, 13);
        annulerBtn = bouton("Annuler", ROUGE, Color.WHITE, FontAwesomeSolid.BAN, 13);
        BoutonModerne actualiserBtn = bouton("Actualiser", new Color(232, 238, 235), VERT_FONCE,
                FontAwesomeSolid.SYNC_ALT, 13);

        encaisserBtn.addActionListener(e -> enregistrerPaiement(false));
        rembourserBtn.addActionListener(e -> enregistrerPaiement(true));
        detailsBtn.addActionListener(e -> ouvrirDetailsFacture());
        pdfFactureBtn.addActionListener(e -> genererFacturePdf());
        imprimerFactureBtn.addActionListener(e -> imprimerFactureSelectionnee());
        modifierBtn.addActionListener(e -> modifierFacture());
        annulerBtn.addActionListener(e -> annulerFacture());
        actualiserBtn.addActionListener(e -> rafraichirTout());

        boutons.add(encaisserBtn);
        boutons.add(rembourserBtn);
        boutons.add(detailsBtn);
        boutons.add(pdfFactureBtn);
        boutons.add(imprimerFactureBtn);
        boutons.add(modifierBtn);
        boutons.add(annulerBtn);
        boutons.add(actualiserBtn);

        compteurFacturesLabel = label("", 12, Font.PLAIN, TEXTE_CLAIR);

        bas.add(boutons, BorderLayout.WEST);
        bas.add(compteurFacturesLabel, BorderLayout.EAST);

        facturesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mettreAJourBoutonsFactures();
            }
        });
        mettreAJourBoutonsFactures();

        carte.add(filtres, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(bas, BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(FOND);
        wrapper.setBorder(new EmptyBorder(14, 0, 0, 0));
        wrapper.add(carte, BorderLayout.CENTER);
        return wrapper;
    }

    // ==================== ONGLET 3 : HISTORIQUE TRANSACTIONS ====================

    private JPanel creerOngletTransactions() {
        CartePanel carte = new CartePanel();
        carte.setLayout(new BorderLayout(0, 14));
        carte.setBorder(new EmptyBorder(18, 18, 14, 18));

        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filtres.setOpaque(false);

        rechercheTxField = new ChampRecherche("N° reçu, N° facture, patient ou référence…");
        rechercheTxField.setPreferredSize(new Dimension(245, 38));
        rechercheTxField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { chargerTransactions(); }
            public void removeUpdate(DocumentEvent e) { chargerTransactions(); }
            public void changedUpdate(DocumentEvent e) { chargerTransactions(); }
        });

        modeFilterCombo = new JComboBox<>();
        modeFilterCombo.addItem("Tous les modes");
        for (ModePaiement mp : ModePaiement.values()) {
            modeFilterCombo.addItem(mp);
        }
        modeFilterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        modeFilterCombo.setBackground(Color.WHITE);
        modeFilterCombo.setPreferredSize(new Dimension(155, 38));
        modeFilterCombo.addActionListener(e -> chargerTransactions());

        typeFilterCombo = new JComboBox<>();
        typeFilterCombo.addItem("Tous les types");
        for (TypePaiement tp : TypePaiement.values()) {
            typeFilterCombo.addItem(tp);
        }
        typeFilterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        typeFilterCombo.setBackground(Color.WHITE);
        typeFilterCombo.setPreferredSize(new Dimension(145, 38));
        typeFilterCombo.addActionListener(e -> chargerTransactions());

        dateDebutTxField = creerChampDate();
        dateFinTxField = creerChampDate();

        BoutonModerne filtrerTxBtn = bouton("Filtrer dates", new Color(232, 238, 235), VERT_FONCE,
                FontAwesomeSolid.FILTER, 13);
        filtrerTxBtn.addActionListener(e -> chargerTransactions());

        BoutonModerne exportTxBtn = bouton("Exporter Excel", new Color(27, 117, 68), Color.WHITE,
                FontAwesomeSolid.FILE_EXCEL, 14);
        exportTxBtn.addActionListener(e -> exporterTransactionsExcel());

        filtres.add(rechercheTxField);
        filtres.add(modeFilterCombo);
        filtres.add(typeFilterCombo);
        filtres.add(label("Du :", 12, Font.PLAIN, TEXTE_CLAIR));
        filtres.add(dateDebutTxField);
        filtres.add(label("Au :", 12, Font.PLAIN, TEXTE_CLAIR));
        filtres.add(dateFinTxField);
        filtres.add(filtrerTxBtn);
        filtres.add(exportTxBtn);

        transactionsModele = new DefaultTableModel(new String[]{
                "ID", "N° Reçu", "Date & Heure", "N° Facture", "Patient",
                "Type", "Mode", "Montant (DH)", "Référence"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        transactionsTable = new JTable(transactionsModele);
        styliserTableauSimple(transactionsTable, 44);
        transactionsTable.getColumnModel().getColumn(COL_TX_TYPE).setCellRenderer(new BadgeRenderer());
        transactionsTable.removeColumn(transactionsTable.getColumnModel().getColumn(COL_TX_ID));

        JScrollPane scroll = new JScrollPane(transactionsTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDURE));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        boutons.setOpaque(false);

        recuPdfBtn = bouton("Reçu PDF", VERT, Color.WHITE, FontAwesomeSolid.FILE_PDF, 14);
        imprimerRecuBtn = bouton("Imprimer le reçu", BLEU, Color.WHITE, FontAwesomeSolid.PRINT, 14);
        BoutonModerne actualiserTxBtn = bouton("Actualiser", new Color(232, 238, 235), VERT_FONCE,
                FontAwesomeSolid.SYNC_ALT, 13);

        recuPdfBtn.addActionListener(e -> genererRecuPdfSelectionne());
        imprimerRecuBtn.addActionListener(e -> imprimerRecuSelectionne());
        actualiserTxBtn.addActionListener(e -> rafraichirTout());

        recuPdfBtn.setEnabled(false);
        imprimerRecuBtn.setEnabled(false);
        transactionsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean sel = transactionsTable.getSelectedRow() != -1;
                recuPdfBtn.setEnabled(sel);
                imprimerRecuBtn.setEnabled(sel);
            }
        });

        boutons.add(recuPdfBtn);
        boutons.add(imprimerRecuBtn);
        boutons.add(actualiserTxBtn);

        compteurTxLabel = label("", 12, Font.PLAIN, TEXTE_CLAIR);
        bas.add(boutons, BorderLayout.WEST);
        bas.add(compteurTxLabel, BorderLayout.EAST);

        carte.add(filtres, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(bas, BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(FOND);
        wrapper.setBorder(new EmptyBorder(14, 0, 0, 0));
        wrapper.add(carte, BorderLayout.CENTER);
        return wrapper;
    }

    // ==================== CHARGEMENT DONNÉES ====================

    public void rafraichirTout() {
        mettreAJourBadgeConsultationsEnAttente();
        chargerDashboard();
        chargerFactures();
        chargerTransactions();
    }

    private void mettreAJourBadgeConsultationsEnAttente() {
        if (nouvelleFactureBtn == null) return;
        try {
            int nbEnAttente = service.obtenirConsultationsNonFacturees().size();
            if (nbEnAttente > 0) {
                nouvelleFactureBtn.setText("Facturer une consultation (" + nbEnAttente + ")");
                nouvelleFactureBtn.setCouleurBase(ORANGE);
                nouvelleFactureBtn.setToolTipText(nbEnAttente
                        + (nbEnAttente > 1 ? " consultations en attente de facturation"
                                           : " consultation en attente de facturation"));
            } else {
                nouvelleFactureBtn.setText("Facturer une consultation");
                nouvelleFactureBtn.setCouleurBase(VERT);
                nouvelleFactureBtn.setToolTipText("Aucune consultation en attente de facturation");
            }
        } catch (Exception ignored) {
            nouvelleFactureBtn.setText("Facturer une consultation");
            nouvelleFactureBtn.setCouleurBase(VERT);
        }
    }

    private void appliquerRaccourciPeriodeFactures() {
        if (periodeFacturesCombo == null) return;
        LocalDate aujourdhui = LocalDate.now();
        int idx = periodeFacturesCombo.getSelectedIndex();
        switch (idx) {
            case 1 -> {
                dateDebutFacField.setText(aujourdhui.format(DATE_FMT));
                dateFinFacField.setText(aujourdhui.format(DATE_FMT));
            }
            case 2 -> {
                dateDebutFacField.setText(aujourdhui.minusDays(6).format(DATE_FMT));
                dateFinFacField.setText(aujourdhui.format(DATE_FMT));
            }
            case 3 -> {
                dateDebutFacField.setText(aujourdhui.withDayOfMonth(1).format(DATE_FMT));
                dateFinFacField.setText(aujourdhui.format(DATE_FMT));
            }
            case 4 -> {
                dateDebutFacField.setText(aujourdhui.minusDays(29).format(DATE_FMT));
                dateFinFacField.setText(aujourdhui.format(DATE_FMT));
            }
            default -> {
                dateDebutFacField.setText("");
                dateFinFacField.setText("");
            }
        }
        chargerFactures();
    }

    private void chargerDashboard() {
        try {
            StatistiquesFinancieres stats = service.calculerStatistiquesFinancieres();

            kpiCaLabel.setText(formaterDh(stats.getChiffreAffairesTotal()));
            kpiRecuLabel.setText(formaterDh(stats.getTotalPaiementsRecus()));
            kpiImpayeLabel.setText(formaterDh(stats.getTotalMontantsImpayes()));
            kpiNbFacturesLabel.setText(String.valueOf(stats.getNombreFactures()));
            kpiDetailsStatutsLabel.setText(String.format(
                    "%d payées · %d part. · %d impayées · %d retard",
                    stats.getNombrePayees(),
                    stats.getNombrePartielles(),
                    stats.getNombreNonPayees(),
                    stats.getNombreEnRetard()));

            graphiqueMensuel.setDonnees(stats.getStatistiquesMensuelles());

            modesPaiementPanel.removeAll();
            for (Map.Entry<ModePaiement, Double> entry : stats.getRepartitionParMode().entrySet()) {
                JPanel ligne = new JPanel(new BorderLayout());
                ligne.setOpaque(false);
                ligne.setBorder(new EmptyBorder(6, 0, 6, 0));
                ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
                ligne.add(label(entry.getKey().getLibelle(), 13, Font.PLAIN, TEXTE), BorderLayout.WEST);
                ligne.add(label(formaterDh(entry.getValue()), 13, Font.BOLD, VERT_FONCE), BorderLayout.EAST);
                modesPaiementPanel.add(ligne);
                JSeparator sep = new JSeparator();
                sep.setForeground(new Color(238, 242, 240));
                sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                modesPaiementPanel.add(sep);
            }
            JPanel rembLigne = new JPanel(new BorderLayout());
            rembLigne.setOpaque(false);
            rembLigne.setBorder(new EmptyBorder(10, 0, 0, 0));
            rembLigne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            rembLigne.add(label("Total remboursements", 13, Font.BOLD, ROUGE), BorderLayout.WEST);
            rembLigne.add(label(formaterDh(stats.getTotalRemboursements()), 13, Font.BOLD, ROUGE), BorderLayout.EAST);
            modesPaiementPanel.add(rembLigne);
            modesPaiementPanel.revalidate();
            modesPaiementPanel.repaint();

            statsMensuellesModele.setRowCount(0);
            for (StatistiqueMensuelle sm : stats.getStatistiquesMensuelles()) {
                double taux = sm.getChiffreAffaires() > 0
                        ? Math.min(100.0, (sm.getPaiementsRecus() / sm.getChiffreAffaires()) * 100.0)
                        : 0.0;
                statsMensuellesModele.addRow(new Object[]{
                        sm.getLibelleMois(),
                        sm.getNombreFactures(),
                        formaterDh(sm.getChiffreAffaires()),
                        formaterDh(sm.getPaiementsRecus()),
                        formaterDh(sm.getImpayes()),
                        String.format(Locale.FRANCE, "%.1f %%", taux)
                });
            }
        } catch (Exception ex) {
            afficherErreur("Erreur lors du calcul des statistiques financières.", ex);
        }
    }

    private void chargerFactures() {
        try {
            String motCle = rechercheFactureField.getText().trim();
            Object selStatut = statutFilterCombo.getSelectedItem();
            StatutFacture statut = selStatut instanceof StatutFacture ? (StatutFacture) selStatut : null;
            LocalDate debut = parserDateOptionnelle(dateDebutFacField.getText());
            LocalDate fin = parserDateOptionnelle(dateFinFacField.getText());

            facturesAffichees = service.rechercherFactures(motCle, statut, debut, fin);
            facturesModele.setRowCount(0);

            for (Facture f : facturesAffichees) {
                double paye = service.calculerMontantPaye(f.getId());
                double reste = service.calculerResteAPayer(f);
                Patient p = f.getConsultation() != null ? f.getConsultation().getPatient() : null;
                String patStr = p != null ? p.getNom().toUpperCase(Locale.FRENCH) + " " + p.getPrenom() : "-";
                String dentStr = (f.getConsultation() != null && f.getConsultation().getDentiste() != null)
                        ? "Dr. " + f.getConsultation().getDentiste().getNom()
                        : "-";

                facturesModele.addRow(new Object[]{
                        f.getId(),
                        f.getNumero(),
                        f.getDate() != null ? f.getDate().format(DATE_FMT) : "-",
                        f.getDateEcheance() != null ? f.getDateEcheance().format(DATE_FMT) : "-",
                        patStr,
                        dentStr,
                        String.format(Locale.FRANCE, "%,.2f", f.getMontantTotal()),
                        String.format(Locale.FRANCE, "%,.2f", paye),
                        String.format(Locale.FRANCE, "%,.2f", reste),
                        f.getStatut().getLibelle()
                });
            }

            compteurFacturesLabel.setText(facturesAffichees.size()
                    + (facturesAffichees.size() > 1 ? " factures" : " facture"));
            mettreAJourBoutonsFactures();
        } catch (Exception ex) {
            afficherErreur(ex.getMessage(), ex);
        }
    }

    private void chargerTransactions() {
        try {
            String motCle = rechercheTxField.getText().trim();
            Object selMode = modeFilterCombo.getSelectedItem();
            ModePaiement mode = selMode instanceof ModePaiement ? (ModePaiement) selMode : null;
            Object selType = typeFilterCombo.getSelectedItem();
            TypePaiement type = selType instanceof TypePaiement ? (TypePaiement) selType : null;
            LocalDate debut = parserDateOptionnelle(dateDebutTxField.getText());
            LocalDate fin = parserDateOptionnelle(dateFinTxField.getText());

            transactionsAffichees = service.rechercherTransactions(motCle, mode, type, debut, fin);
            transactionsModele.setRowCount(0);

            for (Paiement pm : transactionsAffichees) {
                Facture f = pm.getFacture();
                Patient p = (f != null && f.getConsultation() != null) ? f.getConsultation().getPatient() : null;
                String patStr = p != null ? p.getNom().toUpperCase(Locale.FRENCH) + " " + p.getPrenom() : "-";

                transactionsModele.addRow(new Object[]{
                        pm.getId(),
                        pm.getNumeroRecu() != null ? pm.getNumeroRecu() : "-",
                        pm.getDate() != null ? pm.getDate().format(DATETIME_FMT) : "-",
                        f != null ? f.getNumero() : "-",
                        patStr,
                        pm.getType().getLibelle(),
                        pm.getMode() != null ? pm.getMode().getLibelle() : "-",
                        String.format(Locale.FRANCE, "%,.2f", pm.getMontant()),
                        pm.getReference() != null ? pm.getReference() : "-"
                });
            }

            compteurTxLabel.setText(transactionsAffichees.size()
                    + (transactionsAffichees.size() > 1 ? " transactions" : " transaction"));
        } catch (Exception ex) {
            afficherErreur(ex.getMessage(), ex);
        }
    }

    // ==================== ACTIONS FACTURATION ====================

    private Facture obtenirFactureSelectionnee() {
        int row = facturesTable.getSelectedRow();
        if (row == -1) return null;
        int id = (int) facturesModele.getValueAt(row, COL_FAC_ID);
        return service.obtenirFactureParId(id).orElse(null);
    }

    private Paiement obtenirTransactionSelectionnee() {
        int row = transactionsTable.getSelectedRow();
        if (row == -1) return null;
        int id = (int) transactionsModele.getValueAt(row, COL_TX_ID);
        return transactionsAffichees.stream().filter(p -> p.getId() == id).findFirst().orElse(null);
    }

    private void mettreAJourBoutonsFactures() {
        Facture f = obtenirFactureSelectionnee();
        boolean sel = f != null;
        detailsBtn.setEnabled(sel);
        pdfFactureBtn.setEnabled(sel);
        imprimerFactureBtn.setEnabled(sel);

        if (!sel) {
            encaisserBtn.setEnabled(false);
            rembourserBtn.setEnabled(false);
            modifierBtn.setEnabled(false);
            annulerBtn.setEnabled(false);
            return;
        }

        boolean annulee = f.getStatut() == StatutFacture.ANNULEE;
        double paye = service.calculerMontantPaye(f.getId());
        double reste = service.calculerResteAPayer(f);

        encaisserBtn.setEnabled(!annulee && reste > 0.005);
        rembourserBtn.setEnabled(paye > 0.005);
        modifierBtn.setEnabled(!annulee);
        annulerBtn.setEnabled(!annulee && paye <= 0.005);
    }

    private void creerFactureDepuisConsultation() {
        if (service.obtenirConsultationsNonFacturees().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Aucune consultation en attente de facturation.\n" +
                    "Créez d'abord une consultation dans le module Consultations.",
                    "Aucune consultation à facturer",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        FactureFormDialog dialog = new FactureFormDialog(
                SwingUtilities.getWindowAncestor(this), service, null);
        dialog.setVisible(true);
        if (!dialog.estValide()) return;

        try {
            Facture f = service.creerFacturePourConsultation(
                    dialog.getConsultationIdResultat(),
                    dialog.getMontantResultat(),
                    dialog.getEcheanceResultat(),
                    dialog.getNotesResultat());
            rafraichirTout();
            JOptionPane.showMessageDialog(this,
                    "Facture " + f.getNumero() + " créée avec succès.",
                    "Facture créée", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur(ex.getMessage(), ex);
        }
    }

    private void modifierFacture() {
        Facture f = obtenirFactureSelectionnee();
        if (f == null) return;

        FactureFormDialog dialog = new FactureFormDialog(
                SwingUtilities.getWindowAncestor(this), service, f);
        dialog.setVisible(true);
        if (!dialog.estValide()) return;

        try {
            service.modifierFacture(
                    f.getId(),
                    dialog.getMontantResultat(),
                    dialog.getEcheanceResultat(),
                    dialog.getNotesResultat());
            rafraichirTout();
            JOptionPane.showMessageDialog(this, "Facture modifiée avec succès.",
                    "Succès", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur(ex.getMessage(), ex);
        }
    }

    private void annulerFacture() {
        Facture f = obtenirFactureSelectionnee();
        if (f == null) return;

        String motif = JOptionPane.showInputDialog(this,
                "Motif d'annulation de la facture " + f.getNumero() + " :",
                "Annuler la facture", JOptionPane.WARNING_MESSAGE);
        if (motif == null) return;

        try {
            service.annulerFacture(f.getId(), motif);
            rafraichirTout();
            JOptionPane.showMessageDialog(this, "Facture " + f.getNumero() + " annulée.",
                    "Facture annulée", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur(ex.getMessage(), ex);
        }
    }

    private void enregistrerPaiement(boolean remboursement) {
        Facture f = obtenirFactureSelectionnee();
        if (f == null) return;

        double dejaPaye = service.calculerMontantPaye(f.getId());
        double reste = service.calculerResteAPayer(f);

        PaiementDialog dialog = new PaiementDialog(
                SwingUtilities.getWindowAncestor(this), f, dejaPaye, reste, remboursement);
        dialog.setVisible(true);
        if (!dialog.estValide()) return;

        try {
            Paiement pm = remboursement
                    ? service.enregistrerRemboursement(
                            f.getId(),
                            dialog.getMontantResultat(),
                            dialog.getModeResultat(),
                            dialog.getDateResultat(),
                            dialog.getReferenceResultat())
                    : service.enregistrerPaiement(
                            f.getId(),
                            dialog.getMontantResultat(),
                            dialog.getModeResultat(),
                            dialog.getDateResultat(),
                            dialog.getReferenceResultat());

            double nouveauPaye = service.calculerMontantPaye(f.getId());
            double nouveauReste = Math.max(0.0, f.getMontantTotal() - nouveauPaye);

            File recuPdf = null;
            if (dialog.isGenererRecuAuto()) {
                recuPdf = PdfFacturationUtil.genererRecuPaiementPdf(pm, nouveauPaye, nouveauReste, null);
            }

            rafraichirTout();

            Object[] options = recuPdf != null
                    ? new Object[]{"Ouvrir reçu PDF", "Imprimer le reçu", "Fermer"}
                    : new Object[]{"Imprimer le reçu", "Fermer"};

            String msg = String.format(Locale.FRANCE,
                    "%s enregistré avec succès.\nN° de reçu : %s\nMontant : %.2f DH%s",
                    remboursement ? "Remboursement" : "Paiement",
                    pm.getNumeroRecu(),
                    pm.getMontant(),
                    recuPdf != null ? "\nReçu PDF : " + recuPdf.getAbsolutePath() : "");

            int choix = JOptionPane.showOptionDialog(this, msg,
                    "Transaction enregistrée", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);

            if (recuPdf != null && choix == 0) {
                ouvrirFichier(recuPdf);
            } else if ((recuPdf != null && choix == 1) || (recuPdf == null && choix == 0)) {
                ImpressionUtil.imprimerRecu(pm, nouveauPaye, nouveauReste, this);
            }
        } catch (Exception ex) {
            afficherErreur(ex.getMessage(), ex);
        }
    }

    private void ouvrirDetailsFacture() {
        Facture f = obtenirFactureSelectionnee();
        if (f == null) return;
        new FactureDetailDialog(SwingUtilities.getWindowAncestor(this), service, f).setVisible(true);
    }

    private void genererFacturePdf() {
        Facture f = obtenirFactureSelectionnee();
        if (f == null) return;
        try {
            List<ActeRealise> actes = f.getConsultation() != null
                    ? service.obtenirActesConsultation(f.getConsultation().getId())
                    : List.of();
            List<Paiement> paiements = service.obtenirPaiementsPourFacture(f.getId());
            double paye = service.calculerMontantPaye(f.getId());

            File pdf = PdfFacturationUtil.genererFacturePdf(f, actes, paiements, paye, null);
            ouvrirFichier(pdf);
            JOptionPane.showMessageDialog(this, "Facture PDF générée :\n" + pdf.getAbsolutePath(),
                    "Facture PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur("Impossible de générer la facture PDF.", ex);
        }
    }

    private void imprimerFactureSelectionnee() {
        Facture f = obtenirFactureSelectionnee();
        if (f == null) return;
        try {
            List<ActeRealise> actes = f.getConsultation() != null
                    ? service.obtenirActesConsultation(f.getConsultation().getId())
                    : List.of();
            double paye = service.calculerMontantPaye(f.getId());
            ImpressionUtil.imprimerFacture(f, actes, paye, this);
        } catch (Exception ex) {
            afficherErreur("Erreur lors de l'impression de la facture.", ex);
        }
    }

    private void genererRecuPdfSelectionne() {
        Paiement pm = obtenirTransactionSelectionnee();
        if (pm == null) return;
        try {
            Facture f = pm.getFacture();
            double paye = service.calculerMontantPaye(f.getId());
            double reste = service.calculerResteAPayer(f);
            File pdf = PdfFacturationUtil.genererRecuPaiementPdf(pm, paye, reste, null);
            ouvrirFichier(pdf);
            JOptionPane.showMessageDialog(this, "Reçu PDF généré :\n" + pdf.getAbsolutePath(),
                    "Reçu PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur("Impossible de générer le reçu PDF.", ex);
        }
    }

    private void imprimerRecuSelectionne() {
        Paiement pm = obtenirTransactionSelectionnee();
        if (pm == null) return;
        try {
            Facture f = pm.getFacture();
            double paye = service.calculerMontantPaye(f.getId());
            double reste = service.calculerResteAPayer(f);
            ImpressionUtil.imprimerRecu(pm, paye, reste, this);
        } catch (Exception ex) {
            afficherErreur("Erreur lors de l'impression du reçu.", ex);
        }
    }

    private void exporterFacturesExcel() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exporter les factures en Excel (.xlsx)");
        chooser.setFileFilter(new FileNameExtensionFilter("Classeur Excel (*.xlsx)", "xlsx"));
        chooser.setSelectedFile(new File("factures_dentagest_" + LocalDate.now() + ".xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File fichier = assurerExtensionXlsx(chooser.getSelectedFile());
        try {
            List<LigneFactureExport> lignes = new ArrayList<>();
            for (Facture f : facturesAffichees) {
                double paye = service.calculerMontantPaye(f.getId());
                double reste = service.calculerResteAPayer(f);
                lignes.add(new LigneFactureExport(f, paye, reste));
            }
            ExcelExportUtil.exporterFacturesXlsx(lignes, fichier);
            ouvrirFichier(fichier);
            JOptionPane.showMessageDialog(this, "Export Excel réussi :\n" + fichier.getAbsolutePath(),
                    "Export Excel", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur("Erreur lors de l'exportation Excel.", ex);
        }
    }

    private void exporterTransactionsExcel() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exporter les transactions en Excel (.xlsx)");
        chooser.setFileFilter(new FileNameExtensionFilter("Classeur Excel (*.xlsx)", "xlsx"));
        chooser.setSelectedFile(new File("transactions_dentagest_" + LocalDate.now() + ".xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File fichier = assurerExtensionXlsx(chooser.getSelectedFile());
        try {
            ExcelExportUtil.exporterTransactionsXlsx(transactionsAffichees, fichier);
            ouvrirFichier(fichier);
            JOptionPane.showMessageDialog(this, "Export Excel réussi :\n" + fichier.getAbsolutePath(),
                    "Export Excel", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            afficherErreur("Erreur lors de l'exportation Excel.", ex);
        }
    }

    // ==================== UTILITAIRES UI ====================

    private File assurerExtensionXlsx(File f) {
        return f.getName().toLowerCase().endsWith(".xlsx") ? f : new File(f.getAbsolutePath() + ".xlsx");
    }

    private void ouvrirFichier(File f) {
        if (Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().open(f);
            } catch (Exception ignored) {
            }
        }
    }

    private LocalDate parserDateOptionnelle(String txt) {
        if (txt == null || txt.isBlank()) return null;
        try {
            return LocalDate.parse(txt.trim(), DATE_FMT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Date invalide : \"" + txt + "\". Format attendu : JJ/MM/AAAA.");
        }
    }

    private JTextField creerChampDate() {
        JTextField f = new JTextField();
        f.setPreferredSize(new Dimension(96, 38));
        f.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        f.setToolTipText("JJ/MM/AAAA");
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 224, 220)),
                new EmptyBorder(4, 8, 4, 8)));
        return f;
    }

    private void styliserTableauSimple(JTable table, int rowHeight) {
        table.setRowHeight(rowHeight);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXTE);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(TEXTE);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(240, 244, 242));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFocusable(false);
        table.setDefaultRenderer(Object.class, new TexteRenderer());

        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new EnteteRenderer());
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);
    }

    private static String formaterDh(double montant) {
        return String.format(Locale.FRANCE, "%,.2f DH", montant);
    }

    private static JLabel label(String texte, int taille, int style, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font("Segoe UI", style, taille));
        l.setForeground(couleur);
        return l;
    }

    private static BoutonModerne bouton(String texte, Color fond, Color couleur,
                                        FontAwesomeSolid icone, int taille) {
        BoutonModerne b = new BoutonModerne(texte, fond, couleur);
        b.setIcon(FontIcon.of(icone, taille, couleur));
        return b;
    }

    private void afficherErreur(String message, Exception ex) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
        ex.printStackTrace();
    }

    // ==================== COMPOSANTS GRAPHIQUES INTERNES ====================

    private static class GraphiqueMensuelPanel extends JPanel {
        private List<StatistiqueMensuelle> donnees = List.of();

        GraphiqueMensuelPanel() {
            setBackground(Color.WHITE);
        }

        void setDonnees(List<StatistiqueMensuelle> stats) {
            List<StatistiqueMensuelle> copie = new ArrayList<>(stats);
            if (copie.size() > 6) {
                copie = copie.subList(0, 6);
            }
            // Ordre chronologique gauche -> droite
            List<StatistiqueMensuelle> chrono = new ArrayList<>();
            for (int i = copie.size() - 1; i >= 0; i--) {
                chrono.add(copie.get(i));
            }
            this.donnees = chrono;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Légende
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            g2.setColor(VERT_FONCE);
            g2.fillRoundRect(w - 220, 6, 12, 12, 4, 4);
            g2.setColor(TEXTE);
            g2.drawString("CA facturé", w - 203, 16);

            g2.setColor(VERT);
            g2.fillRoundRect(w - 115, 6, 12, 12, 4, 4);
            g2.setColor(TEXTE);
            g2.drawString("Paiements reçus", w - 98, 16);

            if (donnees.isEmpty()) {
                g2.setColor(TEXTE_CLAIR);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                g2.drawString("Aucune donnée financière disponible pour le moment.", 20, h / 2);
                g2.dispose();
                return;
            }

            double maxVal = 1.0;
            for (StatistiqueMensuelle sm : donnees) {
                maxVal = Math.max(maxVal, Math.max(sm.getChiffreAffaires(), sm.getPaiementsRecus()));
            }

            int padL = 20, padR = 20, padT = 32, padB = 34;
            int plotH = Math.max(40, h - padT - padB);
            int plotW = Math.max(60, w - padL - padR);

            g2.setColor(BORDURE);
            g2.drawLine(padL, padT + plotH, w - padR, padT + plotH);

            int n = donnees.size();
            int slotW = plotW / n;
            int barW = Math.min(26, Math.max(12, slotW / 3));

            for (int i = 0; i < n; i++) {
                StatistiqueMensuelle sm = donnees.get(i);
                int cx = padL + i * slotW + slotW / 2;

                int hCa = (int) Math.round((sm.getChiffreAffaires() / maxVal) * (plotH - 12));
                int hPaye = (int) Math.round((sm.getPaiementsRecus() / maxVal) * (plotH - 12));

                g2.setColor(VERT_FONCE);
                g2.fillRoundRect(cx - barW - 2, padT + plotH - hCa, barW, Math.max(2, hCa), 6, 6);

                g2.setColor(VERT);
                g2.fillRoundRect(cx + 2, padT + plotH - hPaye, barW, Math.max(2, hPaye), 6, 6);

                g2.setColor(TEXTE_CLAIR);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                FontMetrics fm = g2.getFontMetrics();
                String lbl = sm.getLibelleMois();
                g2.drawString(lbl, cx - fm.stringWidth(lbl) / 2, padT + plotH + 18);
            }
            g2.dispose();
        }
    }

    private static class CartePanel extends JPanel {
        CartePanel() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(BORDURE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class BoutonModerne extends JButton {
        private Color base;
        private final Color couleurTexte;
        private boolean survol;

        BoutonModerne(String texte, Color base, Color couleurTexte) {
            super(texte);
            this.base = base;
            this.couleurTexte = couleurTexte;

            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(couleurTexte);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 14, 10, 14));
            setIconTextGap(7);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { survol = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { survol = false; repaint(); }
            });
        }

        void setCouleurBase(Color base) {
            this.base = base;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fond = base;
            Color fg = couleurTexte;
            if (!isEnabled()) {
                fond = melanger(base, Color.WHITE, 0.65f);
                fg = melanger(couleurTexte, Color.WHITE, 0.35f);
            } else if (survol) {
                fond = melanger(base, Color.BLACK, 0.12f);
            }

            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();

            setForeground(fg);
            super.paintComponent(g);
        }

        private static Color melanger(Color a, Color b, float ratio) {
            int r = (int) (a.getRed() * (1 - ratio) + b.getRed() * ratio);
            int v = (int) (a.getGreen() * (1 - ratio) + b.getGreen() * ratio);
            int b2 = (int) (a.getBlue() * (1 - ratio) + b.getBlue() * ratio);
            return new Color(r, v, b2);
        }
    }

    private static class ChampRecherche extends JTextField {
        private final String placeholder;

        ChampRecherche(String placeholder) {
            this.placeholder = placeholder;
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(TEXTE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(215, 224, 220)),
                    new EmptyBorder(6, 12, 6, 12)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(150, 162, 158));
                g2.setFont(getFont());
                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(placeholder, in.left, y);
                g2.dispose();
            }
        }
    }

    private static class TexteRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            return this;
        }
    }

    private static class EnteteRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(VERT_FONCE);
            setBackground(new Color(243, 247, 245));
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDURE),
                    new EmptyBorder(0, 12, 0, 12)));
            return this;
        }
    }

    private static class BadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            String texte = value == null ? "" : value.toString();
            JPanel cellule = new JPanel(new GridBagLayout());
            cellule.setBackground(selected ? SELECTION : Color.WHITE);

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.anchor = GridBagConstraints.WEST;
            gbc.weightx = 1;
            gbc.insets = new Insets(0, 10, 0, 0);
            cellule.add(new Badge(texte), gbc);
            return cellule;
        }
    }

    private static class Badge extends JLabel {
        private final Color fond;

        Badge(String texte) {
            super(texte);
            Color[] c = couleursPour(texte);
            this.fond = c[0];
            setForeground(c[1]);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            setOpaque(false);
        }

        private static Color[] couleursPour(String texte) {
            return switch (texte) {
                case "Payée", "Paiement" ->
                        new Color[]{new Color(220, 243, 232), new Color(18, 120, 80)};
                case "Partiellement payée" ->
                        new Color[]{new Color(225, 238, 250), new Color(35, 95, 160)};
                case "Non payée" ->
                        new Color[]{new Color(252, 241, 220), new Color(160, 105, 20)};
                case "En retard", "Remboursement" ->
                        new Color[]{new Color(250, 228, 228), new Color(170, 55, 55)};
                case "Annulée" ->
                        new Color[]{new Color(235, 238, 237), new Color(95, 105, 102)};
                default ->
                        new Color[]{new Color(236, 240, 238), new Color(90, 100, 96)};
            };
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
