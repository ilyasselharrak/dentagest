package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.Acte;

import java.util.List;
import java.util.Optional;

/** Catalogue des actes du cabinet. */
public interface ActeDao {

    Acte sauvegarder(Acte acte);

    Acte modifier(Acte acte);

    void supprimer(int id);

    Optional<Acte> trouverParId(int id);

    /** Tous les actes, triés par code. */
    List<Acte> listerTous();

    /** Vrai si un autre acte (id différent de idAExclure) porte déjà ce code. */
    boolean codeExiste(String code, int idAExclure);

    /** Vrai si l'acte a déjà été réalisé dans une consultation. */
    boolean estUtilise(int id);
}
