package com.emsi.dentagest.util;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.TypePaiement;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Générateur PDF 1.4 autonome (sans dépendance externe) pour les factures et reçus DentaGest.
 */
public final class PdfFacturationUtil {

    private static final float PAGE_WIDTH = 595f;  // A4 portrait
    private static final float PAGE_HEIGHT = 842f;
    private static final float MARGIN = 42f;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm");

    private PdfFacturationUtil() {
    }

    public static File obtenirDossierParDefaut(String sousDossier) {
        File dossier = new File(System.getProperty("user.home"), "DentaGest" + File.separator + sousDossier);
        if (!dossier.exists()) {
            dossier.mkdirs();
        }
        return dossier;
    }

    public static File genererFacturePdf(
            Facture facture,
            List<ActeRealise> actes,
            List<Paiement> paiements,
            double montantPaye,
            File destination) throws IOException {

        File cible = destination != null
                ? destination
                : new File(obtenirDossierParDefaut("factures"), facture.getNumero() + ".pdf");
        if (cible.getParentFile() != null && !cible.getParentFile().exists()) {
            cible.getParentFile().mkdirs();
        }

        PdfPageBuilder p = new PdfPageBuilder();

        // En-tête DentaGest
        p.fillRect(0, 742, PAGE_WIDTH, 100, 0.071f, 0.239f, 0.208f);
        p.text(MARGIN, 800, "F2", 22, 1f, 1f, 1f, "DentaGest");
        p.text(MARGIN, 780, "F1", 10, 0.78f, 0.88f, 0.85f, "CABINET DENTAIRE - GESTION DES SOINS & FACTURATION");
        p.textRight(PAGE_WIDTH - MARGIN, 802, "F2", 18, 1f, 1f, 1f, "FACTURE");
        p.textRight(PAGE_WIDTH - MARGIN, 780, "F2", 12, 0.78f, 0.94f, 0.88f, "N° " + safe(facture.getNumero()));

        // Métadonnées facture
        float y = 716;
        p.text(MARGIN, y, "F2", 10, 0.071f, 0.239f, 0.208f, "Date d'émission : ");
        p.text(MARGIN + 105, y, "F1", 10, 0.2f, 0.24f, 0.23f,
                facture.getDate() != null ? facture.getDate().format(DATETIME_FORMAT) : "-");

        String echeanceStr = facture.getDateEcheance() != null ? facture.getDateEcheance().format(DATE_FORMAT) : "-";
        p.text(MARGIN + 260, y, "F2", 10, 0.071f, 0.239f, 0.208f, "Échéance : ");
        p.text(MARGIN + 322, y, "F1", 10, 0.2f, 0.24f, 0.23f, echeanceStr);

        p.textRight(PAGE_WIDTH - MARGIN, y, "F2", 10, 0.086f, 0.529f, 0.412f,
                "Statut : " + facture.getStatut().getLibelle());

        // Cartes Patient / Praticien
        y -= 24;
        float boxW = (PAGE_WIDTH - 2 * MARGIN - 16) / 2f;
        float boxH = 88f;
        p.fillStrokeRect(MARGIN, y - boxH, boxW, boxH, 0.965f, 0.976f, 0.973f, 0.85f, 0.89f, 0.87f);
        p.fillStrokeRect(MARGIN + boxW + 16, y - boxH, boxW, boxH, 0.965f, 0.976f, 0.973f, 0.85f, 0.89f, 0.87f);

        Patient pat = facture.getConsultation() != null ? facture.getConsultation().getPatient() : null;
        Dentiste dent = facture.getConsultation() != null ? facture.getConsultation().getDentiste() : null;

        p.text(MARGIN + 12, y - 18, "F2", 10, 0.071f, 0.239f, 0.208f, "PATIENT");
        if (pat != null) {
            p.text(MARGIN + 12, y - 36, "F2", 10.5f, 0.15f, 0.18f, 0.17f,
                    safe(pat.getNom()).toUpperCase(Locale.FRENCH) + " " + safe(pat.getPrenom()));
            p.text(MARGIN + 12, y - 52, "F1", 9.5f, 0.35f, 0.4f, 0.38f,
                    "Dossier : " + safe(pat.getNumeroDossier()) + (pat.getCin() != null ? "  |  CIN : " + pat.getCin() : ""));
            p.text(MARGIN + 12, y - 68, "F1", 9.5f, 0.35f, 0.4f, 0.38f,
                    "Tél : " + (pat.getTelephone() != null ? pat.getTelephone() : "-"));
        }

        float rx = MARGIN + boxW + 28;
        p.text(rx, y - 18, "F2", 10, 0.071f, 0.239f, 0.208f, "CONSULTATION & PRATICIEN");
        if (dent != null) {
            p.text(rx, y - 36, "F2", 10.5f, 0.15f, 0.18f, 0.17f,
                    "Dr. " + safe(dent.getNom()).toUpperCase(Locale.FRENCH) + " " + safe(dent.getPrenom()));
            p.text(rx, y - 52, "F1", 9.5f, 0.35f, 0.4f, 0.38f,
                    "Spécialité : " + safe(dent.getSpecialite()));
        }
        if (facture.getConsultation() != null && facture.getConsultation().getDate() != null) {
            p.text(rx, y - 68, "F1", 9.5f, 0.35f, 0.4f, 0.38f,
                    "Consultation du : " + facture.getConsultation().getDate().format(DATETIME_FORMAT));
        }

        // Tableau des actes réalisés
        y -= (boxH + 24);
        p.text(MARGIN, y, "F2", 11, 0.071f, 0.239f, 0.208f, "DÉTAIL DES ACTES ET SOINS");
        y -= 10;

        float tableW = PAGE_WIDTH - 2 * MARGIN;
        p.fillRect(MARGIN, y - 24, tableW, 24, 0.071f, 0.239f, 0.208f);
        p.text(MARGIN + 10, y - 16, "F2", 9.5f, 1f, 1f, 1f, "Code");
        p.text(MARGIN + 85, y - 16, "F2", 9.5f, 1f, 1f, 1f, "Désignation de l'acte");
        p.text(MARGIN + 365, y - 16, "F2", 9.5f, 1f, 1f, 1f, "Dent");
        p.textRight(MARGIN + tableW - 10, y - 16, "F2", 9.5f, 1f, 1f, 1f, "Montant (DH)");
        y -= 24;

        if (actes != null && !actes.isEmpty()) {
            for (int i = 0; i < actes.size(); i++) {
                ActeRealise ar = actes.get(i);
                if (i % 2 == 1) {
                    p.fillRect(MARGIN, y - 22, tableW, 22, 0.97f, 0.985f, 0.98f);
                }
                p.line(MARGIN, y - 22, MARGIN + tableW, y - 22, 0.88f, 0.91f, 0.9f);
                String code = ar.getActe() != null ? safe(ar.getActe().getCode()) : "-";
                String libelle = ar.getActe() != null ? safe(ar.getActe().getLibelle()) : "Acte dentaire";
                String dentStr = ar.getDent() != null && !ar.getDent().isBlank() ? ar.getDent() : "-";

                p.text(MARGIN + 10, y - 15, "F1", 9.5f, 0.2f, 0.24f, 0.23f, tronquer(code, 12));
                p.text(MARGIN + 85, y - 15, "F1", 9.5f, 0.2f, 0.24f, 0.23f, tronquer(libelle, 48));
                p.text(MARGIN + 365, y - 15, "F1", 9.5f, 0.2f, 0.24f, 0.23f, tronquer(dentStr, 10));
                p.textRight(MARGIN + tableW - 10, y - 15, "F1", 9.5f, 0.15f, 0.18f, 0.17f,
                        formaterMontant(ar.getPrixApplique()));
                y -= 22;
                if (y < 230) {
                    break;
                }
            }
        } else {
            p.line(MARGIN, y - 24, MARGIN + tableW, y - 24, 0.88f, 0.91f, 0.9f);
            p.text(MARGIN + 10, y - 16, "F1", 9.5f, 0.2f, 0.24f, 0.23f, "CONSULT");
            p.text(MARGIN + 85, y - 16, "F1", 9.5f, 0.2f, 0.24f, 0.23f, "Consultation et soins dentaires");
            p.text(MARGIN + 365, y - 16, "F1", 9.5f, 0.2f, 0.24f, 0.23f, "-");
            p.textRight(MARGIN + tableW - 10, y - 16, "F1", 9.5f, 0.15f, 0.18f, 0.17f,
                    formaterMontant(facture.getMontantTotal()));
            y -= 24;
        }

        // Récapitulatif financier
        y -= 20;
        double reste = Math.max(0.0, facture.getMontantTotal() - montantPaye);
        float sumW = 240f;
        float sumX = PAGE_WIDTH - MARGIN - sumW;
        p.fillStrokeRect(sumX, y - 74, sumW, 74, 0.955f, 0.975f, 0.968f, 0.8f, 0.87f, 0.84f);

        p.text(sumX + 14, y - 20, "F1", 10, 0.3f, 0.35f, 0.33f, "Montant total :");
        p.textRight(sumX + sumW - 14, y - 20, "F2", 10.5f, 0.15f, 0.18f, 0.17f,
                formaterMontant(facture.getMontantTotal()) + " DH");

        p.text(sumX + 14, y - 40, "F1", 10, 0.3f, 0.35f, 0.33f, "Total payé :");
        p.textRight(sumX + sumW - 14, y - 40, "F2", 10.5f, 0.086f, 0.529f, 0.412f,
                formaterMontant(montantPaye) + " DH");

        p.line(sumX + 12, y - 48, sumX + sumW - 12, y - 48, 0.8f, 0.87f, 0.84f);
        p.text(sumX + 14, y - 64, "F2", 10.5f, 0.071f, 0.239f, 0.208f, "Reste à payer :");
        p.textRight(sumX + sumW - 14, y - 64, "F2", 11.5f,
                reste > 0.01 ? 0.72f : 0.086f,
                reste > 0.01 ? 0.24f : 0.529f,
                reste > 0.01 ? 0.24f : 0.412f,
                formaterMontant(reste) + " DH");

        // Historique des règlements sur la facture
        if (paiements != null && !paiements.isEmpty() && y > 170) {
            float py = y - 102;
            p.text(MARGIN, py, "F2", 10.5f, 0.071f, 0.239f, 0.208f, "HISTORIQUE DES RÈGLEMENTS");
            py -= 14;
            for (Paiement pm : paiements) {
                if (py < 85) {
                    break;
                }
                String prefix = pm.getType() == TypePaiement.REMBOURSEMENT ? "[Remboursement] " : "";
                String ligne = String.format("%s%s  |  %s  |  %s  |  %s DH",
                        prefix,
                        safe(pm.getNumeroRecu()),
                        pm.getDate() != null ? pm.getDate().format(DATE_FORMAT) : "-",
                        pm.getMode() != null ? pm.getMode().getLibelle() : "-",
                        formaterMontant(pm.getMontant()));
                p.text(MARGIN + 8, py, "F1", 9, 0.28f, 0.33f, 0.31f, ligne);
                py -= 15;
            }
        }

        if (facture.getNotes() != null && !facture.getNotes().isBlank()) {
            p.text(MARGIN, 78, "F3", 9, 0.4f, 0.45f, 0.43f, "Notes : " + tronquer(facture.getNotes(), 95));
        }

        // Pied de page
        p.line(MARGIN, 56, PAGE_WIDTH - MARGIN, 56, 0.85f, 0.89f, 0.87f);
        p.text(MARGIN, 40, "F1", 8.5f, 0.48f, 0.53f, 0.51f,
                "DentaGest - Logiciel de gestion de cabinet dentaire");
        p.textRight(PAGE_WIDTH - MARGIN, 40, "F1", 8.5f, 0.48f, 0.53f, 0.51f,
                "Document généré automatiquement");

        ecrirePdf(p.buildContentStream(), cible);
        return cible;
    }

    public static File genererRecuPaiementPdf(
            Paiement paiement,
            double totalDejaPaye,
            double resteAPayer,
            File destination) throws IOException {

        boolean estRemboursement = paiement.getType() == TypePaiement.REMBOURSEMENT;
        String numRecu = safe(paiement.getNumeroRecu());
        File cible = destination != null
                ? destination
                : new File(obtenirDossierParDefaut("recus"), numRecu + ".pdf");
        if (cible.getParentFile() != null && !cible.getParentFile().exists()) {
            cible.getParentFile().mkdirs();
        }

        PdfPageBuilder p = new PdfPageBuilder();

        // En-tête
        p.fillRect(0, 742, PAGE_WIDTH, 100, 0.071f, 0.239f, 0.208f);
        p.text(MARGIN, 800, "F2", 22, 1f, 1f, 1f, "DentaGest");
        p.text(MARGIN, 780, "F1", 10, 0.78f, 0.88f, 0.85f, "CABINET DENTAIRE - JUSTIFICATIF OFFICIEL");
        p.textRight(PAGE_WIDTH - MARGIN, 802, "F2", 16, 1f, 1f, 1f,
                estRemboursement ? "REÇU DE REMBOURSEMENT" : "REÇU DE PAIEMENT");
        p.textRight(PAGE_WIDTH - MARGIN, 780, "F2", 12, 0.78f, 0.94f, 0.88f, "N° " + numRecu);

        Facture facture = paiement.getFacture();
        Patient pat = (facture != null && facture.getConsultation() != null)
                ? facture.getConsultation().getPatient()
                : null;

        float y = 706;
        float boxW = PAGE_WIDTH - 2 * MARGIN;
        p.fillStrokeRect(MARGIN, y - 165, boxW, 165, 0.97f, 0.98f, 0.977f, 0.84f, 0.89f, 0.87f);

        p.text(MARGIN + 18, y - 24, "F2", 11, 0.071f, 0.239f, 0.208f, "INFORMATIONS DE LA TRANSACTION");
        p.line(MARGIN + 18, y - 32, PAGE_WIDTH - MARGIN - 18, y - 32, 0.86f, 0.9f, 0.88f);

        ecrireChampCleValeur(p, MARGIN + 18, y - 54, "Numéro de reçu :", numRecu);
        ecrireChampCleValeur(p, MARGIN + 18, y - 74, "Date et heure :",
                paiement.getDate() != null ? paiement.getDate().format(DATETIME_FORMAT) : "-");
        ecrireChampCleValeur(p, MARGIN + 18, y - 94, "Facture associée :",
                facture != null ? safe(facture.getNumero()) : "-");
        ecrireChampCleValeur(p, MARGIN + 18, y - 114, "Patient :",
                pat != null ? safe(pat.getNom()).toUpperCase(Locale.FRENCH) + " " + safe(pat.getPrenom())
                        + " (" + safe(pat.getNumeroDossier()) + ")" : "-");
        ecrireChampCleValeur(p, MARGIN + 18, y - 134, "Mode de paiement :",
                paiement.getMode() != null ? paiement.getMode().getLibelle() : "-");
        if (paiement.getReference() != null && !paiement.getReference().isBlank()) {
            ecrireChampCleValeur(p, MARGIN + 18, y - 154, "Référence / Motif :",
                    tronquer(paiement.getReference(), 55));
        }

        // Encadré montant
        y -= 195;
        p.fillStrokeRect(MARGIN, y - 92, boxW, 92, 0.92f, 0.968f, 0.95f, 0.086f, 0.529f, 0.412f);
        p.text(MARGIN + 20, y - 30, "F2", 12, 0.071f, 0.239f, 0.208f,
                estRemboursement ? "MONTANT REMBOURSÉ" : "MONTANT REÇU");
        p.textRight(PAGE_WIDTH - MARGIN - 20, y - 32, "F2", 20, 0.071f, 0.239f, 0.208f,
                formaterMontant(paiement.getMontant()) + " DH");

        p.line(MARGIN + 20, y - 48, PAGE_WIDTH - MARGIN - 20, y - 48, 0.78f, 0.87f, 0.83f);
        p.text(MARGIN + 20, y - 72, "F1", 10, 0.25f, 0.3f, 0.28f,
                "Total réglé sur la facture : " + formaterMontant(totalDejaPaye) + " DH");
        p.textRight(PAGE_WIDTH - MARGIN - 20, y - 72, "F2", 10, 0.2f, 0.25f, 0.23f,
                "Reste à payer : " + formaterMontant(Math.max(0.0, resteAPayer)) + " DH");

        // Cachet & signature
        y -= 140;
        p.text(PAGE_WIDTH - MARGIN - 180, y, "F2", 10, 0.2f, 0.25f, 0.23f, "Signature et cachet du cabinet");
        p.fillStrokeRect(PAGE_WIDTH - MARGIN - 190, y - 65, 190, 55, 1f, 1f, 1f, 0.85f, 0.88f, 0.87f);

        p.line(MARGIN, 56, PAGE_WIDTH - MARGIN, 56, 0.85f, 0.89f, 0.87f);
        p.text(MARGIN, 40, "F1", 8.5f, 0.48f, 0.53f, 0.51f,
                "DentaGest - Reçu officiel n° " + numRecu);
        p.textRight(PAGE_WIDTH - MARGIN, 40, "F1", 8.5f, 0.48f, 0.53f, 0.51f,
                "Merci de votre confiance");

        ecrirePdf(p.buildContentStream(), cible);
        return cible;
    }

    private static void ecrireChampCleValeur(PdfPageBuilder p, float x, float y, String cle, String valeur)
            throws IOException {
        p.text(x, y, "F2", 10, 0.25f, 0.3f, 0.28f, cle);
        p.text(x + 145, y, "F1", 10, 0.12f, 0.16f, 0.15f, valeur);
    }

    private static String safe(String val) {
        return val == null ? "" : val;
    }

    private static String tronquer(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private static String formaterMontant(double montant) {
        // Java met une espace fine insécable (U+202F) entre les milliers : elle n'existe pas
        // dans l'encodage du PDF et s'affichait "?", on la remplace par une espace normale
        return String.format(Locale.FRANCE, "%,.2f", montant).replace('\u202F', ' ').replace('\u00A0', ' ');
    }

    private static void ecrirePdf(byte[] contentStream, File destination) throws IOException {
        List<byte[]> objects = new ArrayList<>();
        // 1: Catalog
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".getBytes(StandardCharsets.US_ASCII));
        // 2: Pages
        objects.add("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n".getBytes(StandardCharsets.US_ASCII));
        // 3: Page
        String pageObj = String.format(Locale.US,
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.0f %.0f] " +
                "/Resources << /Font << /F1 4 0 R /F2 5 0 R /F3 6 0 R >> >> /Contents 7 0 R >>\nendobj\n",
                PAGE_WIDTH, PAGE_HEIGHT);
        objects.add(pageObj.getBytes(StandardCharsets.US_ASCII));
        // 4, 5, 6: Fonts with WinAnsiEncoding
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n"
                .getBytes(StandardCharsets.US_ASCII));
        objects.add("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n"
                .getBytes(StandardCharsets.US_ASCII));
        objects.add("6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Oblique /Encoding /WinAnsiEncoding >>\nendobj\n"
                .getBytes(StandardCharsets.US_ASCII));

        // 7: Content stream
        ByteArrayOutputStream obj7 = new ByteArrayOutputStream();
        obj7.write(("7 0 obj\n<< /Length " + contentStream.length + " >>\nstream\n").getBytes(StandardCharsets.US_ASCII));
        obj7.write(contentStream);
        obj7.write("\nendstream\nendobj\n".getBytes(StandardCharsets.US_ASCII));
        objects.add(obj7.toByteArray());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        out.write(new byte[]{'%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});

        List<Integer> offsets = new ArrayList<>();
        for (byte[] obj : objects) {
            offsets.add(out.size());
            out.write(obj);
        }

        int xrefOffset = out.size();
        StringBuilder xref = new StringBuilder();
        xref.append("xref\n0 ").append(objects.size() + 1).append("\n");
        xref.append("0000000000 65535 f \n");
        for (int off : offsets) {
            xref.append(String.format("%010d 00000 n \n", off));
        }
        xref.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
        xref.append("startxref\n").append(xrefOffset).append("\n%%EOF\n");
        out.write(xref.toString().getBytes(StandardCharsets.US_ASCII));

        try (FileOutputStream fos = new FileOutputStream(destination)) {
            fos.write(out.toByteArray());
        }
    }

    private static class PdfPageBuilder {
        private final ByteArrayOutputStream buf = new ByteArrayOutputStream();

        void fillRect(float x, float y, float w, float h, float r, float g, float b) throws IOException {
            writeAscii(String.format(Locale.US, "q %.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f Q\n",
                    r, g, b, x, y, w, h));
        }

        void fillStrokeRect(float x, float y, float w, float h,
                            float fr, float fg, float fb,
                            float sr, float sg, float sb) throws IOException {
            writeAscii(String.format(Locale.US,
                    "q %.3f %.3f %.3f rg %.3f %.3f %.3f RG 0.8 w %.2f %.2f %.2f %.2f re B Q\n",
                    fr, fg, fb, sr, sg, sb, x, y, w, h));
        }

        void line(float x1, float y1, float x2, float y2, float r, float g, float b) throws IOException {
            writeAscii(String.format(Locale.US, "q %.3f %.3f %.3f RG 0.6 w %.2f %.2f m %.2f %.2f l S Q\n",
                    r, g, b, x1, y1, x2, y2));
        }

        void text(float x, float y, String font, float size, float r, float g, float b, String txt) throws IOException {
            writeAscii(String.format(Locale.US, "BT /%s %.1f Tf %.3f %.3f %.3f rg %.2f %.2f Td (",
                    font, size, r, g, b, x, y));
            writeWinAnsiEscaped(txt);
            writeAscii(") Tj ET\n");
        }

        void textRight(float rightX, float y, String font, float size, float r, float g, float b, String txt) throws IOException {
            float approxWidth = estimerLargeur(txt, size, "F2".equals(font));
            text(Math.max(MARGIN, rightX - approxWidth), y, font, size, r, g, b, txt);
        }

        private float estimerLargeur(String txt, float size, boolean bold) {
            if (txt == null) return 0f;
            float factor = bold ? 0.54f : 0.50f;
            float sum = 0f;
            for (int i = 0; i < txt.length(); i++) {
                char c = txt.charAt(i);
                if (c == 'i' || c == 'l' || c == '.' || c == ',' || c == ':' || c == ' ') {
                    sum += 0.28f * size;
                } else if (Character.isUpperCase(c) || c == 'M' || c == 'W') {
                    sum += 0.68f * size;
                } else {
                    sum += factor * size;
                }
            }
            return sum;
        }

        private void writeAscii(String s) throws IOException {
            buf.write(s.getBytes(StandardCharsets.US_ASCII));
        }

        private void writeWinAnsiEscaped(String txt) throws IOException {
            if (txt == null) return;
            byte[] bytes = txt.getBytes(WIN_ANSI);
            for (byte by : bytes) {
                int c = by & 0xFF;
                if (c == '(' || c == ')' || c == '\\') {
                    buf.write('\\');
                }
                buf.write(c);
            }
        }

        byte[] buildContentStream() {
            return buf.toByteArray();
        }
    }
}
