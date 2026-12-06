
package com.emsi.dentagest.ui.dashboard.components;

import com.emsi.dentagest.model.Utilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class NavbarPanel extends JPanel {

    private final Color GREEN_DARK = new Color(18, 61, 53);
    private final Color TEXT = new Color(45, 55, 52);
    private final Color MUTED = new Color(130, 143, 137);

    private JLabel pageTitle;

    public NavbarPanel(Utilisateur utilisateur) {

        setLayout(new BorderLayout());

        setBackground(Color.WHITE);

        setBorder(
                new EmptyBorder(18, 30, 18, 30)
        );

        initialiserInterface(utilisateur);
    }

    private void initialiserInterface(Utilisateur utilisateur) {


        pageTitle = new JLabel("Tableau de bord");

        pageTitle.setFont(
                new Font("SansSerif", Font.BOLD, 22)
        );

        pageTitle.setForeground(GREEN_DARK);


        JPanel rightPanel = new JPanel(
                new FlowLayout(
                        FlowLayout.RIGHT,
                        15,
                        0
                )
        );

        rightPanel.setBackground(Color.WHITE);


        JPanel profile = new JPanel();

        profile.setBackground(Color.WHITE);

        profile.setLayout(
                new BoxLayout(profile, BoxLayout.Y_AXIS)
        );

        String nomComplet =
                utilisateur.getPrenom() + " "
                + utilisateur.getNom();

        JLabel name = new JLabel(nomComplet);

        name.setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );

        name.setForeground(TEXT);

        JLabel role = new JLabel(
                utilisateur.getRole().toString()
        );

        role.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );

        role.setForeground(MUTED);

        profile.add(name);
        profile.add(Box.createVerticalStrut(4));
        profile.add(role);


        String prenom = utilisateur.getPrenom();

        String initiale = prenom == null || prenom.isBlank()
                ? "U"
                : prenom.substring(0, 1).toUpperCase();

        JLabel avatar = new JLabel(initiale);

        avatar.setOpaque(true);

        avatar.setBackground(
                new Color(220, 239, 231)
        );

        avatar.setForeground(GREEN_DARK);

        avatar.setFont(
                new Font("SansSerif", Font.BOLD, 17)
        );

        avatar.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        avatar.setPreferredSize(
                new Dimension(40, 40)
        );

        rightPanel.add(profile);
        rightPanel.add(avatar);

        add(pageTitle, BorderLayout.WEST);
        add(rightPanel, BorderLayout.EAST);
    }


    public void changerTitre(String titre) {

        pageTitle.setText(titre);
    }
}
