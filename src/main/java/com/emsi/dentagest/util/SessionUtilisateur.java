package com.emsi.dentagest.util;

import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.ui.auth.LoginFrame;;

public class SessionUtilisateur {

    private static Utilisateur utilisateurConnecte;

    public static void connecter(Utilisateur utilisateur) {
        utilisateurConnecte = utilisateur;
    }

    public static Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public static boolean estConnecte() {
        return utilisateurConnecte != null;
    }

    public static void deconnecter() {
        utilisateurConnecte = null;
     
    }
}
