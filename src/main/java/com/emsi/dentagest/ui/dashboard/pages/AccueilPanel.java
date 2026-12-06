
package com.emsi.dentagest.ui.dashboard.pages;

import com.emsi.dentagest.model.Utilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class AccueilPanel extends JPanel {

    private final Color GREEN_DARK = new Color(18, 61, 53);
    private final Color BACKGROUND = new Color(246, 248, 247);
    private final Color WHITE = Color.WHITE;
    private final Color MUTED = new Color(130, 143, 137);

    private final Utilisateur utilisateur;

    public AccueilPanel(Utilisateur utilisateur) {

        this.utilisateur = utilisateur;

        setLayout(new BorderLayout());
        setBackground(BACKGROUND);

        setBorder(new EmptyBorder(0, 0, 0, 0));

        initialiserInterface();
    }

    private void initialiserInterface() {

        JPanel accueil = new JPanel();

        accueil.setBackground(BACKGROUND);
        accueil.setLayout(
                new BoxLayout(accueil, BoxLayout.Y_AXIS)
        );

        // Bienvenue

        String prenom = utilisateur.getPrenom() == null
                ? ""
                : utilisateur.getPrenom();

        JLabel bienvenue = new JLabel(
                "Bonjour " + prenom + " 👋"
        );

        bienvenue.setFont(
                new Font("SansSerif", Font.BOLD, 26)
        );

        bienvenue.setForeground(GREEN_DARK);
        bienvenue.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(
                "Voici un aperçu de votre espace de travail."
        );

        description.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        description.setForeground(MUTED);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        accueil.add(bienvenue);
        accueil.add(Box.createVerticalStrut(8));
        accueil.add(description);
        accueil.add(Box.createVerticalStrut(30));

        // Cartes statistiques

        JPanel cards = new JPanel(
                new GridLayout(1, 3, 18, 0)
        );

        cards.setBackground(BACKGROUND);

        cards.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 125)
        );

        cards.setAlignmentX(Component.LEFT_ALIGNMENT);

        cards.add(
                creerCarte(
                        "Patients",
                        "—",
                        "Nombre de patients"
                )
        );

        cards.add(
                creerCarte(
                        "Rendez-vous",
                        "—",
                        "Activité du cabinet"
                )
        );

        cards.add(
                creerCarte(
                        "Consultations",
                        "—",
                        "Suivi des consultations"
                )
        );

        accueil.add(cards);
        accueil.add(Box.createVerticalStrut(28));

        // Espace de travail

        JPanel infoPanel = new JPanel(new BorderLayout());

        infoPanel.setBackground(WHITE);

        infoPanel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                new Color(230, 235, 232)
                        ),
                        new EmptyBorder(22, 22, 22, 22)
                )
        );

        infoPanel.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 180)
        );

        infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel infoTitle = new JLabel("Espace de travail");

        infoTitle.setFont(
                new Font("SansSerif", Font.BOLD, 17)
        );

        infoTitle.setForeground(GREEN_DARK);

        JLabel infoText = new JLabel(
                "<html>Bienvenue dans DentaGest.<br><br>"
                        + "Sélectionnez une fonctionnalité dans le menu "
                        + "latéral pour commencer votre travail.</html>"
        );

        infoText.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        infoText.setForeground(MUTED);

        JPanel infoContent = new JPanel();

        infoContent.setBackground(WHITE);

        infoContent.setLayout(
                new BoxLayout(infoContent, BoxLayout.Y_AXIS)
        );

        infoContent.add(infoTitle);
        infoContent.add(Box.createVerticalStrut(15));
        infoContent.add(infoText);

        infoPanel.add(infoContent, BorderLayout.CENTER);

        accueil.add(infoPanel);

        add(accueil, BorderLayout.NORTH);
    }

    private JPanel creerCarte(
            String titre,
            String valeur,
            String description) {

        JPanel card = new JPanel();

        card.setLayout(
                new BoxLayout(card, BoxLayout.Y_AXIS)
        );

        card.setBackground(WHITE);

        card.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                new Color(230, 235, 232)
                        ),
                        new EmptyBorder(18, 20, 18, 20)
                )
        );

        JLabel titleLabel = new JLabel(titre);

        titleLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );

        titleLabel.setForeground(MUTED);

        JLabel valueLabel = new JLabel(valeur);

        valueLabel.setFont(
                new Font("SansSerif", Font.BOLD, 27)
        );

        valueLabel.setForeground(GREEN_DARK);

        JLabel descriptionLabel = new JLabel(description);

        descriptionLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );

        descriptionLabel.setForeground(MUTED);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(descriptionLabel);

        return card;
    }
}
