package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.HistoriquePatientDao;
import com.emsi.dentagest.dao.api.PatientDao;
import com.emsi.dentagest.dao.impl.HistoriquePatientDaoImpl;
import com.emsi.dentagest.dao.impl.PatientDaoImpl;
import com.emsi.dentagest.exception.EntiteIntrouvableException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Patient;

import java.io.IOException;
import java.io.Writer;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Règles métier de la gestion des patients.
 * <ul>
 *   <li>Numéro de dossier généré automatiquement : PAT-AAAA-NNNN</li>
 *   <li>RG-01 : numéro de dossier unique, jamais modifié</li>
 *   <li>CIN unique (s'il est renseigné)</li>
 *   <li>RG-07 : un patient ayant des consultations ou des factures ne peut pas être supprimé, il est archivé</li>
 * </ul>
 */
public class PatientService {


    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Une facture avec ce qui a déjà été payé et le reste à payer (historique EF-07). */
    public record FactureResume(Facture facture, double paye, double reste) {
    }

    private final PatientDao patientDao;
    private final HistoriquePatientDao historiqueDao;

    public PatientService() {
        this(new PatientDaoImpl(), new HistoriquePatientDaoImpl());
    }

    public PatientService(PatientDao patientDao, HistoriquePatientDao historiqueDao) {
        this.patientDao = patientDao;
        this.historiqueDao = historiqueDao;
    }

    public Patient creer(Patient patient) {
        normaliser(patient);
        valider(patient);
        patient.setArchive(false);
        patient.setNumeroDossier(genererNumeroDossier());
        return patientDao.sauvegarder(patient);
    }

    public Patient modifier(Patient patient) {
        Patient existant = trouver(patient.getId());
        normaliser(patient);
        valider(patient);
        // Le numéro de dossier et l'état d'archivage ne se modifient pas depuis le formulaire.
        patient.setNumeroDossier(existant.getNumeroDossier());
        patient.setArchive(existant.isArchive());
        return patientDao.modifier(patient);
    }

    /** RG-07 : vrai si le patient n'a ni consultation ni facture. */
    public boolean peutEtreSupprime(int id) {
        return historiqueDao.compterConsultations(id) == 0 && historiqueDao.compterFactures(id) == 0;
    }

    /**
     * RG-07 : suppression définitive, seulement si le patient n'a ni consultation ni facture
     * (ses rendez-vous sont supprimés avec lui). Sinon, il faut l'archiver.
     */
    public void supprimer(int id) {
        Patient patient = trouver(id);
        if (!peutEtreSupprime(id)) {
            throw new ValidationException("Le patient " + patient.getPrenom() + " " + patient.getNom()
                    + " a des consultations ou des factures : il ne peut pas être supprimé, seulement archivé.");
        }
        patientDao.supprimerAvecRendezVous(id);
    }

    public void archiver(int id) {
        Patient patient = trouver(id);
        patient.setArchive(true);
        patientDao.modifier(patient);
    }

    public void restaurer(int id) {
        Patient patient = trouver(id);
        patient.setArchive(false);
        patientDao.modifier(patient);
    }

    public Patient trouver(int id) {
        return patientDao.trouverParId(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Patient introuvable (id = " + id + ")."));
    }

    public List<Patient> rechercher(String motCle, boolean inclureArchives) {
        return patientDao.rechercher(motCle, inclureArchives);
    }

    public List<Patient> listerActifs() {
        return patientDao.rechercher("", false);
    }

    /** Pour le tableau de bord. */
    public long compterPatientsActifs() {
        return patientDao.compterActifs();
    }

    // ------------------------------------------------------------------ historique complet (EF-07)

    public List<Consultation> consultations(int patientId) {
        return historiqueDao.listerConsultations(patientId);
    }

    public List<ActeRealise> actesRealises(int patientId) {
        return historiqueDao.listerActesRealises(patientId);
    }

    public List<FactureResume> factures(int patientId) {
        Map<Integer, Double> payes = historiqueDao.totauxPayesParFacture(patientId);
        List<FactureResume> resultat = new ArrayList<>();
        for (Facture f : historiqueDao.listerFactures(patientId)) {
            double paye = payes.getOrDefault(f.getId(), 0.0);
            resultat.add(new FactureResume(f, paye, Math.max(0, f.getMontantTotal() - paye)));
        }
        return resultat;
    }

    // ------------------------------------------------------------------ export CSV (EF-27)

    /**
     * Exporte la fiche administrative des patients au format CSV (séparateur « ; », lisible par Excel).
     * Les données médicales ne sont volontairement pas exportées (confidentialité).
     */
    public void exporterCsv(List<Patient> patients, Writer sortie) throws IOException {
        sortie.write('\uFEFF'); // BOM : Excel reconnaît l'UTF-8 et affiche correctement les accents
        sortie.write("N° dossier;Nom;Prénom;CIN;Date de naissance;Sexe;Téléphone;Adresse;Statut\r\n");
        for (Patient p : patients) {
            sortie.write(String.join(";",
                    champCsv(p.getNumeroDossier()),
                    champCsv(p.getNom()),
                    champCsv(p.getPrenom()),
                    champCsv(p.getCin()),
                    champCsv(p.getDateNaissance() == null ? null : p.getDateNaissance().format(FORMAT_DATE)),
                    champCsv(p.getSexe()),
                    champCsv(p.getTelephone()),
                    champCsv(p.getAdresse()),
                    p.isArchive() ? "Archivé" : "Actif"));
            sortie.write("\r\n");
        }
        sortie.flush();
    }

    /** Entoure de guillemets les valeurs contenant ; " ou un retour à la ligne, et double les guillemets. */
    public static String champCsv(String valeur) {
        if (valeur == null) {
            return "";
        }
        if (valeur.contains(";") || valeur.contains("\"") || valeur.contains("\n") || valeur.contains("\r")) {
            return "\"" + valeur.replace("\"", "\"\"") + "\"";
        }
        return valeur;
    }

    public static Integer calculerAge(LocalDate dateNaissance) {
        if (dateNaissance == null) {
            return null;
        }
        return Period.between(dateNaissance, LocalDate.now()).getYears();
    }

    // ------------------------------------------------------------------ règles

    private void valider(Patient p) {
        if (estVide(p.getNom())) {
            throw new ValidationException("Le nom est obligatoire.");
        }
        if (estVide(p.getPrenom())) {
            throw new ValidationException("Le prénom est obligatoire.");
        }
        if (p.getNom().length() > 50 || p.getPrenom().length() > 50) {
            throw new ValidationException("Le nom et le prénom ne doivent pas dépasser 50 caractères.");
        }
        if (p.getDateNaissance() != null) {
            if (p.getDateNaissance().isAfter(LocalDate.now())) {
                throw new ValidationException("La date de naissance ne peut pas être dans le futur.");
            }
            if (p.getDateNaissance().isBefore(LocalDate.now().minusYears(120))) {
                throw new ValidationException("La date de naissance n'est pas réaliste.");
            }
        }
        if (estVide(p.getTelephone())) {
            throw new ValidationException("Le téléphone est obligatoire : le cabinet doit pouvoir joindre le patient.");
        }
        // Contrôles volontairement souples : on accepte aussi les numéros et pièces d'identité étrangers.
        if (!p.getTelephone().matches("\\+?\\d+") || p.getTelephone().length() > 20) {
            throw new ValidationException("Téléphone invalide : chiffres uniquement (avec un « + » au début si besoin).");
        }
        if (!estVide(p.getCin())) {
            if (!p.getCin().matches("[A-Z0-9]+") || p.getCin().length() > 20) {
                throw new ValidationException("CIN invalide : lettres et chiffres uniquement, 20 caractères au plus.");
            }
            if (patientDao.cinExiste(p.getCin(), p.getId())) {
                throw new ValidationException("Un autre patient possède déjà le CIN " + p.getCin() + ".");
            }
        }
    }

    /** Nettoie les saisies : espaces superflus, CIN en majuscules sans espace, téléphone sans espaces, points ni tirets. */
    private void normaliser(Patient p) {
        p.setNom(nettoyer(p.getNom()));
        p.setPrenom(nettoyer(p.getPrenom()));
        p.setCin(p.getCin() == null ? null : p.getCin().replaceAll("\\s+", "").toUpperCase());
        p.setTelephone(p.getTelephone() == null ? null : p.getTelephone().replaceAll("[\\s.-]", ""));
        p.setAdresse(nettoyer(p.getAdresse()));
        if (estVide(p.getCin())) p.setCin(null);
        if (estVide(p.getTelephone())) p.setTelephone(null);
    }

    private String genererNumeroDossier() {
        String prefixe = "PAT-" + LocalDate.now().getYear() + "-";
        String dernier = patientDao.dernierNumeroDossier(prefixe);
        int suivant = 1;
        if (dernier != null) {
            suivant = Integer.parseInt(dernier.substring(prefixe.length())) + 1;
        }
        return prefixe + String.format("%04d", suivant);
    }

    private static boolean estVide(String s) {
        return s == null || s.isBlank();
    }

    private static String nettoyer(String s) {
        return s == null ? null : s.trim().replaceAll("\\s+", " ");
    }
}
