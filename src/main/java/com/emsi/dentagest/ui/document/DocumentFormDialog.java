package com.emsi.dentagest.ui.document;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.DocumentMedical;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DocumentService;
import com.emsi.dentagest.ui.consultation.Composants;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Rédaction d'une ordonnance (EF-21) ou d'un certificat médical (EF-22). */
public class DocumentFormDialog extends JDialog {

    private final DocumentService service = new DocumentService();
    private final Utilisateur utilisateur;
    private final Consultation consultation;
    private final boolean certificat;

    private final JTextArea texte = Composants.zoneTexte(9);
    private final JTextArea conseils = Composants.zoneTexte(3);
    private final JTextField motif = Composants.champ(new JTextField());
    private final JSpinner jours = new JSpinner(new SpinnerNumberModel(0, 0, DocumentService.REPOS_MAX_JOURS, 1));
    private DocumentMedical resultat;

    DocumentFormDialog(Window parent, Utilisateur utilisateur, Consultation consultation, boolean certificat) {
        super(parent, certificat ? "Certificat médical" : "Ordonnance", ModalityType.APPLICATION_MODAL);
        this.utilisateur = utilisateur;
        this.consultation = consultation;
        this.certificat = certificat;
        setContentPane(construire());
        setSize(600, 580);
        setLocationRelativeTo(parent);
    }

    public static DocumentMedical ordonnance(Component parent, Utilisateur utilisateur, Consultation c) {
        return ouvrir(parent, utilisateur, c, false);
    }

    public static DocumentMedical certificat(Component parent, Utilisateur utilisateur, Consultation c) {
        return ouvrir(parent, utilisateur, c, true);
    }

    private static DocumentMedical ouvrir(Component parent, Utilisateur utilisateur, Consultation c, boolean certificat) {
        DocumentFormDialog dialog = new DocumentFormDialog(SwingUtilities.getWindowAncestor(parent),
                utilisateur, c, certificat);
        dialog.setVisible(true);
        if (dialog.resultat != null) {
            DocumentActions.proposer(parent, dialog.resultat);
        }
        return dialog.resultat;
    }

    private JPanel construire() {
        Patient p = consultation.getPatient();
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 6, 0);

        champs.add(DashboardUi.label(p.getNom().toUpperCase() + " " + p.getPrenom(), 17, Font.BOLD,
                DashboardUi.VERT_FONCE), c);
        if (p.getAllergies() != null && !p.getAllergies().isBlank()) {
            JLabel alerte = DashboardUi.label("ALLERGIES : " + p.getAllergies(), 13, Font.BOLD, DashboardUi.ROUGE);
            alerte.setOpaque(true);
            alerte.setBackground(new Color(255, 235, 238));
            alerte.setBorder(new EmptyBorder(8, 10, 8, 10));
            champs.add(alerte, c);
        }

        if (certificat) {
            champs.add(Composants.titreChamp("Motif"), c);
            champs.add(motif, c);
            champs.add(Composants.titreChamp("Repos (jours)"), c);
            champs.add(jours, c);
            JButton proposer = Composants.bouton("Écrire le texte", FontAwesomeSolid.MAGIC, DashboardUi.BLEU);
            proposer.addActionListener(e -> texte.setText(DocumentService.texteCertificat(
                    consultation, motif.getText().trim(), (Integer) jours.getValue())));
            champs.add(proposer, c);
            champs.add(Composants.titreChamp("Texte (vide = texte standard)"), c);
        } else {
            champs.add(Composants.titreChamp("Médicaments et posologie (un par ligne)"), c);
        }
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        champs.add(Composants.defilement(texte), c);
        if (!certificat) {
            c.weighty = 0;
            c.fill = GridBagConstraints.HORIZONTAL;
            champs.add(Composants.titreChamp("Conseils au patient (facultatif)"), c);
            c.weighty = 0.4;
            c.fill = GridBagConstraints.BOTH;
            champs.add(Composants.defilement(conseils), c);
        }

        JButton enregistrer = Composants.bouton("Enregistrer", FontAwesomeSolid.SAVE, DashboardUi.VERT);
        enregistrer.addActionListener(e -> enregistrer());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bas.setOpaque(false);
        bas.add(enregistrer);

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setBackground(Color.WHITE);
        contenu.setBorder(new EmptyBorder(18, 20, 18, 20));
        contenu.add(champs, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        return contenu;
    }

    private void enregistrer() {
        try {
            resultat = certificat
                    ? service.creerCertificat(utilisateur, consultation, motif.getText(),
                    (Integer) jours.getValue(), texte.getText())
                    : service.creerOrdonnance(utilisateur, consultation, texte.getText(), conseils.getText());
            dispose();
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
    }
}
