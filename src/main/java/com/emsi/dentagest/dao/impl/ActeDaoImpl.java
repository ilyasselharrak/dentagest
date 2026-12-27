package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.ActeDao;
import com.emsi.dentagest.model.Acte;

import java.util.List;

public class ActeDaoImpl extends AbstractHibernateDao<Acte> implements ActeDao {

    public ActeDaoImpl() {
        super(Acte.class);
    }

    @Override
    public void supprimer(int id) {
        ecrire(session -> {
            Acte acte = session.get(Acte.class, id);
            if (acte != null) {
                session.remove(acte);
            }
            return null;
        });
    }

    @Override
    public List<Acte> listerTous() {
        return lire(session -> session.createQuery("from Acte a order by a.code", Acte.class).getResultList());
    }

    @Override
    public boolean codeExiste(String code, int idAExclure) {
        Long nb = lire(session -> session.createQuery(
                        "select count(a) from Acte a where upper(a.code) = :code and a.id <> :id", Long.class)
                .setParameter("code", code.toUpperCase())
                .setParameter("id", idAExclure)
                .uniqueResult());
        return nb != null && nb > 0;
    }

    @Override
    public boolean estUtilise(int id) {
        Long nb = lire(session -> session.createQuery(
                        "select count(r) from ActeRealise r where r.acte.id = :id", Long.class)
                .setParameter("id", id)
                .uniqueResult());
        return nb != null && nb > 0;
    }
}
