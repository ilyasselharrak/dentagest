package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.HistoriquePatientDao;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HistoriquePatientDaoImpl extends AbstractHibernateDao<Consultation> implements HistoriquePatientDao {

    public HistoriquePatientDaoImpl() {
        super(Consultation.class);
    }

    @Override
    public List<Consultation> listerConsultations(int patientId) {
        return lire(session -> session.createQuery(
                        "select c from Consultation c join fetch c.dentiste "
                                + "where c.patient.id = :id order by c.date desc", Consultation.class)
                .setParameter("id", patientId)
                .getResultList());
    }

    @Override
    public List<ActeRealise> listerActesRealises(int patientId) {
        return lire(session -> session.createQuery(
                        "select a from ActeRealise a join fetch a.acte join fetch a.consultation c "
                                + "join fetch c.dentiste where c.patient.id = :id order by c.date desc",
                        ActeRealise.class)
                .setParameter("id", patientId)
                .getResultList());
    }

    @Override
    public List<Facture> listerFactures(int patientId) {
        return lire(session -> session.createQuery(
                        "select f from Facture f join fetch f.consultation c "
                                + "where c.patient.id = :id order by f.date desc", Facture.class)
                .setParameter("id", patientId)
                .getResultList());
    }

    @Override
    public long compterConsultations(int patientId) {
        Long nb = lire(session -> session.createQuery(
                        "select count(c) from Consultation c where c.patient.id = :id", Long.class)
                .setParameter("id", patientId)
                .uniqueResult());
        return nb == null ? 0 : nb;
    }

    @Override
    public long compterFactures(int patientId) {
        Long nb = lire(session -> session.createQuery(
                        "select count(f) from Facture f where f.consultation.patient.id = :id", Long.class)
                .setParameter("id", patientId)
                .uniqueResult());
        return nb == null ? 0 : nb;
    }

    @Override
    public Map<Integer, Double> totauxPayesParFacture(int patientId) {
        List<Object[]> lignes = lire(session -> session.createQuery(
                        "select p.facture.id, sum(p.montant) from Paiement p "
                                + "where p.facture.consultation.patient.id = :id group by p.facture.id",
                        Object[].class)
                .setParameter("id", patientId)
                .getResultList());
        Map<Integer, Double> totaux = new HashMap<>();
        for (Object[] ligne : lignes) {
            totaux.put(((Number) ligne[0]).intValue(), ((Number) ligne[1]).doubleValue());
        }
        return totaux;
    }
}
