package com.emsi.dentagest.ui.utilisateur;

import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.UtilisateurService;
import com.emsi.dentagest.util.SessionUtilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class UtilisateursPanel extends JPanel {

    private final UtilisateurService utilisateurService = new UtilisateurService();

    private JTable tableau;
    private DefaultTableModel modele;
    private TableRowSorter<DefaultTableModel> trieur;

    private ChampRecherche rechercheField;
    private JComboBox<String> roleComboBox;
    private JLabel compteurLabel;

    private BoutonModerne modifierButton;
    private BoutonModerne statutButton;
    private BoutonModerne supprimerButton;

    private static final int COL_ID = 0;
    private static final int COL_NOM = 1;
    private static final int COL_PRENOM = 2;
    private static final int COL_LOGIN = 3;
    private static final int COL_ROLE = 4;
    private static final int COL_STATUT = 5;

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
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);

        JPanel titrePanel = new JPanel();
        titrePanel.setLayout(new BoxLayout(titrePanel, BoxLayout.Y_AXIS));
        titrePanel.setOpaque(false);

        JLabel titre = new JLabel("Gestion des utilisateurs");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 26));
        titre.setForeground(VERT_FONCE);
        titre.setAlignmentX(LEFT_ALIGNMENT);

        JLabel description = new JLabel("Gérez les comptes, les rôles et les accès.");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        description.setForeground(TEXTE_CLAIR);
        description.setAlignmentX(LEFT_ALIGNMENT);

        titrePanel.add(titre);
        titrePanel.add(Box.createVerticalStrut(4));
        titrePanel.add(description);

        BoutonModerne ajouterButton = new BoutonModerne(
                "+  Ajouter un utilisateur",
                VERT,
                Color.WHITE);

        ajouterButton.addActionListener(e -> ajouterUtilisateur());

        JPanel droite = new JPanel(new GridBagLayout());
        droite.setOpaque(false);
        droite.add(ajouterButton);

        panel.add(titrePanel, BorderLayout.WEST);
        panel.add(droite, BorderLayout.EAST);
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
            public void insertUpdate(DocumentEvent e) {
                appliquerFiltres();
            }

            public void removeUpdate(DocumentEvent e) {
                appliquerFiltres();
            }

            public void changedUpdate(DocumentEvent e) {
                appliquerFiltres();
            }
        });

        roleComboBox = new JComboBox<>(new String[] {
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

    private JComponent creerTableau() {
        String[] colonnes = { "ID", "Nom", "Prénom", "Login", "Rôle", "Statut" };

        modele = new DefaultTableModel(colonnes, 0) {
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
        tableau.getColumnModel().getColumn(COL_ROLE).setCellRenderer(new BadgeRenderer());
        tableau.getColumnModel().getColumn(COL_STATUT).setCellRenderer(new BadgeRenderer());

        tableau.getTableHeader().setDefaultRenderer(new EnteteRenderer());
        tableau.getTableHeader().setPreferredSize(new Dimension(0, 44));
        tableau.getTableHeader().setReorderingAllowed(false);

        tableau.getColumnModel().getColumn(COL_NOM).setPreferredWidth(150);
        tableau.getColumnModel().getColumn(COL_PRENOM).setPreferredWidth(150);
        tableau.getColumnModel().getColumn(COL_LOGIN).setPreferredWidth(160);
        tableau.getColumnModel().getColumn(COL_ROLE).setPreferredWidth(170);
        tableau.getColumnModel().getColumn(COL_STATUT).setPreferredWidth(110);

        tableau.removeColumn(tableau.getColumnModel().getColumn(COL_ID));

        trieur = new TableRowSorter<>(modele);
        tableau.setRowSorter(trieur);

        JScrollPane scrollPane = new JScrollPane(tableau);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDURE));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private JPanel creerBarreActions() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        boutons.setOpaque(false);

        modifierButton = new BoutonModerne("Modifier", new Color(49, 103, 151), Color.WHITE);
        statutButton = new BoutonModerne("Activer / Désactiver", new Color(190, 135, 40), Color.WHITE);
        supprimerButton = new BoutonModerne("Supprimer", new Color(190, 70, 70), Color.WHITE);
        BoutonModerne actualiserButton = new BoutonModerne("Actualiser", new Color(232, 238, 235), VERT_FONCE);

        modifierButton.addActionListener(e -> modifierUtilisateur());
        statutButton.addActionListener(e -> changerStatutUtilisateur());
        supprimerButton.addActionListener(e -> supprimerUtilisateur());
        actualiserButton.addActionListener(e -> chargerUtilisateurs());

        boutons.add(modifierButton);
        boutons.add(statutButton);
        boutons.add(supprimerButton);
        boutons.add(actualiserButton);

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

        compteurLabel = new JLabel(" ");
        compteurLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        compteurLabel.setForeground(TEXTE_CLAIR);

        panel.add(boutons, BorderLayout.WEST);
        panel.add(compteurLabel, BorderLayout.EAST);
        return panel;
    }

    private void appliquerFiltres() {
        if (trieur == null) {
            return;
        }

        String recherche = rechercheField.getText().trim().toLowerCase();
        String roleSelectionne = (String) roleComboBox.getSelectedItem();

        trieur.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                String nom = entry.getStringValue(COL_NOM).toLowerCase();
                String prenom = entry.getStringValue(COL_PRENOM).toLowerCase();
                String login = entry.getStringValue(COL_LOGIN).toLowerCase();
                String role = entry.getStringValue(COL_ROLE);

                boolean correspondRecherche = nom.contains(recherche)
                        || prenom.contains(recherche)
                        || login.contains(recherche);

                boolean correspondRole = TOUS_LES_ROLES.equals(roleSelectionne)
                        || role.equals(roleSelectionne);

                return correspondRecherche && correspondRole;
            }
        });

        mettreAJourCompteur();
    }

    private void mettreAJourCompteur() {
        if (compteurLabel == null || trieur == null) {
            return;
        }
        int n = trieur.getViewRowCount();
        compteurLabel.setText(n + (n > 1 ? " utilisateurs" : " utilisateur"));
    }

    public void chargerUtilisateurs() {
        try {
            modele.setRowCount(0);

            List<Utilisateur> utilisateurs = utilisateurService.obtenirTous();

            for (Utilisateur utilisateur : utilisateurs) {
                modele.addRow(new Object[] {
                        utilisateur.getId(),
                        utilisateur.getNom(),
                        utilisateur.getPrenom(),
                        utilisateur.getLogin(),
                        utilisateur.getRole().name(),
                        utilisateur.isActif() ? "Actif" : "Inactif"
                });
            }

            appliquerFiltres();
            mettreAJourCompteur();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Impossible de charger les utilisateurs.",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private Utilisateur obtenirUtilisateurSelectionne() {
        int ligne = tableau.getSelectedRow();

        if (ligne == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Veuillez sélectionner un utilisateur.",
                    "Aucune sélection",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }

        int ligneModele = tableau.convertRowIndexToModel(ligne);
        int id = (int) modele.getValueAt(ligneModele, COL_ID);

        return utilisateurService.obtenirParId(id).orElse(null);
    }

    private void modifierUtilisateur() {

        Utilisateur utilisateur = obtenirUtilisateurSelectionne();

        if (utilisateur == null) {
            return;
        }

        UtilisateurFormDialog dialog = new UtilisateurFormDialog(
                SwingUtilities.getWindowAncestor(this),
                "Modifier un utilisateur",
                utilisateur);

        dialog.setVisible(true);

        if (!dialog.estValide()) {
            return;
        }

        try {

            utilisateurService.modifier(dialog.getUtilisateur(), dialog.getMotDePasse());

            chargerUtilisateurs();

            JOptionPane.showMessageDialog(
                    this,
                    "Utilisateur modifié avec succès.",
                    "Succès",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            afficherErreur(e);
        }
    }

    private void changerStatutUtilisateur() {
        Utilisateur utilisateur = obtenirUtilisateurSelectionne();
        if (utilisateur == null) {
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                utilisateur.isActif()
                        ? "Voulez-vous désactiver cet utilisateur ?"
                        : "Voulez-vous activer cet utilisateur ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (utilisateur.isActif()) {
                Utilisateur utilisateurConnecte = SessionUtilisateur.getUtilisateurConnecte();
                if (utilisateurConnecte != null && utilisateur.getId() == utilisateurConnecte.getId()) {

                    JOptionPane.showMessageDialog(
                            this,
                            "Vous ne pouvez pas desactiver votre propre compte.",
                            "Action interdite",
                            JOptionPane.WARNING_MESSAGE);

                    return;
                }
                utilisateurService.desactiver(utilisateur.getId());
            } else {

                utilisateurService.activer(utilisateur.getId());
            }

            chargerUtilisateurs();

            JOptionPane.showMessageDialog(
                    this,
                    "Statut modifié avec succès.",
                    "Succès",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            afficherErreur(e);
        }
    }

    private void supprimerUtilisateur() {
        Utilisateur utilisateur = obtenirUtilisateurSelectionne();
        if (utilisateur == null) {
            return;
        }
        Utilisateur utilisateurConnecte = SessionUtilisateur.getUtilisateurConnecte();
        if (utilisateurConnecte != null && utilisateur.getId() == utilisateurConnecte.getId()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Vous ne pouvez pas supprimer votre propre compte.",
                    "Action interdite",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous vraiment supprimer "
                        + utilisateur.getPrenom() + " "
                        + utilisateur.getNom() + " ?",
                "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            utilisateurService.supprimer(utilisateur.getId());
            chargerUtilisateurs();

            JOptionPane.showMessageDialog(
                    this,
                    "Utilisateur supprimé avec succès.",
                    "Succès",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            afficherErreur(e);
        }
    }

    private void afficherErreur(Exception e) {
        JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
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
        private final Color texte;
        private boolean survol = false;

        BoutonModerne(String label, Color base, Color texte) {
            super(label);
            this.base = base;
            this.texte = texte;

            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(11, 18, 11, 18));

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
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Color fond = base;
            Color fg = texte;

            if (!isEnabled()) {
                fond = melanger(base, Color.WHITE, 0.65f);
                fg = melanger(texte, Color.WHITE, 0.35f);
            } else if (survol) {
                fond = melanger(base, Color.BLACK, 0.12f);
            }

            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

            g2.setFont(getFont());
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), x, y);
            g2.dispose();
        }

        @Override
        public Cursor getCursor() {
            return isEnabled() ? super.getCursor() : Cursor.getDefaultCursor();
        }

        private static Color melanger(Color a, Color b, float ratio) {
            int r = (int) (a.getRed() * (1 - ratio) + b.getRed() * ratio);
            int gr = (int) (a.getGreen() * (1 - ratio) + b.getGreen() * ratio);
            int bl = (int) (a.getBlue() * (1 - ratio) + b.getBlue() * ratio);
            return new Color(r, gr, bl);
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
                    new EmptyBorder(6, 12, 6, 12)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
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
                boolean isSelected, boolean hasFocus, int row, int column) {

            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            return this;
        }
    }

    private static class EnteteRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {

            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(VERT_FONCE);
            setBackground(new Color(243, 247, 245));
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDURE),
                    new EmptyBorder(0, 14, 0, 14)));
            return this;
        }
    }

    private static class BadgeRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {

            String texte = value == null ? "" : value.toString();

            JPanel cellule = new JPanel(new GridBagLayout());
            cellule.setBackground(isSelected ? SELECTION : Color.WHITE);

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
            this.fond = couleurs[0];

            setForeground(couleurs[1]);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 12, 4, 12));
            setOpaque(false);
        }

        private static Color[] couleursPour(String texte) {
            switch (texte) {
                case "ADMINISTRATEUR":
                    return new Color[] { new Color(237, 231, 250), new Color(97, 62, 160) };
                case "DENTISTE":
                    return new Color[] { new Color(225, 238, 250), new Color(35, 95, 160) };
                case "SECRETAIRE":
                    return new Color[] { new Color(252, 241, 220), new Color(160, 105, 20) };
                case "Actif":
                    return new Color[] { new Color(220, 243, 232), new Color(18, 120, 80) };
                case "Inactif":
                    return new Color[] { new Color(250, 228, 228), new Color(170, 55, 55) };
                default:
                    return new Color[] { new Color(236, 240, 238), new Color(90, 100, 96) };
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

    private void ajouterUtilisateur() {

        UtilisateurFormDialog dialog = new UtilisateurFormDialog(
                SwingUtilities.getWindowAncestor(this),
                "Ajouter un utilisateur",
                null);

        dialog.setVisible(true);

        if (!dialog.estValide()) {
            return;
        }

        try {
            utilisateurService.ajouter(
                    dialog.getUtilisateur(),
                    dialog.getMotDePasse());

            chargerUtilisateurs();

            JOptionPane.showMessageDialog(
                    this,
                    "Utilisateur ajouté avec succès.",
                    "Succès",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

}