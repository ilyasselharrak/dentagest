
package com.emsi.dentagest.ui.dashboard.components;

import com.emsi.dentagest.model.Role;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

public class SidebarPanel extends JPanel {

    private final Color GREEN_DARK = new Color(18, 61, 53);
    private final Color GREEN = new Color(35, 132, 105);
    private final Color TEXT = new Color(226, 238, 232);
    private final Color MUTED = new Color(164, 190, 180);

    private final Consumer<String> navigation;
    private final Runnable actionDeconnexion;

    private JButton menuActif;

    public SidebarPanel(
            Role role,
            Consumer<String> navigation,
            Runnable actionDeconnexion) {

        this.navigation = navigation;
        this.actionDeconnexion = actionDeconnexion;

        initialiserInterface(role);
    }

    private void initialiserInterface(Role role) {

        setPreferredSize(new Dimension(245, 0));
        setBackground(GREEN_DARK);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(28, 18, 22, 18));

        creerLogo();

        ajouterEspace(42);
        creerTitreMenu();
        ajouterEspace(14);

        ajouterMenu(FontAwesomeSolid.HOME, "Accueil");

        switch (role) {

            case ADMINISTRATEUR:

                ajouterMenu(FontAwesomeSolid.USERS, "Utilisateurs");
                ajouterMenu(FontAwesomeSolid.USER_MD, "Dentistes");
                ajouterMenu(FontAwesomeSolid.USER_INJURED, "Patients");
                ajouterMenu(FontAwesomeSolid.CALENDAR_ALT, "Rendez-vous");
                ajouterMenu(FontAwesomeSolid.NOTES_MEDICAL, "Consultations");
                ajouterMenu(FontAwesomeSolid.FILE_INVOICE_DOLLAR, "Facturation");

                break;

            case DENTISTE:

                ajouterMenu(FontAwesomeSolid.USER_INJURED, "Patients");
                ajouterMenu(FontAwesomeSolid.CALENDAR_ALT, "Rendez-vous");
                ajouterMenu(FontAwesomeSolid.NOTES_MEDICAL, "Consultations");
                ajouterMenu(FontAwesomeSolid.FOLDER_OPEN, "Dossiers médicaux");

                break;

            case SECRETAIRE:

                ajouterMenu(FontAwesomeSolid.USER_INJURED, "Patients");
                ajouterMenu(FontAwesomeSolid.CALENDAR_ALT, "Rendez-vous");
                ajouterMenu(FontAwesomeSolid.FILE_MEDICAL, "Documents");
                ajouterMenu(FontAwesomeSolid.FILE_INVOICE_DOLLAR, "Facturation");

                break;
        }

        add(Box.createVerticalGlue());

        JSeparator separator = new JSeparator();
        separator.setForeground(new Color(65, 100, 89));
        separator.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 1)
        );

        add(separator);
        ajouterEspace(18);

        JButton deconnexionButton = creerBouton(
                FontAwesomeSolid.SIGN_OUT_ALT,
                "Déconnexion"
        );

        deconnexionButton.addActionListener(e ->
                actionDeconnexion.run()
        );

        add(deconnexionButton);
    }

    private void creerLogo() {

        JLabel logo = new JLabel(
                "DentaGest",
                creerIcone(FontAwesomeSolid.TOOTH, Color.WHITE, 25),
                SwingConstants.LEFT
        );

        logo.setFont(
                new Font("SansSerif", Font.BOLD, 25)
        );

        logo.setForeground(Color.WHITE);
        logo.setIconTextGap(10);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "GESTION CABINET DENTAIRE"
        );

        subtitle.setFont(
                new Font("SansSerif", Font.PLAIN, 9)
        );

        subtitle.setForeground(
                new Color(174, 201, 190)
        );

        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(logo);
        add(Box.createVerticalStrut(7));
        add(subtitle);
    }

    private void creerTitreMenu() {

        JLabel menuLabel = new JLabel("NAVIGATION");

        menuLabel.setForeground(MUTED);
        menuLabel.setFont(
                new Font("SansSerif", Font.BOLD, 10)
        );

        menuLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(menuLabel);
    }

    private JButton creerBouton(
            FontAwesomeSolid icone,
            String texte) {

        JButton button = new JButton(
                texte,
                creerIcone(icone, TEXT, 17)
        );

        button.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        button.setForeground(TEXT);
        button.setBackground(GREEN_DARK);

        button.setHorizontalAlignment(
                SwingConstants.LEFT
        );

        button.setIconTextGap(16);

        button.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 46)
        );

        button.setPreferredSize(
                new Dimension(205, 46)
        );

        button.setBorder(
                new EmptyBorder(0, 14, 0, 10)
        );

        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);

        button.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );

        button.setAlignmentX(Component.LEFT_ALIGNMENT);

        button.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {

                if (button != menuActif) {
                    button.setBackground(GREEN);
                    button.setOpaque(true);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {

                if (button != menuActif) {
                    button.setOpaque(false);
                }
            }
        });

        return button;
    }

    private void ajouterMenu(
            FontAwesomeSolid icone,
            String texte) {

        JButton button = creerBouton(icone, texte);

        button.addActionListener(e -> {

            if (menuActif != null) {
                menuActif.setOpaque(false);
                menuActif.setIcon(
                        recolorerIcone(menuActif, TEXT)
                );
                menuActif.repaint();
            }

            menuActif = button;

            button.setBackground(GREEN);
            button.setOpaque(true);
            button.setIcon(recolorerIcone(button, Color.WHITE));

            navigation.accept(texte);
        });

        add(button);
        add(Box.createVerticalStrut(5));

        if (texte.equals("Accueil")) {

            menuActif = button;

            button.setBackground(GREEN);
            button.setOpaque(true);
            button.setIcon(recolorerIcone(button, Color.WHITE));
        }
    }

    private Icon creerIcone(
            FontAwesomeSolid icone,
            Color couleur,
            int taille) {

        FontIcon icon = FontIcon.of(icone, taille);
        icon.setIconColor(couleur);

        return icon;
    }

    private Icon recolorerIcone(
            JButton bouton,
            Color couleur) {

        if (bouton.getIcon() instanceof FontIcon) {
            FontIcon ancienne = (FontIcon) bouton.getIcon();
            FontIcon nouvelle = FontIcon.of(
                    ancienne.getIkon(),
                    17
            );
            nouvelle.setIconColor(couleur);
            return nouvelle;
        }

        return bouton.getIcon();
    }

    private void ajouterEspace(int hauteur) {
        add(Box.createVerticalStrut(hauteur));
    }
}
