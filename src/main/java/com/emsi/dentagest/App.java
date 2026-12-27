
package com.emsi.dentagest;

import com.emsi.dentagest.service.ActeService;
import com.emsi.dentagest.util.DataInitializer;
import com.emsi.dentagest.util.HibernateUtil;
import com.emsi.dentagest.ui.auth.LoginFrame;

import org.hibernate.Session;
import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {

        System.out.println("Initialisation de DentaGest...");

        try {
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                System.out.println(
                    "Session Hibernate ouverte : " + session.isOpen()
                );
            }

            DataInitializer.initialiserUtilisateursParDefaut();
            new ActeService().initialiserCatalogue();

            SwingUtilities.invokeLater(() -> {
                LoginFrame login = new LoginFrame();
                login.setVisible(true);
            });

        } catch (Exception e) {
            e.printStackTrace();
            HibernateUtil.shutdown();
        }
    }
}
