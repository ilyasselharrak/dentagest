package com.emsi.dentagest.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    public static String hacher(String motDePasseClair) {
        if (motDePasseClair == null || motDePasseClair.isBlank()) {
            throw new IllegalArgumentException("Le mot de passe ne peut pas être vide.");
        }
        return BCrypt.hashpw(motDePasseClair, BCrypt.gensalt(10));
    }

    public static boolean verifier(String motDePasseClair, String hashStocke) {
        if (motDePasseClair == null || hashStocke == null || hashStocke.isBlank()) {
            return false;
        }
        return BCrypt.checkpw(motDePasseClair, hashStocke);
    }
}