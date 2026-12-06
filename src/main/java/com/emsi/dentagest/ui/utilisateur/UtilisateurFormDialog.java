package com.emsi.dentagest.ui.utilisateur;

import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class UtilisateurFormDialog extends JDialog {

    private static final Color VERT_FONCE = new Color(13, 75, 62);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color TEXTE = new Color(45, 55, 52);
    private static final Color TEXTE_CLAIR = new Color(120, 135, 130);
    private static final Color GRIS_FOND = new Color(248, 250, 252);
    private static final Color BORDURE = new Color(220, 228, 224);

    private static final int LARGEUR = 540;
    private static final int HAUTEUR_CHAMP = 46;

    private final JTextField nomField = new JTextField();
    private final JTextField prenomField = new JTextField();
    private final JTextField loginField = new JTextField();
    private final JComboBox<Role> roleCombo = new JComboBox<>(Role.values());

    private final JPasswordField motDePasseField = new JPasswordField();
    private final JTextField specialiteField = new JTextField();
    private final JTextField numeroOrdreField = new JTextField();

    private final JPanel panelDentiste = new CartePanel(new Color(240, 248, 245), new Color(214, 232, 225));

    private final Utilisateur utilisateurExistant;
    private Utilisateur utilisateurResultat;

    private boolean valide = false;

    public UtilisateurFormDialog(Window parent, String titre, Utilisateur utilisateur) {
        super(parent, titre, Dialog.ModalityType.APPLICATION_MODAL);

        this.utilisateurExistant = utilisateur;

        construireInterface();

        if (utilisateurExistant != null) {
            remplirFormulaire();
        }

        configurerEvenements();
        mettreAJourChampsDentiste();

        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void construireInterface() {

        boolean creation = utilisateurExistant == null;

        JPanel principal = new JPanel(new BorderLayout(0, 22)) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(LARGEUR, d.height);
            }
        };
        principal.setBackground(Color.WHITE);
        principal.setBorder(new EmptyBorder(28, 32, 24, 32));

        JPanel entete = new JPanel();
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.setOpaque(false);

        JLabel titre = new JLabel(creation ? "Ajouter un utilisateur" : "Modifier un utilisateur");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titre.setForeground(VERT_FONCE);
        titre.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sousTitre = new JLabel(creation
                ? "Renseignez les informations du nouveau compte."
                : "Mettez à jour les informations du compte.");
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sousTitre.setForeground(TEXTE_CLAIR);
        sousTitre.setAlignmentX(Component.LEFT_ALIGNMENT);

        entete.add(titre);
        entete.add(Box.createVerticalStrut(4));
        entete.add(sousTitre);

        JPanel centre = new JPanel();
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        centre.setOpaque(false);

        centre.add(creerLigne(
                creerGroupe("Nom *", encapsuler(nomField, "Nom de famille", null)),
                creerGroupe("Prénom *", encapsuler(prenomField, "Prénom", null))));
        centre.add(Box.createVerticalStrut(16));

        centre.add(creerGroupe("Identifiant de connexion *", encapsuler(loginField, "Identifiant", null)));
        centre.add(Box.createVerticalStrut(16));

        styliserCombo();
        centre.add(creerGroupe("Rôle *", roleCombo));

        centre.add(Box.createVerticalStrut(16));

        motDePasseField.setEchoChar('•');

        centre.add(creerGroupe(
                creation ? "Mot de passe *" : "Nouveau mot de passe (facultatif)",
                encapsuler(
                        motDePasseField,
                        creation ? "Mot de passe" : "Laisser vide pour conserver l'ancien",
                        null)));

        panelDentiste.setLayout(new BoxLayout(panelDentiste, BoxLayout.Y_AXIS));
        panelDentiste.setBorder(new EmptyBorder(16, 18, 18, 18));
        panelDentiste.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titreDentiste = new JLabel("Informations du dentiste");
        titreDentiste.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titreDentiste.setForeground(VERT_FONCE);
        titreDentiste.setAlignmentX(Component.LEFT_ALIGNMENT);

        panelDentiste.add(titreDentiste);
        panelDentiste.add(Box.createVerticalStrut(12));
        panelDentiste.add(creerLigne(
                creerGroupe("Spécialité *", encapsuler(specialiteField, "Spécialité", null)),
                creerGroupe("N° d'ordre *", encapsuler(numeroOrdreField, "Numéro d'ordre", null))));

        centre.add(Box.createVerticalStrut(20));
        centre.add(panelDentiste);

        BoutonModerne boutonEnregistrer = new BoutonModerne("Enregistrer", VERT, Color.WHITE);
        BoutonModerne boutonAnnuler = new BoutonModerne("Annuler", new Color(232, 238, 235), VERT_FONCE);

        boutonEnregistrer.addActionListener(e -> enregistrer());
        boutonAnnuler.addActionListener(e -> dispose());

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);
        boutons.add(boutonAnnuler);
        boutons.add(boutonEnregistrer);

        principal.add(entete, BorderLayout.NORTH);
        principal.add(centre, BorderLayout.CENTER);
        principal.add(boutons, BorderLayout.SOUTH);

        setContentPane(principal);
        getRootPane().setDefaultButton(boutonEnregistrer);

        mettreAJourChampsDentiste();
    }

    private JPanel creerGroupe(String texte, JComponent composant) {

        JPanel groupe = new JPanel();
        groupe.setLayout(new BoxLayout(groupe, BoxLayout.Y_AXIS));
        groupe.setOpaque(false);
        groupe.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(texte);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(TEXTE);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        composant.setAlignmentX(Component.LEFT_ALIGNMENT);
        composant.setMaximumSize(new Dimension(Integer.MAX_VALUE, HAUTEUR_CHAMP));

        groupe.add(label);
        groupe.add(Box.createVerticalStrut(6));
        groupe.add(composant);

        return groupe;
    }

    private JPanel creerLigne(JComponent gauche, JComponent droite) {

        JPanel ligne = new JPanel(new GridLayout(1, 2, 14, 0));
        ligne.setOpaque(false);
        ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
        ligne.add(gauche);
        ligne.add(droite);

        return ligne;
    }

    private ChampPanel encapsuler(JTextField champ, String placeholder, JComponent droite) {
        return new ChampPanel(champ, placeholder, droite);
    }

    private void styliserCombo() {
        roleCombo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        roleCombo.setBackground(Color.WHITE);
        roleCombo.setPreferredSize(new Dimension(200, HAUTEUR_CHAMP));
    }

    private void configurerEvenements() {

        roleCombo.addActionListener(e -> mettreAJourChampsDentiste());

        if (utilisateurExistant != null) {
            roleCombo.setEnabled(false);
        }
    }

    private void mettreAJourChampsDentiste() {

        boolean estDentiste = roleCombo.getSelectedItem() == Role.DENTISTE;

        panelDentiste.setVisible(estDentiste);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private void remplirFormulaire() {

        nomField.setText(utilisateurExistant.getNom());
        prenomField.setText(utilisateurExistant.getPrenom());
        loginField.setText(utilisateurExistant.getLogin());

        roleCombo.setSelectedItem(utilisateurExistant.getRole());

        if (utilisateurExistant instanceof Dentiste) {

            Dentiste dentiste = (Dentiste) utilisateurExistant;

            specialiteField.setText(dentiste.getSpecialite());
            numeroOrdreField.setText(dentiste.getNumeroOrdre());
        }
    }

    private void enregistrer() {

        String nom = nomField.getText().trim();
        String prenom = prenomField.getText().trim();
        String login = loginField.getText().trim();
        String specialite = specialiteField.getText().trim();
        String numeroOrdre = numeroOrdreField.getText().trim();

        Role role = (Role) roleCombo.getSelectedItem();

        if (nom.isEmpty() || prenom.isEmpty() || login.isEmpty()) {
            afficherErreur("Veuillez remplir tous les champs obligatoires.");
            return;
        }

        boolean creation = utilisateurExistant == null;
        boolean dentiste = creation
                ? role == Role.DENTISTE
                : utilisateurExistant instanceof Dentiste;

        String motDePasse = new String(motDePasseField.getPassword());

        if (creation && motDePasse.isBlank()) {
            afficherErreur("Le mot de passe est obligatoire.");
            return;
        }

        if (dentiste && (specialite.isEmpty() || numeroOrdre.isEmpty())) {
            afficherErreur("Veuillez renseigner la spécialité et le numéro d'ordre.");
            return;
        }

        if (creation) {

            if (dentiste) {

                Dentiste nouveau = new Dentiste();
                nouveau.setNom(nom);
                nouveau.setPrenom(prenom);
                nouveau.setLogin(login);
                nouveau.setRole(Role.DENTISTE);
                nouveau.setSpecialite(specialite);
                nouveau.setNumeroOrdre(numeroOrdre);

                utilisateurResultat = nouveau;

            } else {

                Utilisateur nouveau = new Utilisateur();
                nouveau.setNom(nom);
                nouveau.setPrenom(prenom);
                nouveau.setLogin(login);
                nouveau.setRole(role);

                utilisateurResultat = nouveau;
            }

        } else {

            utilisateurExistant.setNom(nom);
            utilisateurExistant.setPrenom(prenom);
            utilisateurExistant.setLogin(login);

            if (dentiste) {
                Dentiste existant = (Dentiste) utilisateurExistant;
                existant.setSpecialite(specialite);
                existant.setNumeroOrdre(numeroOrdre);
            }

            utilisateurResultat = utilisateurExistant;
        }

        valide = true;
        dispose();
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Erreur de saisie",
                JOptionPane.WARNING_MESSAGE);
    }

    public boolean estValide() {
        return valide;
    }

    public Utilisateur getUtilisateur() {
        return utilisateurResultat;
    }

    public String getMotDePasse() {
        return new String(motDePasseField.getPassword());
    }

    private static class CartePanel extends JPanel {

        private final Color fond;
        private final Color bordure;

        CartePanel(Color fond, Color bordure) {
            this.fond = fond;
            this.bordure = bordure;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(bordure);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class ChampPanel extends JPanel {

        private final JTextField champ;
        private final String placeholder;
        private boolean focus = false;

        ChampPanel(JTextField champ, String placeholder, JComponent droite) {
            this.champ = champ;
            this.placeholder = placeholder;

            setLayout(new BorderLayout(8, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            setPreferredSize(new Dimension(200, HAUTEUR_CHAMP));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, HAUTEUR_CHAMP));

            champ.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            champ.setForeground(TEXTE);
            champ.setCaretColor(VERT);
            champ.setOpaque(false);
            champ.setBorder(null);

            champ.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focus = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focus = false;
                    repaint();
                }
            });

            add(champ, BorderLayout.CENTER);
            if (droite != null) {
                add(droite, BorderLayout.EAST);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth() - 1;
            int h = getHeight() - 1;

            g2.setColor(focus ? Color.WHITE : GRIS_FOND);
            g2.fillRoundRect(0, 0, w, h, 12, 12);

            g2.setColor(focus ? VERT : BORDURE);
            g2.setStroke(new BasicStroke(focus ? 2f : 1f));
            g2.drawRoundRect(0, 0, w, h, 12, 12);

            if (champ.getDocument().getLength() == 0) {
                g2.setFont(champ.getFont());
                g2.setColor(new Color(155, 165, 175));
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(placeholder, getInsets().left, y);
            }

            g2.dispose();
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

            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(130, 42));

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

            g2.setColor(survol ? assombrir(base, 0.1f) : base);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

            g2.setFont(getFont());
            g2.setColor(texte);
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), x, y);

            g2.dispose();
        }

        private static Color assombrir(Color c, float ratio) {
            return new Color(
                    (int) (c.getRed() * (1 - ratio)),
                    (int) (c.getGreen() * (1 - ratio)),
                    (int) (c.getBlue() * (1 - ratio)));
        }
    }
}