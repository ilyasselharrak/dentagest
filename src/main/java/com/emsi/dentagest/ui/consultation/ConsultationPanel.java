package com.emsi.dentagest.ui.consultation;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.ConsultationService;
import com.emsi.dentagest.service.DroitsConsultations;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import com.emsi.dentagest.ui.document.DocumentFormDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Écran « Consultations » : les consultations du dentiste connecté et le catalogue des actes.
 * L'administrateur ne voit que le catalogue (section 4 du cahier des charges).
 */
public class ConsultationPanel extends JPanel {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ConsultationService service = new ConsultationService();
    private final Utilisateur utilisateur;
    private final JTextField recherche = Composants.champ(new JTextField(18));
    private final JComboBox<String> periode = new JComboBox<>(
            new String[]{"Toutes les dates", "Aujourd'hui", "7 derniers jours", "30 derniers jours"});
    private final DefaultTableModel modele =
            Composants.modele("Date", "Dossier", "Patient", "Observations", "Total", "Facture");
    private final JTable table = Composants.table(modele);
    private final JLabel compteur = DashboardUi.label("", 12, Font.PLAIN, DashboardUi.TEXTE_CLAIR);
    private final JButton ouvrir = Composants.bouton("Ouvrir", FontAwesomeSolid.PEN, DashboardUi.BLEU);
    private final JButton ordonnance =
            Composants.bouton("Ordonnance", FontAwesomeSolid.PRESCRIPTION, DashboardUi.VERT_FONCE);
    private final JButton certificat =
            Composants.bouton("Certificat", FontAwesomeSolid.FILE_MEDICAL, DashboardUi.VERT_FONCE);
    private List<Consultation> consultations = new ArrayList<>();

    public ConsultationPanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        boolean saisie = DroitsConsultations.peutSaisirConsultations(utilisateur);
        add(DashboardUi.creerEntete(saisie ? "Consultations" : "Catalogue des actes",
                saisie ? "Observations, actes réalisés, ordonnances et certificats."
                        : "Codes, libellés et tarifs utilisés dans les consultations.",
                saisie ? this::actualiser : null), BorderLayout.NORTH);

        if (saisie) {
            JTabbedPane onglets = new JTabbedPane();
            onglets.setFont(new Font(DashboardUi.POLICE, Font.BOLD, 13));
            onglets.addTab("Mes consultations", ongletConsultations());
            onglets.addTab("Catalogue des actes", new CataloguePanel(utilisateur));
            add(onglets, BorderLayout.CENTER);
            actualiser();
        } else {
            add(new CataloguePanel(utilisateur), BorderLayout.CENTER);
        }
    }

    private JPanel ongletConsultations() {
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtres.setOpaque(false);
        filtres.add(new JLabel("Patient :"));
        recherche.setToolTipText("Nom, prénom ou n° de dossier");
        filtres.add(recherche);
        filtres.add(periode);
        filtres.add(compteur);
        Composants.auChangement(recherche, this::actualiser);
        periode.addActionListener(e -> actualiser());

        JButton nouvelle = Composants.bouton("Nouvelle consultation", FontAwesomeSolid.PLUS, DashboardUi.VERT);
        nouvelle.addActionListener(e -> {
            if (ConsultationFormDialog.afficher(this, service, utilisateur, null, null) != null) {
                actualiser();
            }
        });

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(filtres, BorderLayout.WEST);
        haut.add(nouvelle, BorderLayout.EAST);

        int[] largeurs = {130, 120, 170, 300, 100, 90};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        table.getSelectionModel().addListSelectionListener(e -> majBoutons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    ouvrir();
                }
            }
        });

        ouvrir.addActionListener(e -> ouvrir());
        ordonnance.addActionListener(e -> DocumentFormDialog.ordonnance(this, utilisateur, selection()));
        certificat.addActionListener(e -> DocumentFormDialog.certificat(this, utilisateur, selection()));
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bas.setOpaque(false);
        bas.add(ouvrir);
        bas.add(ordonnance);
        bas.add(certificat);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(14, 14, 14, 14));
        panel.add(haut, BorderLayout.NORTH);
        panel.add(Composants.defilement(table), BorderLayout.CENTER);
        panel.add(bas, BorderLayout.SOUTH);
        return panel;
    }

    private void actualiser() {
        try {
            LocalDate debut = switch (periode.getSelectedIndex()) {
                case 1 -> LocalDate.now();
                case 2 -> LocalDate.now().minusDays(6);
                case 3 -> LocalDate.now().minusDays(29);
                default -> null;
            };
            consultations = service.rechercher(utilisateur, recherche.getText(), debut, null);
            Map<Integer, Double> totaux = service.totaux();
            modele.setRowCount(0);
            for (Consultation c : consultations) {
                modele.addRow(new Object[]{c.getDate().format(FORMAT), c.getPatient().getNumeroDossier(),
                        c.getPatient().getNom().toUpperCase() + " " + c.getPatient().getPrenom(),
                        Composants.texte(c.getObservations()).replace('\n', ' '),
                        DashboardUi.formaterDh(totaux.getOrDefault(c.getId(), 0.0)),
                        service.estFacturee(c.getId()) ? "Facturée" : "À facturer"});
            }
            compteur.setText(consultations.size() + " consultation(s)");
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
        majBoutons();
    }

    private void ouvrir() {
        try {
            if (ConsultationFormDialog.afficher(this, service, utilisateur, selection(), null) != null) {
                actualiser();
            }
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
    }

    private Consultation selection() {
        return consultations.get(table.getSelectedRow());
    }

    private void majBoutons() {
        boolean choisie = table.getSelectedRow() >= 0;
        ouvrir.setEnabled(choisie);
        ordonnance.setEnabled(choisie);
        certificat.setEnabled(choisie);
    }
}
