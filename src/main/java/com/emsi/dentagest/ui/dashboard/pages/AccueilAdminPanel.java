package com.emsi.dentagest.ui.dashboard.pages;

import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.FacturationService;
import com.emsi.dentagest.service.FacturationService.StatistiqueMensuelle;
import com.emsi.dentagest.service.FacturationService.StatistiquesFinancieres;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;
import com.emsi.dentagest.service.UtilisateurService;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static com.emsi.dentagest.ui.dashboard.components.DashboardUi.*;

/**
 * Tableau de bord de l'administrateur : vue globale du cabinet
 * (comptes, patients, activité du jour, finances, répartition des rendez-vous du mois).
 */
public class AccueilAdminPanel extends JPanel {

    private final Utilisateur utilisateur;

    private final UtilisateurService utilisateurService = new UtilisateurService();
    private final PatientService patientService = new PatientService();
    private final RendezVousService rendezVousService = new RendezVousService();
    private final FacturationService facturationService = new FacturationService();

    public AccueilAdminPanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout());
        setBackground(FOND);
        construire();
    }

    private void construire() {
        removeAll();

        // ----- données
        List<Utilisateur> utilisateurs = charger(utilisateurService::obtenirTous, Collections.emptyList());
        long actifs = utilisateurs.stream().filter(Utilisateur::isActif).count();
        long nbAdmins = compterRole(utilisateurs, Role.ADMINISTRATEUR);
        long nbDentistes = compterRole(utilisateurs, Role.DENTISTE);
        long nbSecretaires = compterRole(utilisateurs, Role.SECRETAIRE);

        long patients = charger(patientService::compterPatientsActifs, 0L);
        List<RendezVous> rdvJour = charger(() -> rendezVousService.listerJour(LocalDate.now(), null),
                Collections.emptyList());
        StatistiquesFinancieres stats = charger(facturationService::calculerStatistiquesFinancieres, null);

        LocalDate debutMois = LocalDate.now().withDayOfMonth(1);
        LocalDate finMois = debutMois.plusMonths(1).minusDays(1);
        Map<StatutRendezVous, Long> rdvMois = charger(
                () -> rendezVousService.compterParStatut(debutMois, finMois), Collections.emptyMap());

        // ----- page
        JPanel page = creerPage();

        String prenom = utilisateur.getPrenom() == null ? "" : utilisateur.getPrenom();
        page.add(creerEntete(salutation() + " " + prenom,
                "Vue d'ensemble du cabinet : comptes, activité et finances.", this::actualiser));
        page.add(espace(24));

        long planifiesJour = rdvJour.stream().filter(r -> r.getStatut() == StatutRendezVous.PLANIFIE).count();

        page.add(ligne(110,
                carteKpi(FontAwesomeSolid.USERS, "Utilisateurs", String.valueOf(utilisateurs.size()),
                        actifs + " actifs  •  " + (utilisateurs.size() - actifs) + " désactivés", BLEU),
                carteKpi(FontAwesomeSolid.USER_INJURED, "Patients actifs", String.valueOf(patients),
                        "Dossiers non archivés", VERT),
                carteKpi(FontAwesomeSolid.CALENDAR_CHECK, "Rendez-vous aujourd'hui", String.valueOf(rdvJour.size()),
                        planifiesJour + " encore prévus", ORANGE),
                carteKpi(FontAwesomeSolid.COINS, "Chiffre d'affaires",
                        stats == null ? "—" : formaterDh(stats.getChiffreAffairesTotal()),
                        stats == null ? "Données indisponibles"
                                : "Encaissé : " + formaterDh(stats.getTotalPaiementsRecus()), VERT_FONCE)));
        page.add(espace(18));

        // ----- graphique CA + répartition des rendez-vous du mois
        page.add(ligneDeux(290,
                carteSection(FontAwesomeSolid.CHART_BAR, "Chiffre d'affaires mensuel",
                        "6 derniers mois", graphiqueCa(stats)),
                0.6,
                carteSection(FontAwesomeSolid.CHART_PIE, "Rendez-vous du mois",
                        rdvMois.values().stream().mapToLong(Long::longValue).sum() + " au total",
                        repartitionStatuts(rdvMois))));
        page.add(espace(18));

        // ----- agenda global du jour + équipe / finances
        page.add(ligneDeux(320,
                carteSection(FontAwesomeSolid.CLOCK, "Agenda du cabinet aujourd'hui",
                        rdvJour.size() + " rendez-vous",
                        liste(lignesRdv(rdvJour, true), "Aucun rendez-vous prévu aujourd'hui.")),
                0.6,
                carteSection(FontAwesomeSolid.USER_SHIELD, "Équipe & recouvrement", null,
                        equipeEtFinances(nbAdmins, nbDentistes, nbSecretaires, stats))));

        add(envelopper(page), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void actualiser() {
        construire();
    }

    // ------------------------------------------------------------------ sections

    private JComponent graphiqueCa(StatistiquesFinancieres stats) {
        List<String> libelles = new ArrayList<>();
        List<Double> valeurs = new ArrayList<>();
        if (stats != null) {
            List<StatistiqueMensuelle> mensuel = new ArrayList<>(stats.getStatistiquesMensuelles());
            if (mensuel.size() > 6) {
                mensuel = mensuel.subList(0, 6);
            }
            // la liste du service est du plus récent au plus ancien : on remet dans l'ordre chronologique
            for (int i = mensuel.size() - 1; i >= 0; i--) {
                StatistiqueMensuelle sm = mensuel.get(i);
                libelles.add(sm.getLibelleMois());
                valeurs.add(sm.getChiffreAffaires());
            }
        }
        return new Histogramme(libelles, valeurs, VERT, libelles.size() - 1, true);
    }

    private JComponent repartitionStatuts(Map<StatutRendezVous, Long> rdvMois) {
        List<String> libelles = new ArrayList<>();
        List<Long> valeurs = new ArrayList<>();
        List<Color> couleurs = new ArrayList<>();
        for (StatutRendezVous s : StatutRendezVous.values()) {
            libelles.add(RendezVousService.libelle(s));
            valeurs.add(rdvMois.getOrDefault(s, 0L));
            couleurs.add(couleurStatut(s));
        }
        return barresHorizontales(libelles, valeurs, couleurs);
    }

    private JComponent equipeEtFinances(long admins, long dentistes, long secretaires,
                                        StatistiquesFinancieres stats) {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setOpaque(false);

        panel.add(barresHorizontales(
                List.of("Administrateurs", "Dentistes", "Secrétaires"),
                List.of(admins, dentistes, secretaires),
                List.of(VERT_FONCE, VERT, BLEU)), BorderLayout.NORTH);

        JPanel finances = new JPanel(new GridLayout(2, 2, 10, 10));
        finances.setOpaque(false);
        finances.add(tuile("Impayés", stats == null ? "—" : formaterDh(stats.getTotalMontantsImpayes()), ROUGE));
        finances.add(tuile("En retard", stats == null ? "—" : stats.getNombreEnRetard() + " facture(s)", ORANGE));
        finances.add(tuile("Payées", stats == null ? "—" : stats.getNombrePayees() + " / " + stats.getNombreFactures(), VERT));
        finances.add(tuile("Remboursements", stats == null ? "—" : formaterDh(stats.getTotalRemboursements()), BLEU));
        panel.add(finances, BorderLayout.CENTER);
        return panel;
    }

    // ------------------------------------------------------------------ utilitaires

    private static long compterRole(List<Utilisateur> utilisateurs, Role role) {
        return utilisateurs.stream().filter(u -> u.getRole() == role).count();
    }
}
