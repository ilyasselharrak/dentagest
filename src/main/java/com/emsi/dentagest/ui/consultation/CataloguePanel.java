package com.emsi.dentagest.ui.consultation;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Acte;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.ActeService;
import com.emsi.dentagest.service.DroitsConsultations;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Catalogue des actes et des tarifs (EF-16) : géré par l'administrateur, consulté par le dentiste. */
public class CataloguePanel extends JPanel {

    private final ActeService service = new ActeService();
    private final Utilisateur utilisateur;
    private final DefaultTableModel modele = Composants.modele("Code", "Libellé", "Tarif");
    private final JTable table = Composants.table(modele);
    private final JButton modifier = Composants.bouton("Modifier", FontAwesomeSolid.PEN, DashboardUi.BLEU);
    private final JButton supprimer = Composants.bouton("Supprimer", FontAwesomeSolid.TRASH, DashboardUi.ROUGE);
    private List<Acte> actes = new ArrayList<>();

    public CataloguePanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(DashboardUi.label("Un nouveau tarif ne change pas les consultations déjà enregistrées.",
                13, Font.PLAIN, DashboardUi.TEXTE_CLAIR), BorderLayout.WEST);
        if (DroitsConsultations.peutGererCatalogue(utilisateur)) {
            JButton nouveau = Composants.bouton("Nouvel acte", FontAwesomeSolid.PLUS, DashboardUi.VERT);
            nouveau.addActionListener(e -> editer(null));
            modifier.addActionListener(e -> editer(actes.get(table.getSelectedRow())));
            supprimer.addActionListener(e -> supprimer());
            JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            boutons.setOpaque(false);
            boutons.add(nouveau);
            boutons.add(modifier);
            boutons.add(supprimer);
            haut.add(boutons, BorderLayout.EAST);
            table.getSelectionModel().addListSelectionListener(e -> majBoutons());
        }
        add(haut, BorderLayout.NORTH);
        add(Composants.defilement(table), BorderLayout.CENTER);
        actualiser();
    }

    private void actualiser() {
        try {
            actes = service.lister();
            modele.setRowCount(0);
            for (Acte a : actes) {
                modele.addRow(new Object[]{a.getCode(), a.getLibelle(), DashboardUi.formaterDh(a.getTarif())});
            }
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
        majBoutons();
    }

    private void majBoutons() {
        modifier.setEnabled(table.getSelectedRow() >= 0);
        supprimer.setEnabled(table.getSelectedRow() >= 0);
    }

    private void editer(Acte acte) {
        JTextField code = new JTextField(acte == null ? "" : acte.getCode());
        JTextField libelle = new JTextField(acte == null ? "" : acte.getLibelle(), 28);
        JTextField tarif = new JTextField(acte == null ? "" : String.valueOf(acte.getTarif()));
        Object[] champs = {"Code", code, "Libellé", libelle, "Tarif (DH)", tarif};
        while (JOptionPane.showConfirmDialog(this, champs, acte == null ? "Nouvel acte" : "Modifier l'acte",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Acte saisi = new Acte(acte == null ? 0 : acte.getId(), code.getText(), libelle.getText(),
                        ActeRealiseDialog.lireMontant(tarif.getText()));
                if (acte == null) {
                    service.creer(utilisateur, saisi);
                } else {
                    service.modifier(utilisateur, saisi);
                }
                actualiser();
                return;
            } catch (DentaGestException e) {
                Composants.erreur(this, e); // la saisie est gardée, on repropose la fenêtre
            }
        }
    }

    private void supprimer() {
        Acte acte = actes.get(table.getSelectedRow());
        if (JOptionPane.showConfirmDialog(this, "Supprimer « " + acte.getLibelle() + " » du catalogue ?",
                "Confirmer", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.supprimer(utilisateur, acte.getId());
            actualiser();
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
    }
}
