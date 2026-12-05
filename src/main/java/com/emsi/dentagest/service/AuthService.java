
package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.UtilisateurDAO;
import com.emsi.dentagest.dao.impl.UtilisateurDAOImpl;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.util.PasswordUtil;

import java.util.Optional;

public class AuthService {

    private final UtilisateurDAO utilisateurDAO;

    public AuthService() {
        this.utilisateurDAO = new UtilisateurDAOImpl();
    }

    public Optional<Utilisateur> authentifier(String login, String motDePasse) {

        if (login == null || login.isBlank()
                || motDePasse == null || motDePasse.isBlank()) {
            return Optional.empty();
        }

        Optional<Utilisateur> resultat = utilisateurDAO.trouverParLogin(login.trim());

        if (resultat.isEmpty()) {
            return Optional.empty();
        }

        Utilisateur utilisateur = resultat.get();

        if (!utilisateur.isActif()) {
            return Optional.empty();
        }

        boolean motDePasseCorrect = PasswordUtil.verifier(motDePasse, utilisateur.getMotDePasseHash());

        if (!motDePasseCorrect) {
            return Optional.empty();
        }

        return Optional.of(utilisateur);
    }
}
