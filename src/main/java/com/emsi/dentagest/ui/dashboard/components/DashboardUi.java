package com.emsi.dentagest.ui.dashboard.components;

import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.service.RendezVousService;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Charte graphique et composants communs aux tableaux de bord (Administrateur, Dentiste, Secrétaire).
 * Reprend les couleurs de la sidebar / navbar et le style « carte arrondie » du module Facturation.
 */
public final class DashboardUi {

    // ------------------------------------------------------------------ palette (identique au reste de l'application)

    public static final Color VERT_FONCE = new Color(18, 61, 53);   // sidebar / navbar
    public static final Color VERT = new Color(35, 132, 105);       // menu actif
    public static final Color VERT_CLAIR = new Color(220, 239, 231); // avatar navbar
    public static final Color BLEU = new Color(49, 103, 151);
    public static final Color ORANGE = new Color(190, 135, 40);
    public static final Color ROUGE = new Color(185, 58, 58);
    public static final Color FOND = new Color(246, 248, 247);
    public static final Color TEXTE = new Color(45, 55, 52);
    public static final Color TEXTE_CLAIR = new Color(130, 143, 137);
    public static final Color BORDURE = new Color(226, 233, 230);

    public static final String POLICE = "Segoe UI";

    public static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_LONGUE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    private DashboardUi() {
    }

    // ------------------------------------------------------------------ textes

    public static JLabel label(String texte, int taille, int style, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font(POLICE, style, taille));
        l.setForeground(couleur);
        return l;
    }

    public static Icon icone(FontAwesomeSolid icone, Color couleur, int taille) {
        FontIcon icon = FontIcon.of(icone, taille);
        icon.setIconColor(couleur);
        return icon;
    }

    public static String formaterDh(double montant) {
        return String.format(Locale.FRANCE, "%,.2f DH", montant);
    }

    public static String dateDuJour() {
        String s = LocalDate.now().format(DATE_LONGUE);
        return s.substring(0, 1).toUpperCase(Locale.FRENCH) + s.substring(1);
    }

    public static String salutation() {
        int h = LocalDateTime.now().getHour();
        return h < 18 ? "Bonjour" : "Bonsoir";
    }

    // ------------------------------------------------------------------ structure de page

    /** Page verticale défilante : on y empile en-tête, ligne de KPI, sections... */
    public static JPanel creerPage() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(FOND);
        return page;
    }

    public static JScrollPane envelopper(JPanel page) {
        JPanel haut = new JPanel(new BorderLayout());
        haut.setBackground(FOND);
        haut.add(page, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(haut);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(FOND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    /** En-tête « Bonjour Prénom » + sous-titre + date du jour et bouton Actualiser. */
    public static JPanel creerEntete(String titre, String sousTitre, Runnable actualiser) {
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.setAlignmentX(Component.LEFT_ALIGNMENT);
        entete.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(label(titre, 26, Font.BOLD, VERT_FONCE));
        textes.add(Box.createVerticalStrut(6));
        textes.add(label(sousTitre, 14, Font.PLAIN, TEXTE_CLAIR));

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        droite.setOpaque(false);

        JLabel date = label(dateDuJour(), 13, Font.BOLD, VERT_FONCE);
        date.setIcon(icone(FontAwesomeSolid.CALENDAR_DAY, VERT, 14));
        date.setIconTextGap(8);
        date.setOpaque(true);
        date.setBackground(VERT_CLAIR);
        date.setBorder(new EmptyBorder(8, 14, 8, 14));
        droite.add(date);

        if (actualiser != null) {
            JButton bouton = new JButton("Actualiser", icone(FontAwesomeSolid.SYNC_ALT, Color.WHITE, 13));
            bouton.setFont(new Font(POLICE, Font.BOLD, 12));
            bouton.setForeground(Color.WHITE);
            bouton.setBackground(VERT);
            bouton.setFocusPainted(false);
            bouton.setBorderPainted(false);
            bouton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            bouton.setBorder(new EmptyBorder(9, 14, 9, 14));
            bouton.setIconTextGap(7);
            bouton.addActionListener(e -> actualiser.run());
            droite.add(bouton);
        }

        entete.add(textes, BorderLayout.WEST);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    /** Ligne de cartes de même largeur. */
    public static JPanel ligne(int hauteur, JComponent... cartes) {
        JPanel ligne = new JPanel(new GridLayout(1, cartes.length, 16, 0));
        ligne.setOpaque(false);
        ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
        ligne.setPreferredSize(new Dimension(0, hauteur));
        for (JComponent c : cartes) {
            ligne.add(c);
        }
        return ligne;
    }

    /** Ligne à deux colonnes avec poids (ex. 0.62 / 0.38). */
    public static JPanel ligneDeux(int hauteur, JComponent gauche, double poidsGauche, JComponent droite) {
        JPanel ligne = new JPanel(new GridBagLayout());
        ligne.setOpaque(false);
        ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
        ligne.setPreferredSize(new Dimension(0, hauteur));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1;

        gbc.gridx = 0;
        gbc.weightx = poidsGauche;
        gbc.insets = new Insets(0, 0, 0, 16);
        ligne.add(gauche, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1 - poidsGauche;
        gbc.insets = new Insets(0, 0, 0, 0);
        ligne.add(droite, gbc);
        return ligne;
    }

    public static Component espace(int h) {
        return Box.createVerticalStrut(h);
    }

    // ------------------------------------------------------------------ cartes

    /** Carte KPI : pastille icône colorée, titre, valeur, détail. */
    public static JPanel carteKpi(FontAwesomeSolid icone, String titre, String valeur,
                                  String detail, Color accent) {
        Carte carte = new Carte();
        carte.setLayout(new BorderLayout(14, 0));
        carte.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel pastille = new JLabel(icone(icone, accent, 22));
        pastille.setHorizontalAlignment(SwingConstants.CENTER);
        pastille.setPreferredSize(new Dimension(50, 50));
        JPanel pastilleFond = new Pastille(teinte(accent));
        pastilleFond.setLayout(new BorderLayout());
        pastilleFond.setPreferredSize(new Dimension(50, 50));
        pastilleFond.add(pastille);

        JPanel gauche = new JPanel(new GridBagLayout());
        gauche.setOpaque(false);
        gauche.add(pastilleFond);

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(Box.createVerticalGlue());
        textes.add(label(titre, 12, Font.BOLD, TEXTE_CLAIR));
        textes.add(Box.createVerticalStrut(5));
        textes.add(label(valeur, 23, Font.BOLD, couleurValeur(accent)));
        textes.add(Box.createVerticalStrut(3));
        textes.add(label(detail, 11, Font.PLAIN, TEXTE_CLAIR));
        textes.add(Box.createVerticalGlue());

        carte.add(gauche, BorderLayout.WEST);
        carte.add(textes, BorderLayout.CENTER);
        return carte;
    }

    private static Color couleurValeur(Color accent) {
        return accent.equals(VERT) ? VERT_FONCE : accent;
    }

    /** Carte de section avec titre (icône + texte), sous-titre optionnel et contenu. */
    public static JPanel carteSection(FontAwesomeSolid icone, String titre, String sousTitre, JComponent contenu) {
        Carte carte = new Carte();
        carte.setLayout(new BorderLayout(0, 12));
        carte.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JLabel t = label(titre, 15, Font.BOLD, VERT_FONCE);
        t.setIcon(icone(icone, VERT, 15));
        t.setIconTextGap(9);
        haut.add(t, BorderLayout.WEST);
        if (sousTitre != null) {
            haut.add(label(sousTitre, 11, Font.PLAIN, TEXTE_CLAIR), BorderLayout.EAST);
        }

        carte.add(haut, BorderLayout.NORTH);
        carte.add(contenu, BorderLayout.CENTER);
        return carte;
    }

    /** Liste verticale défilante (pour les rendez-vous, factures...). */
    public static JComponent liste(List<? extends JComponent> lignes, String messageVide) {
        JPanel conteneur = new JPanel();
        conteneur.setOpaque(false);
        conteneur.setLayout(new BoxLayout(conteneur, BoxLayout.Y_AXIS));

        if (lignes.isEmpty()) {
            JPanel vide = new JPanel(new GridBagLayout());
            vide.setOpaque(false);
            JLabel l = label(messageVide, 13, Font.PLAIN, TEXTE_CLAIR);
            l.setIcon(icone(FontAwesomeSolid.INBOX, TEXTE_CLAIR, 16));
            l.setIconTextGap(10);
            vide.add(l);
            return vide;
        }

        for (int i = 0; i < lignes.size(); i++) {
            JComponent c = lignes.get(i);
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            conteneur.add(c);
            if (i < lignes.size() - 1) {
                conteneur.add(Box.createVerticalStrut(8));
            }
        }

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(conteneur, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(haut);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    /** Ligne de liste : bloc gauche (heure / icône), titre + détail, badge à droite. */
    public static JPanel ligneListe(String gauche, String titre, String detail, JComponent badge) {
        JPanel ligne = new JPanel(new BorderLayout(14, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 249));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(BORDURE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        ligne.setOpaque(false);
        ligne.setBorder(new EmptyBorder(10, 12, 10, 12));
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JLabel bloc = label(gauche, 13, Font.BOLD, VERT_FONCE);
        bloc.setHorizontalAlignment(SwingConstants.CENTER);
        bloc.setOpaque(true);
        bloc.setBackground(VERT_CLAIR);
        bloc.setPreferredSize(new Dimension(76, 36));

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(label(titre, 13, Font.BOLD, TEXTE));
        textes.add(Box.createVerticalStrut(2));
        textes.add(label(detail, 11, Font.PLAIN, TEXTE_CLAIR));

        ligne.add(bloc, BorderLayout.WEST);
        ligne.add(textes, BorderLayout.CENTER);
        if (badge != null) {
            JPanel droite = new JPanel(new GridBagLayout());
            droite.setOpaque(false);
            droite.add(badge);
            ligne.add(droite, BorderLayout.EAST);
        }
        return ligne;
    }

    /** Ligne de liste standard pour un rendez-vous. */
    public static JPanel ligneRendezVous(RendezVous r, boolean afficherDentiste) {
        String patient = r.getPatient() == null ? "Patient" :
                r.getPatient().getPrenom() + " " + r.getPatient().getNom().toUpperCase();
        StringBuilder detail = new StringBuilder();
        detail.append(r.getDuree()).append(" min");
        if (r.getMotif() != null && !r.getMotif().isBlank()) {
            detail.append("  •  ").append(r.getMotif());
        }
        if (afficherDentiste && r.getDentiste() != null) {
            detail.append("  •  Dr ").append(r.getDentiste().getNom());
        }
        return ligneListe(r.getDateHeure().format(HEURE), patient, detail.toString(),
                badgeStatut(r.getStatut()));
    }

    public static List<JPanel> lignesRdv(List<RendezVous> rdvs, boolean afficherDentiste) {
        List<JPanel> lignes = new ArrayList<>();
        for (RendezVous r : rdvs) {
            lignes.add(ligneRendezVous(r, afficherDentiste));
        }
        return lignes;
    }

    /** Petite tuile colorée (libellé + valeur). */
    public static JComponent tuile(String titre, String valeur, Color accent) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(teinte(accent));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(10, 12, 10, 12));
        p.add(label(titre, 11, Font.BOLD, TEXTE_CLAIR));
        p.add(Box.createVerticalStrut(4));
        p.add(label(valeur, 14, Font.BOLD, accent.darker()));
        return p;
    }

    /** Appel protégé : un module indisponible ne doit pas empêcher l'affichage du tableau de bord. */
    public static <T> T charger(Supplier<T> source, T defaut) {
        try {
            T valeur = source.get();
            return valeur == null ? defaut : valeur;
        } catch (Exception e) {
            e.printStackTrace();
            return defaut;
        }
    }

    // ------------------------------------------------------------------ badges

    public static JLabel badge(String texte, Color fond, Color couleur) {
        return new Badge(texte, fond, couleur);
    }

    public static JLabel badgeStatut(StatutRendezVous statut) {
        Color c = couleurStatut(statut);
        return new Badge(RendezVousService.libelle(statut), teinte(c), c.darker());
    }

    /** Mêmes couleurs que le planning hebdomadaire (PlanningSemainePanel). */
    public static Color couleurStatut(StatutRendezVous statut) {
        return switch (statut) {
            case PLANIFIE -> new Color(66, 133, 244);
            case HONORE -> new Color(52, 168, 83);
            case ANNULE -> new Color(234, 67, 53);
            case ABSENT -> new Color(245, 124, 0);
        };
    }

    /** Couleur très claire dérivée d'une couleur d'accent (fond des pastilles et badges). */
    public static Color teinte(Color c) {
        float r = 0.86f;
        return new Color(
                (int) (c.getRed() * (1 - r) + 255 * r),
                (int) (c.getGreen() * (1 - r) + 255 * r),
                (int) (c.getBlue() * (1 - r) + 255 * r));
    }

    // ------------------------------------------------------------------ graphiques

    /** Barres horizontales libellé / valeur (répartition par statut, par rôle...). */
    public static JComponent barresHorizontales(List<String> libelles, List<Long> valeurs, List<Color> couleurs) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        long total = 0;
        long max = 1;
        for (Long v : valeurs) {
            total += v;
            max = Math.max(max, v);
        }

        for (int i = 0; i < libelles.size(); i++) {
            long v = valeurs.get(i);
            JPanel ligne = new JPanel(new BorderLayout(0, 5));
            ligne.setOpaque(false);
            ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
            ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

            JPanel textes = new JPanel(new BorderLayout());
            textes.setOpaque(false);
            textes.add(label(libelles.get(i), 12, Font.PLAIN, TEXTE), BorderLayout.WEST);
            String pct = total == 0 ? "0 %" : Math.round(v * 100.0 / total) + " %";
            textes.add(label(v + "  ·  " + pct, 12, Font.BOLD, VERT_FONCE), BorderLayout.EAST);

            ligne.add(textes, BorderLayout.NORTH);
            ligne.add(new Jauge(max == 0 ? 0 : (double) v / max, couleurs.get(i)), BorderLayout.CENTER);

            panel.add(ligne);
            if (i < libelles.size() - 1) {
                panel.add(Box.createVerticalStrut(12));
            }
        }

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(panel, BorderLayout.NORTH);
        return haut;
    }

    /** Histogramme vertical simple (une série). */
    public static class Histogramme extends JPanel {
        private final List<String> libelles;
        private final List<Double> valeurs;
        private final Color couleur;
        private final int indexMisEnAvant;
        private final boolean monetaire;

        public Histogramme(List<String> libelles, List<Double> valeurs, Color couleur,
                           int indexMisEnAvant, boolean monetaire) {
            this.libelles = new ArrayList<>(libelles);
            this.valeurs = new ArrayList<>(valeurs);
            this.couleur = couleur;
            this.indexMisEnAvant = indexMisEnAvant;
            this.monetaire = monetaire;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int n = valeurs.size();

            double max = 0;
            for (double v : valeurs) {
                max = Math.max(max, v);
            }

            if (n == 0 || max <= 0) {
                g2.setColor(TEXTE_CLAIR);
                g2.setFont(new Font(POLICE, Font.PLAIN, 13));
                String msg = "Aucune donnée pour la période.";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                g2.dispose();
                return;
            }

            int padT = 22, padB = 26;
            int plotH = Math.max(30, h - padT - padB);
            int slot = w / n;
            int barW = Math.min(38, Math.max(14, slot / 2));

            // lignes de repère
            g2.setColor(new Color(238, 242, 240));
            for (int k = 1; k <= 3; k++) {
                int y = padT + plotH - plotH * k / 3;
                g2.drawLine(0, y, w, y);
            }
            g2.setColor(BORDURE);
            g2.drawLine(0, padT + plotH, w, padT + plotH);

            for (int i = 0; i < n; i++) {
                double v = valeurs.get(i);
                int bh = (int) Math.round(v / max * (plotH - 4));
                int cx = i * slot + slot / 2;
                int x = cx - barW / 2;
                int y = padT + plotH - bh;

                boolean attenue = indexMisEnAvant >= 0 && i != indexMisEnAvant;
                g2.setColor(attenue ? new Color(166, 205, 192) : couleur);
                g2.fillRoundRect(x, y, barW, Math.max(3, bh), 8, 8);

                g2.setFont(new Font(POLICE, Font.BOLD, 11));
                FontMetrics fm = g2.getFontMetrics();
                if (v > 0) {
                    String val = monetaire ? abreger(v) : String.valueOf((long) v);
                    g2.setColor(VERT_FONCE);
                    g2.drawString(val, cx - fm.stringWidth(val) / 2, y - 5);
                }

                g2.setFont(new Font(POLICE, i == indexMisEnAvant ? Font.BOLD : Font.PLAIN, 11));
                fm = g2.getFontMetrics();
                String lib = libelles.get(i);
                g2.setColor(i == indexMisEnAvant ? VERT_FONCE : TEXTE_CLAIR);
                g2.drawString(lib, cx - fm.stringWidth(lib) / 2, padT + plotH + 17);
            }
            g2.dispose();
        }

        private static String abreger(double v) {
            if (v >= 1_000_000) {
                return String.format(Locale.FRANCE, "%.1f M", v / 1_000_000);
            }
            if (v >= 1_000) {
                return String.format(Locale.FRANCE, "%.1f k", v / 1_000);
            }
            return String.format(Locale.FRANCE, "%.0f", v);
        }
    }

    // ------------------------------------------------------------------ composants internes

    /** Carte blanche arrondie (même rendu que CartePanel du module Facturation). */
    public static class Carte extends JPanel {
        public Carte() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(BORDURE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class Pastille extends JPanel {
        private final Color fond;

        Pastille(Color fond) {
            this.fond = fond;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class Badge extends JLabel {
        private final Color fond;

        Badge(String texte, Color fond, Color couleur) {
            super(texte);
            this.fond = fond;
            setForeground(couleur);
            setFont(new Font(POLICE, Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            setOpaque(false);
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

    private static class Jauge extends JComponent {
        private final double ratio;
        private final Color couleur;

        Jauge(double ratio, Color couleur) {
            this.ratio = Math.max(0, Math.min(1, ratio));
            this.couleur = couleur;
            setPreferredSize(new Dimension(100, 8));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = 8;
            int y = (getHeight() - h) / 2;
            g2.setColor(new Color(238, 242, 240));
            g2.fillRoundRect(0, y, getWidth(), h, h, h);
            int w = (int) Math.round(getWidth() * ratio);
            if (w > 0) {
                g2.setColor(couleur);
                g2.fillRoundRect(0, y, Math.max(h, w), h, h, h);
            }
            g2.dispose();
        }
    }
}
