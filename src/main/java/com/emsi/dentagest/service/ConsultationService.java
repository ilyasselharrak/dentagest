package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.ActeRealiseDao;
import com.emsi.dentagest.dao.api.ConsultationDao;
import com.emsi.dentagest.dao.api.RendezVousDao;
import com.emsi.dentagest.dao.impl.ActeRealiseDaoImpl;
import com.emsi.dentagest.dao.impl.ConsultationDaoImpl;
import com.emsi.dentagest.dao.impl.RendezVousDaoImpl;
import com.emsi.dentagest.exception.EntiteIntrouvableException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Acte;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.model.Utilisateur;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Consultations et actes réalisés (EF-14, EF-15). */
public class ConsultationService {

    private final ConsultationDao consultationDao;
    private final ActeRealiseDao acteRealiseDao;
    private final RendezVousDao rendezVousDao;

    public ConsultationService() {
        this(new ConsultationDaoImpl(), new ActeRealiseDaoImpl(), new RendezVousDaoImpl());
    }

    public ConsultationService(ConsultationDao consultationDao, ActeRealiseDao acteRealiseDao,
                               RendezVousDao rendezVousDao) {
        this.consultationDao = consultationDao;
        this.acteRealiseDao = acteRealiseDao;
        this.rendezVousDao = rendezVousDao;
    }

    /** Enregistre une nouvelle consultation avec ses actes. Le rendez-vous associé devient « honoré ». */
    public Consultation enregistrer(Utilisateur utilisateur, Consultation c, List<ActeRealise> actes) {
        DroitsConsultations.exiger(DroitsConsultations.peutModifier(utilisateur, c));
        validerConsultation(c);
        validerActes(actes);
        if (c.getRendezVous() != null) {
            validerRendezVous(c);
        }
        return consultationDao.enregistrer(c, actes);
    }

    /**
     * Modifie une consultation. Si elle est déjà facturée, seules les observations changent :
     * le montant de la facture est la somme des actes (RG-05), on ne doit plus y toucher.
     */
    public Consultation modifier(Utilisateur utilisateur, int id, LocalDateTime date, String observations,
                                 List<ActeRealise> actes) {
        Consultation c = trouver(id);
        DroitsConsultations.exiger(DroitsConsultations.peutModifier(utilisateur, c));
        c.setObservations(observations);
        if (consultationDao.estFacturee(id)) {
            return consultationDao.modifier(c);
        }
        c.setDate(date);
        validerConsultation(c);
        validerActes(actes);
        return consultationDao.modifierAvecActes(c, actes);
    }

    public Consultation trouver(int id) {
        return consultationDao.trouverParId(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Consultation introuvable (id = " + id + ")."));
    }

    /** Consultations du dentiste connecté, dates incluses. Les dates peuvent être null. */
    public List<Consultation> rechercher(Utilisateur utilisateur, String motCle, LocalDate debut, LocalDate fin) {
        DroitsConsultations.exiger(DroitsConsultations.peutSaisirConsultations(utilisateur));
        if (debut != null && fin != null && fin.isBefore(debut)) {
            throw new ValidationException("La date de fin est avant la date de début.");
        }
        return consultationDao.rechercher(motCle,
                debut == null ? null : debut.atStartOfDay(),
                fin == null ? null : fin.plusDays(1).atStartOfDay(),
                utilisateur.getId());
    }

    public List<ActeRealise> actes(int consultationId) {
        return acteRealiseDao.listerParConsultation(consultationId);
    }

    public Map<Integer, Double> totaux() {
        return acteRealiseDao.totauxParConsultation();
    }

    public boolean estFacturee(int consultationId) {
        return consultationDao.estFacturee(consultationId);
    }

    /** Rendez-vous du patient avec ce dentiste, jusqu'à aujourd'hui, qui n'ont pas encore de consultation. */
    public List<RendezVous> rendezVousDisponibles(int patientId, int dentisteId) {
        List<RendezVous> disponibles = new ArrayList<>();
        for (RendezVous r : rendezVousDao.listerParPatient(patientId)) {
            if (r.getDentiste().getId() == dentisteId && peutEtreAssocie(r)) {
                disponibles.add(r);
            }
        }
        return disponibles;
    }

    // ------------------------------------------------------------------ règles

    /** Prépare un acte : le prix est copié du catalogue au moment où l'acte est réalisé (RG-04). */
    public static ActeRealise preparerActe(Acte acte, String dent) {
        ActeRealise a = new ActeRealise();
        a.setActe(acte);
        a.setDent(dent);
        a.setPrixApplique(acte.getTarif());
        return a;
    }

    public static double total(List<ActeRealise> actes) {
        return actes.stream().mapToDouble(ActeRealise::getPrixApplique).sum();
    }

    /** Numérotation internationale : quadrant de 1 à 4, puis dent de 1 à 8 (11 à 48). Vide = toute la bouche. */
    public static boolean dentValide(String dent) {
        return dent == null || dent.isBlank() || dent.matches("[1-4][1-8]");
    }

    private void validerConsultation(Consultation c) {
        if (c.getPatient() == null) {
            throw new ValidationException("Choisissez un patient.");
        }
        if (c.getDate() == null) {
            throw new ValidationException("La date est obligatoire.");
        }
        if (c.getDate().isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw new ValidationException("La date de la consultation ne peut pas être dans le futur.");
        }
    }

    private void validerActes(List<ActeRealise> actes) {
        if (actes == null || actes.isEmpty()) {
            throw new ValidationException("Ajoutez au moins un acte à la consultation.");
        }
        for (ActeRealise a : actes) {
            if (a.getActe() == null) {
                throw new ValidationException("Choisissez un acte du catalogue.");
            }
            if (!dentValide(a.getDent())) {
                throw new ValidationException("Dent « " + a.getDent() + " » invalide : de 11 à 18, 21 à 28, "
                        + "31 à 38 ou 41 à 48.");
            }
            if (!Double.isFinite(a.getPrixApplique()) || a.getPrixApplique() < 0) {
                throw new ValidationException("Le prix d'un acte doit être positif.");
            }
        }
    }

    private void validerRendezVous(Consultation c) {
        RendezVous r = rendezVousDao.trouverParId(c.getRendezVous().getId())
                .orElseThrow(() -> new EntiteIntrouvableException("Rendez-vous introuvable."));
        if (r.getPatient().getId() != c.getPatient().getId()
                || r.getDentiste().getId() != c.getDentiste().getId()) {
            throw new ValidationException("Ce rendez-vous concerne un autre patient ou un autre dentiste.");
        }
        if (!peutEtreAssocie(r)) {
            throw new ValidationException("Ce rendez-vous ne peut pas être associé : il est annulé, à venir "
                    + "ou déjà lié à une consultation.");
        }
    }

    private boolean peutEtreAssocie(RendezVous r) {
        return r.getStatut() != StatutRendezVous.ANNULE
                && r.getStatut() != StatutRendezVous.ABSENT
                && !r.getDateHeure().toLocalDate().isAfter(LocalDate.now())
                && !consultationDao.existePourRendezVous(r.getId());
    }
}
