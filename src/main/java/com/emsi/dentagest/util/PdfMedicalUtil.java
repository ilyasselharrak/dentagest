package com.emsi.dentagest.util;

import com.emsi.dentagest.model.CertificatMedical;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.DocumentMedical;
import com.emsi.dentagest.model.Ordonnance;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.util.PdfFacturationUtil.PdfPageBuilder;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * PDF et impression des ordonnances et certificats (EF-21 à EF-23).
 * Utilise le générateur PDF des factures ; un document tient sur une page A4.
 */
public final class PdfMedicalUtil {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int LIGNES_MAX = 24;
    private static final float MARGE = 50f;
    private static final float LARGEUR = 595f;
    private static final float TAILLE_TEXTE = 11.5f;
    private static final Color VERT_FONCE = new Color(18, 61, 53);

    private PdfMedicalUtil() {
    }

    public static boolean tientSurUnePage(DocumentMedical document) {
        return lignes(document).size() <= LIGNES_MAX;
    }

    public static String nomFichier(DocumentMedical d) {
        return (d instanceof Ordonnance ? "ordonnance-" : "certificat-")
                + d.getConsultation().getPatient().getNumeroDossier() + "-" + d.getId() + ".pdf";
    }

    public static File genererPdf(DocumentMedical d, File destination) throws IOException {
        Patient patient = d.getConsultation().getPatient();
        Dentiste dentiste = d.getConsultation().getDentiste();
        PdfPageBuilder p = new PdfPageBuilder();

        // en-tête du cabinet
        p.fillRect(0, 752, LARGEUR, 90, 0.071f, 0.239f, 0.208f);
        p.text(MARGE, 802, "F2", 21, 1f, 1f, 1f, "DentaGest");
        p.text(MARGE, 782, "F1", 10, 0.78f, 0.88f, 0.85f, "CABINET DENTAIRE");
        p.textRight(LARGEUR - MARGE - 10, 802, "F2", 15, 1f, 1f, 1f, titre(d));
        p.textRight(LARGEUR - MARGE, 782, "F1", 10, 0.78f, 0.88f, 0.85f, "Le " + d.getDate().format(DATE));

        // dentiste et patient
        p.text(MARGE, 722, "F2", 12, 0.071f, 0.239f, 0.208f, "Dr " + dentiste.getPrenom() + " " + dentiste.getNom());
        p.text(MARGE, 706, "F1", 10, 0.35f, 0.4f, 0.38f, sousTitreDentiste(dentiste));
        p.text(MARGE, 676, "F2", 11, 0.15f, 0.18f, 0.17f, "Patient : " + identite(patient));
        p.line(MARGE, 662, LARGEUR - MARGE, 662, 0.8f, 0.87f, 0.84f);

        // texte
        float y = 634;
        for (Ligne ligne : lignes(d)) {
            p.text(MARGE, y, ligne.titre() ? "F2" : "F1", TAILLE_TEXTE, 0.15f, 0.18f, 0.17f, ligne.texte());
            y -= 18;
        }

        // signature
        p.text(LARGEUR - MARGE - 180, 170, "F2", 10.5f, 0.071f, 0.239f, 0.208f, "Signature et cachet");
        p.line(LARGEUR - MARGE - 180, 100, LARGEUR - MARGE, 100, 0.7f, 0.76f, 0.74f);
        p.text(MARGE, 40, "F1", 8.5f, 0.48f, 0.53f, 0.51f, "Dossier " + patient.getNumeroDossier()
                + " - Consultation du " + d.getConsultation().getDate().format(DATE));

        if (destination.getAbsoluteFile().getParentFile() != null) {
            destination.getAbsoluteFile().getParentFile().mkdirs();
        }
        PdfFacturationUtil.ecrirePdf(p.buildContentStream(), destination);
        return destination;
    }

    /** Renvoie false si l'utilisateur annule la boîte d'impression. */
    public static boolean imprimer(DocumentMedical d, Component parent) throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(titre(d));
        job.setPrintable((graphics, format, page) -> {
            if (page > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            dessiner((Graphics2D) graphics, format, d);
            return Printable.PAGE_EXISTS;
        });
        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    /** Même page que le PDF, mise à l'échelle de la zone imprimable. */
    static void dessiner(Graphics2D g, PageFormat format, DocumentMedical d) {
        Patient patient = d.getConsultation().getPatient();
        Dentiste dentiste = d.getConsultation().getDentiste();
        g.translate(format.getImageableX(), format.getImageableY());
        double echelle = Math.min(format.getImageableWidth() / 595.0, format.getImageableHeight() / 842.0);
        g.scale(echelle, echelle);

        ecrire(g, VERT_FONCE, Font.BOLD, 21, "DentaGest", 50, 45);
        ecrire(g, VERT_FONCE, Font.BOLD, 15, titre(d), 50, 75);
        ecrire(g, Color.DARK_GRAY, Font.PLAIN, 10, "Le " + d.getDate().format(DATE), 50, 92);
        ecrire(g, VERT_FONCE, Font.BOLD, 12, "Dr " + dentiste.getPrenom() + " " + dentiste.getNom(), 50, 122);
        ecrire(g, Color.DARK_GRAY, Font.PLAIN, 10, sousTitreDentiste(dentiste), 50, 138);
        ecrire(g, Color.BLACK, Font.BOLD, 11, "Patient : " + identite(patient), 50, 166);
        g.drawLine(50, 180, 545, 180);
        int y = 208;
        for (Ligne ligne : lignes(d)) {
            ecrire(g, Color.BLACK, ligne.titre() ? Font.BOLD : Font.PLAIN, 11, ligne.texte(), 50, y);
            y += 18;
        }
        ecrire(g, VERT_FONCE, Font.BOLD, 10, "Signature et cachet", 365, 672);
        g.drawLine(365, 742, 545, 742);
    }

    private static void ecrire(Graphics2D g, Color couleur, int style, int taille, String texte, int x, int y) {
        g.setColor(couleur);
        g.setFont(new Font("SansSerif", style, taille));
        g.drawString(texte, x, y);
    }

    private static String titre(DocumentMedical d) {
        return d instanceof Ordonnance ? "ORDONNANCE" : "CERTIFICAT MÉDICAL";
    }

    private static String sousTitreDentiste(Dentiste d) {
        String specialite = d.getSpecialite() == null || d.getSpecialite().isBlank()
                ? "Chirurgien-dentiste" : d.getSpecialite();
        return d.getNumeroOrdre() == null || d.getNumeroOrdre().isBlank()
                ? specialite : specialite + "  -  N° d'ordre : " + d.getNumeroOrdre();
    }

    private static String identite(Patient p) {
        String identite = p.getNom().toUpperCase() + " " + p.getPrenom();
        if (p.getDateNaissance() != null) {
            identite += ", " + Period.between(p.getDateNaissance(), LocalDate.now()).getYears() + " ans";
        }
        return identite;
    }

    // ------------------------------------------------------------------ mise en page du texte

    private record Ligne(String texte, boolean titre) {
    }

    private static List<Ligne> lignes(DocumentMedical d) {
        List<Ligne> lignes = new ArrayList<>();
        ajouter(lignes, d.getContenu());
        if (d instanceof Ordonnance o && o.getPosologieResume() != null) {
            lignes.add(new Ligne("", false));
            lignes.add(new Ligne("Conseils", true));
            ajouter(lignes, o.getPosologieResume());
        }
        return lignes;
    }

    private static void ajouter(List<Ligne> lignes, String texte) {
        for (String paragraphe : texte.split("\\R", -1)) {
            for (String morceau : couper(paragraphe)) {
                lignes.add(new Ligne(morceau, false));
            }
        }
    }

    /** Retour à la ligne entre deux mots ; un mot plus long que la ligne est coupé. */
    static List<String> couper(String paragraphe) {
        List<String> resultat = new ArrayList<>();
        PdfPageBuilder mesure = new PdfPageBuilder();
        float max = LARGEUR - 2 * MARGE;
        String ligne = "";
        for (String mot : paragraphe.trim().split("\\s+")) {
            String essai = ligne.isEmpty() ? mot : ligne + " " + mot;
            if (mesure.estimerLargeur(essai, TAILLE_TEXTE, false) <= max) {
                ligne = essai;
                continue;
            }
            if (!ligne.isEmpty()) {
                resultat.add(ligne);
            }
            while (mesure.estimerLargeur(mot, TAILLE_TEXTE, false) > max) {
                resultat.add(mot.substring(0, 60));
                mot = mot.substring(60);
            }
            ligne = mot;
        }
        resultat.add(ligne);
        return resultat;
    }
}
