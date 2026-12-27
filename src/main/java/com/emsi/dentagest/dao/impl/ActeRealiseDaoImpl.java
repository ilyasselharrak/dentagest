package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.ActeRealiseDao;
import com.emsi.dentagest.model.ActeRealise;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ActeRealiseDaoImpl extends AbstractHibernateDao<ActeRealise> implements ActeRealiseDao {

    public ActeRealiseDaoImpl() {
        super(ActeRealise.class);
    }

    @Override
    public List<ActeRealise> listerParConsultation(int consultationId) {
        return lire(session -> session.createQuery(
                        "select r from ActeRealise r join fetch r.acte "
                                + "where r.consultation.id = :id order by r.id", ActeRealise.class)
                .setParameter("id", consultationId)
                .getResultList());
    }

    @Override
    public Map<Integer, Double> totauxParConsultation() {
        List<Object[]> lignes = lire(session -> session.createQuery(
                        "select r.consultation.id, sum(r.prixApplique) from ActeRealise r group by r.consultation.id",
                        Object[].class)
                .getResultList());
        Map<Integer, Double> totaux = new HashMap<>();
        for (Object[] ligne : lignes) {
            totaux.put(((Number) ligne[0]).intValue(), ((Number) ligne[1]).doubleValue());
        }
        return totaux;
    }
}
