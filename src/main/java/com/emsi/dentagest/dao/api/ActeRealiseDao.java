package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.ActeRealise;

import java.util.List;
import java.util.Map;

public interface ActeRealiseDao {

    List<ActeRealise> listerParConsultation(int consultationId);

    /** Total des prix appliqués par consultation (id de la consultation -> total). */
    Map<Integer, Double> totauxParConsultation();
}
