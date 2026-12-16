package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.RendezVousDao;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;

import java.time.LocalDateTime;
import java.util.List;

public class RendezVousDaoImpl extends AbstractHibernateDao<RendezVous> implements RendezVousDao {

    /** Charge patient et dentiste en une seule requête (évite le problème N+1). */
    private static final String SELECT_AVEC_JOINTURES =
            "select r from RendezVous r join fetch r.patient join fetch r.dentiste ";

    public RendezVousDaoImpl() {
        super(RendezVous.class);
    }

    @Override
    public List<RendezVous> listerEntre(LocalDateTime debut, LocalDateTime fin, Integer dentisteId) {
        String hql = SELECT_AVEC_JOINTURES
                + "where r.dateHeure >= :debut and r.dateHeure < :fin "
                + (dentisteId != null ? "and r.dentiste.id = :dentisteId " : "")
                + "order by r.dateHeure";
        return lire(session -> {
            var requete = session.createQuery(hql, RendezVous.class)
                    .setParameter("debut", debut)
                    .setParameter("fin", fin);
            if (dentisteId != null) {
                requete.setParameter("dentisteId", dentisteId);
            }
            return requete.getResultList();
        });
    }

    @Override
    public List<RendezVous> listerParPatient(int patientId) {
        return lire(session -> session.createQuery(
                        SELECT_AVEC_JOINTURES + "where r.patient.id = :id order by r.dateHeure desc",
                        RendezVous.class)
                .setParameter("id", patientId)
                .getResultList());
    }

    @Override
    public List<RendezVous> listerActifsDentiste(int dentisteId, LocalDateTime debutMin,
                                                 LocalDateTime finMax, int idAExclure) {
        return listerActifs("r.dentiste.id", dentisteId, debutMin, finMax, idAExclure);
    }

    @Override
    public List<RendezVous> listerActifsPatient(int patientId, LocalDateTime debutMin,
                                                LocalDateTime finMax, int idAExclure) {
        return listerActifs("r.patient.id", patientId, debutMin, finMax, idAExclure);
    }

    private List<RendezVous> listerActifs(String champ, int valeur, LocalDateTime debutMin,
                                          LocalDateTime finMax, int idAExclure) {
        String hql = SELECT_AVEC_JOINTURES
                + "where " + champ + " = :valeur "
                + "and r.statut not in (:inactifs) "
                + "and r.id <> :idAExclure "
                + "and r.dateHeure >= :debutMin and r.dateHeure < :finMax "
                + "order by r.dateHeure";
        return lire(session -> session.createQuery(hql, RendezVous.class)
                .setParameter("valeur", valeur)
                .setParameterList("inactifs", List.of(StatutRendezVous.ANNULE, StatutRendezVous.ABSENT))
                .setParameter("idAExclure", idAExclure)
                .setParameter("debutMin", debutMin)
                .setParameter("finMax", finMax)
                .getResultList());
    }

    @Override
    public long compterEntre(LocalDateTime debut, LocalDateTime fin, StatutRendezVous statut) {
        String hql = "select count(r) from RendezVous r where r.dateHeure >= :debut and r.dateHeure < :fin"
                + (statut != null ? " and r.statut = :statut" : "");
        Long nb = lire(session -> {
            var requete = session.createQuery(hql, Long.class)
                    .setParameter("debut", debut)
                    .setParameter("fin", fin);
            if (statut != null) {
                requete.setParameter("statut", statut);
            }
            return requete.uniqueResult();
        });
        return nb == null ? 0 : nb;
    }

    @Override
    public List<Dentiste> listerDentistesActifs() {
        return lire(session -> session.createQuery(
                        "from Dentiste d where d.actif = true order by d.nom, d.prenom", Dentiste.class)
                .getResultList());
    }
}
