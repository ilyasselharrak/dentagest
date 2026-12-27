package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.DocumentMedicalDao;
import com.emsi.dentagest.model.DocumentMedical;

import java.util.List;

public class DocumentMedicalDaoImpl extends AbstractHibernateDao<DocumentMedical> implements DocumentMedicalDao {

    private static final String SELECT_AVEC_JOINTURES =
            "select doc from DocumentMedical doc join fetch doc.consultation c "
                    + "join fetch c.patient p join fetch c.dentiste ";

    public DocumentMedicalDaoImpl() {
        super(DocumentMedical.class);
    }

    @Override
    public List<DocumentMedical> listerParPatient(int patientId) {
        return lire(session -> session.createQuery(
                        SELECT_AVEC_JOINTURES + "where p.id = :id order by doc.date desc, doc.id desc",
                        DocumentMedical.class)
                .setParameter("id", patientId)
                .getResultList());
    }

    @Override
    public List<DocumentMedical> rechercher(String motCle) {
        String mot = motCle == null ? "" : motCle.trim().toLowerCase();
        return lire(session -> session.createQuery(
                        SELECT_AVEC_JOINTURES
                                + "where lower(p.nom) like :mot or lower(p.prenom) like :mot "
                                + "or lower(p.numeroDossier) like :mot order by doc.date desc, doc.id desc",
                        DocumentMedical.class)
                .setParameter("mot", "%" + mot + "%")
                .getResultList());
    }
}
