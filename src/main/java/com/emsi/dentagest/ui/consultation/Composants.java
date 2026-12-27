package com.emsi.dentagest.ui.consultation;

import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Boutons, tableaux et champs partagés par les écrans Consultations, Dossiers médicaux et Documents. */
public final class Composants {

    public static final Color SELECTION = new Color(224, 242, 235);

    private Composants() {
    }

    public static JButton bouton(String texte, FontAwesomeSolid icone, Color fond) {
        JButton b = new JButton(texte, DashboardUi.icone(icone, Color.WHITE, 13)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? (getModel().isRollover() ? fond.darker() : fond) : new Color(200, 208, 205));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font(DashboardUi.POLICE, Font.BOLD, 12));
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 13, 9, 13));
        b.setIconTextGap(7);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static DefaultTableModel modele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int ligne, int colonne) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel modele) {
        JTable t = new JTable(modele);
        t.setRowHeight(32);
        t.setFont(new Font(DashboardUi.POLICE, Font.PLAIN, 13));
        t.setForeground(DashboardUi.TEXTE);
        t.setSelectionBackground(SELECTION);
        t.setSelectionForeground(DashboardUi.VERT_FONCE);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setShowVerticalLines(false);
        t.setGridColor(DashboardUi.BORDURE);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(0, 34));
        DefaultTableCellRenderer entete = new DefaultTableCellRenderer();
        entete.setBackground(new Color(238, 244, 241));
        entete.setForeground(DashboardUi.VERT_FONCE);
        entete.setFont(new Font(DashboardUi.POLICE, Font.BOLD, 12));
        t.getTableHeader().setDefaultRenderer((table, valeur, s, f, l, c) -> {
            JLabel label = (JLabel) entete.getTableCellRendererComponent(table, valeur, false, false, l, c);
            label.setFont(new Font(DashboardUi.POLICE, Font.BOLD, 12));
            label.setBorder(new EmptyBorder(0, 8, 0, 8));
            return label;
        });
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object v, boolean sel, boolean focus,
                                                           int ligne, int col) {
                super.getTableCellRendererComponent(table, v, sel, false, ligne, col);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
        return t;
    }

    public static JScrollPane defilement(JComponent contenu) {
        JScrollPane s = new JScrollPane(contenu);
        s.setBorder(BorderFactory.createLineBorder(DashboardUi.BORDURE));
        s.getViewport().setBackground(Color.WHITE);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    public static JTextArea zoneTexte(int lignes) {
        JTextArea zone = new JTextArea(lignes, 30);
        zone.setLineWrap(true);
        zone.setWrapStyleWord(true);
        zone.setFont(new Font(DashboardUi.POLICE, Font.PLAIN, 13));
        zone.setBorder(new EmptyBorder(6, 8, 6, 8));
        return zone;
    }

    /** Champ de saisie avec une bordure claire et un peu d'espace autour du texte. */
    public static JTextField champ(JTextField champ) {
        champ.setFont(new Font(DashboardUi.POLICE, Font.PLAIN, 13));
        champ.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(205, 216, 211)), new EmptyBorder(6, 9, 6, 9)));
        return champ;
    }

    public static JLabel titreChamp(String texte) {
        return DashboardUi.label(texte, 12, Font.BOLD, DashboardUi.VERT_FONCE);
    }

    /** Lance l'action un court instant après la dernière touche. */
    public static void auChangement(JTextField champ, Runnable action) {
        Timer minuterie = new Timer(250, e -> action.run());
        minuterie.setRepeats(false);
        champ.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { minuterie.restart(); }
            public void removeUpdate(DocumentEvent e) { minuterie.restart(); }
            public void changedUpdate(DocumentEvent e) { minuterie.restart(); }
        });
    }

    public static void erreur(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), "DentaGest", JOptionPane.WARNING_MESSAGE);
    }

    public static String texte(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }
}
