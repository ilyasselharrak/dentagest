package com.emsi.dentagest.service;

import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.Utilisateur;
import org.junit.Test;

import java.io.StringWriter;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.*;

/** Droits d'accès (section 4 du cahier des charges) et export CSV (EF-27). */
public class DroitsEtExportTest {

    private static Utilisateur utilisateur(Role role, int id) {
        Utilisateur u = role == Role.DENTISTE ? new Dentiste() : new Utilisateur();
        u.setId(id);
        u.setRole(role);
        u.setActif(true);
        return u;
    }

    @Test
    public void administrateurEnConsultationSeule() {
        Utilisateur admin = utilisateur(Role.ADMINISTRATEUR, 1);
        assertTrue(DroitsPatientsRdv.peutConsulterPatients(admin));
        assertFalse(DroitsPatientsRdv.peutModifierPatients(admin));
        assertFalse(DroitsPatientsRdv.peutVoirDossierMedical(admin));
        assertFalse(DroitsPatientsRdv.peutGererRendezVous(admin));
        assertNull(DroitsPatientsRdv.agendaImpose(admin));
    }

    @Test
    public void secretaireSansDossierMedical() {
        Utilisateur secretaire = utilisateur(Role.SECRETAIRE, 3);
        assertTrue(DroitsPatientsRdv.peutModifierPatients(secretaire));
        assertTrue(DroitsPatientsRdv.peutGererRendezVous(secretaire));
        assertFalse(DroitsPatientsRdv.peutVoirDossierMedical(secretaire));
        assertNull(DroitsPatientsRdv.agendaImpose(secretaire));
    }

    @Test
    public void dentisteLimiteASonAgenda() {
        Utilisateur dentiste = utilisateur(Role.DENTISTE, 2);
        assertTrue(DroitsPatientsRdv.peutVoirDossierMedical(dentiste));
        assertEquals(Integer.valueOf(2), DroitsPatientsRdv.agendaImpose(dentiste));

        Dentiste lui = new Dentiste();
        lui.setId(2);
        Dentiste autre = new Dentiste();
        autre.setId(5);
        RendezVous sonRdv = new RendezVous();
        sonRdv.setDentiste(lui);
        RendezVous rdvAutre = new RendezVous();
        rdvAutre.setDentiste(autre);
        assertTrue(DroitsPatientsRdv.peutModifierRendezVous(dentiste, sonRdv));
        assertFalse(DroitsPatientsRdv.peutModifierRendezVous(dentiste, rdvAutre));
    }

    @Test
    public void compteDesactiveSansDroits() {
        Utilisateur secretaire = utilisateur(Role.SECRETAIRE, 3);
        secretaire.setActif(false);
        assertFalse(DroitsPatientsRdv.peutModifierPatients(secretaire));
        assertFalse(DroitsPatientsRdv.peutModifierPatients(null));
    }

    @Test
    public void champCsvEchappeLesCaracteresSpeciaux() {
        assertEquals("Rabat", PatientService.champCsv("Rabat"));
        assertEquals("\"12; rue Atlas\"", PatientService.champCsv("12; rue Atlas"));
        assertEquals("\"dit \"\"Simo\"\"\"", PatientService.champCsv("dit \"Simo\""));
        assertEquals("", PatientService.champCsv(null));
    }

    @Test
    public void exportCsvSansDonneesMedicales() throws Exception {
        Patient p = new Patient();
        p.setNumeroDossier("PAT-2026-0001");
        p.setNom("Tazi");
        p.setPrenom("Omar");
        p.setDateNaissance(LocalDate.of(2012, 1, 20));
        p.setAllergies("Pénicilline");
        StringWriter sortie = new StringWriter();
        new PatientService(null, null).exporterCsv(List.of(p), sortie);
        String csv = sortie.toString();
        assertTrue(csv.contains("PAT-2026-0001;Tazi;Omar;;20/01/2012;;;;Actif"));
        assertFalse("les allergies ne doivent pas être exportées", csv.contains("Pénicilline"));
    }
}
