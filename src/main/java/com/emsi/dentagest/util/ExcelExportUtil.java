package com.emsi.dentagest.util;

import com.emsi.dentagest.model.Facture;
import com.emsi.dentagest.model.Paiement;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.TypePaiement;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Exportateur Excel (.xlsx OOXML) autonome sans dépendance externe.
 */
public final class ExcelExportUtil {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExcelExportUtil() {
    }

    public static class LigneFactureExport {
        private final Facture facture;
        private final double montantPaye;
        private final double resteAPayer;

        public LigneFactureExport(Facture facture, double montantPaye, double resteAPayer) {
            this.facture = facture;
            this.montantPaye = montantPaye;
            this.resteAPayer = resteAPayer;
        }

        public Facture getFacture() { return facture; }
        public double getMontantPaye() { return montantPaye; }
        public double getResteAPayer() { return resteAPayer; }
    }

    public static void exporterFacturesXlsx(List<LigneFactureExport> lignes, File destination) throws IOException {
        String[] headers = {
                "N° Facture", "Date", "Échéance", "Dossier", "Patient", "Dentiste",
                "Montant Total (DH)", "Montant Payé (DH)", "Reste à Payer (DH)", "Statut"
        };
        double[] widths = {16, 18, 14, 14, 26, 24, 18, 18, 18, 20};

        List<List<CellData>> rows = new ArrayList<>();
        double sumTotal = 0.0;
        double sumPaye = 0.0;
        double sumReste = 0.0;

        for (LigneFactureExport item : lignes) {
            Facture f = item.getFacture();
            Patient p = f.getConsultation() != null ? f.getConsultation().getPatient() : null;
            String dent = (f.getConsultation() != null && f.getConsultation().getDentiste() != null)
                    ? "Dr. " + f.getConsultation().getDentiste().getNom() + " " + f.getConsultation().getDentiste().getPrenom()
                    : "-";

            List<CellData> row = new ArrayList<>();
            row.add(CellData.texte(f.getNumero()));
            row.add(CellData.texte(f.getDate() != null ? f.getDate().format(DATETIME_FMT) : "-"));
            row.add(CellData.texte(f.getDateEcheance() != null ? f.getDateEcheance().format(DATE_FMT) : "-"));
            row.add(CellData.texte(p != null ? safe(p.getNumeroDossier()) : "-"));
            row.add(CellData.texte(p != null ? safe(p.getNom()).toUpperCase(Locale.FRENCH) + " " + safe(p.getPrenom()) : "-"));
            row.add(CellData.texte(dent));
            row.add(CellData.nombre(f.getMontantTotal()));
            row.add(CellData.nombre(item.getMontantPaye()));
            row.add(CellData.nombre(item.getResteAPayer()));
            row.add(CellData.texte(f.getStatut() != null ? f.getStatut().getLibelle() : "-"));
            rows.add(row);

            sumTotal += f.getMontantTotal();
            sumPaye += item.getMontantPaye();
            sumReste += item.getResteAPayer();
        }

        List<CellData> totalRow = new ArrayList<>();
        totalRow.add(CellData.texte("TOTAL"));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.texte(lignes.size() + " facture(s)"));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.nombre(sumTotal));
        totalRow.add(CellData.nombre(sumPaye));
        totalRow.add(CellData.nombre(sumReste));
        totalRow.add(CellData.texte(""));

        ecrireXlsx("Factures", headers, widths, rows, totalRow, destination);
    }

    public static void exporterTransactionsXlsx(List<Paiement> transactions, File destination) throws IOException {
        String[] headers = {
                "N° Reçu", "Date & Heure", "N° Facture", "Patient", "Type", "Mode de Paiement", "Montant (DH)", "Référence"
        };
        double[] widths = {18, 18, 16, 26, 16, 18, 18, 28};

        List<List<CellData>> rows = new ArrayList<>();
        double net = 0.0;
        for (Paiement pm : transactions) {
            Facture f = pm.getFacture();
            Patient p = (f != null && f.getConsultation() != null) ? f.getConsultation().getPatient() : null;
            boolean remb = pm.getType() == TypePaiement.REMBOURSEMENT;
            double signeMontant = remb ? -pm.getMontant() : pm.getMontant();
            net += signeMontant;

            List<CellData> row = new ArrayList<>();
            row.add(CellData.texte(safe(pm.getNumeroRecu())));
            row.add(CellData.texte(pm.getDate() != null ? pm.getDate().format(DATETIME_FMT) : "-"));
            row.add(CellData.texte(f != null ? safe(f.getNumero()) : "-"));
            row.add(CellData.texte(p != null ? safe(p.getNom()).toUpperCase(Locale.FRENCH) + " " + safe(p.getPrenom()) : "-"));
            row.add(CellData.texte(pm.getType().getLibelle()));
            row.add(CellData.texte(pm.getMode() != null ? pm.getMode().getLibelle() : "-"));
            row.add(CellData.nombre(signeMontant));
            row.add(CellData.texte(safe(pm.getReference())));
            rows.add(row);
        }

        List<CellData> totalRow = new ArrayList<>();
        totalRow.add(CellData.texte("SOLDE NET"));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.texte(transactions.size() + " transaction(s)"));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.texte(""));
        totalRow.add(CellData.nombre(net));
        totalRow.add(CellData.texte(""));

        ecrireXlsx("Transactions", headers, widths, rows, totalRow, destination);
    }

    private static void ecrireXlsx(
            String sheetName,
            String[] headers,
            double[] widths,
            List<List<CellData>> rows,
            List<CellData> totalRow,
            File destination) throws IOException {

        if (destination.getParentFile() != null && !destination.getParentFile().exists()) {
            destination.getParentFile().mkdirs();
        }

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(destination))) {
            ecrireEntree(zos, "[Content_Types].xml", contentTypesXml());
            ecrireEntree(zos, "_rels/.rels", rootRelsXml());
            ecrireEntree(zos, "xl/workbook.xml", workbookXml(sheetName));
            ecrireEntree(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml());
            ecrireEntree(zos, "xl/styles.xml", stylesXml());
            ecrireEntree(zos, "xl/worksheets/sheet1.xml", sheetXml(headers, widths, rows, totalRow));
        }
    }

    private static void ecrireEntree(ZipOutputStream zos, String path, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(path));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String contentTypesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">\n"
                + "  <Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>\n"
                + "  <Default Extension=\"xml\" ContentType=\"application/xml\"/>\n"
                + "  <Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>\n"
                + "  <Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>\n"
                + "  <Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>\n"
                + "</Types>";
    }

    private static String rootRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">\n"
                + "  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>\n"
                + "</Relationships>";
    }

    private static String workbookXml(String sheetName) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">\n"
                + "  <sheets><sheet name=\"" + xmlEscape(sheetName) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>\n"
                + "</workbook>";
    }

    private static String workbookRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">\n"
                + "  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>\n"
                + "  <Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>\n"
                + "</Relationships>";
    }

    private static String stylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">\n"
                + "  <numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"#,##0.00\"/></numFmts>\n"
                + "  <fonts count=\"3\">\n"
                + "    <font><sz val=\"11\"/><name val=\"Calibri\"/></font>\n"
                + "    <font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>\n"
                + "    <font><b/><sz val=\"11\"/><color rgb=\"FF123D35\"/><name val=\"Calibri\"/></font>\n"
                + "  </fonts>\n"
                + "  <fills count=\"4\">\n"
                + "    <fill><patternFill patternType=\"none\"/></fill>\n"
                + "    <fill><patternFill patternType=\"gray125\"/></fill>\n"
                + "    <fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF123D35\"/></patternFill></fill>\n"
                + "    <fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE8F3EE\"/></patternFill></fill>\n"
                + "  </fills>\n"
                + "  <borders count=\"2\">\n"
                + "    <border><left/><right/><top/><bottom/><diagonal/></border>\n"
                + "    <border><left style=\"thin\"><color rgb=\"FFDDE5E2\"/></left>"
                + "<right style=\"thin\"><color rgb=\"FFDDE5E2\"/></right>"
                + "<top style=\"thin\"><color rgb=\"FFDDE5E2\"/></top>"
                + "<bottom style=\"thin\"><color rgb=\"FFDDE5E2\"/></bottom></border>\n"
                + "  </borders>\n"
                + "  <cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>\n"
                + "  <cellXfs count=\"5\">\n"
                + "    <xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\"/>\n"
                + "    <xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>\n"
                + "    <xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\"/>\n"
                + "    <xf numFmtId=\"0\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>\n"
                + "    <xf numFmtId=\"164\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyNumberFormat=\"1\"/>\n"
                + "  </cellXfs>\n"
                + "</styleSheet>";
    }

    private static String sheetXml(
            String[] headers,
            double[] widths,
            List<List<CellData>> rows,
            List<CellData> totalRow) {

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">\n");
        sb.append("  <cols>\n");
        for (int i = 0; i < widths.length; i++) {
            sb.append(String.format(Locale.US,
                    "    <col min=\"%d\" max=\"%d\" width=\"%.1f\" customWidth=\"1\"/>\n",
                    i + 1, i + 1, widths[i]));
        }
        sb.append("  </cols>\n");
        sb.append("  <sheetData>\n");

        int rIdx = 1;
        sb.append("    <row r=\"").append(rIdx).append("\" ht=\"24\" customHeight=\"1\">");
        for (int c = 0; c < headers.length; c++) {
            sb.append("<c r=\"").append(colRef(c, rIdx)).append("\" s=\"1\" t=\"inlineStr\"><is><t>")
              .append(xmlEscape(headers[c])).append("</t></is></c>");
        }
        sb.append("</row>\n");
        rIdx++;

        for (List<CellData> row : rows) {
            sb.append("    <row r=\"").append(rIdx).append("\">");
            for (int c = 0; c < row.size(); c++) {
                CellData cell = row.get(c);
                if (cell.numerique) {
                    sb.append("<c r=\"").append(colRef(c, rIdx)).append("\" s=\"2\"><v>")
                      .append(String.format(Locale.US, "%.2f", cell.nombre)).append("</v></c>");
                } else {
                    sb.append("<c r=\"").append(colRef(c, rIdx)).append("\" s=\"0\" t=\"inlineStr\"><is><t>")
                      .append(xmlEscape(cell.texte)).append("</t></is></c>");
                }
            }
            sb.append("</row>\n");
            rIdx++;
        }

        if (totalRow != null && !totalRow.isEmpty()) {
            sb.append("    <row r=\"").append(rIdx).append("\" ht=\"22\" customHeight=\"1\">");
            for (int c = 0; c < totalRow.size(); c++) {
                CellData cell = totalRow.get(c);
                if (cell.numerique) {
                    sb.append("<c r=\"").append(colRef(c, rIdx)).append("\" s=\"4\"><v>")
                      .append(String.format(Locale.US, "%.2f", cell.nombre)).append("</v></c>");
                } else {
                    sb.append("<c r=\"").append(colRef(c, rIdx)).append("\" s=\"3\" t=\"inlineStr\"><is><t>")
                      .append(xmlEscape(cell.texte)).append("</t></is></c>");
                }
            }
            sb.append("</row>\n");
        }

        sb.append("  </sheetData>\n");
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static String colRef(int colIndex, int rowIndex) {
        StringBuilder col = new StringBuilder();
        int n = colIndex;
        while (n >= 0) {
            col.insert(0, (char) ('A' + (n % 26)));
            n = (n / 26) - 1;
        }
        return col.toString() + rowIndex;
    }

    private static String xmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static class CellData {
        final boolean numerique;
        final String texte;
        final double nombre;

        private CellData(boolean numerique, String texte, double nombre) {
            this.numerique = numerique;
            this.texte = texte;
            this.nombre = nombre;
        }

        static CellData texte(String t) {
            return new CellData(false, t == null ? "" : t, 0.0);
        }

        static CellData nombre(double v) {
            return new CellData(true, "", v);
        }
    }
}
