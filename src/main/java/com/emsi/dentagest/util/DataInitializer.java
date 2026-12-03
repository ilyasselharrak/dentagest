package com.emsi.dentagest.util;

import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;
import org.hibernate.Session;
import org.hibernate.Transaction;

public class DataInitializer {

    public static void initialiserUtilisateursParDefaut() {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            if (!loginExiste(session, "admin")) {
                Utilisateur admin = new Utilisateur();
                admin.setLogin("admin");
                admin.setMotDePasseHash(PasswordUtil.hacher("admin123"));
                admin.setRole(Role.ADMINISTRATEUR);
                admin.setNom("Admin");
                admin.setPrenom("Systeme");
                admin.setActif(true);
                session.persist(admin);
            }

            if (!loginExiste(session, "dentiste")) {
                Dentiste dentiste = new Dentiste();
                dentiste.setLogin("dentiste");
                dentiste.setMotDePasseHash(PasswordUtil.hacher("dentiste123"));
                dentiste.setRole(Role.DENTISTE);
                dentiste.setNom("Alami");
                dentiste.setPrenom("Karim");
                dentiste.setActif(true);
                dentiste.setSpecialite("Omnipratique");
                dentiste.setNumeroOrdre("ORD-001");
                session.persist(dentiste);
            }

            if (!loginExiste(session, "secretaire")) {
                Utilisateur secretaire = new Utilisateur();
                secretaire.setLogin("secretaire");
                secretaire.setMotDePasseHash(PasswordUtil.hacher("secretaire123"));
                secretaire.setRole(Role.SECRETAIRE);
                secretaire.setNom("Bennani");
                secretaire.setPrenom("Sara");
                secretaire.setActif(true);
                session.persist(secretaire);
            }

            tx.commit();
            System.out.println("Comptes par défaut (ADMINISTRATEUR, DENTISTE, SECRETAIRE) vérifiés/créés.");
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Erreur lors de l'initialisation des utilisateurs", e);
        }
    }

    private static boolean loginExiste(Session session, String login) {
        Long count = session.createQuery(
                "SELECT COUNT(u) FROM Utilisateur u WHERE u.login = :login", Long.class)
                .setParameter("login", login)
                .uniqueResult();
        return count != null && count > 0;
    }
}