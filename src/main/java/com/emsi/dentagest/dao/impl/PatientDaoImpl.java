package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.PatientDao;
import com.emsi.dentagest.model.Patient;

import java.util.List;

public class PatientDaoImpl extends AbstractHibernateDao<Patient> implements PatientDao {

    public PatientDaoImpl() {
        super(Patient.class);
    }

    @Override
    public void supprimerAvecRendezVous(int id) {
        ecrire(session -> {
            session.createMutationQuery("delete from RendezVous r where r.patient.id = :id")
                    .setParameter("id", id)
                    .executeUpdate();
            Patient patient = session.get(Patient.class, id);
            if (patient != null) {
                session.remove(patient);
            }
            return null;
        });
    }

    @Override
    public List<Patient> listerTous() {
        return lire(session -> session
                .createQuery("from Patient p order by p.nom, p.prenom", Patient.class)
                .getResultList());
    }

    @Override
    public List<Patient> rechercher(String motCle, boolean inclureArchives) {
        String filtre = motCle == null ? "" : motCle.trim().toLowerCase();
        String hql = """
                from Patient p
                where (:inclureArchives = true or p.archive = false)
                  and (:filtre = ''
                       or lower(p.nom) like :motif
                       or lower(p.prenom) like :motif
                       or lower(concat(p.nom, ' ', p.prenom)) like :motif
                       or lower(concat(p.prenom, ' ', p.nom)) like :motif
                       or lower(p.numeroDossier) like :motif
                       or lower(p.cin) like :motif
                       or p.telephone like :motif)
                order by p.nom, p.prenom
                """;
        return lire(session -> session.createQuery(hql, Patient.class)
                .setParameter("inclureArchives", inclureArchives)
                .setParameter("filtre", filtre)
                .setParameter("motif", "%" + filtre + "%")
                .getResultList());
    }

    @Override
    public boolean cinExiste(String cin, int idAExclure) {
        Long nb = lire(session -> session.createQuery(
                        "select count(p) from Patient p where upper(p.cin) = upper(:cin) and p.id <> :id",
                        Long.class)
                .setParameter("cin", cin)
                .setParameter("id", idAExclure)
                .uniqueResult());
        return nb != null && nb > 0;
    }

    @Override
    public String dernierNumeroDossier(String prefixe) {
        return lire(session -> session.createQuery(
                        "select max(p.numeroDossier) from Patient p where p.numeroDossier like :prefixe",
                        String.class)
                .setParameter("prefixe", prefixe + "%")
                .uniqueResult());
    }

    @Override
    public long compterActifs() {
        Long nb = lire(session -> session.createQuery(
                        "select count(p) from Patient p where p.archive = false", Long.class)
                .uniqueResult());
        return nb == null ? 0 : nb;
    }
}
