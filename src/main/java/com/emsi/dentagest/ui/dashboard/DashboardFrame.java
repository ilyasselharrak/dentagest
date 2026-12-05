
package com.emsi.dentagest.ui.dashboard;

import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.ui.auth.LoginFrame;
import com.emsi.dentagest.util.SessionUtilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class DashboardFrame extends JFrame {

    private final Color GREEN_DARK = new Color(18, 61, 53);
    private final Color GREEN = new Color(35, 132, 105);
    private final Color BACKGROUND = new Color(246, 248, 247);
    private final Color WHITE = Color.WHITE;
    private final Color TEXT = new Color(45, 55, 52);
    private final Color MUTED = new Color(130, 143, 137);

    private final Utilisateur utilisateur;

    private JPanel contentPanel;
    private JLabel pageTitle;

    public DashboardFrame() {

        utilisateur = SessionUtilisateur.getUtilisateurConnecte();

        if (utilisateur == null) {
            SwingUtilities.invokeLater(() -> {
                LoginFrame login = new LoginFrame();
                login.setVisible(true);
            });
            return;
        }

        initialiserFenetre();
        construireInterface();
    }

    private void initialiserFenetre() {

        setTitle("DentaGest | Gestion du cabinet dentaire");
        setSize(1250, 780);
        setMinimumSize(new Dimension(1050, 650));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    private void construireInterface() {

        setLayout(new BorderLayout());

        add(creerSidebar(), BorderLayout.WEST);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BACKGROUND);

        mainPanel.add(creerNavbar(), BorderLayout.NORTH);

        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(28, 30, 28, 30));

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        afficherAccueil();
    }

    private JPanel creerSidebar() {

        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(GREEN_DARK);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(28, 18, 22, 18));

        JLabel logo = new JLabel("✚  DentaGest");
        logo.setFont(new Font("SansSerif", Font.BOLD, 25));
        logo.setForeground(WHITE);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("GESTION CABINET DENTAIRE");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 9));
        subtitle.setForeground(new Color(174, 201, 190));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(logo);
        sidebar.add(Box.createVerticalStrut(7));
        sidebar.add(subtitle);
        sidebar.add(Box.createVerticalStrut(42));

        JLabel menuLabel = new JLabel("NAVIGATION");
        menuLabel.setForeground(new Color(164, 190, 180));
        menuLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        menuLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(menuLabel);
        sidebar.add(Box.createVerticalStrut(14));

        ajouterMenu(sidebar, "⌂", "Accueil");

        switch (utilisateur.getRole()) {

            case ADMINISTRATEUR:
                ajouterMenu(sidebar, "♙", "Utilisateurs");
                ajouterMenu(sidebar, "♧", "Patients");
                ajouterMenu(sidebar, "▦", "Rendez-vous");
                ajouterMenu(sidebar, "✚", "Consultations");
                ajouterMenu(sidebar, "€", "Facturation");
                break;

            case DENTISTE:
                ajouterMenu(sidebar, "♧", "Patients");
                ajouterMenu(sidebar, "▦", "Rendez-vous");
                ajouterMenu(sidebar, "✚", "Consultations");
                ajouterMenu(sidebar, "▤", "Dossiers médicaux");
                break;

            case SECRETAIRE:
                ajouterMenu(sidebar, "♧", "Patients");
                ajouterMenu(sidebar, "▦", "Rendez-vous");
                ajouterMenu(sidebar, "€", "Facturation");
                break;
        }

        sidebar.add(Box.createVerticalGlue());

        JSeparator separator = new JSeparator();
        separator.setForeground(new Color(65, 100, 89));
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        sidebar.add(separator);
        sidebar.add(Box.createVerticalStrut(18));

        ajouterMenu(sidebar, "↪", "Déconnexion");

        return sidebar;
    }

    private void ajouterMenu(JPanel sidebar, String icon, String texte) {

        JButton button = new JButton(icon + "    " + texte);

        button.setFont(new Font("SansSerif", Font.PLAIN, 14));
        button.setForeground(new Color(226, 238, 232));
        button.setBackground(GREEN_DARK);
        button.setHorizontalAlignment(SwingConstants.LEFT);

        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        button.setPreferredSize(new Dimension(205, 46));

        button.setBorder(new EmptyBorder(0, 14, 0, 10));
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addActionListener(e -> {

            if (texte.equals("Déconnexion")) {
                deconnecter();
            } else {
                afficherSection(texte);
            }
        });

        button.addMouseListener(new java.awt.event.MouseAdapter() {

            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(GREEN);
                button.setOpaque(true);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setOpaque(false);
            }
        });

        button.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(5));
    }


    private JPanel creerNavbar() {

        JPanel navbar = new JPanel(new BorderLayout());
        navbar.setBackground(WHITE);
        navbar.setBorder(new EmptyBorder(18, 30, 18, 30));

        pageTitle = new JLabel("Tableau de bord");
        pageTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        pageTitle.setForeground(GREEN_DARK);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        rightPanel.setBackground(WHITE);

        JLabel notification = new JLabel("♧");
        notification.setFont(new Font("SansSerif", Font.PLAIN, 23));
        notification.setForeground(GREEN);

        JPanel profile = new JPanel();
        profile.setBackground(WHITE);
        profile.setLayout(new BoxLayout(profile, BoxLayout.Y_AXIS));

        JLabel name = new JLabel(
                utilisateur.getPrenom() + " " + utilisateur.getNom()
        );
        name.setFont(new Font("SansSerif", Font.BOLD, 13));
        name.setForeground(TEXT);

        JLabel role = new JLabel(utilisateur.getRole().toString());
        role.setFont(new Font("SansSerif", Font.PLAIN, 11));
        role.setForeground(MUTED);

        profile.add(name);
        profile.add(Box.createVerticalStrut(4));
        profile.add(role);

        JLabel avatar = new JLabel(
                utilisateur.getPrenom().substring(0, 1).toUpperCase()
        );

        avatar.setOpaque(true);
        avatar.setBackground(new Color(220, 239, 231));
        avatar.setForeground(GREEN_DARK);
        avatar.setFont(new Font("SansSerif", Font.BOLD, 17));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(40, 40));

        rightPanel.add(notification);
        rightPanel.add(profile);
        rightPanel.add(avatar);

        navbar.add(pageTitle, BorderLayout.WEST);
        navbar.add(rightPanel, BorderLayout.EAST);

        return navbar;
    }


    private void afficherAccueil() {

        contentPanel.removeAll();

        JPanel accueil = new JPanel();
        accueil.setBackground(BACKGROUND);
        accueil.setLayout(new BoxLayout(accueil, BoxLayout.Y_AXIS));

        JLabel bienvenue = new JLabel(
                "Bonjour " + utilisateur.getPrenom() + " 👋"
        );
        bienvenue.setFont(new Font("SansSerif", Font.BOLD, 26));
        bienvenue.setForeground(GREEN_DARK);
        bienvenue.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(
                "Voici un aperçu de votre espace de travail."
        );
        description.setFont(new Font("SansSerif", Font.PLAIN, 14));
        description.setForeground(MUTED);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        accueil.add(bienvenue);
        accueil.add(Box.createVerticalStrut(8));
        accueil.add(description);
        accueil.add(Box.createVerticalStrut(30));

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
        cards.setBackground(BACKGROUND);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);

        cards.add(creerCarte("Patients", "—", "Nombre de patients"));
        cards.add(creerCarte("Rendez-vous", "—", "Activité du cabinet"));
        cards.add(creerCarte("Consultations", "—", "Suivi des consultations"));

        accueil.add(cards);
        accueil.add(Box.createVerticalStrut(28));

        JPanel infoPanel = new JPanel(new BorderLayout());
        infoPanel.setBackground(WHITE);
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 235, 232)),
                new EmptyBorder(22, 22, 22, 22)
        ));
        infoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel infoTitle = new JLabel("Espace de travail");
        infoTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        infoTitle.setForeground(GREEN_DARK);

        JLabel infoText = new JLabel(
                "<html>Bienvenue dans DentaGest.<br><br>"
                + "Sélectionnez une fonctionnalité dans le menu "
                + "latéral pour commencer votre travail.</html>"
        );
        infoText.setFont(new Font("SansSerif", Font.PLAIN, 14));
        infoText.setForeground(MUTED);

        JPanel infoContent = new JPanel();
        infoContent.setBackground(WHITE);
        infoContent.setLayout(new BoxLayout(infoContent, BoxLayout.Y_AXIS));

        infoContent.add(infoTitle);
        infoContent.add(Box.createVerticalStrut(15));
        infoContent.add(infoText);

        infoPanel.add(infoContent, BorderLayout.CENTER);

        accueil.add(infoPanel);

        contentPanel.add(accueil, BorderLayout.NORTH);

        pageTitle.setText("Tableau de bord");

        rafraichirContenu();
    }


    private JPanel creerCarte(String titre, String valeur, String description) {

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 235, 232)),
                new EmptyBorder(18, 20, 18, 20)
        ));

        JLabel titleLabel = new JLabel(titre);
        titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        titleLabel.setForeground(MUTED);

        JLabel valueLabel = new JLabel(valeur);
        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 27));
        valueLabel.setForeground(GREEN_DARK);

        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        descriptionLabel.setForeground(MUTED);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(descriptionLabel);

        return card;
    }


    private void afficherSection(String section) {

        if (section.equals("Accueil")) {
            afficherAccueil();
            return;
        }

        contentPanel.removeAll();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BACKGROUND);

        JPanel messageCard = new JPanel();
        messageCard.setBackground(WHITE);
        messageCard.setLayout(new BoxLayout(messageCard, BoxLayout.Y_AXIS));
        messageCard.setBorder(new EmptyBorder(35, 50, 35, 50));

        JLabel title = new JLabel(section);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(GREEN_DARK);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel message = new JLabel("Ce module sera développé prochainement.");
        message.setFont(new Font("SansSerif", Font.PLAIN, 14));
        message.setForeground(MUTED);
        message.setAlignmentX(Component.CENTER_ALIGNMENT);

        messageCard.add(title);
        messageCard.add(Box.createVerticalStrut(15));
        messageCard.add(message);

        panel.add(messageCard);

        contentPanel.add(panel, BorderLayout.CENTER);

        pageTitle.setText(section);

        rafraichirContenu();
    }

    private void rafraichirContenu() {
        contentPanel.revalidate();
        contentPanel.repaint();
    }


    private void deconnecter() {

        int choix = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous vraiment vous déconnecter ?",
                "Déconnexion",
                JOptionPane.YES_NO_OPTION
        );

        if (choix == JOptionPane.YES_OPTION) {

            SessionUtilisateur.deconnecter();

            dispose();

            SwingUtilities.invokeLater(() -> {
                LoginFrame login = new LoginFrame();
                login.setVisible(true);
            });
        }
    }
}
