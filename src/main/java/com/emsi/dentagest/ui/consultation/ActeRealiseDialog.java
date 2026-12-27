package com.emsi.dentagest.ui.consultation;

import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Acte;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.service.ConsultationService;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** Choix d'un acte du catalogue, de la dent et du prix (EF-15). */
public class ActeRealiseDialog extends JDialog {

    private static final String TOUTE_LA_BOUCHE = "Aucune / toute la bouche";

    private final JComboBox<Acte> acteCombo;
    private final JComboBox<String> dentCombo = new JComboBox<>();
    private final JTextField prixField = Composants.champ(new JTextField());
    private ActeRealise resultat;

    private ActeRealiseDialog(Window parent, List<Acte> actes) {
        super(parent, "Ajouter un acte", ModalityType.APPLICATION_MODAL);
        acteCombo = new JComboBox<>(actes.toArray(new Acte[0]));
        acteCombo.addActionListener(e -> proposerPrix());

        dentCombo.addItem(TOUTE_LA_BOUCHE);
        for (int quadrant = 1; quadrant <= 4; quadrant++) {
            for (int dent = 1; dent <= 8; dent++) {
                dentCombo.addItem("" + quadrant + dent);
            }
        }

        JPanel champs = new JPanel(new GridLayout(0, 1, 0, 5));
        champs.setOpaque(false);
        champs.add(Composants.titreChamp("Acte"));
        champs.add(acteCombo);
        champs.add(Composants.titreChamp("Dent (numérotation internationale)"));
        champs.add(dentCombo);
        champs.add(Composants.titreChamp("Prix appliqué (DH)"));
        champs.add(prixField);

        JButton ajouter = Composants.bouton("Ajouter", FontAwesomeSolid.PLUS, DashboardUi.VERT);
        ajouter.addActionListener(e -> valider());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bas.setOpaque(false);
        bas.add(ajouter);

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setBackground(Color.WHITE);
        contenu.setBorder(new EmptyBorder(18, 20, 18, 20));
        contenu.add(champs, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        setContentPane(contenu);
        getRootPane().setDefaultButton(ajouter);
        proposerPrix();
        pack();
        setSize(Math.max(420, getWidth()), getHeight());
        setLocationRelativeTo(parent);
    }

    /** Renvoie l'acte choisi, ou null si la fenêtre est fermée. */
    public static ActeRealise choisir(Component parent, List<Acte> actes) {
        ActeRealiseDialog dialog = new ActeRealiseDialog(SwingUtilities.getWindowAncestor(parent), actes);
        dialog.setVisible(true);
        return dialog.resultat;
    }

    private void proposerPrix() {
        Acte acte = (Acte) acteCombo.getSelectedItem();
        prixField.setText(acte == null ? "" : String.valueOf(acte.getTarif()));
    }

    private void valider() {
        try {
            String dent = dentCombo.getSelectedIndex() == 0 ? null : (String) dentCombo.getSelectedItem();
            ActeRealise a = ConsultationService.preparerActe((Acte) acteCombo.getSelectedItem(), dent);
            a.setPrixApplique(lireMontant(prixField.getText()));
            resultat = a;
            dispose();
        } catch (ValidationException e) {
            Composants.erreur(this, e);
        }
    }

    static double lireMontant(String texte) {
        try {
            double montant = Double.parseDouble(texte.trim().replace(',', '.'));
            if (Double.isFinite(montant) && montant >= 0) {
                return montant;
            }
        } catch (NumberFormatException e) {
            // message commun juste après
        }
        throw new ValidationException("Montant invalide : écrivez un nombre positif, par exemple 350.");
    }
}
