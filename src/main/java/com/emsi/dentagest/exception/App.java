package com.emsi.dentagest.exception;

import com.emsi.dentagest.util.DataInitializer;
import com.emsi.dentagest.util.HibernateUtil;
import org.hibernate.Session;

public class App {

    public static void main(String[] args) {
        System.out.println("Test de connexion Hibernate et génération du schéma...");
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            System.out.println("Session ouverte avec succès : " + session.isOpen());
            DataInitializer.initialiserUtilisateursParDefaut();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            HibernateUtil.shutdown();
            System.out.println("SessionFactory fermée.");
        }
    }
}