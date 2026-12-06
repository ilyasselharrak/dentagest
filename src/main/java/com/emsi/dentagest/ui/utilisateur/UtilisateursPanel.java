
package com.emsi.dentagest.ui.utilisateur;

import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.UtilisateurService;
import com.emsi.dentagest.util.SessionUtilisateur;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class UtilisateursPanel extends JPanel {

    private final UtilisateurService service = new UtilisateurService();

    private JTable tableau;
    private DefaultTableModel modele;
    private TableRowSorter<DefaultTableModel> trieur;

    private ChampRecherche rechercheField;
    private JComboBox<String> roleComboBox;
    private JLabel compteurLabel;

    private BoutonModerne modifierButton, statutButton, supprimerButton;

    private static final int ID = 0, NOM = 1, PRENOM = 2, LOGIN = 3, ROLE = 4, STATUT = 5;

    private static final Color VERT_FONCE = new Color(13, 75, 62);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color FOND = new Color(244, 247, 246);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color TEXTE_CLAIR = new Color(120, 135, 130);
    private static final Color BORDURE = new Color(226, 233, 230);
    private static final Color SELECTION = new Color(224, 242, 235);

    private static final String TOUS_LES_ROLES = "Tous les rôles";

    public UtilisateursPanel() {
        setLayout(new BorderLayout(0, 22));
        setBackground(FOND);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        add(creerEntete(), BorderLayout.NORTH);
        add(creerCarteTableau(), BorderLayout.CENTER);
        chargerUtilisateurs();
    }

    private JPanel creerEntete() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel titres = new JPanel();
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        titres.setOpaque(false);

        JLabel titre = label("Gestion des utilisateurs", 26, Font.BOLD, VERT_FONCE);
        JLabel description = label("Gérez les comptes, les rôles et les accès.", 14, Font.PLAIN, TEXTE_CLAIR);

        titres.add(titre);
        titres.add(Box.createVerticalStrut(4));
        titres.add(description);

        BoutonModerne ajouter = bouton(
                "Ajouter un utilisateur", VERT, Color.WHITE,
                FontAwesomeSolid.USER_PLUS, 16
        );
        ajouter.addActionListener(e -> ajouterUtilisateur());

        panel.add(titres, BorderLayout.WEST);
        panel.add(ajouter, BorderLayout.EAST);
        return panel;
    }

    private JPanel creerCarteTableau() {
        CartePanel carte = new CartePanel();
        carte.setLayout(new BorderLayout(0, 16));
        carte.setBorder(new EmptyBorder(20, 20, 14, 20));

        carte.add(creerBarreRecherche(), BorderLayout.NORTH);
        carte.add(creerTableau(), BorderLayout.CENTER);
        carte.add(creerBarreActions(), BorderLayout.SOUTH);

        return carte;
    }

    private JPanel creerBarreRecherche() {
        JPanel panel = new JPanel(new BorderLayout(14, 0));
        panel.setOpaque(false);

        rechercheField = new ChampRecherche("Rechercher par nom, prénom ou login…");
        rechercheField.setPreferredSize(new Dimension(320, 40));
        rechercheField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { appliquerFiltres(); }
            public void removeUpdate(DocumentEvent e) { appliquerFiltres(); }
            public void changedUpdate(DocumentEvent e) { appliquerFiltres(); }
        });

        roleComboBox = new JComboBox<>(new String[]{
                TOUS_LES_ROLES, "ADMINISTRATEUR", "DENTISTE", "SECRETAIRE"
        });
        roleComboBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        roleComboBox.setBackground(Color.WHITE);
        roleComboBox.setPreferredSize(new Dimension(190, 40));
        roleComboBox.addActionListener(e -> appliquerFiltres());

        panel.add(rechercheField, BorderLayout.WEST);
        panel.add(roleComboBox, BorderLayout.EAST);
        return panel;
    }

    private JScrollPane creerTableau() {
        modele = new DefaultTableModel(
                new String[]{"ID", "Nom", "Prénom", "Login", "Rôle", "Statut"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableau = new JTable(modele);
        tableau.setRowHeight(50);
        tableau.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tableau.setForeground(TEXTE);
        tableau.setBackground(Color.WHITE);
        tableau.setSelectionBackground(SELECTION);
        tableau.setSelectionForeground(TEXTE);
        tableau.setShowVerticalLines(false);
        tableau.setShowHorizontalLines(true);
        tableau.setGridColor(new Color(240, 244, 242));
        tableau.setIntercellSpacing(new Dimension(0, 1));
        tableau.setFillsViewportHeight(true);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setFocusable(false);

        tableau.setDefaultRenderer(Object.class, new TexteRenderer());
        tableau.getColumnModel().getColumn(ROLE).setCellRenderer(new BadgeRenderer());
        tableau.getColumnModel().getColumn(STATUT).setCellRenderer(new BadgeRenderer());

        JTableHeader header = tableau.getTableHeader();
        header.setDefaultRenderer(new EnteteRenderer());
        header.setPreferredSize(new Dimension(0, 44));
        header.setReorderingAllowed(false);

        int[] largeurs = {0, 150, 150, 160, 170, 110};
        for (int i = 1; i < largeurs.length; i++)
            tableau.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);

        tableau.removeColumn(tableau.getColumnModel().getColumn(ID));

        trieur = new TableRowSorter<>(modele);
        tableau.setRowSorter(trieur);

        JScrollPane scroll = new JScrollPane(tableau);
        scroll.setBorder(BorderFactory.createLineBorder(BORDURE));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        return scroll;
    }

    private JPanel creerBarreActions() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        boutons.setOpaque(false);

        modifierButton = bouton("Modifier", new Color(49, 103, 151), Color.WHITE,
                FontAwesomeSolid.EDIT, 15);
        statutButton = bouton("Activer / Désactiver", new Color(190, 135, 40), Color.WHITE,
                FontAwesomeSolid.USER_CHECK, 15);
        supprimerButton = bouton("Supprimer", new Color(190, 70, 70), Color.WHITE,
                FontAwesomeSolid.TRASH_ALT, 15);
        BoutonModerne actualiser = bouton("Actualiser", new Color(232, 238, 235), VERT_FONCE,
                FontAwesomeSolid.SYNC_ALT, 15);

        modifierButton.addActionListener(e -> modifierUtilisateur());
        statutButton.addActionListener(e -> changerStatutUtilisateur());
        supprimerButton.addActionListener(e -> supprimerUtilisateur());
        actualiser.addActionListener(e -> chargerUtilisateurs());

        modifierButton.setEnabled(false);
        statutButton.setEnabled(false);
        supprimerButton.setEnabled(false);

        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selection = tableau.getSelectedRow() != -1;
                modifierButton.setEnabled(selection);
                statutButton.setEnabled(selection);
                supprimerButton.setEnabled(selection);
            }
        });

        boutons.add(modifierButton);
        boutons.add(statutButton);
        boutons.add(supprimerButton);
        boutons.add(actualiser);

        compteurLabel = label("", 12, Font.PLAIN, TEXTE_CLAIR);

        panel.add(boutons, BorderLayout.WEST);
        panel.add(compteurLabel, BorderLayout.EAST);
        return panel;
    }

    private void appliquerFiltres() {
        if (trieur == null) return;

        String recherche = rechercheField.getText().trim().toLowerCase();
        String role = (String) roleComboBox.getSelectedItem();

        trieur.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                boolean texte = e.getStringValue(NOM).toLowerCase().contains(recherche)
                        || e.getStringValue(PRENOM).toLowerCase().contains(recherche)
                        || e.getStringValue(LOGIN).toLowerCase().contains(recherche);

                boolean roleOK = TOUS_LES_ROLES.equals(role)
                        || e.getStringValue(ROLE).equals(role);

                return texte && roleOK;
            }
        });

        mettreAJourCompteur();
    }

    private void mettreAJourCompteur() {
        if (compteurLabel == null || trieur == null) return;

        int n = trieur.getViewRowCount();
        compteurLabel.setText(n + (n > 1 ? " utilisateurs" : " utilisateur"));
    }

    public void chargerUtilisateurs() {
        try {
            modele.setRowCount(0);

            List<Utilisateur> utilisateurs = service.obtenirTous();
            for (Utilisateur u : utilisateurs) {
                modele.addRow(new Object[]{
                        u.getId(), u.getNom(), u.getPrenom(), u.getLogin(),
                        u.getRole().name(), u.isActif() ? "Actif" : "Inactif"
                });
            }

            appliquerFiltres();
            mettreAJourCompteur();

        } catch (Exception e) {
            afficherErreur("Impossible de charger les utilisateurs.", e);
        }
    }

    private Utilisateur obtenirUtilisateurSelectionne() {
        int ligne = tableau.getSelectedRow();

        if (ligne == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez sélectionner un utilisateur.",
                    "Aucune sélection", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        int ligneModele = tableau.convertRowIndexToModel(ligne);
        int id = (int) modele.getValueAt(ligneModele, ID);

        return service.obtenirParId(id).orElse(null);
    }

    private void ajouterUtilisateur() {
        UtilisateurFormDialog dialog = new UtilisateurFormDialog(
                SwingUtilities.getWindowAncestor(this),
                "Ajouter un utilisateur", null
        );
        dialog.setVisible(true);

        if (!dialog.estValide()) return;

        try {
            service.ajouter(dialog.getUtilisateur(), dialog.getMotDePasse());
            chargerUtilisateurs();
            succes("Utilisateur ajouté avec succès.");
        } catch (Exception e) {
            afficherErreur(e.getMessage(), e);
        }
    }

    private void modifierUtilisateur() {
        Utilisateur u = obtenirUtilisateurSelectionne();
        if (u == null) return;

        UtilisateurFormDialog dialog = new UtilisateurFormDialog(
                SwingUtilities.getWindowAncestor(this),
                "Modifier un utilisateur", u
        );
        dialog.setVisible(true);

        if (!dialog.estValide()) return;

        try {
            service.modifier(dialog.getUtilisateur(), dialog.getMotDePasse());
            chargerUtilisateurs();
            succes("Utilisateur modifié avec succès.");
        } catch (Exception e) {
            afficherErreur(e.getMessage(), e);
        }
    }

    private void changerStatutUtilisateur() {
        Utilisateur u = obtenirUtilisateurSelectionne();
        if (u == null) return;

        String message = u.isActif()
                ? "Voulez-vous désactiver cet utilisateur ?"
                : "Voulez-vous activer cet utilisateur ?";

        if (JOptionPane.showConfirmDialog(this, message, "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        try {
            if (u.isActif()) {
                Utilisateur connecte = SessionUtilisateur.getUtilisateurConnecte();

                if (connecte != null && u.getId() == connecte.getId()) {
                    JOptionPane.showMessageDialog(this,
                            "Vous ne pouvez pas désactiver votre propre compte.",
                            "Action interdite", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                service.desactiver(u.getId());
            } else {
                service.activer(u.getId());
            }

            chargerUtilisateurs();
            succes("Statut modifié avec succès.");

        } catch (Exception e) {
            afficherErreur(e.getMessage(), e);
        }
    }

    private void supprimerUtilisateur() {
        Utilisateur u = obtenirUtilisateurSelectionne();
        if (u == null) return;

        Utilisateur connecte = SessionUtilisateur.getUtilisateurConnecte();
        if (connecte != null && u.getId() == connecte.getId()) {
            JOptionPane.showMessageDialog(this,
                    "Vous ne pouvez pas supprimer votre propre compte.",
                    "Action interdite", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String message = "Voulez-vous vraiment supprimer " + u.getPrenom() + " " + u.getNom() + " ?";
        if (JOptionPane.showConfirmDialog(this, message, "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION)
            return;

        try {
            service.supprimer(u.getId());
            chargerUtilisateurs();
            succes("Utilisateur supprimé avec succès.");
        } catch (Exception e) {
            afficherErreur(e.getMessage(), e);
        }
    }


    private static JLabel label(String texte, int taille, int style, Color couleur) {
        JLabel label = new JLabel(texte);
        label.setFont(new Font("Segoe UI", style, taille));
        label.setForeground(couleur);
        return label;
    }

    private static BoutonModerne bouton(String texte, Color fond, Color couleur,
                                        FontAwesomeSolid icone, int taille) {
        BoutonModerne bouton = new BoutonModerne(texte, fond, couleur);
        bouton.setIcon(FontIcon.of(icone, taille, couleur));
        return bouton;
    }

    private void succes(String message) {
        JOptionPane.showMessageDialog(this, message, "Succès", JOptionPane.INFORMATION_MESSAGE);
    }

    private void afficherErreur(String message, Exception e) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
        e.printStackTrace();
    }

    private static class CartePanel extends JPanel {
        CartePanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(BORDURE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class BoutonModerne extends JButton {
        private final Color base;
        private final Color couleurTexte;
        private boolean survol;

        BoutonModerne(String texte, Color base, Color couleurTexte) {
            super(texte);
            this.base = base;
            this.couleurTexte = couleurTexte;

            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(couleurTexte);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(11, 18, 11, 18));
            setIconTextGap(8);
            setHorizontalAlignment(SwingConstants.CENTER);
            setHorizontalTextPosition(SwingConstants.RIGHT);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    survol = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    survol = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fond = base;
            Color texte = couleurTexte;

            if (!isEnabled()) {
                fond = melanger(base, Color.WHITE, 0.65f);
                texte = melanger(couleurTexte, Color.WHITE, 0.35f);
            } else if (survol) {
                fond = melanger(base, Color.BLACK, 0.12f);
            }

            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();

            setForeground(texte);
            super.paintComponent(g);
        }

        @Override
        public Cursor getCursor() {
            return isEnabled() ? super.getCursor() : Cursor.getDefaultCursor();
        }

        private static Color melanger(Color a, Color b, float ratio) {
            int r = (int) (a.getRed() * (1 - ratio) + b.getRed() * ratio);
            int v = (int) (a.getGreen() * (1 - ratio) + b.getGreen() * ratio);
            int b2 = (int) (a.getBlue() * (1 - ratio) + b.getBlue() * ratio);
            return new Color(r, v, b2);
        }
    }

    private static class ChampRecherche extends JTextField {
        private final String placeholder;

        ChampRecherche(String placeholder) {
            this.placeholder = placeholder;
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(TEXTE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(215, 224, 220)),
                    new EmptyBorder(6, 12, 6, 12)
            ));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(150, 162, 158));
                g2.setFont(getFont());

                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();

                g2.drawString(placeholder, in.left, y);
                g2.dispose();
            }
        }
    }

    private static class TexteRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            return this;
        }
    }

    private static class EnteteRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(VERT_FONCE);
            setBackground(new Color(243, 247, 245));
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDURE),
                    new EmptyBorder(0, 14, 0, 14)
            ));
            return this;
        }
    }

    private static class BadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            String texte = value == null ? "" : value.toString();

            JPanel cellule = new JPanel(new GridBagLayout());
            cellule.setBackground(selected ? SELECTION : Color.WHITE);

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.anchor = GridBagConstraints.WEST;
            gbc.weightx = 1;
            gbc.insets = new Insets(0, 14, 0, 0);

            cellule.add(new Badge(texte), gbc);
            return cellule;
        }
    }

    private static class Badge extends JLabel {
        private final Color fond;

        Badge(String texte) {
            super(texte);
            Color[] couleurs = couleursPour(texte);
            fond = couleurs[0];

            setForeground(couleurs[1]);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 12, 4, 12));
            setOpaque(false);
        }

        private static Color[] couleursPour(String texte) {
            switch (texte) {
                case "ADMINISTRATEUR":
                    return new Color[]{new Color(237, 231, 250), new Color(97, 62, 160)};
                case "DENTISTE":
                    return new Color[]{new Color(225, 238, 250), new Color(35, 95, 160)};
                case "SECRETAIRE":
                    return new Color[]{new Color(252, 241, 220), new Color(160, 105, 20)};
                case "Actif":
                    return new Color[]{new Color(220, 243, 232), new Color(18, 120, 80)};
                case "Inactif":
                    return new Color[]{new Color(250, 228, 228), new Color(170, 55, 55)};
                default:
                    return new Color[]{new Color(236, 240, 238), new Color(90, 100, 96)};
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
