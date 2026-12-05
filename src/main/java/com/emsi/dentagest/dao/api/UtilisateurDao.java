
package com.emsi.dentagest.dao.api;

import com.emsi.dentagest.model.Utilisateur;
import java.util.Optional;
import java.util.List;

public interface UtilisateurDAO {

    Optional<Utilisateur> trouverParLogin(String login);
    Optional<Utilisateur> trouverParId(int id);
    List<Utilisateur> trouverTous();
    void enregistrer(Utilisateur utilisateur);
    void modifier(Utilisateur utilisateur);
    void desactiver(int id);
    void activer(int id);
    void supprimer(int id);


}
