package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.PaiementDao;
import com.emsi.dentagest.model.ModePaiement;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.TypePaiement;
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

public class PaiementDaoImpl implements PaiementDao {

    private static final String BASE_SELECT =
            "SELECT p FROM Paiement p " +
            "JOIN FETCH p.facture f " +
            "JOIN FETCH f.consultation c " +
            "JOIN FETCH c.patient pat " +
            "JOIN FETCH c.dentiste d ";

    @Override
    public Optional<Paiement> trouverParId(int id) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE p.id = :id", Paiement.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
        }
    }

    @Override
    public Optional<Paiement> trouverParNumeroRecu(String numeroRecu) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE p.numeroRecu = :recu", Paiement.class)
                    .setParameter("recu", numeroRecu)
                    .uniqueResultOptional();
        }
    }

    @Override
    public List<Paiement> trouverTous() {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "ORDER BY p.date DESC, p.id DESC", Paiement.class)
                    .getResultList();
        }
    }

    @Override
    public List<Paiement> trouverParFactureId(int factureId) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            return session.createQuery(
                    BASE_SELECT + "WHERE f.id = :fid ORDER BY p.date ASC, p.id ASC", Paiement.class)
                    .setParameter("fid", factureId)
                    .getResultList();
        }
    }

    @Override
    public List<Paiement> rechercher(String motCle, ModePaiement mode, LocalDate dateDebut, LocalDate dateFin) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            StringBuilder hql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");

            if (motCle != null && !motCle.isBlank()) {
                hql.append("AND (LOWER(COALESCE(p.numeroRecu, '')) LIKE :kw ")
                   .append("OR LOWER(f.numero) LIKE :kw ")
                   .append("OR LOWER(pat.nom) LIKE :kw ")
                   .append("OR LOWER(pat.prenom) LIKE :kw ")
                   .append("OR LOWER(COALESCE(p.reference, '')) LIKE :kw) ");
            }
            if (mode != null) {
                hql.append("AND p.mode = :mode ");
            }
            if (dateDebut != null) {
                hql.append("AND p.date >= :debut ");
            }
            if (dateFin != null) {
                hql.append("AND p.date <= :fin ");
            }
            hql.append("ORDER BY p.date DESC, p.id DESC");

            Query<Paiement> query = session.createQuery(hql.toString(), Paiement.class);
            if (motCle != null && !motCle.isBlank()) {
                query.setParameter("kw", "%" + motCle.trim().toLowerCase() + "%");
            }
            if (mode != null) {
                query.setParameter("mode", mode);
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
    public double calculerTotalNetPayePourFacture(int factureId) {
        try (Session session = HibernateUtil.ouvrirSession()) {
            Double encaisse = session.createQuery(
                    "SELECT COALESCE(SUM(p.montant), 0.0) FROM Paiement p " +
                    "WHERE p.facture.id = :fid AND (p.type IS NULL OR p.type = :paiement)", Double.class)
                    .setParameter("fid", factureId)
                    .setParameter("paiement", TypePaiement.PAIEMENT)
                    .uniqueResult();

            Double rembourse = session.createQuery(
                    "SELECT COALESCE(SUM(p.montant), 0.0) FROM Paiement p " +
                    "WHERE p.facture.id = :fid AND p.type = :remboursement", Double.class)
                    .setParameter("fid", factureId)
                    .setParameter("remboursement", TypePaiement.REMBOURSEMENT)
                    .uniqueResult();

            return Math.max(0.0, (encaisse != null ? encaisse : 0.0) - (rembourse != null ? rembourse : 0.0));
        }
    }

    @Override
    public void enregistrer(Paiement paiement) {
        Transaction tx = null;
        try (Session session = HibernateUtil.ouvrirSession()) {
            tx = session.beginTransaction();
            session.persist(paiement);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de l'enregistrement du paiement", e);
        }
    }

    @Override
    public void modifier(Paiement paiement) {
        Transaction tx = null;
        try (Session session = HibernateUtil.ouvrirSession()) {
            tx = session.beginTransaction();
            session.merge(paiement);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de la modification du paiement", e);
        }
    }

    @Override
    public void supprimer(int id) {
        Transaction tx = null;
        try (Session session = HibernateUtil.ouvrirSession()) {
            tx = session.beginTransaction();
            Paiement paiement = session.get(Paiement.class, id);
            if (paiement != null) {
                session.remove(paiement);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de la suppression du paiement", e);
        }
    }

    @Override
    public String genererProchainNumeroRecu(boolean remboursement) {
        String prefixe = (remboursement ? "RMB-" : "REC-") + Year.now().getValue() + "-";
        try (Session session = HibernateUtil.ouvrirSession()) {
            List<String> numeros = session.createQuery(
                    "SELECT p.numeroRecu FROM Paiement p WHERE p.numeroRecu LIKE :prefixe", String.class)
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
}
