package com.emsi.dentagest;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;
import com.emsi.dentagest.ui.ModulePatientsRdv;
import com.emsi.dentagest.ui.rdv.AlerteRendezVous;
import com.emsi.dentagest.util.DataInitializer;
import com.emsi.dentagest.util.HibernateUtil;
import com.emsi.dentagest.util.PasswordUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Lanceur de test des modules Patients + Rendez-vous, en attendant l'écran de connexion et MainFrame.
 * Clic droit → Run dans l'IDE (MySQL doit être démarré).
 * <ul>
 *   <li>Demande le profil à simuler (administrateur, dentiste, secrétaire) pour tester les droits</li>
 *   <li>Crée des données de démonstration si la base est vide, dont un RDV dans 14 minutes (alerte EF-13)</li>
 * </ul>
 */
public class LanceurModulePatientsRdv {

    public static void main(String[] args) {
        DataInitializer.initialiserUtilisateursParDefaut();
        creerSecondDentiste();
        PatientService patientService = new PatientService();
        RendezVousService rendezVousService = new RendezVousService();
        if (patientService.compterPatientsActifs() == 0) {
            creerDonneesDemo(patientService, rendezVousService);
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // garde le look par défaut
            }
            String[] profils = {"secretaire", "dentiste", "admin"};
            String login = (String) JOptionPane.showInputDialog(null,
                    "Profil à simuler (en attendant l'écran de connexion) :", "DentaGest — test",
                    JOptionPane.QUESTION_MESSAGE, null, profils, profils[0]);
            if (login == null) {
                HibernateUtil.shutdown();
                return;
            }
            Utilisateur utilisateur = chargerUtilisateur(login);

            JFrame fenetre = new JFrame("DentaGest — " + utilisateur);
            JTabbedPane onglets = new JTabbedPane();
            fenetre.add(onglets);
            fenetre.setSize(1250, 780);
            fenetre.setLocationRelativeTo(null);
            fenetre.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            fenetre.setVisible(true);

            AlerteRendezVous alertes = ModulePatientsRdv.integrer(fenetre, onglets, utilisateur);
            fenetre.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    alertes.arreter();
                    HibernateUtil.shutdown();
                }
            });
        });
    }

    private static Utilisateur chargerUtilisateur(String login) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Utilisateur u where u.login = :login", Utilisateur.class)
                    .setParameter("login", login)
                    .uniqueResult();
        }
    }

    /** Un deuxième dentiste pour voir les RDV simultanés côte à côte dans l'agenda. */
    private static void creerSecondDentiste() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long nb = session.createQuery("select count(u) from Utilisateur u where u.login = 'dentiste2'", Long.class)
                    .uniqueResult();
            if (nb != null && nb > 0) {
                return;
            }
            Transaction tx = session.beginTransaction();
            Dentiste d = new Dentiste();
            d.setLogin("dentiste2");
            d.setMotDePasseHash(PasswordUtil.hacher("dentiste123"));
            d.setRole(Role.DENTISTE);
            d.setNom("Berrada");
            d.setPrenom("Leila");
            d.setSpecialite("Orthodontie");
            d.setNumeroOrdre("ORD-002");
            session.persist(d);
            tx.commit();
        }
    }

    private static void creerDonneesDemo(PatientService patients, RendezVousService rdvs) {
        Patient p1 = patients.creer(patient("El Amrani", "Youssef", "AB123456", LocalDate.of(1988, 4, 12), "Homme", "0612345678", null, "Hypertension"));
        Patient p2 = patients.creer(patient("Benjelloun", "Salma", "BE654321", LocalDate.of(1995, 9, 3), "Femme", "0661122334", "Pénicilline", null));
        Patient p3 = patients.creer(patient("Tazi", "Omar", null, LocalDate.of(2012, 1, 20), "Homme", "0700112233", null, null));
        Patient p4 = patients.creer(patient("Idrissi", "Nadia", "G998877", LocalDate.of(1972, 6, 30), "Femme", "0522334455", "Latex", "Diabète type 2"));

        List<Dentiste> dentistes = rdvs.listerDentistes();
        Dentiste d1 = dentistes.get(0);
        Dentiste d2 = dentistes.size() > 1 ? dentistes.get(1) : d1;

        // RDV dans 14 minutes : déclenche l'alerte EF-13 (si on est dans les horaires du cabinet)
        LocalDateTime bientot = LocalDateTime.now().plusMinutes(14).withSecond(0).withNano(0);
        essayer(rdvs, rdv(p2, d1, bientot, 30, "Contrôle"));

        LocalDate jour = LocalDate.now().plusDays(1);
        if (jour.getDayOfWeek() == DayOfWeek.SUNDAY) {
            jour = jour.plusDays(1);
        }
        essayer(rdvs, rdv(p1, d1, jour.atTime(9, 0), 30, "Détartrage"));
        essayer(rdvs, rdv(p4, d1, jour.atTime(10, 0), 60, "Extraction"));
        essayer(rdvs, rdv(p3, d2, jour.atTime(10, 0), 30, "Consultation"));
        LocalDate jeudi = jour.with(TemporalAdjusters.next(DayOfWeek.THURSDAY));
        essayer(rdvs, rdv(p2, d2, jeudi.atTime(15, 0), 90, "Pose couronne"));
    }

    private static void essayer(RendezVousService service, RendezVous rdv) {
        try {
            service.planifier(rdv);
        } catch (DentaGestException e) {
            System.out.println("RDV de démo ignoré : " + e.getMessage());
        }
    }

    private static RendezVous rdv(Patient p, Dentiste d, LocalDateTime debut, int duree, String motif) {
        RendezVous r = new RendezVous();
        r.setPatient(p);
        r.setDentiste(d);
        r.setDateHeure(debut);
        r.setDuree(duree);
        r.setMotif(motif);
        return r;
    }

    private static Patient patient(String nom, String prenom, String cin, LocalDate naissance,
                                   String sexe, String tel, String allergies, String antecedents) {
        Patient p = new Patient();
        p.setNom(nom);
        p.setPrenom(prenom);
        p.setCin(cin);
        p.setDateNaissance(naissance);
        p.setSexe(sexe);
        p.setTelephone(tel);
        p.setAllergies(allergies);
        p.setAntecedents(antecedents);
        return p;
    }
}
