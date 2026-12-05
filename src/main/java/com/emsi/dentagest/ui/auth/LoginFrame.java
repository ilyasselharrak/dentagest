
package com.emsi.dentagest.ui.auth;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import com.emsi.dentagest.model.Utilisateur;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.net.URL;
import java.util.Optional;
import com.emsi.dentagest.service.AuthService;
import com.emsi.dentagest.util.SessionUtilisateur;
import com.emsi.dentagest.ui.dashboard.DashboardFrame;


public class LoginFrame extends JFrame {

    private final Color vertPrincipal = new Color(0, 105, 100);
    private final Color vertFonce = new Color(0, 65, 62);
    private final Color grisTexte = new Color(75, 85, 99);
    private final Color grisFond = new Color(248, 250, 252);
    private final AuthService authService = new AuthService();

    private JTextField loginField;
    private JPasswordField passwordField;
    private JCheckBox rememberCheckBox;
    private JButton loginButton;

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
    }

    private JPanel createBrandPanel() {

        ImagePanel panel = new ImagePanel();

        panel.setLayout(new BorderLayout());

        JPanel header = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 25, 25));
        header.setOpaque(false);

        JLabel logo = new JLabel("+");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 38));
        logo.setForeground(Color.WHITE);

        JLabel applicationName = new JLabel("DentaGest");
        applicationName.setFont(
                new Font("Segoe UI", Font.BOLD, 36));
        applicationName.setForeground(Color.WHITE);

        header.add(logo);
        header.add(applicationName);

        panel.add(header, BorderLayout.NORTH);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(
                new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(
                new EmptyBorder(0, 35, 45, 30));

        JLabel title = new JLabel(
                "<html>Une gestion simple<br>"
                        + "et efficace de votre cabinet.</html>");

        title.setFont(
                new Font("Segoe UI", Font.BOLD, 27));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(
                "<html>Gérez vos patients, rendez-vous,<br>"
                        + "consultations et facturation en toute simplicité.</html>");

        description.setFont(
                new Font("Segoe UI", Font.PLAIN, 16));
        description.setForeground(Color.WHITE);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        bottomPanel.add(title);
        bottomPanel.add(Box.createVerticalStrut(18));
        bottomPanel.add(description);

        panel.add(bottomPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createLoginPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 65, 8, 65);

        JPanel form = new JPanel();
        form.setLayout(
                new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);

        JLabel welcomeLabel = new JLabel("Bienvenue !");
        welcomeLabel.setFont(
                new Font("Segoe UI", Font.BOLD, 36));
        welcomeLabel.setForeground(vertFonce);

        JLabel subtitleLabel = new JLabel(
                "Connectez-vous à votre espace de travail");
        subtitleLabel.setFont(
                new Font("Segoe UI", Font.PLAIN, 15));
        subtitleLabel.setForeground(grisTexte);

        JLabel emailLabel = createLabel("login");

        loginField = new JTextField();
        styleTextField(loginField);
        loginField.setToolTipText(
                "Entrez votre login");

        JLabel passwordLabel = createLabel("Mot de passe");

        passwordField = new JPasswordField();
        styleTextField(passwordField);
        passwordField.setEchoChar('•');
        passwordField.setToolTipText(
                "Entrez votre mot de passe");

        rememberCheckBox = new JCheckBox(
                "Se souvenir de moi");

        rememberCheckBox.setFont(
                new Font("Segoe UI", Font.PLAIN, 13));
        rememberCheckBox.setForeground(grisTexte);
        rememberCheckBox.setBackground(Color.WHITE);
        rememberCheckBox.setFocusPainted(false);

        JLabel forgotPassword = new JLabel(
                "Mot de passe oublié ?");

        forgotPassword.setFont(
                new Font("Segoe UI", Font.BOLD, 12));
        forgotPassword.setForeground(vertPrincipal);
        forgotPassword.setCursor(
                new Cursor(Cursor.HAND_CURSOR));

        forgotPassword.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {

                JOptionPane.showMessageDialog(
                        LoginFrame.this,
                        "La fonctionnalité de récupération du mot "
                                + "de passe sera ajoutée prochainement.",
                        "Mot de passe oublié",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });

        JPanel optionsPanel = new JPanel(
                new BorderLayout());

        optionsPanel.setBackground(Color.WHITE);
        optionsPanel.add(
                rememberCheckBox,
                BorderLayout.WEST);
        optionsPanel.add(
                forgotPassword,
                BorderLayout.EAST);

        loginButton = new JButton("Se connecter");

        loginButton.setFont(
                new Font("Segoe UI", Font.BOLD, 16));
        loginButton.setForeground(Color.WHITE);
        loginButton.setBackground(vertPrincipal);
        loginButton.setFocusPainted(false);
        loginButton.setBorderPainted(false);
        loginButton.setCursor(
                new Cursor(Cursor.HAND_CURSOR));
        loginButton.setPreferredSize(
                new Dimension(300, 52));
        loginButton.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 52));

        loginButton.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {
                loginButton.setBackground(vertFonce);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                loginButton.setBackground(vertPrincipal);
            }
        });

        loginButton.addActionListener(e -> handleLogin());

        JLabel footer = new JLabel(
                "DentaGest © 2026 - Gestion de Cabinet Dentaire");

        footer.setFont(
                new Font("Segoe UI", Font.PLAIN, 11));
        footer.setForeground(Color.GRAY);
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);

        form.add(welcomeLabel);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitleLabel);

        form.add(Box.createVerticalStrut(40));

        form.add(emailLabel);
        form.add(Box.createVerticalStrut(8));
        form.add(loginField);

        form.add(Box.createVerticalStrut(22));

        form.add(passwordLabel);
        form.add(Box.createVerticalStrut(8));
        form.add(passwordField);

        form.add(Box.createVerticalStrut(18));
        form.add(optionsPanel);

        form.add(Box.createVerticalStrut(30));
        form.add(loginButton);

        form.add(Box.createVerticalStrut(55));
        form.add(footer);

        gbc.gridy = 0;
        gbc.weighty = 0;

        panel.add(form, gbc);

        return panel;
    }

    private JLabel createLabel(String text) {

        JLabel label = new JLabel(text);

        label.setFont(
                new Font("Segoe UI", Font.BOLD, 14));

        label.setForeground(grisTexte);

        return label;
    }

    private void styleTextField(JTextField field) {

        field.setFont(
                new Font("Segoe UI", Font.PLAIN, 15));

        field.setForeground(grisTexte);
        field.setBackground(grisFond);

        field.setPreferredSize(
                new Dimension(350, 48));

        field.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 48));

        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                new Color(220, 226, 230), 1),
                        new EmptyBorder(10, 14, 10, 14)));
    }

    private void handleLogin() {

        String email = loginField.getText().trim();

        String password = new String(passwordField.getPassword());

        if (email.isEmpty() || password.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Veuillez remplir tous les champs.",
                    "Champs obligatoires",
                    JOptionPane.WARNING_MESSAGE);
            }

            try {
                Optional<Utilisateur> resultas = authService.authentifier(email, password);
                if (resultas.isPresent()) {
                    Utilisateur utilisateur = resultas.get();
                    SessionUtilisateur.connecter(utilisateur);
                    this.dispose();
                    DashboardFrame dashboardFrame = new DashboardFrame();
                    dashboardFrame.setVisible(true);

                } else {
                    JOptionPane.showMessageDialog(
                            this,
                            "Login ou mot de passe incorrect, ou compte désactivé.",
                            "Échec de connexion",
                            JOptionPane.ERROR_MESSAGE);

                    passwordField.setText("");
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                        this,
                        "Une erreur est survenue lors de la connexion.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);

                e.printStackTrace();
            }
                    return;

        }
    



private class ImagePanel extends JPanel {

    private BufferedImage image;

    public ImagePanel() {

        try {

            URL imageURL = getClass().getResource(
                    "/images/dental-clinic.png");

            if (imageURL != null) {

                image = ImageIO.read(imageURL);

            } else {

                System.err.println(
                        "Image introuvable : "
                                + "/images/dental-clinic.png");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        if (image != null) {

            double ratio = Math.max(
                    (double) getWidth() / image.getWidth(),
                    (double) getHeight() / image.getHeight());

            int width = (int) (image.getWidth() * ratio);

            int height = (int) (image.getHeight() * ratio);

            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;

            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            g2.drawImage(
                    image,
                    x,
                    y,
                    width,
                    height,
                    this);

        } else {

            g2.setColor(vertPrincipal);

            g2.fillRect(
                    0,
                    0,
                    getWidth(),
                    getHeight());
        }

        g2.setColor(
                new Color(0, 55, 52, 95));

        g2.fillRect(
                0,
                0,
                getWidth(),
                getHeight());

        g2.dispose();
    }
}}
