package com.emsi.dentagest;

import com.emsi.dentagest.dao.api.FactureDao;
import com.emsi.dentagest.dao.api.PaiementDao;
import com.emsi.dentagest.exception.PaiementInvalideException;
import com.emsi.dentagest.exception.ValidationException;
import com.emsi.dentagest.model.Acte;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.ModePaiement;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.Role;
import com.emsi.dentagest.model.StatutFacture;
import com.emsi.dentagest.model.TypePaiement;
import com.emsi.dentagest.service.FacturationService;
import com.emsi.dentagest.service.FacturationService.StatistiquesFinancieres;
import com.emsi.dentagest.util.ExcelExportUtil;
import com.emsi.dentagest.util.ExcelExportUtil.LigneFactureExport;
import com.emsi.dentagest.util.PdfFacturationUtil;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.*;

public class FacturationServiceTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    private InMemoryFactureDao factureDao;
    private InMemoryPaiementDao paiementDao;
    private FacturationService service;

    private Patient patient1;
    private Patient patient2;
    private Dentiste dentiste;
    private Consultation consultation1;
    private Consultation consultation2;

    @Before
    public void setUp() {
        factureDao = new InMemoryFactureDao();
        paiementDao = new InMemoryPaiementDao();
        service = new FacturationService(factureDao, paiementDao);

        patient1 = new Patient();
        patient1.setId(1);
        patient1.setNumeroDossier("DOS-001");
        patient1.setNom("El Idrissi");
        patient1.setPrenom("Youssef");
        patient1.setCin("AB123456");

        patient2 = new Patient();
        patient2.setId(2);
        patient2.setNumeroDossier("DOS-002");
        patient2.setNom("Bennani");
        patient2.setPrenom("Salma");

        dentiste = new Dentiste();
        dentiste.setId(10);
        dentiste.setNom("Alami");
        dentiste.setPrenom("Karim");
        dentiste.setRole(Role.DENTISTE);
        dentiste.setSpecialite("Omnipratique");
        dentiste.setNumeroOrdre("ORD-001");

        consultation1 = new Consultation(100, LocalDateTime.now().minusDays(2), "Détartrage + carie",
                patient1, dentiste, null);
        consultation2 = new Consultation(101, LocalDateTime.now().minusDays(1), "Extraction",
                patient2, dentiste, null);

        factureDao.ajouterConsultation(consultation1, List.of(
                new ActeRealise(1, "16", 350.0, consultation1, new Acte(1, "DET", "Détartrage complet", 350.0)),
                new ActeRealise(2, "26", 450.0, consultation1, new Acte(2, "OBT", "Obturation composite", 450.0))
        ));
        factureDao.ajouterConsultation(consultation2, List.of(
                new ActeRealise(3, "48", 600.0, consultation2, new Acte(3, "EXT", "Extraction simple", 600.0))
        ));
    }

    @Test
    public void testCreationAutomatiqueFactureDepuisConsultation() {
        Facture f = service.creerFacturePourConsultation(100);
        assertNotNull(f);
        assertTrue(f.getNumero().startsWith("FAC-"));
        assertEquals(800.0, f.getMontantTotal(), 0.001);
        assertEquals(StatutFacture.EN_ATTENTE, f.getStatut());
    }

    @Test(expected = ValidationException.class)
    public void testEmpecheDoubleFacturationConsultationActive() {
        service.creerFacturePourConsultation(100);
        service.creerFacturePourConsultation(100);
    }

    @Test
    public void testPaiementsPartielsMultiplesEtStatuts() {
        Facture f = service.creerFacturePourConsultation(100); // 800 DH

        Paiement p1 = service.enregistrerPaiement(
                f.getId(), 300.0, ModePaiement.ESPECES, LocalDateTime.now(), "Espèces comptoir");
        assertTrue(p1.getNumeroRecu().startsWith("REC-"));
        assertEquals(StatutFacture.PARTIELLEMENT_PAYEE, service.obtenirFactureParId(f.getId()).get().getStatut());
        assertEquals(500.0, service.calculerResteAPayer(f), 0.001);

        Paiement p2 = service.enregistrerPaiement(
                f.getId(), 500.0, ModePaiement.CARTE_BANCAIRE, LocalDateTime.now(), "TPE-4412");
        assertNotEquals(p1.getNumeroRecu(), p2.getNumeroRecu());
        assertEquals(StatutFacture.PAYEE, service.obtenirFactureParId(f.getId()).get().getStatut());
        assertEquals(0.0, service.calculerResteAPayer(f), 0.001);
    }

    @Test(expected = PaiementInvalideException.class)
    public void testRejetteDepassementMontantFacture() {
        Facture f = service.creerFacturePourConsultation(101); // 600 DH
        service.enregistrerPaiement(f.getId(), 700.0, ModePaiement.VIREMENT, LocalDateTime.now(), null);
    }

    @Test
    public void testStatutEnRetardSiEcheanceDepassee() {
        Facture f = service.creerFacturePourConsultation(
                101, 600.0, LocalDate.now().minusDays(5), "Échéance passée");
        assertEquals(StatutFacture.EN_RETARD, f.getStatut());
    }

    @Test
    public void testRemboursementEtAnnulation() {
        Facture f = service.creerFacturePourConsultation(101); // 600 DH
        service.enregistrerPaiement(f.getId(), 600.0, ModePaiement.CHEQUE, LocalDateTime.now(), "CHQ-9988");
        assertEquals(StatutFacture.PAYEE, service.obtenirFactureParId(f.getId()).get().getStatut());

        // Remboursement partiel de 200 DH
        Paiement rmb = service.enregistrerRemboursement(
                f.getId(), 200.0, ModePaiement.VIREMENT, LocalDateTime.now(), "Acte non finalisé");
        assertTrue(rmb.getNumeroRecu().startsWith("RMB-"));
        assertEquals(TypePaiement.REMBOURSEMENT, rmb.getType());
        assertEquals(400.0, service.calculerMontantPaye(f.getId()), 0.001);
        assertEquals(StatutFacture.PARTIELLEMENT_PAYEE, service.obtenirFactureParId(f.getId()).get().getStatut());

        // Remboursement du solde restant puis annulation
        service.enregistrerRemboursement(
                f.getId(), 400.0, ModePaiement.ESPECES, LocalDateTime.now(), "Annulation totale");
        Facture annulee = service.annulerFacture(f.getId(), "Annulation patient");
        assertEquals(StatutFacture.ANNULEE, annulee.getStatut());
    }

    @Test
    public void testDashboardStatistiquesEtRecherche() {
        Facture f1 = service.creerFacturePourConsultation(100); // 800
        Facture f2 = service.creerFacturePourConsultation(101); // 600
        service.enregistrerPaiement(f1.getId(), 300.0, ModePaiement.ESPECES, LocalDateTime.now(), null);

        List<Facture> filtrePatient = service.rechercherFactures("Idrissi", null, null, null);
        assertEquals(1, filtrePatient.size());
        assertEquals(f1.getNumero(), filtrePatient.get(0).getNumero());

        StatistiquesFinancieres stats = service.calculerStatistiquesFinancieres();
        assertEquals(1400.0, stats.getChiffreAffairesTotal(), 0.001);
        assertEquals(300.0, stats.getTotalPaiementsRecus(), 0.001);
        assertEquals(1100.0, stats.getTotalMontantsImpayes(), 0.001);
        assertEquals(2, stats.getNombreFactures());
        assertFalse(stats.getStatistiquesMensuelles().isEmpty());
    }

    @Test
    public void testGenerationPdfEtExportExcel() throws Exception {
        Facture f = service.creerFacturePourConsultation(100);
        Paiement p = service.enregistrerPaiement(f.getId(), 800.0, ModePaiement.CARTE_BANCAIRE, LocalDateTime.now(), "OK");

        File facPdf = tempFolder.newFile("facture_test.pdf");
        PdfFacturationUtil.genererFacturePdf(
                f, service.obtenirActesConsultation(100), List.of(p), 800.0, facPdf);
        String facContent = Files.readString(facPdf.toPath(), StandardCharsets.ISO_8859_1);
        assertTrue(facContent.startsWith("%PDF-1.4"));
        assertTrue(facContent.contains("%%EOF"));
        assertTrue(facContent.contains(f.getNumero()));

        File recuPdf = tempFolder.newFile("recu_test.pdf");
        PdfFacturationUtil.genererRecuPaiementPdf(p, 800.0, 0.0, recuPdf);
        String recuContent = Files.readString(recuPdf.toPath(), StandardCharsets.ISO_8859_1);
        assertTrue(recuContent.startsWith("%PDF-1.4"));
        assertTrue(recuContent.contains(p.getNumeroRecu()));

        File xlsx = tempFolder.newFile("export_test.xlsx");
        ExcelExportUtil.exporterFacturesXlsx(List.of(new LigneFactureExport(f, 800.0, 0.0)), xlsx);
        Set<String> entries = new HashSet<>();
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(xlsx.toPath()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entries.add(entry.getName());
            }
        }
        assertTrue(entries.contains("[Content_Types].xml"));
        assertTrue(entries.contains("xl/workbook.xml"));
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"));
    }

    private static class InMemoryFactureDao implements FactureDao {
        private final Map<Integer, Facture> store = new HashMap<>();
        private final Map<Integer, Consultation> consultations = new HashMap<>();
        private final Map<Integer, List<ActeRealise>> actes = new HashMap<>();
        private int seqId = 1;
        private int seqNum = 1;

        void ajouterConsultation(Consultation c, List<ActeRealise> list) {
            consultations.put(c.getId(), c);
            actes.put(c.getId(), list);
        }

        @Override public Optional<Facture> trouverParId(int id) { return Optional.ofNullable(store.get(id)); }

        @Override public Optional<Facture> trouverParNumero(String numero) {
            return store.values().stream().filter(f -> f.getNumero().equals(numero)).findFirst();
        }

        @Override public Optional<Facture> trouverActiveParConsultationId(int consultationId) {
            return store.values().stream()
                    .filter(f -> f.getConsultation().getId() == consultationId && f.getStatut() != StatutFacture.ANNULEE)
                    .findFirst();
        }

        @Override public List<Facture> trouverTous() { return new ArrayList<>(store.values()); }

        @Override public List<Facture> trouverParPatientId(int patientId) {
            return store.values().stream()
                    .filter(f -> f.getConsultation().getPatient().getId() == patientId)
                    .toList();
        }

        @Override public List<Facture> trouverParStatut(StatutFacture statut) {
            return store.values().stream().filter(f -> f.getStatut() == statut).toList();
        }

        @Override public List<Facture> rechercher(String motCle, StatutFacture statut, LocalDate debut, LocalDate fin) {
            String kw = motCle == null ? "" : motCle.trim().toLowerCase();
            return store.values().stream().filter(f -> {
                Patient p = f.getConsultation().getPatient();
                boolean textOk = kw.isEmpty()
                        || f.getNumero().toLowerCase().contains(kw)
                        || p.getNom().toLowerCase().contains(kw)
                        || p.getPrenom().toLowerCase().contains(kw)
                        || p.getNumeroDossier().toLowerCase().contains(kw);
                boolean stOk = statut == null || f.getStatut() == statut;
                LocalDate d = f.getDate().toLocalDate();
                boolean dOk = (debut == null || !d.isBefore(debut)) && (fin == null || !d.isAfter(fin));
                return textOk && stOk && dOk;
            }).toList();
        }

        @Override public void enregistrer(Facture facture) {
            if (facture.getId() == 0) facture.setId(seqId++);
            store.put(facture.getId(), facture);
        }

        @Override public void modifier(Facture facture) { store.put(facture.getId(), facture); }

        @Override public void supprimer(int id) { store.remove(id); }

        @Override public String genererProchainNumero() {
            return String.format("FAC-2026-%04d", seqNum++);
        }

        @Override public Optional<Consultation> trouverConsultationParId(int id) {
            return Optional.ofNullable(consultations.get(id));
        }

        @Override public List<Consultation> trouverConsultationsNonFacturees() {
            return consultations.values().stream()
                    .filter(c -> trouverActiveParConsultationId(c.getId()).isEmpty())
                    .toList();
        }

        @Override public List<ActeRealise> trouverActesRealisesParConsultation(int cid) {
            return actes.getOrDefault(cid, List.of());
        }
    }

    private static class InMemoryPaiementDao implements PaiementDao {
        private final Map<Integer, Paiement> store = new HashMap<>();
        private int seqId = 1;
        private int seqRec = 1;
        private int seqRmb = 1;

        @Override public Optional<Paiement> trouverParId(int id) { return Optional.ofNullable(store.get(id)); }

        @Override public Optional<Paiement> trouverParNumeroRecu(String numeroRecu) {
            return store.values().stream().filter(p -> numeroRecu.equals(p.getNumeroRecu())).findFirst();
        }

        @Override public List<Paiement> trouverTous() { return new ArrayList<>(store.values()); }

        @Override public List<Paiement> trouverParFactureId(int fid) {
            return store.values().stream().filter(p -> p.getFacture().getId() == fid).toList();
        }

        @Override public List<Paiement> rechercher(String motCle, ModePaiement mode, LocalDate debut, LocalDate fin) {
            String kw = motCle == null ? "" : motCle.trim().toLowerCase();
            return store.values().stream().filter(p -> {
                boolean kwOk = kw.isEmpty() || (p.getNumeroRecu() != null && p.getNumeroRecu().toLowerCase().contains(kw))
                        || p.getFacture().getNumero().toLowerCase().contains(kw);
                boolean mOk = mode == null || p.getMode() == mode;
                return kwOk && mOk;
            }).toList();
        }

        @Override public double calculerTotalNetPayePourFacture(int fid) {
            double total = 0.0;
            for (Paiement p : store.values()) {
                if (p.getFacture().getId() == fid) {
                    total += p.getType() == TypePaiement.REMBOURSEMENT ? -p.getMontant() : p.getMontant();
                }
            }
            return Math.max(0.0, total);
        }

        @Override public void enregistrer(Paiement p) {
            if (p.getId() == 0) p.setId(seqId++);
            store.put(p.getId(), p);
        }

        @Override public void modifier(Paiement p) { store.put(p.getId(), p); }

        @Override public void supprimer(int id) { store.remove(id); }

        @Override public String genererProchainNumeroRecu(boolean remboursement) {
            return remboursement
                    ? String.format("RMB-2026-%04d", seqRmb++)
                    : String.format("REC-2026-%04d", seqRec++);
        }
    }
}
