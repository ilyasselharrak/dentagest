package com.emsi.dentagest.service;

import com.emsi.dentagest.dao.api.ActeDao;
import com.emsi.dentagest.dao.api.ActeRealiseDao;
import com.emsi.dentagest.dao.api.ConsultationDao;
import com.emsi.dentagest.dao.api.DocumentMedicalDao;
import com.emsi.dentagest.dao.api.RendezVousDao;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.*;
import com.emsi.dentagest.util.PdfMedicalUtil;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.Assert.*;

/** Règles des consultations, du catalogue et des documents, avec des DAO en mémoire (sans base). */
public class ConsultationServiceTest {

    private final Map<Integer, Consultation> consultations = new HashMap<>();
    private final Map<Integer, List<ActeRealise>> actesEnregistres = new HashMap<>();
    private final Map<Integer, RendezVous> rendezVous = new HashMap<>();
    private final Set<Integer> facturees = new HashSet<>();

    private final Dentiste alami = new Dentiste(1, "alami", "x", "Alami", "Karim", true, "Omnipratique", "ORD-1");
    private final Dentiste berrada = new Dentiste(2, "berrada", "x", "Berrada", "Leila", true, null, null);
    private final Utilisateur secretaire = new Utilisateur(3, "sara", "x", Role.SECRETAIRE, "Bennani", "Sara", true);
    private final Utilisateur admin = new Utilisateur(4, "admin", "x", Role.ADMINISTRATEUR, "Admin", "Systeme", true);
    private final Patient patient = new Patient(10, "PAT-2026-0001", "Tazi", "Omar", "AB12", null, "Homme",
            "0600000000", null, null, "Pénicilline", false);
    private final Acte detartrage = new Acte(1, "DET", "Détartrage", 300);
    private final Acte extraction = new Acte(2, "EXT", "Extraction", 400);
    private ConsultationService service;

    @Before
    public void preparer() {
        ConsultationDao dao = new ConsultationDao() {
            public Consultation enregistrer(Consultation c, List<ActeRealise> actes) {
                c.setId(consultations.size() + 1);
                consultations.put(c.getId(), c);
                actesEnregistres.put(c.getId(), new ArrayList<>(actes));
                if (c.getRendezVous() != null) {
                    c.getRendezVous().setStatut(StatutRendezVous.HONORE);
                }
                return c;
            }
            public Consultation modifierAvecActes(Consultation c, List<ActeRealise> actes) {
                actesEnregistres.put(c.getId(), new ArrayList<>(actes));
                return c;
            }
            public Consultation modifier(Consultation c) { return c; }
            public Optional<Consultation> trouverParId(int id) { return Optional.ofNullable(consultations.get(id)); }
            public List<Consultation> rechercher(String m, LocalDateTime d, LocalDateTime f, Integer id) {
                return consultations.values().stream().filter(c -> c.getDentiste().getId() == id).toList();
            }
            public boolean existePourRendezVous(int id) {
                return consultations.values().stream()
                        .anyMatch(c -> c.getRendezVous() != null && c.getRendezVous().getId() == id);
            }
            public boolean estFacturee(int id) { return facturees.contains(id); }
        };
        ActeRealiseDao acteRealiseDao = new ActeRealiseDao() {
            public List<ActeRealise> listerParConsultation(int id) { return actesEnregistres.get(id); }
            public Map<Integer, Double> totauxParConsultation() { return Map.of(); }
        };
        // seules deux méthodes du DAO des rendez-vous sont utilisées par le service
        RendezVousDao rdvDao = (RendezVousDao) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{RendezVousDao.class}, (proxy, methode, args) -> switch (methode.getName()) {
                    case "trouverParId" -> Optional.ofNullable(rendezVous.get((Integer) args[0]));
                    case "listerParPatient" -> new ArrayList<>(rendezVous.values());
                    default -> throw new UnsupportedOperationException(methode.getName());
                });
        service = new ConsultationService(dao, acteRealiseDao, rdvDao);
    }

    private Consultation nouvelle(RendezVous rdv) {
        return new Consultation(0, LocalDateTime.now().minusMinutes(5), "Douleur", patient, alami, rdv);
    }

    private RendezVous rdv(int id, LocalDateTime date, StatutRendezVous statut) {
        RendezVous r = new RendezVous(id, date, 30, "Contrôle", statut, patient, alami);
        rendezVous.put(id, r);
        return r;
    }

    private List<ActeRealise> actes(Acte acte, String dent) {
        return new ArrayList<>(List.of(ConsultationService.preparerActe(acte, dent)));
    }

    private void refuse(Runnable action) {
        try {
            action.run();
        } catch (ValidationException e) {
            return;
        }
        fail("L'opération devait être refusée");
    }

    @Test
    public void consultationEnregistreeEtRendezVousHonore() {
        RendezVous r = rdv(5, LocalDateTime.now().minusMinutes(10), StatutRendezVous.PLANIFIE);
        Consultation c = service.enregistrer(alami, nouvelle(r), actes(extraction, "36"));
        assertTrue(c.getId() > 0);
        assertEquals(StatutRendezVous.HONORE, r.getStatut());
        assertTrue("le rendez-vous n'est plus proposé", service.rendezVousDisponibles(10, 1).isEmpty());
        refuse(() -> service.enregistrer(alami, nouvelle(r), actes(extraction, "36")));
    }

    @Test
    public void rendezVousAnnuleOuFuturRefuse() {
        RendezVous annule = rdv(6, LocalDateTime.now().minusDays(1), StatutRendezVous.ANNULE);
        RendezVous futur = rdv(7, LocalDateTime.now().plusDays(2), StatutRendezVous.PLANIFIE);
        refuse(() -> service.enregistrer(alami, nouvelle(annule), actes(extraction, null)));
        refuse(() -> service.enregistrer(alami, nouvelle(futur), actes(extraction, null)));
    }

    @Test
    public void prixCopieDuCatalogue() {
        List<ActeRealise> liste = actes(detartrage, null);
        detartrage.setTarif(999);
        assertEquals(300, ConsultationService.total(liste), 0.001);
    }

    @Test
    public void numerosDeDents() {
        for (String ok : new String[]{"11", "18", "28", "36", "48", null, ""}) {
            assertTrue("" + ok, ConsultationService.dentValide(ok));
        }
        for (String ko : new String[]{"10", "19", "49", "51", "3", "111", "ab"}) {
            assertFalse(ko, ConsultationService.dentValide(ko));
        }
        refuse(() -> service.enregistrer(alami, nouvelle(null), actes(extraction, "19")));
    }

    @Test
    public void saisiesIncompletesRefusees() {
        refuse(() -> service.enregistrer(alami, nouvelle(null), List.of()));
        Consultation sansPatient = nouvelle(null);
        sansPatient.setPatient(null);
        refuse(() -> service.enregistrer(alami, sansPatient, actes(detartrage, null)));
        Consultation future = nouvelle(null);
        future.setDate(LocalDateTime.now().plusDays(1));
        refuse(() -> service.enregistrer(alami, future, actes(detartrage, null)));
    }

    @Test
    public void seulLeDentisteDeLaConsultationPeutEcrire() {
        refuse(() -> service.enregistrer(secretaire, nouvelle(null), actes(detartrage, null)));
        refuse(() -> service.enregistrer(admin, nouvelle(null), actes(detartrage, null)));
        Consultation c = service.enregistrer(alami, nouvelle(null), actes(detartrage, null));
        refuse(() -> service.modifier(berrada, c.getId(), c.getDate(), "x", actes(detartrage, null)));
    }

    @Test
    public void consultationFactureeGardeSesActes() {
        Consultation c = service.enregistrer(alami, nouvelle(null), actes(detartrage, null));
        facturees.add(c.getId());
        service.modifier(alami, c.getId(), c.getDate(), "Nouvelle note", actes(extraction, "11"));
        assertEquals("Nouvelle note", c.getObservations());
        assertEquals("DET", service.actes(c.getId()).get(0).getActe().getCode());
    }

    @Test
    public void catalogueReserveALAdministrateur() {
        List<Acte> base = new ArrayList<>();
        ActeDao dao = new ActeDao() {
            public Acte sauvegarder(Acte a) { a.setId(base.size() + 1); base.add(a); return a; }
            public Acte modifier(Acte a) { return a; }
            public void supprimer(int id) { base.removeIf(a -> a.getId() == id); }
            public Optional<Acte> trouverParId(int id) { return Optional.empty(); }
            public List<Acte> listerTous() { return base; }
            public boolean codeExiste(String code, int id) {
                return base.stream().anyMatch(a -> a.getCode().equals(code) && a.getId() != id);
            }
            public boolean estUtilise(int id) { return id == 1; }
        };
        ActeService catalogue = new ActeService(dao);
        catalogue.creer(admin, new Acte(0, " det ", "Détartrage", 300));
        assertEquals("DET", base.get(0).getCode());
        refuse(() -> catalogue.creer(alami, new Acte(0, "EXT", "Extraction", 400)));
        refuse(() -> catalogue.creer(admin, new Acte(0, "DET", "Doublon", 100)));
        refuse(() -> catalogue.creer(admin, new Acte(0, "NEG", "Négatif", -1)));
        refuse(() -> catalogue.supprimer(admin, 1));
    }

    @Test
    public void ordonnanceEtCertificatEnPdf() throws Exception {
        List<DocumentMedical> base = new ArrayList<>();
        DocumentMedicalDao dao = new DocumentMedicalDao() {
            public DocumentMedical sauvegarder(DocumentMedical d) { d.setId(base.size() + 1); base.add(d); return d; }
            public Optional<DocumentMedical> trouverParId(int id) { return Optional.empty(); }
            public List<DocumentMedical> listerParPatient(int id) { return base; }
            public List<DocumentMedical> rechercher(String m) { return base; }
        };
        DocumentService documents = new DocumentService(dao);
        Consultation c = service.enregistrer(alami, nouvelle(null), actes(extraction, "36"));

        refuse(() -> documents.creerOrdonnance(secretaire, c, "Paracétamol", null));
        refuse(() -> documents.creerOrdonnance(alami, c, "  ", null));
        refuse(() -> documents.creerOrdonnance(alami, c, "ligne\n".repeat(60) + "fin", null));
        refuse(() -> documents.creerCertificat(alami, c, "", 2, null));
        refuse(() -> documents.creerCertificat(alami, c, "Extraction", 400, null));

        documents.creerOrdonnance(alami, c, "Paracétamol 1 g : 3 fois par jour", "Pas de bain de bouche le 1er jour");
        CertificatMedical certificat = documents.creerCertificat(alami, c, "Extraction dentaire", 2, null);
        assertTrue(certificat.getContenu().contains("repos de 2 jours"));
        assertEquals("la secrétaire peut les imprimer", 2, documents.rechercher(secretaire, "").size());
        refuse(() -> documents.rechercher(admin, ""));

        for (DocumentMedical d : base) {
            File pdf = File.createTempFile("dentagest", ".pdf");
            PdfMedicalUtil.genererPdf(d, pdf);
            assertTrue(Files.readString(pdf.toPath(), StandardCharsets.ISO_8859_1).startsWith("%PDF-1.4"));
            assertTrue(pdf.delete());
        }
    }
}
