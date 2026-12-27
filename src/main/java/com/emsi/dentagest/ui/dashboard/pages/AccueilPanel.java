package com.emsi.dentagest.ui.dashboard.pages;

import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;

import javax.swing.*;
import java.awt.*;

/**
 * Page « Accueil » : affiche le tableau de bord correspondant au rôle de l'utilisateur connecté.
 * <ul>
 *   <li>Administrateur → {@link AccueilAdminPanel}</li>
 *   <li>Dentiste → {@link AccueilDentistePanel}</li>
 *   <li>Secrétaire → {@link AccueilSecretairePanel}</li>
 * </ul>
 */
public class AccueilPanel extends JPanel {

    public AccueilPanel(Utilisateur utilisateur) {

        setLayout(new BorderLayout());
        setBackground(DashboardUi.FOND);

        add(creerTableauDeBord(utilisateur), BorderLayout.CENTER);
    }

    private JPanel creerTableauDeBord(Utilisateur utilisateur) {

        switch (utilisateur.getRole()) {

            case ADMINISTRATEUR:
                return new AccueilAdminPanel(utilisateur);

            case DENTISTE:
                return new AccueilDentistePanel(utilisateur);

            case SECRETAIRE:
            default:
                return new AccueilSecretairePanel(utilisateur);
        }
    }
}
