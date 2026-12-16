package com.emsi.dentagest.ui.rdv;

import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.service.RendezVousService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Agenda (EF-10) en vue « semaine » (lundi → samedi) ou « jour », 08:00 → 19:00, dessiné avec Java2D.
 * <ul>
 *   <li>Chaque rendez-vous est un bloc coloré selon son statut, de hauteur proportionnelle à sa durée</li>
 *   <li>Les rendez-vous simultanés (dentistes différents) sont placés côte à côte</li>
 *   <li>Clic = sélection, double-clic sur un bloc = modifier, double-clic sur un créneau vide = nouveau RDV</li>
 * </ul>
 */
public class PlanningSemainePanel extends JPanel {

    public static final Color COULEUR_PLANIFIE = new Color(66, 133, 244);
    public static final Color COULEUR_HONORE = new Color(52, 168, 83);
    public static final Color COULEUR_ANNULE = new Color(234, 67, 53);
    public static final Color COULEUR_ABSENT = new Color(245, 124, 0);

    public static final int JOURS_SEMAINE = 6;          // lundi → samedi
    private static final int MINUTES_PAR_CRENEAU = 30;
    private static final int HAUTEUR_CRENEAU = 26;
    private static final int HAUTEUR_ENTETE = 34;
    private static final int LARGEUR_HEURES = 52;
    private static final int PAS_CLIC_MINUTES = 15;

    private static final DateTimeFormatter FORMAT_ENTETE = DateTimeFormatter.ofPattern("EEE dd/MM", Locale.FRANCE);
    private static final DateTimeFormatter FORMAT_ENTETE_JOUR =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE);
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final int minutesOuverture = RendezVousService.HEURE_OUVERTURE.toSecondOfDay() / 60;
    private final int minutesFermeture = RendezVousService.HEURE_FERMETURE.toSecondOfDay() / 60;

    private LocalDate lundi = RendezVousService.lundiDeLaSemaine(LocalDate.now()); // premier jour affiché
    private int nbJours = JOURS_SEMAINE;
    private List<RendezVous> rendezVous = new ArrayList<>();
    private final Map<RendezVous, Rectangle> zones = new LinkedHashMap<>();
    private RendezVous selection;
    private boolean afficherAllergies = true;

    private Consumer<RendezVous> surSelection = r -> { };
    private Consumer<RendezVous> surDoubleClicRendezVous = r -> { };
    private Consumer<LocalDateTime> surDoubleClicCreneau = d -> { };

    public PlanningSemainePanel() {
        setBackground(Color.WHITE);
        setToolTipText(""); // active getToolTipText(MouseEvent)
        int nbCreneaux = (minutesFermeture - minutesOuverture) / MINUTES_PAR_CRENEAU;
        setPreferredSize(new Dimension(900, HAUTEUR_ENTETE + nbCreneaux * HAUTEUR_CRENEAU + 1));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                RendezVous r = rendezVousA(e.getPoint());
                selectionner(r);
                if (e.getClickCount() == 2) {
                    if (r != null) {
                        surDoubleClicRendezVous.accept(r);
                    } else {
                        LocalDateTime creneau = creneauA(e.getPoint());
                        if (creneau != null) {
                            surDoubleClicCreneau.accept(creneau);
                        }
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------ API

    /** Vue semaine à partir du lundi donné. */
    public void afficher(LocalDate lundi, List<RendezVous> rendezVous) {
        afficher(lundi, JOURS_SEMAINE, rendezVous);
    }

    /** @param premierJour premier jour affiché ; nbJours = 1 pour la vue jour, 6 pour la vue semaine */
    public void afficher(LocalDate premierJour, int nbJours, List<RendezVous> rendezVous) {
        this.lundi = premierJour;
        this.nbJours = nbJours;
        this.rendezVous = new ArrayList<>(rendezVous);
        if (selection != null) {
            int idSelection = selection.getId();
            selection = this.rendezVous.stream().filter(r -> r.getId() == idSelection).findFirst().orElse(null);
        }
        repaint();
    }

    public RendezVous getSelection() {
        return selection;
    }

    public void selectionner(RendezVous r) {
        if (!Objects.equals(selection, r)) {
            selection = r;
            repaint();
            surSelection.accept(r);
        }
    }

    /** Les allergies (donnée médicale) ne s'affichent dans l'infobulle que pour les profils autorisés. */
    public void setAfficherAllergies(boolean afficher) { afficherAllergies = afficher; }

    public void setSurSelection(Consumer<RendezVous> action) { surSelection = action; }
    public void setSurDoubleClicRendezVous(Consumer<RendezVous> action) { surDoubleClicRendezVous = action; }
    public void setSurDoubleClicCreneau(Consumer<LocalDateTime> action) { surDoubleClicCreneau = action; }

    public static Color couleur(StatutRendezVous statut) {
        return switch (statut) {
            case PLANIFIE -> COULEUR_PLANIFIE;
            case HONORE -> COULEUR_HONORE;
            case ANNULE -> COULEUR_ANNULE;
            case ABSENT -> COULEUR_ABSENT;
        };
    }

    // ------------------------------------------------------------------ dessin

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        dessinerGrille(g);
        calculerZones();
        for (Map.Entry<RendezVous, Rectangle> entree : zones.entrySet()) {
            dessinerRendezVous(g, entree.getKey(), entree.getValue());
        }
        dessinerHeureActuelle(g);
        g.dispose();
    }

    private void dessinerGrille(Graphics2D g) {
        int largeurJour = largeurJour();
        int bas = yPourMinutes(minutesFermeture);
        LocalDate aujourdhui = LocalDate.now();
        LocalDateTime maintenant = LocalDateTime.now();

        for (int j = 0; j < nbJours; j++) {
            LocalDate jour = lundi.plusDays(j);
            int x = LARGEUR_HEURES + j * largeurJour;

            // passé grisé, aujourd'hui surligné
            if (jour.isBefore(aujourdhui)) {
                g.setColor(new Color(245, 245, 245));
                g.fillRect(x, HAUTEUR_ENTETE, largeurJour, bas - HAUTEUR_ENTETE);
            } else if (jour.equals(aujourdhui)) {
                g.setColor(new Color(232, 240, 254));
                g.fillRect(x, 0, largeurJour, bas);
                int minutesMaintenant = maintenant.getHour() * 60 + maintenant.getMinute();
                int yMaintenant = yPourMinutes(Math.max(minutesOuverture, Math.min(minutesFermeture, minutesMaintenant)));
                g.setColor(new Color(245, 245, 245));
                g.fillRect(x, HAUTEUR_ENTETE, largeurJour, yMaintenant - HAUTEUR_ENTETE);
            }

            // en-tête du jour
            String entete = jour.format(nbJours == 1 ? FORMAT_ENTETE_JOUR : FORMAT_ENTETE);
            entete = Character.toUpperCase(entete.charAt(0)) + entete.substring(1);
            g.setFont(getFont().deriveFont(jour.equals(aujourdhui) ? Font.BOLD : Font.PLAIN, 13f));
            g.setColor(jour.equals(aujourdhui) ? COULEUR_PLANIFIE : Color.DARK_GRAY);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(entete, x + (largeurJour - fm.stringWidth(entete)) / 2, HAUTEUR_ENTETE - 11);
        }

        // lignes horaires
        g.setFont(getFont().deriveFont(11f));
        for (int m = minutesOuverture; m <= minutesFermeture; m += MINUTES_PAR_CRENEAU) {
            int y = yPourMinutes(m);
            boolean heurePleine = m % 60 == 0;
            g.setColor(heurePleine ? new Color(210, 210, 210) : new Color(235, 235, 235));
            g.drawLine(LARGEUR_HEURES, y, LARGEUR_HEURES + nbJours * largeurJour, y);
            if (heurePleine && m < minutesFermeture) {
                g.setColor(Color.GRAY);
                g.drawString(String.format("%02d:00", m / 60), 8, y + 12);
            }
        }
        // séparateurs verticaux
        g.setColor(new Color(210, 210, 210));
        for (int j = 0; j <= nbJours; j++) {
            int x = LARGEUR_HEURES + j * largeurJour;
            g.drawLine(x, 0, x, bas);
        }
        g.drawLine(LARGEUR_HEURES, HAUTEUR_ENTETE, LARGEUR_HEURES + nbJours * largeurJour, HAUTEUR_ENTETE);
    }

    private void dessinerRendezVous(Graphics2D g, RendezVous r, Rectangle zone) {
        Color base = couleur(r.getStatut());
        boolean annule = r.getStatut() == StatutRendezVous.ANNULE;
        Color fond = annule ? new Color(base.getRed(), base.getGreen(), base.getBlue(), 60)
                : new Color(base.getRed(), base.getGreen(), base.getBlue(), 215);

        g.setColor(fond);
        g.fillRoundRect(zone.x, zone.y, zone.width, zone.height, 8, 8);
        g.setColor(base.darker());
        g.fillRect(zone.x, zone.y + 2, 4, zone.height - 4); // liseré gauche

        if (r.equals(selection)) {
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(Color.BLACK);
            g.drawRoundRect(zone.x + 1, zone.y + 1, zone.width - 2, zone.height - 2, 8, 8);
            g.setStroke(new BasicStroke(1f));
        }

        // texte, coupé à la zone du bloc
        Shape ancienClip = g.getClip();
        g.clipRect(zone.x + 6, zone.y, zone.width - 8, zone.height);
        g.setColor(annule ? base.darker() : Color.WHITE);
        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        FontMetrics fm = g.getFontMetrics();
        int y = zone.y + fm.getAscent() + 2;
        String heure = r.getDateHeure().format(FORMAT_HEURE) + " · " + r.getDuree() + "'";
        if (r.getStatut() == StatutRendezVous.ABSENT) {
            heure += "  ABSENT";
        }
        g.drawString(heure, zone.x + 8, y);
        if (annule) {
            g.drawLine(zone.x + 8, y - fm.getAscent() / 2 + 1, zone.x + 8 + fm.stringWidth(heure), y - fm.getAscent() / 2 + 1);
        }
        g.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        y += fm.getHeight();
        if (y < zone.y + zone.height) {
            g.drawString(r.getPatient().getNom().toUpperCase() + " " + r.getPatient().getPrenom(), zone.x + 8, y);
        }
        y += fm.getHeight();
        if (y < zone.y + zone.height) {
            g.drawString("Dr " + r.getDentiste().getNom()
                    + (r.getMotif() == null || r.getMotif().isBlank() ? "" : " — " + r.getMotif()), zone.x + 8, y);
        }
        g.setClip(ancienClip);
    }

    private void dessinerHeureActuelle(Graphics2D g) {
        LocalDateTime maintenant = LocalDateTime.now();
        int indexJour = (int) ChronoUnit.DAYS.between(lundi, maintenant.toLocalDate());
        int minutes = maintenant.getHour() * 60 + maintenant.getMinute();
        if (indexJour < 0 || indexJour >= nbJours || minutes < minutesOuverture || minutes > minutesFermeture) {
            return;
        }
        int x = LARGEUR_HEURES + indexJour * largeurJour();
        int y = yPourMinutes(minutes);
        g.setColor(COULEUR_ANNULE);
        g.fillOval(x - 4, y - 4, 8, 8);
        g.drawLine(x, y, x + largeurJour(), y);
    }

    // ------------------------------------------------------------------ géométrie

    /**
     * Calcule le rectangle de chaque RDV. Dans une même journée, les RDV qui se chevauchent
     * forment un « groupe » ; chaque RDV du groupe reçoit une colonne (algorithme glouton),
     * et la largeur du jour est partagée entre les colonnes du groupe.
     */
    private void calculerZones() {
        zones.clear();
        int largeurJour = largeurJour();
        Map<Integer, List<RendezVous>> parJour = new TreeMap<>();
        for (RendezVous r : rendezVous) {
            int indexJour = (int) ChronoUnit.DAYS.between(lundi, r.getDateHeure().toLocalDate());
            if (indexJour >= 0 && indexJour < nbJours) {
                parJour.computeIfAbsent(indexJour, k -> new ArrayList<>()).add(r);
            }
        }

        for (Map.Entry<Integer, List<RendezVous>> entree : parJour.entrySet()) {
            List<RendezVous> jour = entree.getValue();
            jour.sort(Comparator.comparing(RendezVous::getDateHeure).thenComparing(r -> -r.getDuree()));

            List<RendezVous> groupe = new ArrayList<>();
            List<LocalDateTime> finsColonnes = new ArrayList<>();
            Map<RendezVous, Integer> colonneDe = new HashMap<>();
            LocalDateTime finGroupe = null;

            for (RendezVous r : jour) {
                LocalDateTime debut = r.getDateHeure();
                if (finGroupe != null && !debut.isBefore(finGroupe)) {
                    placerGroupe(groupe, colonneDe, finsColonnes.size(), entree.getKey(), largeurJour);
                    groupe.clear();
                    finsColonnes.clear();
                    colonneDe.clear();
                    finGroupe = null;
                }
                int colonne = 0;
                while (colonne < finsColonnes.size() && finsColonnes.get(colonne).isAfter(debut)) {
                    colonne++;
                }
                LocalDateTime fin = debut.plusMinutes(r.getDuree());
                if (colonne == finsColonnes.size()) {
                    finsColonnes.add(fin);
                } else {
                    finsColonnes.set(colonne, fin);
                }
                colonneDe.put(r, colonne);
                groupe.add(r);
                finGroupe = finGroupe == null || fin.isAfter(finGroupe) ? fin : finGroupe;
            }
            placerGroupe(groupe, colonneDe, finsColonnes.size(), entree.getKey(), largeurJour);
        }
    }

    private void placerGroupe(List<RendezVous> groupe, Map<RendezVous, Integer> colonneDe, int nbColonnes,
                              int indexJour, int largeurJour) {
        if (groupe.isEmpty()) {
            return;
        }
        int largeurColonne = (largeurJour - 4) / nbColonnes;
        for (RendezVous r : groupe) {
            int debut = r.getDateHeure().getHour() * 60 + r.getDateHeure().getMinute();
            int fin = debut + r.getDuree();
            int y1 = yPourMinutes(Math.max(debut, minutesOuverture));
            int y2 = yPourMinutes(Math.min(fin, minutesFermeture));
            if (y2 <= y1) {
                continue; // en dehors des horaires affichés
            }
            int x = LARGEUR_HEURES + indexJour * largeurJour + 2 + colonneDe.get(r) * largeurColonne;
            zones.put(r, new Rectangle(x, y1 + 1, largeurColonne - 2, y2 - y1 - 2));
        }
    }

    private int largeurJour() {
        return Math.max(60, (getWidth() - LARGEUR_HEURES - 1) / nbJours);
    }

    private int yPourMinutes(int minutesDepuisMinuit) {
        return HAUTEUR_ENTETE + (minutesDepuisMinuit - minutesOuverture) * HAUTEUR_CRENEAU / MINUTES_PAR_CRENEAU;
    }

    private RendezVous rendezVousA(Point p) {
        // parcours inverse : le dernier dessiné est au-dessus
        List<Map.Entry<RendezVous, Rectangle>> liste = new ArrayList<>(zones.entrySet());
        for (int i = liste.size() - 1; i >= 0; i--) {
            if (liste.get(i).getValue().contains(p)) {
                return liste.get(i).getKey();
            }
        }
        return null;
    }

    /** Créneau (arrondi au quart d'heure) sous le point, ou null hors de la grille. */
    private LocalDateTime creneauA(Point p) {
        if (p.x < LARGEUR_HEURES || p.y < HAUTEUR_ENTETE) {
            return null;
        }
        int indexJour = (p.x - LARGEUR_HEURES) / largeurJour();
        if (indexJour >= nbJours) {
            return null;
        }
        int minutes = minutesOuverture + (p.y - HAUTEUR_ENTETE) * MINUTES_PAR_CRENEAU / HAUTEUR_CRENEAU;
        minutes = (minutes / PAS_CLIC_MINUTES) * PAS_CLIC_MINUTES;
        if (minutes >= minutesFermeture) {
            return null;
        }
        return lundi.plusDays(indexJour).atTime(LocalTime.MIDNIGHT.plus(Duration.ofMinutes(minutes)));
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        RendezVous r = rendezVousA(e.getPoint());
        if (r == null) {
            LocalDateTime creneau = creneauA(e.getPoint());
            return creneau == null ? null : "Double-clic pour un nouveau RDV à " + creneau.format(FORMAT_HEURE);
        }
        String allergies = r.getPatient().getAllergies();
        return "<html><b>" + echapper(r.getPatient().getPrenom() + " " + r.getPatient().getNom()) + "</b> ("
                + echapper(r.getPatient().getNumeroDossier()) + ")<br>"
                + r.getDateHeure().format(FORMAT_HEURE) + " → "
                + r.getDateHeure().plusMinutes(r.getDuree()).format(FORMAT_HEURE)
                + " · Dr " + echapper(r.getDentiste().getNom()) + "<br>"
                + "Motif : " + echapper(r.getMotif() == null ? "—" : r.getMotif()) + "<br>"
                + "Statut : " + RendezVousService.libelle(r.getStatut())
                + (!afficherAllergies || allergies == null || allergies.isBlank() ? ""
                : "<br><font color='#BF360C'>⚠ Allergies : " + echapper(allergies) + "</font>")
                + "</html>";
    }

    private static String echapper(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
