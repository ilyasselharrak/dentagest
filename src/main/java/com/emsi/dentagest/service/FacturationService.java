package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.FactureDao;
import com.emsi.dentagest.dao.api.PaiementDao;
import com.emsi.dentagest.dao.impl.FactureDaoImpl;
import com.emsi.dentagest.dao.impl.PaiementDaoImpl;
import com.emsi.dentagest.exception.EntiteIntrouvableException;
import com.emsi.dentagest.exception.PaiementInvalideException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.ModePaiement;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.StatutFacture;
import com.emsi.dentagest.model.TypePaiement;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class FacturationService {

    private static final double EPSILON = 0.005;
    private static final int DELAI_ECHEANCE_JOURS = 30;

    private final FactureDao factureDao;
    private final PaiementDao paiementDao;

    public FacturationService() {
        this(new FactureDaoImpl(), new PaiementDaoImpl());
    }

    public FacturationService(FactureDao factureDao, PaiementDao paiementDao) {
        this.factureDao = factureDao;
        this.paiementDao = paiementDao;
    }

    public Facture creerFacturePourConsultation(int consultationId) {
        double totalActes = calculerMontantActesConsultation(consultationId);
        if (totalActes <= 0) {
            throw new ValidationException(
                    "Aucun acte facturable trouvé pour cette consultation. Veuillez saisir un montant.");
        }
        return creerFacturePourConsultation(
                consultationId,
                totalActes,
                LocalDate.now().plusDays(DELAI_ECHEANCE_JOURS),
                null);
    }

    public Facture creerFacturePourConsultation(
            int consultationId,
            double montantTotal,
            LocalDate dateEcheance,
            String notes) {

        Consultation consultation = factureDao.trouverConsultationParId(consultationId)
                .orElseThrow(() -> new EntiteIntrouvableException(
                        "Consultation introuvable (ID : " + consultationId + ")."));

        if (factureDao.trouverActiveParConsultationId(consultationId).isPresent()) {
            throw new ValidationException(
                    "Une facture active existe déjà pour cette consultation.");
        }

        if (montantTotal <= 0) {
            throw new ValidationException("Le montant total de la facture doit être supérieur à 0 DH.");
        }

        LocalDateTime maintenant = LocalDateTime.now();
        LocalDate echeance = dateEcheance != null ? dateEcheance : maintenant.toLocalDate().plusDays(DELAI_ECHEANCE_JOURS);

        Facture facture = new Facture();
        facture.setNumero(factureDao.genererProchainNumero());
        facture.setDate(maintenant);
        facture.setDateEcheance(echeance);
        facture.setMontantTotal(arrondir(montantTotal));
        facture.setNotes(notes != null && !notes.isBlank() ? notes.trim() : null);
        facture.setConsultation(consultation);
        facture.setStatut(determinerStatut(facture, 0.0));

        factureDao.enregistrer(facture);
        return facture;
    }

    public Facture modifierFacture(int factureId, double nouveauMontant, LocalDate nouvelleEcheance, String notes) {
        Facture facture = obtenirFactureObligatoire(factureId);

        if (facture.getStatut() == StatutFacture.ANNULEE) {
            throw new ValidationException("Impossible de modifier une facture annulée.");
        }
        if (nouveauMontant <= 0) {
            throw new ValidationException("Le montant total doit être supérieur à 0 DH.");
        }

        double totalPaye = calculerMontantPaye(factureId);
        if (nouveauMontant + EPSILON < totalPaye) {
            throw new ValidationException(String.format(
                    Locale.FRANCE,
                    "Le nouveau montant (%.2f DH) ne peut pas être inférieur au montant déjà payé (%.2f DH).",
                    nouveauMontant, totalPaye));
        }

        facture.setMontantTotal(arrondir(nouveauMontant));
        facture.setDateEcheance(nouvelleEcheance);
        facture.setNotes(notes != null && !notes.isBlank() ? notes.trim() : null);
        facture.setDateModification(LocalDateTime.now());
        facture.setStatut(determinerStatut(facture, totalPaye));

        factureDao.modifier(facture);
        return facture;
    }

    public Facture annulerFacture(int factureId, String motif) {
        Facture facture = obtenirFactureObligatoire(factureId);

        if (facture.getStatut() == StatutFacture.ANNULEE) {
            throw new ValidationException("Cette facture est déjà annulée.");
        }

        double totalPaye = calculerMontantPaye(factureId);
        if (totalPaye > EPSILON) {
            throw new ValidationException(String.format(
                    Locale.FRANCE,
                    "Impossible d'annuler cette facture : %.2f DH ont déjà été encaissés. Veuillez d'abord enregistrer un remboursement.",
                    totalPaye));
        }

        facture.setStatut(StatutFacture.ANNULEE);
        if (motif != null && !motif.isBlank()) {
            String existant = facture.getNotes();
            String noteAnnulation = "Annulation : " + motif.trim();
            facture.setNotes(existant == null || existant.isBlank()
                    ? noteAnnulation
                    : existant + " | " + noteAnnulation);
        }
        facture.setDateModification(LocalDateTime.now());

        factureDao.modifier(facture);
        return facture;
    }

    public List<Facture> obtenirToutesFactures() {
        List<Facture> factures = factureDao.trouverTous();
        for (Facture f : factures) {
            synchroniserStatutSiNecessaire(f);
        }
        return factures;
    }

    public List<Facture> rechercherFactures(String motCle, StatutFacture statut, LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut != null && dateFin != null && dateDebut.isAfter(dateFin)) {
            throw new ValidationException("La date de début doit être antérieure ou égale à la date de fin.");
        }

        List<Facture> candidates = factureDao.rechercher(motCle, null, dateDebut, dateFin);
        List<Facture> resultat = new ArrayList<>();
        for (Facture f : candidates) {
            synchroniserStatutSiNecessaire(f);
            if (statut == null || f.getStatut() == statut) {
                resultat.add(f);
            }
        }
        return resultat;
    }

    public Optional<Facture> obtenirFactureParId(int id) {
        Optional<Facture> opt = factureDao.trouverParId(id);
        opt.ifPresent(this::synchroniserStatutSiNecessaire);
        return opt;
    }

    public List<Consultation> obtenirConsultationsNonFacturees() {
        return factureDao.trouverConsultationsNonFacturees();
    }

    public List<ActeRealise> obtenirActesConsultation(int consultationId) {
        return factureDao.trouverActesRealisesParConsultation(consultationId);
    }

    public double calculerMontantActesConsultation(int consultationId) {
        List<ActeRealise> actes = factureDao.trouverActesRealisesParConsultation(consultationId);
        double total = 0.0;
        for (ActeRealise ar : actes) {
            total += ar.getPrixApplique();
        }
        return arrondir(total);
    }

    public Paiement enregistrerPaiement(
            int factureId,
            double montant,
            ModePaiement mode,
            LocalDateTime datePaiement,
            String reference) {

        Facture facture = obtenirFactureObligatoire(factureId);

        if (facture.getStatut() == StatutFacture.ANNULEE) {
            throw new PaiementInvalideException("Impossible d'encaisser un paiement sur une facture annulée.");
        }
        if (mode == null) {
            throw new PaiementInvalideException("Le mode de paiement est obligatoire.");
        }
        if (montant <= 0) {
            throw new PaiementInvalideException("Le montant du paiement doit être supérieur à 0 DH.");
        }

        double totalDejaPaye = calculerMontantPaye(factureId);
        double resteAPayer = Math.max(0.0, arrondir(facture.getMontantTotal() - totalDejaPaye));

        if (resteAPayer <= EPSILON) {
            throw new PaiementInvalideException("Cette facture est déjà intégralement payée.");
        }
        if (montant > resteAPayer + EPSILON) {
            throw new PaiementInvalideException(String.format(
                    Locale.FRANCE,
                    "Le montant saisi (%.2f DH) dépasse le reste à payer (%.2f DH).",
                    montant, resteAPayer));
        }

        Paiement paiement = new Paiement();
        paiement.setNumeroRecu(paiementDao.genererProchainNumeroRecu(false));
        paiement.setDate(datePaiement != null ? datePaiement : LocalDateTime.now());
        paiement.setMontant(arrondir(montant));
        paiement.setMode(mode);
        paiement.setType(TypePaiement.PAIEMENT);
        paiement.setReference(reference != null && !reference.isBlank() ? reference.trim() : null);
        paiement.setFacture(facture);

        paiementDao.enregistrer(paiement);

        double nouveauTotalPaye = arrondir(totalDejaPaye + paiement.getMontant());
        facture.setStatut(determinerStatut(facture, nouveauTotalPaye));
        facture.setDateModification(LocalDateTime.now());
        factureDao.modifier(facture);

        return paiement;
    }

    public Paiement enregistrerRemboursement(
            int factureId,
            double montant,
            ModePaiement mode,
            LocalDateTime dateRemboursement,
            String motif) {

        Facture facture = obtenirFactureObligatoire(factureId);

        if (mode == null) {
            throw new PaiementInvalideException("Le mode de remboursement est obligatoire.");
        }
        if (montant <= 0) {
            throw new PaiementInvalideException("Le montant du remboursement doit être supérieur à 0 DH.");
        }
        if (motif == null || motif.isBlank()) {
            throw new PaiementInvalideException("Veuillez préciser le motif du remboursement.");
        }

        double totalDejaPaye = calculerMontantPaye(factureId);
        if (totalDejaPaye <= EPSILON) {
            throw new PaiementInvalideException("Aucun paiement encaissé à rembourser sur cette facture.");
        }
        if (montant > totalDejaPaye + EPSILON) {
            throw new PaiementInvalideException(String.format(
                    Locale.FRANCE,
                    "Le remboursement (%.2f DH) ne peut pas dépasser le montant net encaissé (%.2f DH).",
                    montant, totalDejaPaye));
        }

        Paiement remboursement = new Paiement();
        remboursement.setNumeroRecu(paiementDao.genererProchainNumeroRecu(true));
        remboursement.setDate(dateRemboursement != null ? dateRemboursement : LocalDateTime.now());
        remboursement.setMontant(arrondir(montant));
        remboursement.setMode(mode);
        remboursement.setType(TypePaiement.REMBOURSEMENT);
        remboursement.setReference(motif.trim());
        remboursement.setFacture(facture);

        paiementDao.enregistrer(remboursement);

        double nouveauTotalPaye = Math.max(0.0, arrondir(totalDejaPaye - remboursement.getMontant()));
        if (facture.getStatut() != StatutFacture.ANNULEE) {
            facture.setStatut(determinerStatut(facture, nouveauTotalPaye));
            facture.setDateModification(LocalDateTime.now());
            factureDao.modifier(facture);
        }

        return remboursement;
    }

    public List<Paiement> obtenirPaiementsPourFacture(int factureId) {
        return paiementDao.trouverParFactureId(factureId);
    }

    public List<Paiement> obtenirHistoriqueTransactions() {
        return paiementDao.trouverTous();
    }

    public List<Paiement> rechercherTransactions(
            String motCle,
            ModePaiement mode,
            TypePaiement typeFiltre,
            LocalDate dateDebut,
            LocalDate dateFin) {

        if (dateDebut != null && dateFin != null && dateDebut.isAfter(dateFin)) {
            throw new ValidationException("La date de début doit être antérieure ou égale à la date de fin.");
        }

        List<Paiement> liste = paiementDao.rechercher(motCle, mode, dateDebut, dateFin);
        if (typeFiltre == null) {
            return liste;
        }
        List<Paiement> filtres = new ArrayList<>();
        for (Paiement p : liste) {
            if (p.getType() == typeFiltre) {
                filtres.add(p);
            }
        }
        return filtres;
    }

    public double calculerMontantPaye(int factureId) {
        return arrondir(paiementDao.calculerTotalNetPayePourFacture(factureId));
    }

    public double calculerResteAPayer(Facture facture) {
        if (facture == null || facture.getStatut() == StatutFacture.ANNULEE) {
            return 0.0;
        }
        double paye = calculerMontantPaye(facture.getId());
        return Math.max(0.0, arrondir(facture.getMontantTotal() - paye));
    }

    public StatistiquesFinancieres calculerStatistiquesFinancieres() {
        List<Facture> factures = obtenirToutesFactures();
        List<Paiement> transactions = paiementDao.trouverTous();

        double caTotal = 0.0;
        double totalPayeFacturesActives = 0.0;
        int nbFactures = factures.size();
        int nbPayees = 0;
        int nbPartielles = 0;
        int nbNonPayees = 0;
        int nbEnRetard = 0;
        int nbAnnulees = 0;

        Map<YearMonth, StatistiqueMensuelle> mensuellesMap = new TreeMap<>();
        DateTimeFormatter moisFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);

        for (Facture f : factures) {
            YearMonth ym = f.getDate() != null ? YearMonth.from(f.getDate()) : YearMonth.now();
            StatistiqueMensuelle sm = mensuellesMap.computeIfAbsent(ym,
                    k -> new StatistiqueMensuelle(k, formaterMois(k, moisFormatter)));

            switch (f.getStatut()) {
                case PAYEE -> nbPayees++;
                case PARTIELLEMENT_PAYEE -> nbPartielles++;
                case EN_ATTENTE -> nbNonPayees++;
                case EN_RETARD -> nbEnRetard++;
                case ANNULEE -> nbAnnulees++;
            }

            if (f.getStatut() != StatutFacture.ANNULEE) {
                double paye = calculerMontantPaye(f.getId());
                double impaye = Math.max(0.0, arrondir(f.getMontantTotal() - paye));
                caTotal += f.getMontantTotal();
                totalPayeFacturesActives += paye;

                sm.nombreFactures++;
                sm.chiffreAffaires = arrondir(sm.chiffreAffaires + f.getMontantTotal());
                sm.impayes = arrondir(sm.impayes + impaye);
            }
        }

        double totalRecus = 0.0;
        double totalRemboursements = 0.0;
        Map<ModePaiement, Double> parMode = new EnumMap<>(ModePaiement.class);
        for (ModePaiement mode : ModePaiement.values()) {
            parMode.put(mode, 0.0);
        }

        for (Paiement p : transactions) {
            YearMonth ym = p.getDate() != null ? YearMonth.from(p.getDate()) : YearMonth.now();
            StatistiqueMensuelle sm = mensuellesMap.computeIfAbsent(ym,
                    k -> new StatistiqueMensuelle(k, formaterMois(k, moisFormatter)));

            if (p.getType() == TypePaiement.REMBOURSEMENT) {
                totalRemboursements += p.getMontant();
                sm.paiementsRecus = arrondir(sm.paiementsRecus - p.getMontant());
                parMode.merge(p.getMode(), -p.getMontant(), Double::sum);
            } else {
                totalRecus += p.getMontant();
                sm.paiementsRecus = arrondir(sm.paiementsRecus + p.getMontant());
                parMode.merge(p.getMode(), p.getMontant(), Double::sum);
            }
        }

        double netRecu = Math.max(0.0, arrondir(totalRecus - totalRemboursements));
        double totalImpayes = Math.max(0.0, arrondir(caTotal - totalPayeFacturesActives));

        List<StatistiqueMensuelle> mensuelles = new ArrayList<>(mensuellesMap.values());
        mensuelles.sort(Comparator.comparing(StatistiqueMensuelle::getMois).reversed());

        return new StatistiquesFinancieres(
                arrondir(caTotal),
                netRecu,
                arrondir(totalRemboursements),
                totalImpayes,
                nbFactures,
                nbPayees,
                nbPartielles,
                nbNonPayees,
                nbEnRetard,
                nbAnnulees,
                parMode,
                mensuelles);
    }

    private Facture obtenirFactureObligatoire(int factureId) {
        return factureDao.trouverParId(factureId)
                .orElseThrow(() -> new EntiteIntrouvableException(
                        "Facture introuvable (ID : " + factureId + ")."));
    }

    private void synchroniserStatutSiNecessaire(Facture facture) {
        if (facture.getStatut() == StatutFacture.ANNULEE || facture.getStatut() == StatutFacture.PAYEE) {
            return;
        }
        double totalPaye = calculerMontantPaye(facture.getId());
        StatutFacture attendu = determinerStatut(facture, totalPaye);
        if (facture.getStatut() != attendu) {
            facture.setStatut(attendu);
            factureDao.modifier(facture);
        }
    }

    public StatutFacture determinerStatut(Facture facture, double totalPaye) {
        if (facture.getStatut() == StatutFacture.ANNULEE) {
            return StatutFacture.ANNULEE;
        }
        if (facture.getMontantTotal() > 0 && totalPaye >= facture.getMontantTotal() - EPSILON) {
            return StatutFacture.PAYEE;
        }
        if (facture.getDateEcheance() != null && LocalDate.now().isAfter(facture.getDateEcheance())) {
            return StatutFacture.EN_RETARD;
        }
        if (totalPaye > EPSILON) {
            return StatutFacture.PARTIELLEMENT_PAYEE;
        }
        return StatutFacture.EN_ATTENTE;
    }

    private static String formaterMois(YearMonth ym, DateTimeFormatter formatter) {
        String s = ym.atDay(1).format(formatter);
        return s.substring(0, 1).toUpperCase(Locale.FRENCH) + s.substring(1);
    }

    private static double arrondir(double valeur) {
        return Math.round(valeur * 100.0) / 100.0;
    }

    public static class StatistiquesFinancieres {
        private final double chiffreAffairesTotal;
        private final double totalPaiementsRecus;
        private final double totalRemboursements;
        private final double totalMontantsImpayes;
        private final int nombreFactures;
        private final int nombrePayees;
        private final int nombrePartielles;
        private final int nombreNonPayees;
        private final int nombreEnRetard;
        private final int nombreAnnulees;
        private final Map<ModePaiement, Double> repartitionParMode;
        private final List<StatistiqueMensuelle> statistiquesMensuelles;

        public StatistiquesFinancieres(
                double chiffreAffairesTotal,
                double totalPaiementsRecus,
                double totalRemboursements,
                double totalMontantsImpayes,
                int nombreFactures,
                int nombrePayees,
                int nombrePartielles,
                int nombreNonPayees,
                int nombreEnRetard,
                int nombreAnnulees,
                Map<ModePaiement, Double> repartitionParMode,
                List<StatistiqueMensuelle> statistiquesMensuelles) {
            this.chiffreAffairesTotal = chiffreAffairesTotal;
            this.totalPaiementsRecus = totalPaiementsRecus;
            this.totalRemboursements = totalRemboursements;
            this.totalMontantsImpayes = totalMontantsImpayes;
            this.nombreFactures = nombreFactures;
            this.nombrePayees = nombrePayees;
            this.nombrePartielles = nombrePartielles;
            this.nombreNonPayees = nombreNonPayees;
            this.nombreEnRetard = nombreEnRetard;
            this.nombreAnnulees = nombreAnnulees;
            this.repartitionParMode = repartitionParMode;
            this.statistiquesMensuelles = statistiquesMensuelles;
        }

        public double getChiffreAffairesTotal() { return chiffreAffairesTotal; }
        public double getTotalPaiementsRecus() { return totalPaiementsRecus; }
        public double getTotalRemboursements() { return totalRemboursements; }
        public double getTotalMontantsImpayes() { return totalMontantsImpayes; }
        public int getNombreFactures() { return nombreFactures; }
        public int getNombrePayees() { return nombrePayees; }
        public int getNombrePartielles() { return nombrePartielles; }
        public int getNombreNonPayees() { return nombreNonPayees; }
        public int getNombreEnRetard() { return nombreEnRetard; }
        public int getNombreAnnulees() { return nombreAnnulees; }
        public Map<ModePaiement, Double> getRepartitionParMode() { return repartitionParMode; }
        public List<StatistiqueMensuelle> getStatistiquesMensuelles() { return statistiquesMensuelles; }
    }

    public static class StatistiqueMensuelle {
        private final YearMonth mois;
        private final String libelleMois;
        private int nombreFactures;
        private double chiffreAffaires;
        private double paiementsRecus;
        private double impayes;

        public StatistiqueMensuelle(YearMonth mois, String libelleMois) {
            this.mois = mois;
            this.libelleMois = libelleMois;
        }

        public YearMonth getMois() { return mois; }
        public String getLibelleMois() { return libelleMois; }
        public int getNombreFactures() { return nombreFactures; }
        public double getChiffreAffaires() { return chiffreAffaires; }
        public double getPaiementsRecus() { return paiementsRecus; }
        public double getImpayes() { return impayes; }
    }
}
