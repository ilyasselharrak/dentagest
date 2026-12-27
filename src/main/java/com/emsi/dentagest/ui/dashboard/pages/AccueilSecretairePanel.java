package com.emsi.dentagest.ui.dashboard.pages;

import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutFacture;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.model.TypePaiement;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.FacturationService;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static com.emsi.dentagest.ui.dashboard.components.DashboardUi.*;

/**
 * Tableau de bord de la secrétaire : accueil des patients (agenda global du jour),
 * occupation des dentistes, encaissements du jour et factures à relancer.
 */
public class AccueilSecretairePanel extends JPanel {

    private static final DateTimeFormatter DATE_COURTE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int FACTURES_MAX = 8;

    private final Utilisateur utilisateur;

    private final PatientService patientService = new PatientService();
    private final RendezVousService rendezVousService = new RendezVousService();
    private final FacturationService facturationService = new FacturationService();

    public AccueilSecretairePanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout());
        setBackground(FOND);
        construire();
    }

    private void construire() {
        removeAll();

        LocalDate aujourdhui = LocalDate.now();

        List<RendezVous> rdvJour = charger(() -> rendezVousService.listerJour(aujourdhui, null),
                Collections.emptyList());
        List<RendezVous> prochaineHeure = charger(() -> rendezVousService.listerProchains(60, null),
                Collections.emptyList());
        List<Dentiste> dentistes = charger(rendezVousService::listerDentistes, Collections.emptyList());
        long patients = charger(patientService::compterPatientsActifs, 0L);

        List<Paiement> transactions = charger(facturationService::obtenirHistoriqueTransactions,
                Collections.emptyList());
        double encaisseJour = 0;
        int nbEncaissements = 0;
        for (Paiement p : transactions) {
            if (p.getDate() != null && p.getDate().toLocalDate().equals(aujourdhui)) {
                if (p.getType() == TypePaiement.REMBOURSEMENT) {
                    encaisseJour -= p.getMontant();
                } else {
                    encaisseJour += p.getMontant();
                    nbEncaissements++;
                }
            }
        }

        List<FactureARelancer> aRelancer = charger(this::facturesARelancer, Collections.emptyList());
        double totalARelancer = aRelancer.stream().mapToDouble(FactureARelancer::reste).sum();

        long planifies = rdvJour.stream().filter(r -> r.getStatut() == StatutRendezVous.PLANIFIE).count();

        // ----- page
        JPanel page = creerPage();
        String prenom = utilisateur.getPrenom() == null ? "" : utilisateur.getPrenom();
        page.add(creerEntete(salutation() + " " + prenom,
                "Accueil des patients, agenda du cabinet et suivi des encaissements.", this::construire));
        page.add(espace(24));

        page.add(ligne(110,
                carteKpi(FontAwesomeSolid.CALENDAR_DAY, "Rendez-vous aujourd'hui", String.valueOf(rdvJour.size()),
                        planifies + " encore prévus", VERT),
                carteKpi(FontAwesomeSolid.BELL, "Dans l'heure", String.valueOf(prochaineHeure.size()),
                        prochainArrivee(prochaineHeure), ORANGE),
                carteKpi(FontAwesomeSolid.HAND_HOLDING_USD, "Encaissé aujourd'hui", formaterDh(encaisseJour),
                        nbEncaissements + " paiement(s) enregistré(s)", VERT_FONCE),
                carteKpi(FontAwesomeSolid.USER_INJURED, "Patients actifs", String.valueOf(patients),
                        "Fichier patients du cabinet", BLEU)));
        page.add(espace(18));

        page.add(ligneDeux(340,
                carteSection(FontAwesomeSolid.CLOCK, "Agenda du cabinet aujourd'hui",
                        rdvJour.size() + " rendez-vous",
                        liste(lignesRdv(rdvJour, true), "Aucun rendez-vous prévu aujourd'hui.")),
                0.6,
                carteSection(FontAwesomeSolid.USER_MD, "Occupation des dentistes", "Aujourd'hui",
                        occupationDentistes(dentistes, rdvJour))));
        page.add(espace(18));

        page.add(ligneDeux(300,
                carteSection(FontAwesomeSolid.FILE_INVOICE_DOLLAR, "Factures à relancer",
                        aRelancer.isEmpty() ? null : "Reste dû : " + formaterDh(totalARelancer),
                        liste(lignesFactures(aRelancer), "Aucune facture en attente de paiement.")),
                0.6,
                carteSection(FontAwesomeSolid.CHART_PIE, "Statuts des rendez-vous du jour", null,
                        repartitionJour(rdvJour))));

        add(envelopper(page), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------ données

    private record FactureARelancer(Facture facture, double reste, StatutFacture statut) {
    }

    /** Factures non soldées, les plus anciennes échéances d'abord. */
    private List<FactureARelancer> facturesARelancer() {
        List<Facture> candidates = new ArrayList<>(facturationService.obtenirToutesFactures());
        candidates.removeIf(f -> f.getStatut() == StatutFacture.PAYEE || f.getStatut() == StatutFacture.ANNULEE);
        candidates.sort(Comparator.comparing(
                (Facture f) -> f.getDateEcheance() == null ? LocalDate.MAX : f.getDateEcheance()));

        List<FactureARelancer> resultat = new ArrayList<>();
        for (Facture f : candidates) {
            double paye = facturationService.calculerMontantPaye(f.getId());
            double reste = facturationService.calculerResteAPayer(f);
            if (reste > 0.009) {
                resultat.add(new FactureARelancer(f, reste, facturationService.determinerStatut(f, paye)));
            }
            if (resultat.size() >= FACTURES_MAX) {
                break;
            }
        }
        return resultat;
    }

    // ------------------------------------------------------------------ sections

    private List<JPanel> lignesFactures(List<FactureARelancer> factures) {
        List<JPanel> lignes = new ArrayList<>();
        for (FactureARelancer fr : factures) {
            Facture f = fr.facture();
            Patient p = f.getConsultation() != null ? f.getConsultation().getPatient() : null;
            String patient = p == null ? "Patient inconnu" : p.getPrenom() + " " + p.getNom().toUpperCase();
            String echeance = f.getDateEcheance() == null ? "sans échéance"
                    : "échéance " + f.getDateEcheance().format(DATE_COURTE);

            JLabel badge = switch (fr.statut()) {
                case EN_RETARD -> badge("En retard", teinte(ROUGE), ROUGE.darker());
                case PARTIELLEMENT_PAYEE -> badge("Partielle", teinte(BLEU), BLEU.darker());
                default -> badge("Non payée", teinte(ORANGE), ORANGE.darker());
            };

            lignes.add(ligneListe(formaterCourt(fr.reste()) + " DH", patient,
                    f.getNumero() + "  •  " + echeance, badge));
        }
        return lignes;
    }

    private JComponent occupationDentistes(List<Dentiste> dentistes, List<RendezVous> rdvJour) {
        if (dentistes.isEmpty()) {
            return liste(List.of(), "Aucun dentiste actif.");
        }
        long ouverture = Duration.between(RendezVousService.HEURE_OUVERTURE, RendezVousService.HEURE_FERMETURE)
                .toMinutes();

        List<String> libelles = new ArrayList<>();
        List<Long> valeurs = new ArrayList<>();
        List<Color> couleurs = new ArrayList<>();
        Color[] palette = {VERT, BLEU, ORANGE, VERT_FONCE};

        for (int i = 0; i < dentistes.size(); i++) {
            Dentiste d = dentistes.get(i);
            long nb = rdvJour.stream()
                    .filter(r -> r.getDentiste() != null && r.getDentiste().getId() == d.getId())
                    .filter(r -> r.getStatut() != StatutRendezVous.ANNULE)
                    .count();
            long minutes = rdvJour.stream()
                    .filter(r -> r.getDentiste() != null && r.getDentiste().getId() == d.getId())
                    .filter(r -> r.getStatut() != StatutRendezVous.ANNULE)
                    .mapToLong(RendezVous::getDuree).sum();
            long pct = ouverture == 0 ? 0 : Math.round(minutes * 100.0 / ouverture);
            libelles.add("Dr " + d.getNom() + "  —  " + nb + " RDV, occupé " + pct + " %");
            valeurs.add(nb);
            couleurs.add(palette[i % palette.length]);
        }
        return barresHorizontales(libelles, valeurs, couleurs);
    }

    private JComponent repartitionJour(List<RendezVous> rdvJour) {
        List<String> libelles = new ArrayList<>();
        List<Long> valeurs = new ArrayList<>();
        List<Color> couleurs = new ArrayList<>();
        for (StatutRendezVous s : StatutRendezVous.values()) {
            libelles.add(RendezVousService.libelle(s));
            valeurs.add(rdvJour.stream().filter(r -> r.getStatut() == s).count());
            couleurs.add(couleurStatut(s));
        }
        return barresHorizontales(libelles, valeurs, couleurs);
    }

    // ------------------------------------------------------------------ utilitaires

    private static String prochainArrivee(List<RendezVous> prochains) {
        if (prochains.isEmpty()) {
            return "Aucune arrivée imminente";
        }
        RendezVous r = prochains.get(0);
        long min = Math.max(0, Duration.between(LocalDateTime.now(), r.getDateHeure()).toMinutes());
        String nom = r.getPatient() == null ? "" : r.getPatient().getNom().toUpperCase();
        return "Prochain : " + nom + " dans " + min + " min";
    }

    private static String formaterCourt(double montant) {
        if (montant >= 10_000) {
            return String.format(java.util.Locale.FRANCE, "%.1fk", montant / 1000);
        }
        return String.format(java.util.Locale.FRANCE, "%.0f", montant);
    }
}
