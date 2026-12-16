package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.HistoriquePatientDao;
import com.emsi.dentagest.dao.api.PatientDao;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Patient;
import org.junit.Before;
import org.junit.Test;

import java.util.*;

import static org.junit.Assert.*;

/** Règles de PatientService, testées avec des DAO en mémoire (aucune base nécessaire). */
public class PatientServiceTest {

    private final Map<Integer, Patient> base = new HashMap<>();
    private final Set<Integer> supprimes = new HashSet<>();
    private long nbConsultations;
    private long nbFactures;
    private PatientService service;

    @Before
    public void preparer() {
        PatientDao patientDao = new PatientDao() {
            public Patient sauvegarder(Patient p) { p.setId(base.size() + 1); base.put(p.getId(), p); return p; }
            public Patient modifier(Patient p) { base.put(p.getId(), p); return p; }
            public void supprimerAvecRendezVous(int id) { supprimes.add(id); base.remove(id); }
            public Optional<Patient> trouverParId(int id) { return Optional.ofNullable(base.get(id)); }
            public List<Patient> listerTous() { return new ArrayList<>(base.values()); }
            public List<Patient> rechercher(String m, boolean a) { return listerTous(); }
            public boolean cinExiste(String cin, int id) {
                return base.values().stream().anyMatch(p -> cin.equals(p.getCin()) && p.getId() != id);
            }
            public String dernierNumeroDossier(String prefixe) {
                return base.values().stream().map(Patient::getNumeroDossier).max(String::compareTo).orElse(null);
            }
            public long compterActifs() { return base.size(); }
        };
        HistoriquePatientDao historiqueDao = new HistoriquePatientDao() {
            public List<Consultation> listerConsultations(int id) { return List.of(); }
            public List<ActeRealise> listerActesRealises(int id) { return List.of(); }
            public List<Facture> listerFactures(int id) { return List.of(); }
            public long compterConsultations(int id) { return nbConsultations; }
            public long compterFactures(int id) { return nbFactures; }
            public Map<Integer, Double> totauxPayesParFacture(int id) { return Map.of(); }
        };
        service = new PatientService(patientDao, historiqueDao);
    }

    private Patient nouveau(String nom, String cin, String tel) {
        Patient p = new Patient();
        p.setNom(nom);
        p.setPrenom("Test");
        p.setCin(cin);
        p.setTelephone(tel == null ? "0600000000" : tel);
        return service.creer(p);
    }

    // ---------------------------------------------------------------- RG-01

    @Test
    public void numerosDeDossierSuccessifs() {
        Patient a = nouveau("Alaoui", null, null);
        Patient b = nouveau("Berrada", null, null);
        String annee = String.valueOf(java.time.LocalDate.now().getYear());
        assertEquals("PAT-" + annee + "-0001", a.getNumeroDossier());
        assertEquals("PAT-" + annee + "-0002", b.getNumeroDossier());
    }

    // ---------------------------------------------------------------- RG-07

    @Test
    public void patientSansHistoriqueSupprime() {
        Patient p = nouveau("Tazi", null, null);
        service.supprimer(p.getId());
        assertTrue(supprimes.contains(p.getId()));
    }

    @Test
    public void patientAvecConsultationNonSupprime() {
        Patient p = nouveau("Tazi", null, null);
        nbConsultations = 1;
        try {
            service.supprimer(p.getId());
            fail("RG-07 : la suppression aurait dû être refusée");
        } catch (ValidationException attendu) {
            assertFalse(supprimes.contains(p.getId()));
        }
    }

    @Test(expected = ValidationException.class)
    public void patientAvecFactureNonSupprime() {
        Patient p = nouveau("Tazi", null, null);
        nbFactures = 2;
        service.supprimer(p.getId());
    }

    // ---------------------------------------------------------------- validation souple

    @Test
    public void numerosEtPiecesEtrangersAcceptes() {
        nouveau("Dupont", "X1234567", "+33612345678");   // France
        nouveau("Diallo", "P0098812", "00221771234567"); // Sénégal
        Patient p = nouveau("Alami", "ab 123456", "06 12-34.56.78");
        assertEquals("AB123456", p.getCin());       // normalisé en majuscules, sans espace
        assertEquals("0612345678", p.getTelephone()); // espaces, points et tirets retirés
    }

    @Test(expected = ValidationException.class)
    public void telephoneObligatoire() {
        Patient p = new Patient();
        p.setNom("Alami");
        p.setPrenom("Karim");
        p.setTelephone("   ");
        service.creer(p);
    }

    @Test(expected = ValidationException.class)
    public void telephoneAvecLettresRefuse() {
        nouveau("Alami", null, "06abc");
    }

    @Test(expected = ValidationException.class)
    public void cinEnDoubleRefuse() {
        nouveau("Alami", "AB123456", null);
        nouveau("Bennani", "ab123456", null);
    }
}
