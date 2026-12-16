package com.emsi.dentagest.ui.rdv;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DroitsPatientsRdv;
import com.emsi.dentagest.service.RendezVousService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * EF-13 : liste des rendez-vous du jour au démarrage, et alerte dans l'application
 * 15 minutes avant chaque rendez-vous.
 * <p>
 * Un {@link javax.swing.Timer} (exécuté dans le thread Swing) vérifie toutes les 30 secondes
 * les RDV qui commencent dans les 15 prochaines minutes ; chaque RDV n'est signalé qu'une fois.
 */
public class AlerteRendezVous {

    public static final int MINUTES_AVANT = 15;
    private static final int INTERVALLE_MS = 30_000;
    private static final int DUREE_AFFICHAGE_MS = 60_000;
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final JFrame fenetre;
    private final RendezVousService rendezVousService;
    private final Integer agendaImpose;
    private final Set<Integer> dejaSignales = new HashSet<>();
    private final List<JDialog> notificationsOuvertes = new ArrayList<>();
    private final Timer minuterie;

    private AlerteRendezVous(JFrame fenetre, RendezVousService rendezVousService, Utilisateur utilisateur) {
        this.fenetre = fenetre;
        this.rendezVousService = rendezVousService;
        this.agendaImpose = DroitsPatientsRdv.agendaImpose(utilisateur);
        this.minuterie = new Timer(INTERVALLE_MS, e -> verifier());
        this.minuterie.setInitialDelay(2_000);
    }

    /** Démarre la surveillance. Appeler {@link #arreter()} à la déconnexion. */
    public static AlerteRendezVous demarrer(JFrame fenetre, RendezVousService service, Utilisateur utilisateur) {
        AlerteRendezVous alerte = new AlerteRendezVous(fenetre, service, utilisateur);
        alerte.minuterie.start();
        return alerte;
    }

    public void arreter() {
        minuterie.stop();
        new ArrayList<>(notificationsOuvertes).forEach(JDialog::dispose);
    }

    private void verifier() {
        try {
            for (RendezVous r : rendezVousService.listerProchains(MINUTES_AVANT, agendaImpose)) {
                if (dejaSignales.add(r.getId())) {
                    afficherNotification(r);
                }
            }
        } catch (DentaGestException e) {
            // Base momentanément indisponible : on réessaiera au prochain passage, sans bloquer l'utilisateur.
            System.err.println("Alerte RDV : " + e.getMessage());
        }
    }

    private void afficherNotification(RendezVous r) {
        long minutes = Math.max(0, (Duration.between(LocalDateTime.now(), r.getDateHeure()).getSeconds() + 59) / 60);
        JDialog notification = new JDialog(fenetre);
        notification.setUndecorated(true);
        notification.setAlwaysOnTop(true);
        notification.setFocusableWindowState(false); // ne vole pas le focus de la saisie en cours

        JPanel contenu = new JPanel(new BorderLayout(10, 4));
        contenu.setBackground(new Color(255, 248, 225));
        contenu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, new Color(245, 124, 0)),
                BorderFactory.createEmptyBorder(10, 12, 10, 14)));
        JLabel titre = new JLabel("⏰ Rendez-vous " + (minutes <= 1 ? "maintenant" : "dans " + minutes + " min"));
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 13f));
        JLabel detail = new JLabel("<html>" + r.getDateHeure().format(FORMAT_HEURE) + " — <b>"
                + echapper(r.getPatient().getNom().toUpperCase() + " " + r.getPatient().getPrenom()) + "</b><br>"
                + "Dr " + echapper(r.getDentiste().getNom())
                + (r.getMotif() == null ? "" : " · " + echapper(r.getMotif())) + "</html>");
        JLabel fermer = new JLabel("✕");
        fermer.setVerticalAlignment(SwingConstants.TOP);
        contenu.add(titre, BorderLayout.NORTH);
        contenu.add(detail, BorderLayout.CENTER);
        contenu.add(fermer, BorderLayout.EAST);
        contenu.setToolTipText("Cliquer pour fermer");
        contenu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                fermerNotification(notification);
            }
        });

        notification.setContentPane(contenu);
        notification.pack();
        notification.setSize(Math.max(320, notification.getWidth()), notification.getHeight());
        notificationsOuvertes.add(notification);
        placerNotifications();
        notification.setVisible(true);
        Toolkit.getDefaultToolkit().beep();

        Timer fermeture = new Timer(DUREE_AFFICHAGE_MS, e -> fermerNotification(notification));
        fermeture.setRepeats(false);
        fermeture.start();
    }

    private void fermerNotification(JDialog notification) {
        notification.dispose();
        notificationsOuvertes.remove(notification);
        placerNotifications();
    }

    /** Empile les notifications en bas à droite de l'écran. */
    private void placerNotifications() {
        Rectangle ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int y = ecran.y + ecran.height - 16;
        for (int i = notificationsOuvertes.size() - 1; i >= 0; i--) {
            JDialog n = notificationsOuvertes.get(i);
            y -= n.getHeight();
            n.setLocation(ecran.x + ecran.width - n.getWidth() - 16, y);
            y -= 8;
        }
    }

    // ------------------------------------------------------------------ RDV du jour au démarrage

    /** Affiche la liste des rendez-vous du jour (agenda du dentiste connecté, ou tous). */
    public static void afficherRendezVousDuJour(Component parent, RendezVousService service, Utilisateur utilisateur) {
        List<RendezVous> rdvs;
        try {
            rdvs = service.listerJour(LocalDate.now(), DroitsPatientsRdv.agendaImpose(utilisateur));
        } catch (DentaGestException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (rdvs.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "Aucun rendez-vous aujourd'hui.",
                    "Rendez-vous du jour", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        DefaultTableModel modele = new DefaultTableModel(
                new String[]{"Heure", "Durée", "Patient", "Dentiste", "Motif", "Statut"}, 0) {
            @Override
            public boolean isCellEditable(int l, int c) {
                return false;
            }
        };
        for (RendezVous r : rdvs) {
            modele.addRow(new Object[]{r.getDateHeure().format(FORMAT_HEURE), r.getDuree() + " min",
                    r.getPatient().getNom().toUpperCase() + " " + r.getPatient().getPrenom(),
                    "Dr " + r.getDentiste().getNom(), r.getMotif() == null ? "" : r.getMotif(),
                    RendezVousService.libelle(r.getStatut())});
        }
        JTable table = new JTable(modele);
        table.setRowHeight(22);
        JScrollPane defilement = new JScrollPane(table);
        defilement.setPreferredSize(new Dimension(640, Math.min(360, 40 + rdvs.size() * 22)));
        JOptionPane.showMessageDialog(parent, defilement,
                "Rendez-vous du jour (" + rdvs.size() + ")", JOptionPane.PLAIN_MESSAGE);
    }

    private static String echapper(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
