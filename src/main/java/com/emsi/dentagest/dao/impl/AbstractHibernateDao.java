package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Base commune des DAO Hibernate.
 * <p>
 * Centralise l'ouverture/fermeture des sessions et la gestion des transactions
 * (commit / rollback) pour que chaque DAO ne contienne que ses requêtes.
 * Toute erreur technique est convertie en {@link DentaGestException}.
 *
 * @param <T> type de l'entité gérée
 */
public abstract class AbstractHibernateDao<T> {

    private final Class<T> typeEntite;

    protected AbstractHibernateDao(Class<T> typeEntite) {
        this.typeEntite = typeEntite;
    }

    /** Exécute une opération en lecture seule (sans transaction explicite). */
    protected <R> R lire(Function<Session, R> operation) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return operation.apply(session);
        } catch (DentaGestException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new DentaGestException("Erreur de lecture en base : " + e.getMessage(), e);
        }
    }

    /** Exécute une opération d'écriture dans une transaction (rollback automatique en cas d'erreur). */
    protected <R> R ecrire(Function<Session, R> operation) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                R resultat = operation.apply(session);
                tx.commit();
                return resultat;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        } catch (DentaGestException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new DentaGestException("Erreur d'écriture en base : " + e.getMessage(), e);
        }
    }

    public T sauvegarder(T entite) {
        return ecrire(session -> {
            session.persist(entite);
            return entite;
        });
    }

    public T modifier(T entite) {
        return ecrire(session -> session.merge(entite));
    }

    public Optional<T> trouverParId(int id) {
        return lire(session -> Optional.ofNullable(session.get(typeEntite, id)));
    }

    public List<T> listerTous() {
        return lire(session -> session
                .createQuery("from " + typeEntite.getSimpleName(), typeEntite)
                .getResultList());
    }
}
