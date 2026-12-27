package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.DocumentMedical;

import java.util.List;
import java.util.Optional;

/** Ordonnances et certificats. */
public interface DocumentMedicalDao {

    DocumentMedical sauvegarder(DocumentMedical document);

    Optional<DocumentMedical> trouverParId(int id);

    List<DocumentMedical> listerParPatient(int patientId);

    /** Recherche par patient (nom, prénom, n° de dossier). Un mot-clé vide renvoie tout. */
    List<DocumentMedical> rechercher(String motCle);
}
