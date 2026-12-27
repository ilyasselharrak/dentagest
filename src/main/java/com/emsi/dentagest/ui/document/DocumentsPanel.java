package com.emsi.dentagest.ui.document;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.DocumentMedical;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DocumentService;
import com.emsi.dentagest.ui.consultation.Composants;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Écran « Documents » de la secrétaire : retrouver et imprimer les ordonnances et certificats. */
public class DocumentsPanel extends JPanel {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DocumentService service = new DocumentService();
    private final Utilisateur utilisateur;
    private final JTextField recherche = Composants.champ(new JTextField(20));
    private final DefaultTableModel modele = Composants.modele("Date", "Type", "Dossier", "Patient", "Dentiste");
    private final JTable table = Composants.table(modele);
    private final JButton pdf = Composants.bouton("PDF", FontAwesomeSolid.FILE_PDF, DashboardUi.BLEU);
    private final JButton imprimer = Composants.bouton("Imprimer", FontAwesomeSolid.PRINT, DashboardUi.VERT);
    private List<DocumentMedical> documents = new ArrayList<>();

    public DocumentsPanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);
        add(DashboardUi.creerEntete("Documents", "Ordonnances et certificats à imprimer.", this::actualiser),
                BorderLayout.NORTH);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel filtre = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtre.setOpaque(false);
        filtre.add(new JLabel("Patient :"));
        filtre.add(recherche);
        haut.add(filtre, BorderLayout.WEST);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(pdf);
        boutons.add(imprimer);
        haut.add(boutons, BorderLayout.EAST);

        JPanel carte = new JPanel(new BorderLayout(0, 12));
        carte.setBackground(Color.WHITE);
        carte.setBorder(new EmptyBorder(14, 14, 14, 14));
        carte.add(haut, BorderLayout.NORTH);
        carte.add(Composants.defilement(table), BorderLayout.CENTER);
        add(carte, BorderLayout.CENTER);

        Composants.auChangement(recherche, this::actualiser);
        table.getSelectionModel().addListSelectionListener(e -> majBoutons());
        pdf.addActionListener(e -> DocumentActions.exporterPdf(this, documents.get(table.getSelectedRow())));
        imprimer.addActionListener(e -> DocumentActions.imprimer(this, documents.get(table.getSelectedRow())));
        actualiser();
    }

    private void actualiser() {
        try {
            documents = service.rechercher(utilisateur, recherche.getText());
            modele.setRowCount(0);
            for (DocumentMedical d : documents) {
                modele.addRow(new Object[]{d.getDate().format(FORMAT), DocumentService.type(d),
                        d.getConsultation().getPatient().getNumeroDossier(),
                        d.getConsultation().getPatient().getNom().toUpperCase() + " "
                                + d.getConsultation().getPatient().getPrenom(),
                        "Dr " + d.getConsultation().getDentiste().getNom()});
            }
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
        majBoutons();
    }

    private void majBoutons() {
        pdf.setEnabled(table.getSelectedRow() >= 0);
        imprimer.setEnabled(table.getSelectedRow() >= 0);
    }
}
