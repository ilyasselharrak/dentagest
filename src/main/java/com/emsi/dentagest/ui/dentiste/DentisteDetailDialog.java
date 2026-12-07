
package com.emsi.dentagest.ui.dentiste;

import com.emsi.dentagest.model.Dentiste;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class DentisteDetailDialog extends JDialog {

    private static final Color VERT = new Color(13, 75, 62);
    private static final Color GRIS = new Color(115, 130, 125);

    public DentisteDetailDialog(Window parent, Dentiste dentiste) {
        super(parent, "Détails du dentiste", ModalityType.APPLICATION_MODAL);

        setSize(470, 490);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel contenu = new JPanel(new BorderLayout(0, 20));
        contenu.setBackground(Color.WHITE);
        contenu.setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel titre = new JLabel("Profil du dentiste");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 23));
        titre.setForeground(VERT);

        JLabel sousTitre = new JLabel("Informations professionnelles et personnelles");
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sousTitre.setForeground(GRIS);

        JPanel entete = new JPanel();
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.setOpaque(false);
        entete.add(titre);
        entete.add(Box.createVerticalStrut(5));
        entete.add(sousTitre);

        JPanel informations = new JPanel(new GridLayout(0, 1, 0, 12));
        informations.setOpaque(false);
        informations.setBorder(new EmptyBorder(10, 0, 10, 0));

        ajouterLigne(informations, "Nom", dentiste.getNom());
        ajouterLigne(informations, "Prénom", dentiste.getPrenom());
        ajouterLigne(informations, "Identifiant", dentiste.getLogin());
        ajouterLigne(informations, "Rôle", "DENTISTE");
        ajouterLigne(informations, "Spécialité", dentiste.getSpecialite());
        ajouterLigne(informations, "Numéro d'ordre", dentiste.getNumeroOrdre());
        ajouterLigne(informations, "Statut", dentiste.isActif() ? "Actif" : "Inactif");

        JButton fermer = new JButton("Fermer");
        fermer.setFont(new Font("Segoe UI", Font.BOLD, 13));
        fermer.setForeground(Color.WHITE);
        fermer.setBackground(VERT);
        fermer.setFocusPainted(false);
        fermer.setBorderPainted(false);
        fermer.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        fermer.setPreferredSize(new Dimension(110, 40));
        fermer.addActionListener(e -> dispose());

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.setOpaque(false);
        bas.add(fermer);

        contenu.add(entete, BorderLayout.NORTH);
        contenu.add(informations, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);

        setContentPane(contenu);
    }

    private void ajouterLigne(JPanel panel, String titre, String valeur) {
        JPanel ligne = new JPanel(new BorderLayout(10, 0));
        ligne.setOpaque(false);

        JLabel nom = new JLabel(titre);
        nom.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nom.setForeground(GRIS);

        JLabel contenu = new JLabel(
                valeur == null || valeur.isBlank() ? "Non renseigné" : valeur
        );
        contenu.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        contenu.setForeground(new Color(45, 55, 52));

        ligne.add(nom, BorderLayout.WEST);
        ligne.add(contenu, BorderLayout.EAST);

        ligne.setBorder(BorderFactory.createMatteBorder(
                0, 0, 1, 0, new Color(235, 240, 237)
        ));

        panel.add(ligne);
    }
}
