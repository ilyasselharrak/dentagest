package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.UtilisateurDAO;
import com.emsi.dentagest.dao.impl.UtilisateurDAOImpl;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.util.PasswordUtil;
import com.emsi.dentagest.util.SessionUtilisateur;

import java.util.List;
import java.util.Optional;

public class UtilisateurService {

    private final UtilisateurDAO utilisateurDAO;

    public UtilisateurService() {
        this.utilisateurDAO = new UtilisateurDAOImpl();
    }

    public List<Utilisateur> obtenirTous() {
        return utilisateurDAO.trouverTous();
    }

    public Optional<Utilisateur> obtenirParId(int id) {
        return utilisateurDAO.trouverParId(id);
    }

    public void ajouter(Utilisateur utilisateur, String motDePasse) {

        verifierUtilisateur(utilisateur);

        if (motDePasse == null || motDePasse.isBlank()) {
            throw new IllegalArgumentException(
                    "Le mot de passe est obligatoire.");
        }

        String login = utilisateur.getLogin().trim();

        if (utilisateurDAO.trouverParLogin(login).isPresent()) {
            throw new IllegalArgumentException(
                    "Ce login est déjà utilisé.");
        }

        utilisateur.setLogin(login);

        utilisateur.setMotDePasseHash(
                PasswordUtil.hacher(motDePasse));

        utilisateur.setActif(true);

        utilisateurDAO.enregistrer(utilisateur);
    }

    public void modifier(Utilisateur utilisateur) {
        modifier(utilisateur, null);
    }

    public void modifier(Utilisateur utilisateur, String nouveauMotDePasse) {

        verifierUtilisateur(utilisateur);

        Optional<Utilisateur> existant = utilisateurDAO.trouverParId(utilisateur.getId());

        if (existant.isEmpty()) {
            throw new IllegalArgumentException("Utilisateur introuvable.");
        }

        Utilisateur ancien = existant.get();

        String nouveauLogin = utilisateur.getLogin().trim();

        Optional<Utilisateur> utilisateurAvecLogin = utilisateurDAO.trouverParLogin(nouveauLogin);

        if (utilisateurAvecLogin.isPresent()
                && utilisateurAvecLogin.get().getId() != utilisateur.getId()) {

            throw new IllegalArgumentException(
                    "Ce login est déjà utilisé par un autre utilisateur.");
        }

        ancien.setNom(utilisateur.getNom().trim());
        ancien.setPrenom(utilisateur.getPrenom().trim());
        ancien.setLogin(nouveauLogin);

        if (ancien instanceof Dentiste && utilisateur instanceof Dentiste) {

            Dentiste ancienDentiste = (Dentiste) ancien;
            Dentiste nouveauDentiste = (Dentiste) utilisateur;

            ancienDentiste.setSpecialite(nouveauDentiste.getSpecialite());
            ancienDentiste.setNumeroOrdre(nouveauDentiste.getNumeroOrdre());
        }

        if (nouveauMotDePasse != null && !nouveauMotDePasse.isBlank()) {
            ancien.setMotDePasseHash(
                    PasswordUtil.hacher(nouveauMotDePasse));
        }

        utilisateurDAO.modifier(ancien);
    }

    public void changerMotDePasse(
            int id,
            String nouveauMotDePasse) {

        if (nouveauMotDePasse == null ||
                nouveauMotDePasse.isBlank()) {

            throw new IllegalArgumentException(
                    "Le nouveau mot de passe est obligatoire.");
        }

        Utilisateur utilisateur = obtenirParId(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable."));

        utilisateur.setMotDePasseHash(
                PasswordUtil.hacher(nouveauMotDePasse));

        utilisateurDAO.modifier(utilisateur);
    }

    public void desactiver(int id) {

        verifierExistence(id);
        Utilisateur utilisateurConnecte = SessionUtilisateur.getUtilisateurConnecte();

        if (utilisateurConnecte != null && utilisateurConnecte.getId() == id) {

            throw new IllegalArgumentException("Vous ne pouvez pas desactiver votre propre compte.");}
        utilisateurDAO.desactiver(id);
    }

    public void activer(int id) {

        verifierExistence(id);

        utilisateurDAO.activer(id);
    }

    public void supprimer(int id) {

        verifierExistence(id);
        Utilisateur utilisateurConnecte = SessionUtilisateur.getUtilisateurConnecte();

        if (utilisateurConnecte != null
                && utilisateurConnecte.getId() == id) {

            throw new IllegalArgumentException("Vous ne pouvez pas supprimer votre propre compte.");
        }
        utilisateurDAO.supprimer(id);
    }

    private void verifierExistence(int id) {

        if (obtenirParId(id).isEmpty()) {
            throw new IllegalArgumentException(
                    "Utilisateur introuvable.");
        }
    }

    private void verifierUtilisateur(Utilisateur utilisateur) {

        if (utilisateur == null) {
            throw new IllegalArgumentException(
                    "L'utilisateur est obligatoire.");
        }

        if (utilisateur.getLogin() == null ||
                utilisateur.getLogin().isBlank()) {

            throw new IllegalArgumentException(
                    "Le login est obligatoire.");
        }

        if (utilisateur.getNom() == null ||
                utilisateur.getNom().isBlank()) {

            throw new IllegalArgumentException(
                    "Le nom est obligatoire.");
        }

        if (utilisateur.getPrenom() == null ||
                utilisateur.getPrenom().isBlank()) {

            throw new IllegalArgumentException(
                    "Le prénom est obligatoire.");
        }

        if (utilisateur.getRole() == null) {
            throw new IllegalArgumentException(
                    "Le rôle est obligatoire.");
        }
    }
}
