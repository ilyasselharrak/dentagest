package com.emsi.dentagest.ui.dashboard.pages;

import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DroitsPatientsRdv;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static com.emsi.dentagest.ui.dashboard.components.DashboardUi.*;

/**
 * Tableau de bord du dentiste : uniquement son propre agenda (règle « agenda imposé »),
 * prochain patient avec ses alertes médicales, activité de la semaine.
 */
public class AccueilDentistePanel extends JPanel {

    private final Utilisateur utilisateur;
    private final RendezVousService rendezVousService = new RendezVousService();

    public AccueilDentistePanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout());
        setBackground(FOND);
        construire();
    }

    private void construire() {
        removeAll();

        Integer agenda = DroitsPatientsRdv.agendaImpose(utilisateur);
        Integer dentisteId = agenda != null ? agenda : utilisateur.getId();
        LocalDate aujourdhui = LocalDate.now();
        LocalDateTime maintenant = LocalDateTime.now();

        List<RendezVous> rdvJour = charger(() -> rendezVousService.listerJour(aujourdhui, dentisteId),
                Collections.emptyList());
        List<RendezVous> rdvSemaine = charger(() -> rendezVousService.listerSemaine(aujourdhui, dentisteId),
                Collections.emptyList());

        Optional<RendezVous> prochain = rdvJour.stream()
                .filter(r -> r.getStatut() == StatutRendezVous.PLANIFIE)
                .filter(r -> !r.getDateHeure().plusMinutes(r.getDuree()).isBefore(maintenant))
                .findFirst();

        long restants = rdvJour.stream()
                .filter(r -> r.getStatut() == StatutRendezVous.PLANIFIE && r.getDateHeure().isAfter(maintenant))
                .count();
        long honoresJour = compter(rdvJour, StatutRendezVous.HONORE);
        long minutesJour = rdvJour.stream()
                .filter(r -> r.getStatut() != StatutRendezVous.ANNULE)
                .mapToLong(RendezVous::getDuree).sum();

        long honoresSemaine = compter(rdvSemaine, StatutRendezVous.HONORE);
        long absentsSemaine = compter(rdvSemaine, StatutRendezVous.ABSENT);
        long termines = honoresSemaine + absentsSemaine;
        String tauxPresence = termines == 0 ? "—" : Math.round(honoresSemaine * 100.0 / termines) + " %";

        // ----- page
        JPanel page = creerPage();
        String nom = utilisateur.getNom() == null ? "" : utilisateur.getNom();
        page.add(creerEntete(salutation() + " Dr " + nom,
                "Votre agenda et l'activité de vos patients en un coup d'œil.", this::construire));
        page.add(espace(24));

        page.add(ligne(110,
                carteKpi(FontAwesomeSolid.CALENDAR_DAY, "Rendez-vous aujourd'hui", String.valueOf(rdvJour.size()),
                        restants + " à venir  •  " + honoresJour + " honorés", VERT),
                carteKpi(FontAwesomeSolid.HOURGLASS_HALF, "Temps de fauteuil", formaterDuree(minutesJour),
                        "Planifié pour la journée", BLEU),
                carteKpi(FontAwesomeSolid.CALENDAR_WEEK, "Cette semaine", String.valueOf(rdvSemaine.size()),
                        honoresSemaine + " honorés  •  " + absentsSemaine + " absents", ORANGE),
                carteKpi(FontAwesomeSolid.USER_CHECK, "Taux de présence", tauxPresence,
                        "Patients venus / RDV terminés", VERT_FONCE)));
        page.add(espace(18));

        page.add(ligneDeux(330,
                carteSection(FontAwesomeSolid.CLOCK, "Mon agenda du jour", rdvJour.size() + " rendez-vous",
                        liste(lignesRdv(rdvJour, false), "Aucun rendez-vous prévu aujourd'hui.")),
                0.6,
                carteSection(FontAwesomeSolid.USER_INJURED, "Prochain patient", null,
                        prochainPatient(prochain.orElse(null)))));
        page.add(espace(18));

        page.add(ligneDeux(260,
                carteSection(FontAwesomeSolid.CHART_BAR, "Rendez-vous de la semaine", "Lundi → samedi",
                        histogrammeSemaine(rdvSemaine, aujourdhui)),
                0.6,
                carteSection(FontAwesomeSolid.CHART_PIE, "Statuts de la semaine", null,
                        repartition(rdvSemaine))));

        add(envelopper(page), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------ sections

    private JComponent prochainPatient(RendezVous r) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        if (r == null) {
            JPanel vide = new JPanel(new GridBagLayout());
            vide.setOpaque(false);
            JLabel l = label("Plus aucun patient en attente aujourd'hui.", 13, Font.PLAIN, TEXTE_CLAIR);
            l.setIcon(icone(FontAwesomeSolid.MUG_HOT, VERT, 18));
            l.setIconTextGap(10);
            vide.add(l);
            return vide;
        }

        Patient p = r.getPatient();

        JPanel identite = new JPanel(new BorderLayout(14, 0));
        identite.setOpaque(false);
        identite.setAlignmentX(Component.LEFT_ALIGNMENT);
        identite.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        JLabel avatar = label(initiales(p), 16, Font.BOLD, VERT_FONCE);
        avatar.setOpaque(true);
        avatar.setBackground(VERT_CLAIR);
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(52, 52));

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(label(p.getPrenom() + " " + p.getNom().toUpperCase(), 16, Font.BOLD, TEXTE));
        textes.add(Box.createVerticalStrut(4));
        Integer age = PatientService.calculerAge(p.getDateNaissance());
        textes.add(label("Dossier " + p.getNumeroDossier() + (age != null ? "  •  " + age + " ans" : ""),
                12, Font.PLAIN, TEXTE_CLAIR));

        identite.add(avatar, BorderLayout.WEST);
        identite.add(textes, BorderLayout.CENTER);
        panel.add(identite);
        panel.add(Box.createVerticalStrut(14));

        JPanel infos = new JPanel(new GridLayout(1, 2, 10, 0));
        infos.setOpaque(false);
        infos.setAlignmentX(Component.LEFT_ALIGNMENT);
        infos.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        infos.add(tuile("Heure", r.getDateHeure().format(HEURE) + "  (" + r.getDuree() + " min)", VERT));
        infos.add(tuile("Téléphone", vide(p.getTelephone()) ? "—" : p.getTelephone(), BLEU));
        panel.add(infos);
        panel.add(Box.createVerticalStrut(10));

        panel.add(info(FontAwesomeSolid.STETHOSCOPE, "Motif",
                vide(r.getMotif()) ? "Non précisé" : r.getMotif(), TEXTE));

        // alertes médicales (le dentiste a accès au dossier médical)
        if (DroitsPatientsRdv.peutVoirDossierMedical(utilisateur)) {
            if (!vide(p.getAllergies())) {
                panel.add(Box.createVerticalStrut(8));
                panel.add(info(FontAwesomeSolid.EXCLAMATION_TRIANGLE, "Allergies", p.getAllergies(), ROUGE));
            }
            if (!vide(p.getAntecedents())) {
                panel.add(Box.createVerticalStrut(8));
                panel.add(info(FontAwesomeSolid.NOTES_MEDICAL, "Antécédents", p.getAntecedents(), ORANGE));
            }
        }
        return panel;
    }

    private JComponent info(FontAwesomeSolid icone, String titre, String texte, Color couleur) {
        JPanel ligne = new JPanel(new BorderLayout(10, 0));
        ligne.setOpaque(false);
        ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        ligne.setBorder(new EmptyBorder(2, 2, 2, 2));

        JLabel ic = new JLabel(icone(icone, couleur, 14));
        ic.setVerticalAlignment(SwingConstants.TOP);
        JLabel l = new JLabel("<html><b>" + titre + " :</b> " + echapper(abreger(texte, 90)) + "</html>");
        l.setFont(new Font(POLICE, Font.PLAIN, 12));
        l.setForeground(couleur == TEXTE ? TEXTE : couleur.darker());

        ligne.add(ic, BorderLayout.WEST);
        ligne.add(l, BorderLayout.CENTER);
        return ligne;
    }

    private JComponent histogrammeSemaine(List<RendezVous> rdvSemaine, LocalDate aujourdhui) {
        List<String> libelles = new ArrayList<>();
        List<Double> valeurs = new ArrayList<>();
        int index = -1;
        for (int i = 0; i < 6; i++) {
            DayOfWeek jour = DayOfWeek.MONDAY.plus(i);
            String lib = jour.getDisplayName(TextStyle.SHORT, Locale.FRENCH);
            libelles.add(lib.substring(0, 1).toUpperCase(Locale.FRENCH) + lib.substring(1));
            long n = rdvSemaine.stream()
                    .filter(r -> r.getStatut() != StatutRendezVous.ANNULE)
                    .filter(r -> r.getDateHeure().getDayOfWeek() == jour)
                    .count();
            valeurs.add((double) n);
            if (aujourdhui.getDayOfWeek() == jour) {
                index = i;
            }
        }
        return new Histogramme(libelles, valeurs, VERT, index, false);
    }

    private JComponent repartition(List<RendezVous> rdvs) {
        List<String> libelles = new ArrayList<>();
        List<Long> valeurs = new ArrayList<>();
        List<Color> couleurs = new ArrayList<>();
        for (StatutRendezVous s : StatutRendezVous.values()) {
            libelles.add(RendezVousService.libelle(s));
            valeurs.add(compter(rdvs, s));
            couleurs.add(couleurStatut(s));
        }
        return barresHorizontales(libelles, valeurs, couleurs);
    }

    // ------------------------------------------------------------------ utilitaires

    private static long compter(List<RendezVous> rdvs, StatutRendezVous statut) {
        return rdvs.stream().filter(r -> r.getStatut() == statut).count();
    }

    private static String formaterDuree(long minutes) {
        if (minutes == 0) {
            return "0 min";
        }
        long h = minutes / 60;
        long m = minutes % 60;
        return h == 0 ? m + " min" : h + " h " + (m < 10 ? "0" : "") + m;
    }

    private static String initiales(Patient p) {
        String a = vide(p.getPrenom()) ? "" : p.getPrenom().substring(0, 1);
        String b = vide(p.getNom()) ? "" : p.getNom().substring(0, 1);
        return (a + b).toUpperCase(Locale.FRENCH);
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private static String abreger(String s, int max) {
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() <= max ? t : t.substring(0, max - 1) + "…";
    }

    private static String echapper(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
