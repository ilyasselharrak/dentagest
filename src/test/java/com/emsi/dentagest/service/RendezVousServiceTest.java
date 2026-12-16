package com.emsi.dentagest.service;

import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import static com.emsi.dentagest.model.StatutRendezVous.*;
import static org.junit.Assert.*;

/** Tests des règles métier du planning — aucune base de données nécessaire. */
public class RendezVousServiceTest {

    private static final LocalDateTime DIX_HEURES = LocalDateTime.of(2030, 1, 7, 10, 0); // un lundi

    // ---------------------------------------------------------------- chevauchement

    @Test
    public void deuxRdvIdentiquesSeChevauchent() {
        assertTrue(RendezVousService.chevauche(DIX_HEURES, 30, DIX_HEURES, 30));
    }

    @Test
    public void rdvQuiCommenceAvantLaFinDeLAutreChevauche() {
        // 10:00–10:30 et 10:15–10:45
        assertTrue(RendezVousService.chevauche(DIX_HEURES, 30, DIX_HEURES.plusMinutes(15), 30));
    }

    @Test
    public void rdvInclusDansUnAutreChevauche() {
        // 10:00–11:00 contient 10:15–10:30
        assertTrue(RendezVousService.chevauche(DIX_HEURES, 60, DIX_HEURES.plusMinutes(15), 15));
    }

    @Test
    public void rdvBoutABoutNeSeChevauchentPas() {
        // 10:00–10:30 puis 10:30–11:00 : la fin est exclue
        assertFalse(RendezVousService.chevauche(DIX_HEURES, 30, DIX_HEURES.plusMinutes(30), 30));
        assertFalse(RendezVousService.chevauche(DIX_HEURES.plusMinutes(30), 30, DIX_HEURES, 30));
    }

    @Test
    public void rdvSeparesNeSeChevauchentPas() {
        assertFalse(RendezVousService.chevauche(DIX_HEURES, 30, DIX_HEURES.plusHours(2), 30));
    }

    // ---------------------------------------------------------------- cycle de vie

    @Test
    public void transitionsAutorisees() {
        assertTrue(RendezVousService.transitionAutorisee(PLANIFIE, HONORE));
        assertTrue(RendezVousService.transitionAutorisee(PLANIFIE, ABSENT));
        assertTrue(RendezVousService.transitionAutorisee(PLANIFIE, ANNULE));
    }

    @Test
    public void absentEtHonoreExigentQueLHeureSoitPassee() {
        assertTrue(RendezVousService.exigeHeureDepassee(ABSENT));
        assertTrue(RendezVousService.exigeHeureDepassee(HONORE));
        assertFalse(RendezVousService.exigeHeureDepassee(ANNULE));
        assertTrue(RendezVousService.estTermine(ABSENT));
    }

    @Test
    public void transitionsInterdites() {
        assertFalse(RendezVousService.transitionAutorisee(PLANIFIE, PLANIFIE));
        assertFalse(RendezVousService.transitionAutorisee(HONORE, ANNULE));
        assertFalse(RendezVousService.transitionAutorisee(ANNULE, PLANIFIE));
        assertFalse(RendezVousService.transitionAutorisee(ABSENT, HONORE));
        assertFalse(RendezVousService.transitionAutorisee(HONORE, ABSENT));
    }

    // ---------------------------------------------------------------- validation du créneau

    @Test
    public void creneauValideAccepte() {
        RendezVousService.validerCreneau(rdv(prochainJour(DayOfWeek.TUESDAY).atTime(10, 0), 30));
    }

    @Test(expected = ValidationException.class)
    public void dimancheRefuse() {
        RendezVousService.validerCreneau(rdv(prochainJour(DayOfWeek.SUNDAY).atTime(10, 0), 30));
    }

    @Test(expected = ValidationException.class)
    public void avantOuvertureRefuse() {
        RendezVousService.validerCreneau(rdv(prochainJour(DayOfWeek.TUESDAY).atTime(7, 45), 30));
    }

    @Test(expected = ValidationException.class)
    public void depassementFermetureRefuse() {
        RendezVousService.validerCreneau(rdv(prochainJour(DayOfWeek.TUESDAY).atTime(18, 45), 30));
    }

    @Test
    public void finPileALaFermetureAcceptee() {
        RendezVousService.validerCreneau(rdv(prochainJour(DayOfWeek.TUESDAY).atTime(18, 30), 30));
    }

    @Test(expected = ValidationException.class)
    public void dateDansLePasseRefusee() {
        RendezVousService.validerCreneau(rdv(LocalDateTime.of(2020, 1, 7, 10, 0), 30));
    }

    @Test(expected = ValidationException.class)
    public void dureeTropCourteRefusee() {
        RendezVousService.validerCreneau(rdv(prochainJour(DayOfWeek.TUESDAY).atTime(10, 0), 5));
    }

    @Test(expected = ValidationException.class)
    public void patientArchiveRefuse() {
        RendezVous r = rdv(prochainJour(DayOfWeek.TUESDAY).atTime(10, 0), 30);
        r.getPatient().setArchive(true);
        RendezVousService.validerCreneau(r);
    }

    @Test
    public void lundiDeLaSemaine() {
        LocalDate jeudi = LocalDate.of(2026, 12, 3);
        assertEquals(LocalDate.of(2026, 11, 30), RendezVousService.lundiDeLaSemaine(jeudi));
        assertEquals(LocalDate.of(2026, 11, 30), RendezVousService.lundiDeLaSemaine(LocalDate.of(2026, 11, 30)));
    }

    // ---------------------------------------------------------------- utilitaires

    private static LocalDate prochainJour(DayOfWeek jour) {
        return LocalDate.now().plusDays(1).with(TemporalAdjusters.nextOrSame(jour));
    }

    private static RendezVous rdv(LocalDateTime debut, int duree) {
        Patient p = new Patient();
        p.setNom("Test");
        p.setPrenom("Patient");
        Dentiste d = new Dentiste();
        d.setNom("Alami");
        RendezVous r = new RendezVous();
        r.setPatient(p);
        r.setDentiste(d);
        r.setDateHeure(debut);
        r.setDuree(duree);
        return r;
    }
}
