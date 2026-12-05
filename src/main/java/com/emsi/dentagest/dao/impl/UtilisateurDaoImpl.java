
package com.emsi.dentagest.dao.impl;

import com.emsi.dentagest.dao.api.UtilisateurDAO;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.util.HibernateUtil;
import java.util.List;
import org.hibernate.Session;

import java.util.Optional;
import org.hibernate.Transaction;

public class UtilisateurDAOImpl implements UtilisateurDAO {

    @Override
    public Optional<Utilisateur> trouverParLogin(String login) {

        try (Session session = HibernateUtil.getSessionFactory().openSession();) {

            return session.createQuery(
                    "FROM Utilisateur u WHERE u.login = :login",
                    Utilisateur.class)
                    .setParameter("login", login)
                    .uniqueResultOptional();
        }
    }

    @Override
    public Optional<Utilisateur> trouverParId(int id) {

        try (Session session = HibernateUtil.ouvrirSession()) {

            return Optional.ofNullable(
                    session.get(Utilisateur.class, id));
        }
    }

    @Override
    public List<Utilisateur> trouverTous() {

        try (Session session = HibernateUtil.ouvrirSession()) {

            return session.createQuery(
                    "FROM Utilisateur u ORDER BY u.id DESC",
                    Utilisateur.class).getResultList();
        }
    }

    @Override
    public void enregistrer(Utilisateur utilisateur) {

        Transaction transaction = null;

        try (Session session = HibernateUtil.ouvrirSession()) {

            transaction = session.beginTransaction();

            session.persist(utilisateur);

            transaction.commit();

        } catch (Exception e) {

            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            throw new RuntimeException(
                    "Erreur lors de l'enregistrement de l'utilisateur", e);
        }
    }

    @Override
    public void modifier(Utilisateur utilisateur) {

        Transaction transaction = null;

        try (Session session = HibernateUtil.ouvrirSession()) {

            transaction = session.beginTransaction();

            session.merge(utilisateur);

            transaction.commit();

        } catch (Exception e) {

            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            throw new RuntimeException(
                    "Erreur lors de la modification de l'utilisateur", e);
        }
    }

    public void desactiver(int id) {

        changerEtat(id, false);
    }

    @Override
    public void activer(int id) {

        changerEtat(id, true);
    }

    private void changerEtat(int id, boolean actif) {

        Transaction transaction = null;

        try (Session session = HibernateUtil.ouvrirSession()) {

            transaction = session.beginTransaction();

            Utilisateur utilisateur = session.get(Utilisateur.class, id);

            if (utilisateur == null) {
                throw new IllegalArgumentException(
                        "Utilisateur introuvable : " + id);
            }

            utilisateur.setActif(actif);

            transaction.commit();

        } catch (Exception e) {

            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            throw new RuntimeException(
                    "Erreur lors du changement de statut de l'utilisateur", e);
        }
    }
    
    @Override
    public void supprimer(int id) {

        Transaction transaction = null;

        try (Session session = HibernateUtil.ouvrirSession()) {

            transaction = session.beginTransaction();

            Utilisateur utilisateur =
                    session.get(Utilisateur.class, id);

            if (utilisateur == null) {
                throw new IllegalArgumentException(
                        "Utilisateur introuvable : " + id
                );
            }

            session.remove(utilisateur);

            transaction.commit();

        } catch (Exception e) {

            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            throw new RuntimeException(
                    "Erreur lors de la suppression de l'utilisateur", e
            );
        }
    }
}
