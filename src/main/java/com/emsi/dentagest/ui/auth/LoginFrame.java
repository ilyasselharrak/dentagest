package com.emsi.dentagest.ui.auth;

import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.AuthService;
import com.emsi.dentagest.ui.dashboard.DashboardFrame;
import com.emsi.dentagest.util.SessionUtilisateur;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.time.Year;
import java.util.Optional;

public class LoginFrame extends JFrame {

    // Palette commune à l'application (sidebar / navbar / tableaux de bord)
    private static final Color VERT_FONCE = new Color(18, 61, 53);
    private static final Color VERT = new Color(35, 132, 105);
    private static final Color VERT_CLAIR = new Color(220, 239, 231);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color TEXTE_CLAIR = new Color(130, 143, 137);
    private static final Color BORDURE = new Color(220, 228, 224);
    private static final Color FOND_CHAMP = new Color(248, 250, 249);
    private static final Color ROUGE = new Color(185, 58, 58);

    private static final String POLICE = "Segoe UI";

    private final AuthService authService = new AuthService();

    private JTextField loginField;
    private JPasswordField passwordField;
    private BoutonArrondi loginButton;
    private JLabel erreurLabel;

    public LoginFrame() {

        setTitle("DentaGest - Connexion");
        setSize(1100, 680);
        setMinimumSize(new Dimension(950, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);

        JPanel mainPanel = new JPanel(new GridLayout(1, 2));

        mainPanel.add(createBrandPanel());
        mainPanel.add(createLoginPanel());

        setContentPane(mainPanel);

        // Entrée = Se connecter
        getRootPane().setDefaultButton(loginButton);

        SwingUtilities.invokeLater(() -> loginField.requestFocusInWindow());
    }

    // ------------------------------------------------------------------ panneau gauche (image + marque)

    private JPanel createBrandPanel() {

        ImagePanel panel = new ImagePanel();
        panel.setLayout(new BorderLayout());
        panel.setBorder(new EmptyBorder(38, 42, 38, 42));

        // Logo (identique à la sidebar)
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel("DentaGest", icone(FontAwesomeSolid.TOOTH, Color.WHITE, 30), SwingConstants.LEFT);
        logo.setFont(new Font(POLICE, Font.BOLD, 30));
        logo.setForeground(Color.WHITE);
        logo.setIconTextGap(12);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sousLogo = new JLabel("GESTION CABINET DENTAIRE");
        sousLogo.setFont(new Font(POLICE, Font.BOLD, 10));
        sousLogo.setForeground(new Color(190, 220, 208));
        sousLogo.setBorder(new EmptyBorder(0, 44, 0, 0));
        sousLogo.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(logo);
        header.add(Box.createVerticalStrut(4));
        header.add(sousLogo);

        panel.add(header, BorderLayout.NORTH);

        // Accroche + atouts
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setOpaque(false);

        JLabel title = new JLabel("<html>Une gestion simple<br>et efficace de votre cabinet.</html>");
        title.setFont(new Font(POLICE, Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel("<html>Patients, rendez-vous, consultations et facturation<br>"
                + "réunis dans un seul espace de travail.</html>");
        description.setFont(new Font(POLICE, Font.PLAIN, 15));
        description.setForeground(new Color(225, 238, 232));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        bottomPanel.add(title);
        bottomPanel.add(Box.createVerticalStrut(14));
        bottomPanel.add(description);
        bottomPanel.add(Box.createVerticalStrut(28));
        bottomPanel.add(atout(FontAwesomeSolid.USER_INJURED, "Dossiers patients centralisés"));
        bottomPanel.add(Box.createVerticalStrut(12));
        bottomPanel.add(atout(FontAwesomeSolid.CALENDAR_ALT, "Planning et rappels de rendez-vous"));
        bottomPanel.add(Box.createVerticalStrut(12));
        bottomPanel.add(atout(FontAwesomeSolid.FILE_INVOICE_DOLLAR, "Facturation et suivi des paiements"));

        panel.add(bottomPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JComponent atout(FontAwesomeSolid ic, String texte) {
        JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ligne.setOpaque(false);
        ligne.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel pastille = new JLabel(icone(ic, Color.WHITE, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 45));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pastille.setHorizontalAlignment(SwingConstants.CENTER);
        pastille.setPreferredSize(new Dimension(32, 32));

        JLabel l = new JLabel(texte);
        l.setFont(new Font(POLICE, Font.PLAIN, 14));
        l.setForeground(Color.WHITE);
        l.setBorder(new EmptyBorder(0, 12, 0, 0));

        ligne.add(pastille);
        ligne.add(l);
        return ligne;
    }

    // ------------------------------------------------------------------ panneau droit (formulaire)

    private JPanel createLoginPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setPreferredSize(new Dimension(390, 520));

        // Pastille logo
        JLabel pastille = new JLabel(icone(FontAwesomeSolid.TOOTH, VERT_FONCE, 24)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(VERT_CLAIR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pastille.setHorizontalAlignment(SwingConstants.CENTER);
        fixerTaille(pastille, 54, 54);

        JLabel welcomeLabel = new JLabel("Bienvenue !");
        welcomeLabel.setFont(new Font(POLICE, Font.BOLD, 32));
        welcomeLabel.setForeground(VERT_FONCE);

        JLabel subtitleLabel = new JLabel("Connectez-vous à votre espace de travail");
        subtitleLabel.setFont(new Font(POLICE, Font.PLAIN, 14));
        subtitleLabel.setForeground(TEXTE_CLAIR);

        // Champs
        loginField = new JTextField();
        styleTextField(loginField);
        loginField.setToolTipText("Entrez votre login");
        ChampIcone champLogin = new ChampIcone(FontAwesomeSolid.USER, loginField, null);

        passwordField = new JPasswordField();
        styleTextField(passwordField);
        passwordField.setEchoChar('•');
        passwordField.setToolTipText("Entrez votre mot de passe");
        ChampIcone champMdp = new ChampIcone(FontAwesomeSolid.LOCK, passwordField, creerBoutonOeil());

        // Message d'erreur intégré (remplace les pop-ups pour les erreurs de saisie)
        erreurLabel = new JLabel(" ");
        erreurLabel.setFont(new Font(POLICE, Font.PLAIN, 12));
        erreurLabel.setForeground(ROUGE);
        erreurLabel.setIconTextGap(8);

        loginButton = new BoutonArrondi("Se connecter");
        loginButton.setIcon(icone(FontAwesomeSolid.SIGN_IN_ALT, Color.WHITE, 15));
        loginButton.addActionListener(e -> handleLogin());

        JLabel footer = new JLabel("DentaGest © " + Year.now() + " - Gestion de Cabinet Dentaire");
        footer.setFont(new Font(POLICE, Font.PLAIN, 11));
        footer.setForeground(TEXTE_CLAIR);

        JLabel aide = new JLabel("Mot de passe oublié ? Contactez l'administrateur du cabinet.");
        aide.setFont(new Font(POLICE, Font.PLAIN, 12));
        aide.setForeground(TEXTE_CLAIR);
        aide.setIcon(icone(FontAwesomeSolid.INFO_CIRCLE, TEXTE_CLAIR, 12));
        aide.setIconTextGap(7);

        for (JComponent c : new JComponent[]{pastille, welcomeLabel, subtitleLabel, champLogin, champMdp,
                erreurLabel, loginButton, footer, aide}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        form.add(pastille);
        form.add(Box.createVerticalStrut(22));
        form.add(welcomeLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(subtitleLabel);

        form.add(Box.createVerticalStrut(34));

        form.add(createLabel("Login"));
        form.add(Box.createVerticalStrut(8));
        form.add(champLogin);

        form.add(Box.createVerticalStrut(20));

        form.add(createLabel("Mot de passe"));
        form.add(Box.createVerticalStrut(8));
        form.add(champMdp);

        form.add(Box.createVerticalStrut(12));
        form.add(erreurLabel);
        form.add(Box.createVerticalStrut(14));
        form.add(loginButton);

        form.add(Box.createVerticalStrut(18));
        form.add(aide);

        form.add(Box.createVerticalGlue());
        form.add(footer);

        panel.add(form, new GridBagConstraints());

        return panel;
    }

    private JButton creerBoutonOeil() {
        JButton oeil = new JButton(icone(FontAwesomeSolid.EYE, TEXTE_CLAIR, 15));
        oeil.setBorderPainted(false);
        oeil.setContentAreaFilled(false);
        oeil.setFocusPainted(false);
        oeil.setFocusable(false);
        oeil.setCursor(new Cursor(Cursor.HAND_CURSOR));
        oeil.setToolTipText("Afficher / masquer le mot de passe");
        oeil.addActionListener(e -> {
            boolean masque = passwordField.getEchoChar() != 0;
            passwordField.setEchoChar(masque ? (char) 0 : '•');
            oeil.setIcon(icone(masque ? FontAwesomeSolid.EYE_SLASH : FontAwesomeSolid.EYE, TEXTE_CLAIR, 15));
        });
        return oeil;
    }

    private JLabel createLabel(String text) {

        JLabel label = new JLabel(text);
        label.setFont(new Font(POLICE, Font.BOLD, 13));
        label.setForeground(TEXTE);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void styleTextField(JTextField field) {

        field.setFont(new Font(POLICE, Font.PLAIN, 15));
        field.setForeground(TEXTE);
        field.setCaretColor(VERT_FONCE);
        field.setOpaque(false);
        field.setBorder(new EmptyBorder(0, 0, 0, 0));
        field.addActionListener(e -> handleLogin());
        field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { effacerErreur(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { effacerErreur(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { effacerErreur(); }
        });
    }

    // ------------------------------------------------------------------ authentification

    private void handleLogin() {

        if (!loginButton.isEnabled()) {
            return;
        }

        String login = loginField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (login.isEmpty() || password.isEmpty()) {
            afficherErreur("Veuillez remplir tous les champs.");
            (login.isEmpty() ? loginField : passwordField).requestFocusInWindow();
            return;
        }

        definirChargement(true);

        new SwingWorker<Optional<Utilisateur>, Void>() {

            @Override
            protected Optional<Utilisateur> doInBackground() {
                return authService.authentifier(login, password);
            }

            @Override
            protected void done() {
                try {
                    Optional<Utilisateur> resultat = get();

                    if (resultat.isPresent()) {
                        SessionUtilisateur.connecter(resultat.get());
                        dispose();
                        DashboardFrame dashboardFrame = new DashboardFrame();
                        dashboardFrame.setVisible(true);
                        return;
                    }

                    definirChargement(false);
                    afficherErreur("Login ou mot de passe incorrect, ou compte désactivé.");
                    passwordField.setText("");
                    passwordField.requestFocusInWindow();

                } catch (Exception e) {
                    definirChargement(false);
                    JOptionPane.showMessageDialog(
                            LoginFrame.this,
                            "Une erreur est survenue lors de la connexion.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                }
            }
        }.execute();
    }

    private void definirChargement(boolean enCours) {
        loginButton.setEnabled(!enCours);
        loginButton.setText(enCours ? "Connexion en cours..." : "Se connecter");
        loginField.setEnabled(!enCours);
        passwordField.setEnabled(!enCours);
        setCursor(enCours ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    private void afficherErreur(String message) {
        erreurLabel.setText(message);
        erreurLabel.setIcon(icone(FontAwesomeSolid.EXCLAMATION_CIRCLE, ROUGE, 13));
    }

    private void effacerErreur() {
        if (erreurLabel.getIcon() != null) {
            erreurLabel.setText(" ");
            erreurLabel.setIcon(null);
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private static Icon icone(FontAwesomeSolid ic, Color couleur, int taille) {
        FontIcon icon = FontIcon.of(ic, taille);
        icon.setIconColor(couleur);
        return icon;
    }

    private static void fixerTaille(JComponent c, int w, int h) {
        Dimension d = new Dimension(w, h);
        c.setPreferredSize(d);
        c.setMinimumSize(d);
        c.setMaximumSize(d);
    }

    // ------------------------------------------------------------------ composants

    /** Champ de saisie arrondi avec icône à gauche, bordure verte au focus. */
    private static class ChampIcone extends JPanel {

        private boolean focus;

        ChampIcone(FontAwesomeSolid ic, JTextField champ, JComponent droite) {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(0, 14, 0, droite == null ? 14 : 4));
            setPreferredSize(new Dimension(390, 50));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            JLabel icon = new JLabel(icone(ic, TEXTE_CLAIR, 15));
            add(icon, BorderLayout.WEST);
            add(champ, BorderLayout.CENTER);
            if (droite != null) {
                add(droite, BorderLayout.EAST);
            }

            champ.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focus = true;
                    icon.setIcon(icone(ic, VERT, 15));
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focus = false;
                    icon.setIcon(icone(ic, TEXTE_CLAIR, 15));
                    repaint();
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    champ.requestFocusInWindow();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(focus ? Color.WHITE : FOND_CHAMP);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            if (focus) {
                g2.setColor(new Color(VERT.getRed(), VERT.getGreen(), VERT.getBlue(), 40));
                g2.setStroke(new BasicStroke(4f));
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 12, 12);
            }
            g2.setStroke(new BasicStroke(focus ? 1.6f : 1f));
            g2.setColor(focus ? VERT : BORDURE);
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Bouton principal arrondi (vert, plus foncé au survol). */
    private static class BoutonArrondi extends JButton {

        private boolean survol;

        BoutonArrondi(String texte) {
            super(texte);
            setFont(new Font(POLICE, Font.BOLD, 15));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setIconTextGap(10);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(390, 50));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { survol = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { survol = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fond = !isEnabled() ? new Color(120, 170, 152) : (survol ? VERT_FONCE : VERT);
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public Color getForeground() {
            return Color.WHITE;
        }
    }

    /** Image du cabinet recadrée + voile dégradé vert foncé (couleur de la sidebar). */
    private static class ImagePanel extends JPanel {

        private BufferedImage image;

        ImagePanel() {
            try {
                URL imageURL = getClass().getResource("/images/dental-clinic.png");
                if (imageURL != null) {
                    image = ImageIO.read(imageURL);
                } else {
                    System.err.println("Image introuvable : /images/dental-clinic.png");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            int w = getWidth();
            int h = getHeight();

            if (image != null) {
                double ratio = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
                int iw = (int) (image.getWidth() * ratio);
                int ih = (int) (image.getHeight() * ratio);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(image, (w - iw) / 2, (h - ih) / 2, iw, ih, this);
            } else {
                g2.setColor(VERT);
                g2.fillRect(0, 0, w, h);
            }

            // voile dégradé : léger en haut, dense en bas pour la lisibilité du texte
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(18, 61, 53, 120),
                    0, h, new Color(12, 42, 36, 235)));
            g2.fillRect(0, 0, w, h);
            g2.dispose();
        }
    }
}
