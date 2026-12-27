package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.ActeDao;
import com.emsi.dentagest.dao.impl.ActeDaoImpl;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Acte;
import com.emsi.dentagest.model.Utilisateur;

import java.util.List;

/** Catalogue des actes : code, libellé, tarif (EF-16). */
public class ActeService {

    private final ActeDao acteDao;

    public ActeService() {
        this(new ActeDaoImpl());
    }

    public ActeService(ActeDao acteDao) {
        this.acteDao = acteDao;
    }

    public List<Acte> lister() {
        return acteDao.listerTous();
    }

    public Acte creer(Utilisateur utilisateur, Acte acte) {
        DroitsConsultations.exiger(DroitsConsultations.peutGererCatalogue(utilisateur));
        acte.setId(0);
        valider(acte);
        return acteDao.sauvegarder(acte);
    }

    /** RG-04 : le nouveau tarif ne change pas les actes déjà réalisés, leur prix a été copié. */
    public Acte modifier(Utilisateur utilisateur, Acte acte) {
        DroitsConsultations.exiger(DroitsConsultations.peutGererCatalogue(utilisateur));
        valider(acte);
        return acteDao.modifier(acte);
    }

    public void supprimer(Utilisateur utilisateur, int id) {
        DroitsConsultations.exiger(DroitsConsultations.peutGererCatalogue(utilisateur));
        if (acteDao.estUtilise(id)) {
            throw new ValidationException("Cet acte est utilisé dans des consultations : il ne peut pas être supprimé.");
        }
        acteDao.supprimer(id);
    }

    /** Remplit le catalogue au premier lancement. Les tarifs sont des exemples, à modifier par l'administrateur. */
    public void initialiserCatalogue() {
        if (!acteDao.listerTous().isEmpty()) {
            return;
        }
        acteDao.sauvegarder(new Acte(0, "CONS", "Consultation", 200));
        acteDao.sauvegarder(new Acte(0, "DET", "Détartrage", 300));
        acteDao.sauvegarder(new Acte(0, "EXT", "Extraction simple", 400));
        acteDao.sauvegarder(new Acte(0, "OBT", "Obturation composite", 450));
        acteDao.sauvegarder(new Acte(0, "DEV", "Dévitalisation", 900));
        acteDao.sauvegarder(new Acte(0, "RAD", "Radiographie rétro-alvéolaire", 100));
        acteDao.sauvegarder(new Acte(0, "PAN", "Radiographie panoramique", 250));
        acteDao.sauvegarder(new Acte(0, "COU", "Couronne céramique", 2500));
    }

    private void valider(Acte acte) {
        String code = acte.getCode() == null ? "" : acte.getCode().trim().toUpperCase();
        String libelle = acte.getLibelle() == null ? "" : acte.getLibelle().trim();
        if (code.isEmpty() || code.length() > 30) {
            throw new ValidationException("Le code est obligatoire (30 caractères maximum).");
        }
        if (libelle.isEmpty() || libelle.length() > 100) {
            throw new ValidationException("Le libellé est obligatoire (100 caractères maximum).");
        }
        if (!Double.isFinite(acte.getTarif()) || acte.getTarif() < 0) {
            throw new ValidationException("Le tarif doit être un nombre positif.");
        }
        if (acteDao.codeExiste(code, acte.getId())) {
            throw new ValidationException("Le code « " + code + " » existe déjà dans le catalogue.");
        }
        acte.setCode(code);
        acte.setLibelle(libelle);
    }
}
