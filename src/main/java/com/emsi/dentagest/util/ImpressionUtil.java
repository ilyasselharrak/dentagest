package com.emsi.dentagest.util;

import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.TypePaiement;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class ImpressionUtil {

    private static final Color VERT_FONCE = new Color(18, 61, 53);
    private static final Color VERT = new Color(22, 135, 105);
    private static final Color GRIS = new Color(100, 112, 108);
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ImpressionUtil() {
    }

    public static boolean imprimerRecu(
            Paiement paiement,
            double totalDejaPaye,
            double resteAPayer,
            Component parent) throws PrinterException {

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Reçu " + (paiement.getNumeroRecu() != null ? paiement.getNumeroRecu() : ""));
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            dessinerRecu((Graphics2D) graphics, pageFormat, paiement, totalDejaPaye, resteAPayer);
            return Printable.PAGE_EXISTS;
        });

        if (job.printDialog()) {
            job.print();
            return true;
        }
        return false;
    }

    public static boolean imprimerFacture(
            Facture facture,
            List<ActeRealise> actes,
            double totalPaye,
            Component parent) throws PrinterException {

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Facture " + facture.getNumero());
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            dessinerFacture((Graphics2D) graphics, pageFormat, facture, actes, totalPaye);
            return Printable.PAGE_EXISTS;
        });

        if (job.printDialog()) {
            job.print();
            return true;
        }
        return false;
    }

    private static void dessinerRecu(
            Graphics2D g2,
            PageFormat pf,
            Paiement paiement,
            double totalDejaPaye,
            double resteAPayer) {

        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int x = (int) pf.getImageableX() + 20;
        int y = (int) pf.getImageableY() + 20;
        int w = (int) pf.getImageableWidth() - 40;

        boolean remb = paiement.getType() == TypePaiement.REMBOURSEMENT;

        g2.setColor(VERT_FONCE);
        g2.fillRect(x, y, w, 64);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString("DentaGest", x + 16, y + 28);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.drawString("CABINET DENTAIRE - JUSTIFICATIF OFFICIEL", x + 16, y + 46);

        String titre = remb ? "REÇU DE REMBOURSEMENT" : "REÇU DE PAIEMENT";
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        drawRight(g2, titre, x + w - 16, y + 28);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        drawRight(g2, "N° " + safe(paiement.getNumeroRecu()), x + w - 16, y + 46);

        y += 88;
        Facture f = paiement.getFacture();
        Patient p = (f != null && f.getConsultation() != null) ? f.getConsultation().getPatient() : null;

        y = drawRow(g2, x, y, "N° de reçu :", safe(paiement.getNumeroRecu()));
        y = drawRow(g2, x, y, "Date & heure :",
                paiement.getDate() != null ? paiement.getDate().format(DATETIME_FMT) : "-");
        y = drawRow(g2, x, y, "Facture :", f != null ? safe(f.getNumero()) : "-");
        y = drawRow(g2, x, y, "Patient :", p != null ? p.getNom().toUpperCase() + " " + p.getPrenom() : "-");
        y = drawRow(g2, x, y, "Mode :", paiement.getMode() != null ? paiement.getMode().getLibelle() : "-");
        if (paiement.getReference() != null && !paiement.getReference().isBlank()) {
            y = drawRow(g2, x, y, "Référence :", paiement.getReference());
        }

        y += 14;
        g2.setColor(new Color(234, 246, 241));
        g2.fillRect(x, y, w, 72);
        g2.setColor(VERT);
        g2.drawRect(x, y, w, 72);

        g2.setColor(VERT_FONCE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.drawString(remb ? "MONTANT REMBOURSÉ" : "MONTANT REÇU", x + 16, y + 26);
        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        drawRight(g2, formater(paiement.getMontant()) + " DH", x + w - 16, y + 28);

        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.drawString("Total réglé sur la facture : " + formater(totalDejaPaye) + " DH", x + 16, y + 54);
        drawRight(g2, "Reste à payer : " + formater(Math.max(0.0, resteAPayer)) + " DH", x + w - 16, y + 54);
    }

    private static void dessinerFacture(
            Graphics2D g2,
            PageFormat pf,
            Facture facture,
            List<ActeRealise> actes,
            double totalPaye) {

        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int x = (int) pf.getImageableX() + 20;
        int y = (int) pf.getImageableY() + 20;
        int w = (int) pf.getImageableWidth() - 40;

        g2.setColor(VERT_FONCE);
        g2.fillRect(x, y, w, 64);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString("DentaGest", x + 16, y + 28);
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        drawRight(g2, "FACTURE N° " + safe(facture.getNumero()), x + w - 16, y + 36);

        y += 88;
        Patient p = facture.getConsultation() != null ? facture.getConsultation().getPatient() : null;
        y = drawRow(g2, x, y, "Date :", facture.getDate() != null ? facture.getDate().format(DATE_FMT) : "-");
        y = drawRow(g2, x, y, "Patient :", p != null ? p.getNom().toUpperCase() + " " + p.getPrenom() : "-");
        y = drawRow(g2, x, y, "Statut :", facture.getStatut().getLibelle());

        y += 14;
        g2.setColor(VERT_FONCE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.drawString("Actes réalisés", x, y);
        y += 18;
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.setColor(Color.DARK_GRAY);

        if (actes != null && !actes.isEmpty()) {
            for (ActeRealise ar : actes) {
                String lib = ar.getActe() != null ? ar.getActe().getLibelle() : "Acte dentaire";
                g2.drawString("- " + lib, x + 8, y);
                drawRight(g2, formater(ar.getPrixApplique()) + " DH", x + w - 8, y);
                y += 18;
            }
        } else {
            g2.drawString("- Consultation et soins dentaires", x + 8, y);
            drawRight(g2, formater(facture.getMontantTotal()) + " DH", x + w - 8, y);
            y += 18;
        }

        y += 14;
        g2.setColor(VERT_FONCE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.drawString("Total : " + formater(facture.getMontantTotal()) + " DH", x, y);
        y += 18;
        g2.drawString("Payé : " + formater(totalPaye) + " DH", x, y);
        y += 18;
        g2.drawString("Reste à payer : " + formater(Math.max(0.0, facture.getMontantTotal() - totalPaye)) + " DH", x, y);
    }

    private static int drawRow(Graphics2D g2, int x, int y, String cle, String val) {
        g2.setColor(GRIS);
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.drawString(cle, x, y);
        g2.setColor(Color.BLACK);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.drawString(val, x + 115, y);
        return y + 20;
    }

    private static void drawRight(Graphics g, String text, int rightX, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, rightX - fm.stringWidth(text), y);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String formater(double v) {
        return String.format(Locale.FRANCE, "%,.2f", v);
    }
}
