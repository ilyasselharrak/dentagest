
package com.emsi.dentagest.ui.dashboard.components;

import com.emsi.dentagest.model.Utilisateur;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class NavbarPanel extends JPanel {

        private final Color GREEN_DARK = new Color(18, 61, 53);
        private final Color TEXT = new Color(45, 55, 52);
        private final Color MUTED = new Color(130, 143, 137);
        private final Color GREEN_LIGHT = new Color(220, 239, 231);

        private JLabel pageTitle;
        private JLabel pageIcon;

        public NavbarPanel(Utilisateur utilisateur, Runnable actionSidebar) {

                setLayout(new BorderLayout());
                setBackground(Color.WHITE);
                setBorder(new EmptyBorder(18, 12, 18, 30));
                initialiserInterface(utilisateur, actionSidebar);
        }

        private void initialiserInterface(
                        Utilisateur utilisateur,
                        Runnable actionSidebar) {

                JPanel leftPanel = new JPanel(
                                new FlowLayout(FlowLayout.LEFT, 7, 0));

                leftPanel.setBackground(Color.WHITE);

                JButton menuButton = new JButton(
                                creerIcone(FontAwesomeSolid.BARS, GREEN_DARK, 20));

                menuButton.setBorderPainted(false);
                menuButton.setContentAreaFilled(false);
                menuButton.setFocusPainted(false);
                menuButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
                menuButton.setToolTipText("Afficher / masquer le menu");

                menuButton.addActionListener(e -> actionSidebar.run());

                pageIcon = new JLabel(
                                creerIcone(FontAwesomeSolid.HOME, GREEN_DARK, 21));

                pageTitle = new JLabel("Tableau de bord");
                pageTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
                pageTitle.setForeground(GREEN_DARK);

                leftPanel.add(menuButton);
                leftPanel.add(pageIcon);
                leftPanel.add(pageTitle);

                JPanel rightPanel = new JPanel(
                                new FlowLayout(FlowLayout.RIGHT, 13, 0));

                rightPanel.setBackground(Color.WHITE);

                JPanel profile = new JPanel();
                profile.setBackground(Color.WHITE);
                profile.setLayout(new BoxLayout(profile, BoxLayout.Y_AXIS));

                String prenom = utilisateur.getPrenom() == null
                                ? ""
                                : utilisateur.getPrenom();

                String nom = utilisateur.getNom() == null
                                ? ""
                                : utilisateur.getNom();

                JLabel name = new JLabel(prenom + " " + nom);
                name.setFont(new Font("SansSerif", Font.BOLD, 13));
                name.setForeground(TEXT);

                JLabel role = new JLabel(
                                formaterRole(utilisateur.getRole().toString()));

                role.setFont(new Font("SansSerif", Font.PLAIN, 11));
                role.setForeground(MUTED);

                profile.add(name);
                profile.add(Box.createVerticalStrut(4));
                profile.add(role);

                String initialePrenom = prenom.isBlank()
                                ? ""
                                : prenom.substring(0, 1).toUpperCase();

                String initialeNom = nom.isBlank()
                                ? ""
                                : nom.substring(0, 1).toUpperCase();

                JLabel avatar = new JLabel(initialePrenom + initialeNom);

                avatar.setOpaque(true);
                avatar.setBackground(GREEN_LIGHT);
                avatar.setForeground(GREEN_DARK);
                avatar.setFont(new Font("SansSerif", Font.BOLD, 14));
                avatar.setHorizontalAlignment(SwingConstants.CENTER);
                avatar.setPreferredSize(new Dimension(42, 42));
                avatar.setMinimumSize(new Dimension(42, 42));
                avatar.setMaximumSize(new Dimension(42, 42));

                rightPanel.add(profile);
                rightPanel.add(avatar);

                add(leftPanel, BorderLayout.WEST);
                add(rightPanel, BorderLayout.EAST);
        }

        public void changerTitre(String titre) {

                pageTitle.setText(titre);

                FontAwesomeSolid icone;

                switch (titre) {

                        case "Accueil":
                        case "Tableau de bord":
                                icone = FontAwesomeSolid.HOME;
                                break;

                        case "Utilisateurs":
                                icone = FontAwesomeSolid.USERS;
                                break;

                        case "Dentistes":
                                icone = FontAwesomeSolid.USER_MD;
                                break;

                        case "Patients":
                                icone = FontAwesomeSolid.USER_INJURED;
                                break;

                        case "Rendez-vous":
                                icone = FontAwesomeSolid.CALENDAR_ALT;
                                break;

                        case "Consultations":
                                icone = FontAwesomeSolid.NOTES_MEDICAL;
                                break;

                        case "Facturation":
                                icone = FontAwesomeSolid.FILE_INVOICE_DOLLAR;
                                break;

                        case "Documents":
                                icone = FontAwesomeSolid.FILE_MEDICAL;
                                break;

                        case "Dossiers médicaux":
                                icone = FontAwesomeSolid.FOLDER_OPEN;
                                break;

                        default:
                                icone = FontAwesomeSolid.HOME;
                                break;
                }

                pageIcon.setIcon(creerIcone(icone, GREEN_DARK, 21));
        }

        private Icon creerIcone(
                        FontAwesomeSolid icone,
                        Color couleur,
                        int taille) {

                FontIcon icon = FontIcon.of(icone, taille);
                icon.setIconColor(couleur);

                return icon;
        }

        private String formaterRole(String role) {

                switch (role) {

                        case "ADMINISTRATEUR":
                                return "Administrateur";

                        case "DENTISTE":
                                return "Dentiste";

                        case "SECRETAIRE":
                                return "Secrétaire";

                        default:
                                return role;
                }
        }
}
