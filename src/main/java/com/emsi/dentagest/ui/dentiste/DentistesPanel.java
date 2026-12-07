
package com.emsi.dentagest.ui.dentiste;

import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.UtilisateurService;
import com.emsi.dentagest.ui.utilisateur.UtilisateurFormDialog;
import com.emsi.dentagest.util.SessionUtilisateur;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class DentistesPanel extends JPanel {

    private final UtilisateurService service = new UtilisateurService();
    private final List<Dentiste> dentistes = new ArrayList<>();

    private JTable tableau;
    private DefaultTableModel modele;
    private JTextField recherche;
    private JLabel compteur;

    private TableRowSorter<DefaultTableModel> trieur;

    private JButton detailsButton, modifierButton, supprimerButton;

    private static final Color VERT = new Color(13, 75, 62);
    private static final Color FOND = new Color(244, 247, 246);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color GRIS = new Color(120, 135, 130);
    private static final Color BORDURE = new Color(226, 233, 230);

    public DentistesPanel() {
        setLayout(new BorderLayout(0, 22));
        setBackground(FOND);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        add(creerEntete(), BorderLayout.NORTH);
        add(creerContenu(), BorderLayout.CENTER);

        chargerDentistes();
    }

    private JPanel creerEntete() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel titres = new JPanel();
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        titres.setOpaque(false);

        JLabel titre = new JLabel("Gestion des dentistes");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 26));
        titre.setForeground(VERT);

        JLabel description = new JLabel("Consultez et gérez les informations des dentistes.");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        description.setForeground(GRIS);

        titres.add(titre);
        titres.add(Box.createVerticalStrut(4));
        titres.add(description);

        panel.add(titres, BorderLayout.WEST);
        return panel;
    }

    private JPanel creerContenu() {
        JPanel carte = new JPanel(new BorderLayout(0, 16));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                new EmptyBorder(20, 20, 16, 20)));

        carte.add(creerRecherche(), BorderLayout.NORTH);
        carte.add(creerTableau(), BorderLayout.CENTER);
        carte.add(creerActions(), BorderLayout.SOUTH);

        return carte;
    }

    private JPanel creerRecherche() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        recherche = new ChampRecherche("Rechercher par nom, prénom, login ou spécialité...");
        recherche.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        recherche.setPreferredSize(new Dimension(350, 40));
        recherche.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                new EmptyBorder(5, 12, 5, 12)));

        recherche.setToolTipText("Rechercher par nom, prénom, login ou spécialité");

        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filtrer();
            }

            public void removeUpdate(DocumentEvent e) {
                filtrer();
            }

            public void changedUpdate(DocumentEvent e) {
                filtrer();
            }
        });

        panel.add(recherche, BorderLayout.WEST);
        return panel;
    }

    private JScrollPane creerTableau() {
        modele = new DefaultTableModel(new String[] {
                "ID", "Nom", "Prénom",
                "Spécialité", "N° d'ordre",
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableau = new JTable(modele);

        trieur = new TableRowSorter<>(modele);
        tableau.setRowSorter(trieur);

        tableau.setRowHeight(48);
        tableau.setRowHeight(48);
        tableau.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tableau.setForeground(TEXTE);
        tableau.setBackground(Color.WHITE);
        tableau.setSelectionBackground(new Color(224, 242, 235));
        tableau.setSelectionForeground(TEXTE);
        tableau.setShowVerticalLines(false);
        tableau.setGridColor(new Color(240, 244, 242));
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setFillsViewportHeight(true);

        tableau.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tableau.getTableHeader().setBackground(new Color(243, 247, 245));
        tableau.getTableHeader().setForeground(VERT);
        tableau.getTableHeader().setPreferredSize(new Dimension(0, 44));
        tableau.getTableHeader().setReorderingAllowed(false);

        tableau.removeColumn(tableau.getColumnModel().getColumn(0));

        JScrollPane scroll = new JScrollPane(tableau);
        scroll.setBorder(BorderFactory.createLineBorder(BORDURE));
        scroll.getViewport().setBackground(Color.WHITE);

        return scroll;
    }

    private JPanel creerActions() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        boutons.setOpaque(false);

        detailsButton = creerBouton("Détails", FontAwesomeSolid.EYE,
                new Color(80, 110, 125));
        modifierButton = creerBouton("Modifier", FontAwesomeSolid.EDIT,
                new Color(49, 103, 151));
        supprimerButton = creerBouton("Supprimer", FontAwesomeSolid.TRASH_ALT,
                new Color(190, 70, 70));

        JButton actualiser = creerBouton("Actualiser", FontAwesomeSolid.SYNC_ALT, VERT);

        detailsButton.addActionListener(e -> afficherDetails());
        modifierButton.addActionListener(e -> modifierDentiste());
        supprimerButton.addActionListener(e -> supprimerDentiste());
        actualiser.addActionListener(e -> chargerDentistes());

        detailsButton.setEnabled(false);
        modifierButton.setEnabled(false);
        supprimerButton.setEnabled(false);

        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selection = tableau.getSelectedRow() != -1;
                detailsButton.setEnabled(selection);
                modifierButton.setEnabled(selection);
                supprimerButton.setEnabled(selection);
            }
        });

        boutons.add(detailsButton);
        boutons.add(modifierButton);
        boutons.add(supprimerButton);
        boutons.add(actualiser);

        compteur = new JLabel("0 dentiste");
        compteur.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        compteur.setForeground(GRIS);

        panel.add(boutons, BorderLayout.WEST);
        panel.add(compteur, BorderLayout.EAST);

        return panel;
    }

    private JButton creerBouton(String texte, FontAwesomeSolid icone, Color couleur) {
        JButton bouton = new JButton(texte, FontIcon.of(icone, 15, Color.WHITE));
        bouton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bouton.setForeground(Color.WHITE);
        bouton.setBackground(couleur);
        bouton.setFocusPainted(false);
        bouton.setBorderPainted(false);
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bouton.setIconTextGap(8);
        bouton.setBorder(new EmptyBorder(11, 16, 11, 16));
        return bouton;
    }

    public void chargerDentistes() {
        try {
            dentistes.clear();
            modele.setRowCount(0);

            for (Utilisateur u : service.obtenirTous()) {
                if (u instanceof Dentiste) {
                    Dentiste d = (Dentiste) u;
                    dentistes.add(d);

                    modele.addRow(new Object[] {
                            d.getId(),
                            d.getNom(),
                            d.getPrenom(),
                            valeur(d.getSpecialite()),
                            valeur(d.getNumeroOrdre())
                    });
                }
            }

            filtrer();

        } catch (Exception e) {
            erreur(e);
        }
    }

    private void filtrer() {
        String texte = recherche.getText().trim();

        trieur.setRowFilter(RowFilter.regexFilter(
                "(?i)" + java.util.regex.Pattern.quote(texte),
                1, 2, 3, 4));

        int n = trieur.getViewRowCount();
        compteur.setText(n + (n > 1 ? " dentistes" : " dentiste"));
    }

    private Dentiste obtenirSelection() {
        int ligne = tableau.getSelectedRow();

        if (ligne == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez sélectionner un dentiste.",
                    "Aucune sélection", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        int ligneModele = tableau.convertRowIndexToModel(ligne);
        int id = (int) modele.getValueAt(ligneModele, 0);

        return dentistes.stream()
                .filter(d -> d.getId() == id)
                .findFirst()
                .orElse(null);
    }

    private void afficherDetails() {
        Dentiste d = obtenirSelection();
        if (d == null)
            return;

        new DentisteDetailDialog(
                SwingUtilities.getWindowAncestor(this), d).setVisible(true);
    }

    private void modifierDentiste() {
        Dentiste d = obtenirSelection();
        if (d == null)
            return;

        UtilisateurFormDialog dialog = new UtilisateurFormDialog(
                SwingUtilities.getWindowAncestor(this),
                "Modifier un dentiste", d);

        dialog.setVisible(true);
        if (!dialog.estValide())
            return;

        try {
            service.modifier(dialog.getUtilisateur(), dialog.getMotDePasse());
            chargerDentistes();
            succes("Dentiste modifié avec succès.");
        } catch (Exception e) {
            erreur(e);
        }
    }

    private void supprimerDentiste() {
        Dentiste d = obtenirSelection();
        if (d == null)
            return;

        Utilisateur connecte = SessionUtilisateur.getUtilisateurConnecte();

        if (connecte != null && connecte.getId() == d.getId()) {
            JOptionPane.showMessageDialog(this,
                    "Vous ne pouvez pas supprimer votre propre compte.",
                    "Action interdite", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(this,
                "Voulez-vous vraiment supprimer Dr. " + d.getPrenom() + " " + d.getNom() + " ?",
                "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirmation != JOptionPane.YES_OPTION)
            return;

        try {
            service.supprimer(d.getId());
            chargerDentistes();
            succes("Dentiste supprimé avec succès.");
        } catch (Exception e) {
            erreur(e);
        }
    }

    private String valeur(String texte) {
        return texte == null || texte.isBlank() ? "Non renseigné" : texte;
    }

    private void succes(String message) {
        JOptionPane.showMessageDialog(this, message, "Succès",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void erreur(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur",
                JOptionPane.ERROR_MESSAGE);
        e.printStackTrace();
    }

    private static class ChampRecherche extends JTextField {

        private final String placeholder;

        ChampRecherche(String placeholder) {
            this.placeholder = placeholder;
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(TEXTE);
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
}
