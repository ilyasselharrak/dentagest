package com.emsi.dentagest.ui.document;

import com.emsi.dentagest.model.DocumentMedical;
import com.emsi.dentagest.service.DocumentService;
import com.emsi.dentagest.util.PdfMedicalUtil;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;

/** Export PDF et impression d'un document, communs à tous les écrans (EF-21, EF-23). */
public final class DocumentActions {

    private DocumentActions() {
    }

    /** Après l'enregistrement : PDF, impression ou plus tard. */
    static void proposer(Component parent, DocumentMedical d) {
        Object[] choix = {"Enregistrer en PDF", "Imprimer", "Plus tard"};
        int reponse = JOptionPane.showOptionDialog(parent, DocumentService.type(d) + " enregistré(e) dans le dossier.",
                "DentaGest", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, choix, choix[0]);
        if (reponse == 0) {
            exporterPdf(parent, d);
        } else if (reponse == 1) {
            imprimer(parent, d);
        }
    }

    public static void exporterPdf(Component parent, DocumentMedical d) {
        JFileChooser choix = new JFileChooser();
        choix.setSelectedFile(new File(PdfMedicalUtil.nomFichier(d)));
        choix.setFileFilter(new FileNameExtensionFilter("Document PDF", "pdf"));
        if (choix.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = choix.getSelectedFile();
        if (!fichier.getName().toLowerCase().endsWith(".pdf")) {
            fichier = new File(fichier.getParentFile(), fichier.getName() + ".pdf");
        }
        if (fichier.exists() && JOptionPane.showConfirmDialog(parent, "Ce fichier existe déjà. Le remplacer ?",
                "DentaGest", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            PdfMedicalUtil.genererPdf(d, fichier);
            JOptionPane.showMessageDialog(parent, "PDF enregistré :\n" + fichier.getAbsolutePath());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Impossible d'écrire le PDF : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void imprimer(Component parent, DocumentMedical d) {
        try {
            PdfMedicalUtil.imprimer(d, parent);
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(parent, "Impression impossible : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}
