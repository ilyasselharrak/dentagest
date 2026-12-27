package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.DocumentMedicalDao;
import com.emsi.dentagest.dao.impl.DocumentMedicalDaoImpl;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.CertificatMedical;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.DocumentMedical;
import com.emsi.dentagest.model.Ordonnance;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.util.PdfMedicalUtil;

import java.time.LocalDateTime;
import java.util.List;

/** Ordonnances et certificats liés à une consultation (EF-21, EF-22). */
public class DocumentService {

    public static final int REPOS_MAX_JOURS = 365;

    private final DocumentMedicalDao documentDao;

    public DocumentService() {
        this(new DocumentMedicalDaoImpl());
    }

    public DocumentService(DocumentMedicalDao documentDao) {
        this.documentDao = documentDao;
    }

    public Ordonnance creerOrdonnance(Utilisateur utilisateur, Consultation consultation,
                                      String medicaments, String conseils) {
        verifierDroit(utilisateur, consultation);
        if (medicaments == null || medicaments.isBlank()) {
            throw new ValidationException("Écrivez au moins un médicament.");
        }
        String remarques = conseils == null || conseils.isBlank() ? null : conseils.trim();
        Ordonnance o = new Ordonnance(0, LocalDateTime.now(), medicaments.trim(), consultation, remarques);
        verifierLongueur(o);
        return (Ordonnance) documentDao.sauvegarder(o);
    }

    public CertificatMedical creerCertificat(Utilisateur utilisateur, Consultation consultation,
                                             String motif, int joursRepos, String texte) {
        verifierDroit(utilisateur, consultation);
        if (motif == null || motif.isBlank() || motif.trim().length() > 150) {
            throw new ValidationException("Le motif est obligatoire (150 caractères maximum).");
        }
        if (joursRepos < 0 || joursRepos > REPOS_MAX_JOURS) {
            throw new ValidationException("La durée du repos doit être entre 0 et " + REPOS_MAX_JOURS + " jours.");
        }
        String contenu = texte == null || texte.isBlank()
                ? texteCertificat(consultation, motif.trim(), joursRepos)
                : texte.trim();
        CertificatMedical c = new CertificatMedical(0, LocalDateTime.now(), contenu, consultation, joursRepos);
        c.setMotif(motif.trim());
        verifierLongueur(c);
        return (CertificatMedical) documentDao.sauvegarder(c);
    }

    public List<DocumentMedical> documentsPatient(Utilisateur utilisateur, int patientId) {
        DroitsConsultations.exiger(DroitsConsultations.peutImprimerDocuments(utilisateur));
        return documentDao.listerParPatient(patientId);
    }

    public List<DocumentMedical> rechercher(Utilisateur utilisateur, String motCle) {
        DroitsConsultations.exiger(DroitsConsultations.peutImprimerDocuments(utilisateur));
        return documentDao.rechercher(motCle);
    }

    /** Texte proposé pour le certificat ; le dentiste peut le modifier avant d'enregistrer. */
    public static String texteCertificat(Consultation c, String motif, int joursRepos) {
        Patient p = c.getPatient();
        StringBuilder texte = new StringBuilder();
        texte.append("Je soussigné(e), Dr ").append(c.getDentiste().getPrenom()).append(' ')
                .append(c.getDentiste().getNom()).append(", certifie avoir examiné ")
                .append(p.getPrenom()).append(' ').append(p.getNom().toUpperCase());
        if (p.getCin() != null && !p.getCin().isBlank()) {
            texte.append(" (CIN ").append(p.getCin()).append(')');
        }
        texte.append(" le ").append(c.getDate().format(PdfMedicalUtil.DATE)).append(".\n\n");
        texte.append("Motif : ").append(motif == null ? "" : motif).append(".\n\n");
        if (joursRepos > 0) {
            texte.append("Son état de santé nécessite un repos de ").append(joursRepos)
                    .append(joursRepos > 1 ? " jours" : " jour").append(".\n\n");
        }
        texte.append("Certificat remis à l'intéressé(e) pour servir et valoir ce que de droit.");
        return texte.toString();
    }

    public static String type(DocumentMedical d) {
        return d instanceof Ordonnance ? "Ordonnance" : "Certificat médical";
    }

    private void verifierDroit(Utilisateur utilisateur, Consultation consultation) {
        if (consultation == null) {
            throw new ValidationException("Choisissez la consultation concernée.");
        }
        DroitsConsultations.exiger(DroitsConsultations.peutRedigerDocuments(utilisateur)
                && DroitsConsultations.peutModifier(utilisateur, consultation));
    }

    /** Le PDF tient sur une page : on refuse un texte trop long au lieu de le couper. */
    private void verifierLongueur(DocumentMedical d) {
        if (!PdfMedicalUtil.tientSurUnePage(d)) {
            throw new ValidationException("Le texte est trop long pour tenir sur une page.");
        }
    }
}
