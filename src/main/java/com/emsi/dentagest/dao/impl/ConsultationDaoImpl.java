package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.ConsultationDao;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutFacture;
import com.emsi.dentagest.model.StatutRendezVous;
import org.hibernate.Session;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ConsultationDaoImpl extends AbstractHibernateDao<Consultation> implements ConsultationDao {

    private static final String SELECT_AVEC_JOINTURES =
            "select c from Consultation c join fetch c.patient p join fetch c.dentiste d left join fetch c.rendezVous ";

    public ConsultationDaoImpl() {
        super(Consultation.class);
    }

    @Override
    public Consultation enregistrer(Consultation consultation, List<ActeRealise> actes) {
        return ecrire(session -> {
            if (consultation.getRendezVous() != null) {
                RendezVous rdv = session.get(RendezVous.class, consultation.getRendezVous().getId());
                rdv.setStatut(StatutRendezVous.HONORE);
                consultation.setRendezVous(rdv);
            }
            session.persist(consultation);
            ajouterActes(session, consultation, actes);
            return consultation;
        });
    }

    @Override
    public Consultation modifierAvecActes(Consultation consultation, List<ActeRealise> actes) {
        return ecrire(session -> {
            Consultation c = session.merge(consultation);
            session.createMutationQuery("delete from ActeRealise r where r.consultation.id = :id")
                    .setParameter("id", c.getId())
                    .executeUpdate();
            ajouterActes(session, c, actes);
            return c;
        });
    }

    private void ajouterActes(Session session, Consultation consultation, List<ActeRealise> actes) {
        for (ActeRealise a : actes) {
            session.persist(new ActeRealise(0, a.getDent(), a.getPrixApplique(), consultation, a.getActe()));
        }
    }

    @Override
    public Optional<Consultation> trouverParId(int id) {
        return lire(session -> session.createQuery(SELECT_AVEC_JOINTURES + "where c.id = :id", Consultation.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    @Override
    public List<Consultation> rechercher(String motCle, LocalDateTime debut, LocalDateTime fin, Integer dentisteId) {
        String mot = motCle == null ? "" : motCle.trim().toLowerCase();
        StringBuilder hql = new StringBuilder(SELECT_AVEC_JOINTURES).append("where 1 = 1 ");
        if (!mot.isEmpty()) {
            hql.append("and (lower(p.nom) like :mot or lower(p.prenom) like :mot or lower(p.numeroDossier) like :mot) ");
        }
        if (debut != null) {
            hql.append("and c.date >= :debut ");
        }
        if (fin != null) {
            hql.append("and c.date < :fin ");
        }
        if (dentisteId != null) {
            hql.append("and d.id = :dentisteId ");
        }
        hql.append("order by c.date desc, c.id desc");

        return lire(session -> {
            var requete = session.createQuery(hql.toString(), Consultation.class);
            if (!mot.isEmpty()) {
                requete.setParameter("mot", "%" + mot + "%");
            }
            if (debut != null) {
                requete.setParameter("debut", debut);
            }
            if (fin != null) {
                requete.setParameter("fin", fin);
            }
            if (dentisteId != null) {
                requete.setParameter("dentisteId", dentisteId);
            }
            return requete.getResultList();
        });
    }

    @Override
    public boolean existePourRendezVous(int rendezVousId) {
        Long nb = lire(session -> session.createQuery(
                        "select count(c) from Consultation c where c.rendezVous.id = :id", Long.class)
                .setParameter("id", rendezVousId)
                .uniqueResult());
        return nb != null && nb > 0;
    }

    @Override
    public boolean estFacturee(int consultationId) {
        Long nb = lire(session -> session.createQuery(
                        "select count(f) from Facture f where f.consultation.id = :id and f.statut <> :annulee",
                        Long.class)
                .setParameter("id", consultationId)
                .setParameter("annulee", StatutFacture.ANNULEE)
                .uniqueResult());
        return nb != null && nb > 0;
    }
}
