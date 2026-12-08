package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.FactureDao;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.StatutFacture;
import com.emsi.dentagest.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;

public class FactureDaoImpl implements FactureDao {

    private static final String BASE_SELECT =
            "SELECT DISTINCT f FROM Facture f " +
            "JOIN FETCH f.consultation c " +
            "JOIN FETCH c.patient p " +
            "JOIN FETCH c.dentiste d ";

    @Override
    public Optional<Facture> trouverParId(int id) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE f.id = :id", Facture.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
        }
    }

    @Override
    public Optional<Facture> trouverParNumero(String numero) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE f.numero = :numero", Facture.class)
                    .setParameter("numero", numero)
                    .uniqueResultOptional();
        }
    }

    @Override
    public Optional<Facture> trouverActiveParConsultationId(int consultationId) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT +
                    "WHERE c.id = :cid AND f.statut <> :annulee " +
                    "ORDER BY f.id DESC", Facture.class)
                    .setParameter("cid", consultationId)
                    .setParameter("annulee", StatutFacture.ANNULEE)
                    .setMaxResults(1)
                    .uniqueResultOptional();
        }
    }

    @Override
    public List<Facture> trouverTous() {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "ORDER BY f.date DESC, f.id DESC", Facture.class)
                    .getResultList();
        }
    }

    @Override
    public List<Facture> trouverParPatientId(int patientId) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE p.id = :pid ORDER BY f.date DESC, f.id DESC", Facture.class)
                    .setParameter("pid", patientId)
                    .getResultList();
        }
    }

    @Override
    public List<Facture> trouverParStatut(StatutFacture statut) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE f.statut = :statut ORDER BY f.date DESC, f.id DESC", Facture.class)
                    .setParameter("statut", statut)
                    .getResultList();
        }
    }

    @Override
    public List<Facture> rechercher(String motCle, StatutFacture statut, LocalDate dateDebut, LocalDate dateFin) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            StringBuilder hql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");

            if (motCle != null && !motCle.isBlank()) {
                hql.append("AND (LOWER(f.numero) LIKE :kw ")
                   .append("OR LOWER(p.nom) LIKE :kw ")
                   .append("OR LOWER(p.prenom) LIKE :kw ")
                   .append("OR LOWER(p.numeroDossier) LIKE :kw ")
                   .append("OR LOWER(COALESCE(p.cin, '')) LIKE :kw) ");
            }
            if (statut != null) {
                hql.append("AND f.statut = :statut ");
            }
            if (dateDebut != null) {
                hql.append("AND f.date >= :debut ");
            }
            if (dateFin != null) {
                hql.append("AND f.date <= :fin ");
            }
            hql.append("ORDER BY f.date DESC, f.id DESC");

            Query<Facture> query = session.createQuery(hql.toString(), Facture.class);
            if (motCle != null && !motCle.isBlank()) {
                query.setParameter("kw", "%" + motCle.trim().toLowerCase() + "%");
            }
            if (statut != null) {
                query.setParameter("statut", statut);
            }
            if (dateDebut != null) {
                query.setParameter("debut", dateDebut.atStartOfDay());
            }
            if (dateFin != null) {
                query.setParameter("fin", LocalDateTime.of(dateFin, LocalTime.MAX));
            }
            return query.getResultList();
        }
    }

    @Override
    public void enregistrer(Facture facture) {
        Transaction tx = null;
        try (Session session = HibernateUtil.ouvrirSession()) {
            tx = session.beginTransaction();
            session.persist(facture);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de l'enregistrement de la facture", e);
        }
    }

    @Override
    public void modifier(Facture facture) {
        Transaction tx = null;
        try (Session session = HibernateUtil.ouvrirSession()) {
            tx = session.beginTransaction();
            session.merge(facture);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de la modification de la facture", e);
        }
    }

    @Override
    public void supprimer(int id) {
        Transaction tx = null;
        try (Session session = HibernateUtil.ouvrirSession()) {
            tx = session.beginTransaction();
            Facture facture = session.get(Facture.class, id);
            if (facture != null) {
                session.remove(facture);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de la suppression de la facture", e);
        }
    }

    @Override
    public String genererProchainNumero() {
        String prefixe = "FAC-" + Year.now().getValue() + "-";
        try (Session session = HibernateUtil.ouvrirSession()) {
            List<String> numeros = session.createQuery(
                    "SELECT f.numero FROM Facture f WHERE f.numero LIKE :prefixe", String.class)
                    .setParameter("prefixe", prefixe + "%")
                    .getResultList();

            int maxSeq = 0;
            for (String num : numeros) {
                if (num != null && num.startsWith(prefixe)) {
                    try {
                        int seq = Integer.parseInt(num.substring(prefixe.length()));
                        if (seq > maxSeq) {
                            maxSeq = seq;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return String.format("%s%04d", prefixe, maxSeq + 1);
        }
    }

    @Override
    public Optional<Consultation> trouverConsultationParId(int consultationId) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    "SELECT c FROM Consultation c " +
                    "JOIN FETCH c.patient " +
                    "JOIN FETCH c.dentiste " +
                    "WHERE c.id = :cid", Consultation.class)
                    .setParameter("cid", consultationId)
                    .uniqueResultOptional();
        }
    }

    @Override
    public List<Consultation> trouverConsultationsNonFacturees() {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    "SELECT c FROM Consultation c " +
                    "JOIN FETCH c.patient " +
                    "JOIN FETCH c.dentiste " +
                    "WHERE NOT EXISTS (" +
                    "  SELECT 1 FROM Facture f WHERE f.consultation = c AND f.statut <> :annulee" +
                    ") ORDER BY c.date DESC, c.id DESC", Consultation.class)
                    .setParameter("annulee", StatutFacture.ANNULEE)
                    .getResultList();
        }
    }

    @Override
    public List<ActeRealise> trouverActesRealisesParConsultation(int consultationId) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    "SELECT ar FROM ActeRealise ar " +
                    "JOIN FETCH ar.acte " +
                    "WHERE ar.consultation.id = :cid " +
                    "ORDER BY ar.id ASC", ActeRealise.class)
                    .setParameter("cid", consultationId)
                    .getResultList();
        }
    }
}
