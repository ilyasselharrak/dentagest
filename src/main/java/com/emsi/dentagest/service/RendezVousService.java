package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.RendezVousDao;
import com.emsi.dentagest.dao.impl.RendezVousDaoImpl;
import com.emsi.dentagest.exception.EntiteIntrouvableException;
import com.emsi.dentagest.exception.RendezVousChevauchementException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Règles métier du planning.
 * <ul>
 *   <li>Horaires du cabinet : lundi → samedi, 08:00 → 19:00</li>
 *   <li>Durée entre 10 min et 4 h</li>
 *   <li>Pas de chevauchement pour un même dentiste, ni pour un même patient</li>
 *   <li>Cycle de vie (EF-12) : PLANIFIE → HONORE, ABSENT ou ANNULE ; ces trois statuts sont définitifs</li>
 * </ul>
 */
public class RendezVousService {

    public static final LocalTime HEURE_OUVERTURE = LocalTime.of(8, 0);
    public static final LocalTime HEURE_FERMETURE = LocalTime.of(19, 0);
    public static final int DUREE_MIN = 10;
    public static final int DUREE_MAX = 240;

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final RendezVousDao rendezVousDao;

    public RendezVousService() {
        this(new RendezVousDaoImpl());
    }

    public RendezVousService(RendezVousDao rendezVousDao) {
        this.rendezVousDao = rendezVousDao;
    }

    // ------------------------------------------------------------------ opérations

    public RendezVous planifier(RendezVous rdv) {
        rdv.setId(0);
        rdv.setStatut(StatutRendezVous.PLANIFIE);
        validerCreneau(rdv);
        verifierChevauchements(rdv);
        return rendezVousDao.sauvegarder(rdv);
    }

    /** Déplace / modifie un rendez-vous encore prévu (PLANIFIE). */
    public RendezVous modifier(RendezVous rdv) {
        RendezVous existant = trouver(rdv.getId());
        if (estTermine(existant.getStatut())) {
            throw new ValidationException("Un rendez-vous " + libelle(existant.getStatut()).toLowerCase()
                    + " ne peut plus être modifié.");
        }
        rdv.setStatut(existant.getStatut());
        validerCreneau(rdv);
        verifierChevauchements(rdv);
        return rendezVousDao.modifier(rdv);
    }

    public RendezVous annuler(int id) {
        return changerStatut(id, StatutRendezVous.ANNULE);
    }

    public RendezVous marquerHonore(int id) {
        return changerStatut(id, StatutRendezVous.HONORE);
    }

    public RendezVous marquerAbsent(int id) {
        return changerStatut(id, StatutRendezVous.ABSENT);
    }

    public RendezVous changerStatut(int id, StatutRendezVous nouveau) {
        RendezVous rdv = trouver(id);
        StatutRendezVous actuel = rdv.getStatut();
        if (!transitionAutorisee(actuel, nouveau)) {
            throw new ValidationException("Impossible de passer un rendez-vous de « " + libelle(actuel)
                    + " » à « " + libelle(nouveau) + " ».");
        }
        if (exigeHeureDepassee(nouveau) && rdv.getDateHeure().isAfter(LocalDateTime.now())) {
            throw new ValidationException("Un rendez-vous ne peut être marqué « " + libelle(nouveau).toLowerCase()
                    + " » qu'après son heure de début.");
        }
        rdv.setStatut(nouveau);
        return rendezVousDao.modifier(rdv);
    }

    // ------------------------------------------------------------------ consultations

    public RendezVous trouver(int id) {
        return rendezVousDao.trouverParId(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Rendez-vous introuvable (id = " + id + ")."));
    }

    public List<RendezVous> listerJour(LocalDate jour, Integer dentisteId) {
        return rendezVousDao.listerEntre(jour.atStartOfDay(), jour.plusDays(1).atStartOfDay(), dentisteId);
    }

    /** Rendez-vous de la semaine contenant {@code jour} (lundi 00:00 → lundi suivant 00:00). */
    public List<RendezVous> listerSemaine(LocalDate jour, Integer dentisteId) {
        LocalDate lundi = lundiDeLaSemaine(jour);
        return rendezVousDao.listerEntre(lundi.atStartOfDay(), lundi.plusWeeks(1).atStartOfDay(), dentisteId);
    }

    /** RDV non terminés qui commencent dans ]maintenant, maintenant + minutes] (alertes EF-13). */
    public List<RendezVous> listerProchains(int minutes, Integer dentisteId) {
        LocalDateTime maintenant = LocalDateTime.now();
        return rendezVousDao.listerEntre(maintenant, maintenant.plusMinutes(minutes).plusSeconds(1), dentisteId)
                .stream()
                .filter(r -> !estTermine(r.getStatut()))
                .toList();
    }

    public List<RendezVous> historiquePatient(int patientId) {
        return rendezVousDao.listerParPatient(patientId);
    }

    public List<Dentiste> listerDentistes() {
        return rendezVousDao.listerDentistesActifs();
    }

    // ------------------------------------------------------------------ statistiques (tableau de bord)

    public long compterAujourdhui() {
        LocalDate aujourdhui = LocalDate.now();
        return rendezVousDao.compterEntre(aujourdhui.atStartOfDay(), aujourdhui.plusDays(1).atStartOfDay(), null);
    }

    public Map<StatutRendezVous, Long> compterParStatut(LocalDate debut, LocalDate finIncluse) {
        Map<StatutRendezVous, Long> resultat = new EnumMap<>(StatutRendezVous.class);
        for (StatutRendezVous statut : StatutRendezVous.values()) {
            resultat.put(statut, rendezVousDao.compterEntre(
                    debut.atStartOfDay(), finIncluse.plusDays(1).atStartOfDay(), statut));
        }
        return resultat;
    }

    // ------------------------------------------------------------------ règles (publiques et statiques = testables sans base)

    /** Deux intervalles [debutA, finA[ et [debutB, finB[ se chevauchent si chacun commence avant la fin de l'autre. */
    public static boolean chevauche(LocalDateTime debutA, int dureeA, LocalDateTime debutB, int dureeB) {
        return debutA.isBefore(debutB.plusMinutes(dureeB))
                && debutB.isBefore(debutA.plusMinutes(dureeA));
    }

    public static boolean transitionAutorisee(StatutRendezVous de, StatutRendezVous vers) {
        if (de == null || vers == null || de == vers) {
            return false;
        }
        return switch (de) {
            case PLANIFIE -> true; // vers HONORE, ABSENT ou ANNULE
            case HONORE, ANNULE, ABSENT -> false;
        };
    }

    public static boolean estTermine(StatutRendezVous statut) {
        return statut == StatutRendezVous.HONORE || statut == StatutRendezVous.ANNULE
                || statut == StatutRendezVous.ABSENT;
    }

    /** « Honoré » et « Patient absent » ne peuvent être constatés qu'une fois l'heure du RDV passée. */
    public static boolean exigeHeureDepassee(StatutRendezVous statut) {
        return statut == StatutRendezVous.HONORE || statut == StatutRendezVous.ABSENT;
    }

    public static LocalDate lundiDeLaSemaine(LocalDate jour) {
        return jour.minusDays(jour.getDayOfWeek().getValue() - 1L);
    }

    public static String libelle(StatutRendezVous statut) {
        return switch (statut) {
            case PLANIFIE -> "Prévu";
            case HONORE -> "Honoré";
            case ANNULE -> "Annulé";
            case ABSENT -> "Patient absent";
        };
    }

    /** Règles qui ne nécessitent pas la base : champs obligatoires, horaires, durée. */
    public static void validerCreneau(RendezVous rdv) {
        if (rdv.getPatient() == null) {
            throw new ValidationException("Veuillez choisir un patient.");
        }
        if (rdv.getPatient().isArchive()) {
            throw new ValidationException("Ce patient est archivé : restaurez-le avant de lui donner un rendez-vous.");
        }
        if (rdv.getDentiste() == null) {
            throw new ValidationException("Veuillez choisir un dentiste.");
        }
        if (rdv.getDateHeure() == null) {
            throw new ValidationException("La date et l'heure sont obligatoires.");
        }
        if (rdv.getDuree() < DUREE_MIN || rdv.getDuree() > DUREE_MAX) {
            throw new ValidationException("La durée doit être comprise entre " + DUREE_MIN
                    + " minutes et " + (DUREE_MAX / 60) + " heures.");
        }
        if (rdv.getDateHeure().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Impossible de planifier un rendez-vous dans le passé.");
        }
        if (rdv.getDateHeure().getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ValidationException("Le cabinet est fermé le dimanche.");
        }
        LocalTime debut = rdv.getDateHeure().toLocalTime();
        LocalTime fin = debut.plusMinutes(rdv.getDuree());
        boolean depasseMinuit = fin.isBefore(debut);
        if (debut.isBefore(HEURE_OUVERTURE) || depasseMinuit || fin.isAfter(HEURE_FERMETURE)) {
            throw new ValidationException("Le rendez-vous doit se dérouler entre "
                    + HEURE_OUVERTURE + " et " + HEURE_FERMETURE + ".");
        }
        if (rdv.getMotif() != null && rdv.getMotif().length() > 255) {
            throw new ValidationException("Le motif ne doit pas dépasser 255 caractères.");
        }
    }

    /**
     * Le DAO renvoie les rendez-vous qui commencent dans une fenêtre large
     * [début - DUREE_MAX, fin[ ; le test exact de chevauchement est fait ici en Java,
     * ce qui évite l'arithmétique de dates en HQL (non portable entre SGBD).
     */
    private void verifierChevauchements(RendezVous rdv) {
        LocalDateTime debut = rdv.getDateHeure();
        LocalDateTime fin = debut.plusMinutes(rdv.getDuree());
        LocalDateTime debutMin = debut.minusMinutes(DUREE_MAX);

        for (RendezVous autre : rendezVousDao.listerActifsDentiste(
                rdv.getDentiste().getId(), debutMin, fin, rdv.getId())) {
            if (chevauche(debut, rdv.getDuree(), autre.getDateHeure(), autre.getDuree())) {
                throw new RendezVousChevauchementException(
                        "Le Dr " + autre.getDentiste().getNom() + " a déjà un rendez-vous le "
                                + autre.getDateHeure().format(FORMAT) + " (" + autre.getDuree() + " min) avec "
                                + autre.getPatient().getPrenom() + " " + autre.getPatient().getNom() + ".",
                        autre);
            }
        }
        for (RendezVous autre : rendezVousDao.listerActifsPatient(
                rdv.getPatient().getId(), debutMin, fin, rdv.getId())) {
            if (chevauche(debut, rdv.getDuree(), autre.getDateHeure(), autre.getDuree())) {
                throw new RendezVousChevauchementException(
                        "Ce patient a déjà un rendez-vous le " + autre.getDateHeure().format(FORMAT)
                                + " avec le Dr " + autre.getDentiste().getNom() + ".",
                        autre);
            }
        }
    }
}
