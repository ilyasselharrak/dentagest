package com.emsi.dentagest.ui.rdv;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.StatutRendezVous;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.DroitsPatientsRdv;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.service.RendezVousService;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/**
 * Écran « Rendez-vous » (module M3) :
 * <ul>
 *   <li>EF-09 créer, déplacer, annuler un RDV avec un motif</li>
 *   <li>EF-10 agenda d'un dentiste par jour et par semaine (vue calendrier + vue liste)</li>
 *   <li>EF-11 refus des chevauchements (contrôlé par le service)</li>
 *   <li>EF-12 suivi des statuts : prévu, honoré, annulé, patient absent</li>
 * </ul>
 * Droits (section 4) : secrétaire = tous les agendas ; dentiste = son agenda ; administrateur = consultation.
 */
public class RendezVousPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_JOUR = DateTimeFormatter.ofPattern("EEE dd/MM/yyyy", Locale.FRANCE);
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMAT_LONG = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE);
    private static final DateTimeFormatter FORMAT_SEMAINE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRANCE);

    private final RendezVousService rendezVousService;
    private final PatientService patientService;
    private final Utilisateur utilisateur;
    private final boolean peutGerer;
    private final boolean accesMedical;
    private final Integer agendaImpose;

    private LocalDate jourCourant = LocalDate.now();
    private boolean vueJour = false;

    private final PlanningSemainePanel planning = new PlanningSemainePanel();
    private final RendezVousTableModel modeleListe = new RendezVousTableModel();
    private final JTable tableListe = new JTable(modeleListe);
    private final JTabbedPane vues = new JTabbedPane();
    private final JLabel labelPeriode = new JLabel();
    private final JComboBox<Dentiste> comboDentiste = new JComboBox<>();
    private final JCheckBox caseMasquerAnnules = new JCheckBox("Masquer les annulés");
    private final JLabel labelResume = new JLabel();

    private final JButton boutonModifier = new JButton("Modifier / déplacer");
    private final JButton boutonHonorer = new JButton("Patient venu");
    private final JButton boutonAbsent = new JButton("Patient absent");
    private final JButton boutonAnnuler = new JButton("Annuler le RDV");

    public RendezVousPanel(Utilisateur utilisateur) {
        this(new RendezVousService(), new PatientService(), utilisateur);
    }

    public RendezVousPanel(RendezVousService rendezVousService, PatientService patientService, Utilisateur utilisateur) {
        this.rendezVousService = rendezVousService;
        this.patientService = patientService;
        this.utilisateur = utilisateur;
        this.peutGerer = DroitsPatientsRdv.peutGererRendezVous(utilisateur);
        this.accesMedical = DroitsPatientsRdv.peutVoirDossierMedical(utilisateur);
        this.agendaImpose = DroitsPatientsRdv.agendaImpose(utilisateur);
        construireInterface();
        chargerDentistes();
        actualiser();
    }

    private void construireInterface() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- navigation
        JButton boutonPrecedent = new JButton("«");
        JButton boutonAujourdhui = new JButton("Aujourd'hui");
        JButton boutonSuivant = new JButton("»");
        boutonPrecedent.addActionListener(e -> deplacer(-1));
        boutonSuivant.addActionListener(e -> deplacer(1));
        boutonAujourdhui.addActionListener(e -> allerA(LocalDate.now()));

        JToggleButton boutonJour = new JToggleButton("Jour");
        JToggleButton boutonSemaine = new JToggleButton("Semaine", true);
        ButtonGroup groupeVue = new ButtonGroup();
        groupeVue.add(boutonJour);
        groupeVue.add(boutonSemaine);
        boutonJour.addActionListener(e -> changerVue(true));
        boutonSemaine.addActionListener(e -> changerVue(false));
        labelPeriode.setFont(labelPeriode.getFont().deriveFont(Font.BOLD, 14f));

        comboDentiste.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Dentiste d = (Dentiste) v;
                return super.getListCellRendererComponent(l,
                        d == null ? "Tous les dentistes" : "Dr " + d.getNom() + " " + d.getPrenom(), i, s, f);
            }
        });
        comboDentiste.addActionListener(e -> actualiser());
        caseMasquerAnnules.addActionListener(e -> actualiser());

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        navigation.add(boutonPrecedent);
        navigation.add(boutonAujourdhui);
        navigation.add(boutonSuivant);
        navigation.add(Box.createHorizontalStrut(6));
        navigation.add(boutonJour);
        navigation.add(boutonSemaine);
        navigation.add(Box.createHorizontalStrut(10));
        navigation.add(labelPeriode);
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filtres.add(comboDentiste);
        filtres.add(caseMasquerAnnules);
        JPanel haut = new JPanel(new BorderLayout());
        haut.add(navigation, BorderLayout.WEST);
        haut.add(filtres, BorderLayout.EAST);

        // --- vue calendrier
        planning.setAfficherAllergies(accesMedical);
        planning.setSurSelection(r -> mettreAJourBoutons());
        planning.setSurDoubleClicRendezVous(this::modifier);
        if (peutGerer) {
            planning.setSurDoubleClicCreneau(this::creer);
        }
        JScrollPane defilementPlanning = new JScrollPane(planning);
        defilementPlanning.getVerticalScrollBar().setUnitIncrement(16);

        // --- vue liste
        tableListe.setRowHeight(24);
        tableListe.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableListe.getTableHeader().setReorderingAllowed(false);
        tableListe.setDefaultRenderer(Object.class, new RenduStatut());
        tableListe.getSelectionModel().addListSelectionListener(e -> mettreAJourBoutons());
        tableListe.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tableListe.getSelectedRow() >= 0) {
                    modifier(rendezVousSelectionne());
                }
            }
        });

        vues.addTab("Agenda", defilementPlanning);
        vues.addTab("Liste", new JScrollPane(tableListe));
        vues.addChangeListener(e -> mettreAJourBoutons());

        // --- actions (masquées pour l'administrateur : consultation seule)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        if (peutGerer) {
            JButton boutonNouveau = new JButton("Nouveau RDV");
            boutonNouveau.addActionListener(e -> creer(null));
            boutonModifier.addActionListener(e -> modifier(rendezVousSelectionne()));
            boutonHonorer.addActionListener(e -> changerStatut(rendezVousService::marquerHonore, null));
            boutonAbsent.addActionListener(e -> changerStatut(rendezVousService::marquerAbsent,
                    "Marquer le patient comme absent à ce rendez-vous ?"));
            boutonAnnuler.addActionListener(e -> changerStatut(rendezVousService::annuler,
                    "Annuler ce rendez-vous ? Le créneau sera libéré."));
            actions.add(boutonNouveau);
            actions.add(boutonModifier);
            actions.add(boutonHonorer);
            actions.add(boutonAbsent);
            actions.add(boutonAnnuler);
        } else {
            JLabel lectureSeule = new JLabel("Consultation seule");
            lectureSeule.setForeground(Color.GRAY);
            actions.add(lectureSeule);
        }
        JButton boutonActualiser = new JButton("Actualiser");
        boutonActualiser.addActionListener(e -> {
            chargerDentistes();
            actualiser();
        });
        actions.add(boutonActualiser);

        JPanel legende = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        for (StatutRendezVous s : StatutRendezVous.values()) {
            JLabel pastille = new JLabel("■ " + RendezVousService.libelle(s));
            pastille.setForeground(PlanningSemainePanel.couleur(s));
            legende.add(pastille);
        }
        legende.add(labelResume);

        JPanel bas = new JPanel(new BorderLayout());
        bas.add(actions, BorderLayout.NORTH);
        bas.add(legende, BorderLayout.SOUTH);

        add(haut, BorderLayout.NORTH);
        add(vues, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    // ------------------------------------------------------------------ navigation

    /** Affiche le jour (ou la semaine) contenant la date donnée. */
    public void allerA(LocalDate jour) {
        jourCourant = jour.getDayOfWeek() == DayOfWeek.SUNDAY ? jour.plusDays(1) : jour;
        planning.selectionner(null);
        actualiser();
    }

    private void deplacer(int sens) {
        LocalDate cible = vueJour ? jourCourant.plusDays(sens) : jourCourant.plusWeeks(sens);
        if (cible.getDayOfWeek() == DayOfWeek.SUNDAY) {
            cible = cible.plusDays(sens); // cabinet fermé le dimanche
        }
        allerA(cible);
    }

    private void changerVue(boolean jour) {
        vueJour = jour;
        actualiser();
    }

    // ------------------------------------------------------------------ chargement

    private void chargerDentistes() {
        Dentiste selection = (Dentiste) comboDentiste.getSelectedItem();
        try {
            DefaultComboBoxModel<Dentiste> modele = new DefaultComboBoxModel<>();
            if (agendaImpose == null) {
                modele.addElement(null); // « Tous les dentistes »
            }
            for (Dentiste d : rendezVousService.listerDentistes()) {
                if (agendaImpose == null || d.getId() == agendaImpose) {
                    modele.addElement(d);
                }
            }
            comboDentiste.setModel(modele);
            if (agendaImpose != null) {
                comboDentiste.setSelectedIndex(modele.getSize() > 0 ? 0 : -1);
                comboDentiste.setEnabled(false); // un dentiste ne voit que son agenda
            } else {
                comboDentiste.setSelectedItem(selection);
            }
        } catch (DentaGestException e) {
            erreur(e);
        }
    }

    public void actualiser() {
        LocalDate debut = vueJour ? jourCourant : RendezVousService.lundiDeLaSemaine(jourCourant);
        labelPeriode.setText(vueJour ? majuscule(jourCourant.format(FORMAT_LONG)) : libelleSemaine(debut));
        try {
            Integer filtreDentiste = filtreDentiste();
            List<RendezVous> rdvs = new ArrayList<>(vueJour
                    ? rendezVousService.listerJour(jourCourant, filtreDentiste)
                    : rendezVousService.listerSemaine(jourCourant, filtreDentiste));
            long actifs = rdvs.stream().filter(r -> !RendezVousService.estTermine(r.getStatut())).count();
            if (caseMasquerAnnules.isSelected()) {
                rdvs.removeIf(r -> r.getStatut() == StatutRendezVous.ANNULE);
            }
            planning.afficher(debut, vueJour ? 1 : PlanningSemainePanel.JOURS_SEMAINE, rdvs);
            modeleListe.setRendezVous(rdvs);
            labelResume.setText("   " + rdvs.size() + " RDV, dont " + actifs + " à venir");
        } catch (DentaGestException e) {
            erreur(e);
        }
        mettreAJourBoutons();
    }

    /** Le filtre ne peut jamais être contourné par un dentiste : son agenda est imposé. */
    private Integer filtreDentiste() {
        if (agendaImpose != null) {
            return agendaImpose;
        }
        Dentiste d = (Dentiste) comboDentiste.getSelectedItem();
        return d == null ? null : d.getId();
    }

    // ------------------------------------------------------------------ actions

    private void creer(LocalDateTime creneau) {
        if (!peutGerer) {
            return;
        }
        try {
            RendezVous cree = RendezVousFormDialog.afficher(this, rendezVousService, patientService,
                    null, creneau, filtreDentiste(), agendaImpose != null, accesMedical);
            if (cree != null) {
                jourCourant = cree.getDateHeure().toLocalDate();
                actualiser();
            }
        } catch (DentaGestException e) {
            erreur(e);
        }
    }

    private void modifier(RendezVous rdv) {
        if (rdv == null || !DroitsPatientsRdv.peutModifierRendezVous(utilisateur, rdv)) {
            return;
        }
        if (RendezVousService.estTermine(rdv.getStatut())) {
            JOptionPane.showMessageDialog(this, "Ce rendez-vous est « "
                            + RendezVousService.libelle(rdv.getStatut()).toLowerCase() + " » : il ne peut plus être modifié.",
                    "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            RendezVous modifie = RendezVousFormDialog.afficher(this, rendezVousService, patientService,
                    rdv, null, null, agendaImpose != null, accesMedical);
            if (modifie != null) {
                jourCourant = modifie.getDateHeure().toLocalDate();
                actualiser();
            }
        } catch (DentaGestException e) {
            erreur(e);
        }
    }

    private void changerStatut(IntFunction<RendezVous> action, String confirmation) {
        RendezVous rdv = rendezVousSelectionne();
        if (!DroitsPatientsRdv.peutModifierRendezVous(utilisateur, rdv)) {
            return;
        }
        if (confirmation != null && JOptionPane.showConfirmDialog(this, confirmation, "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            action.apply(rdv.getId());
            actualiser();
        } catch (DentaGestException e) {
            erreur(e);
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private RendezVous rendezVousSelectionne() {
        if (vues.getSelectedIndex() == 0) {
            return planning.getSelection();
        }
        int ligne = tableListe.getSelectedRow();
        return ligne < 0 ? null : modeleListe.get(tableListe.convertRowIndexToModel(ligne));
    }

    private void mettreAJourBoutons() {
        RendezVous r = rendezVousSelectionne();
        boolean autorise = DroitsPatientsRdv.peutModifierRendezVous(utilisateur, r);
        StatutRendezVous s = r == null ? null : r.getStatut();
        boolean heurePassee = r != null && !r.getDateHeure().isAfter(LocalDateTime.now());
        boutonModifier.setEnabled(autorise && !RendezVousService.estTermine(s));
        boutonHonorer.setEnabled(autorise && heurePassee
                && RendezVousService.transitionAutorisee(s, StatutRendezVous.HONORE));
        boutonAbsent.setEnabled(autorise && heurePassee
                && RendezVousService.transitionAutorisee(s, StatutRendezVous.ABSENT));
        boutonAnnuler.setEnabled(autorise && RendezVousService.transitionAutorisee(s, StatutRendezVous.ANNULE));
    }

    private static String libelleSemaine(LocalDate lundi) {
        LocalDate samedi = lundi.plusDays(5);
        return "Semaine du " + lundi.getDayOfMonth()
                + (lundi.getMonth() == samedi.getMonth() ? ""
                : " " + lundi.format(DateTimeFormatter.ofPattern("MMMM", Locale.FRANCE)))
                + " au " + samedi.format(FORMAT_SEMAINE);
    }

    private static String majuscule(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void erreur(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------------ vue liste

    private static class RendezVousTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {"Jour", "Heure", "Durée", "Patient", "Dentiste", "Motif", "Statut"};
        private List<RendezVous> rendezVous = new ArrayList<>();

        void setRendezVous(List<RendezVous> rendezVous) {
            this.rendezVous = new ArrayList<>(rendezVous);
            fireTableDataChanged();
        }

        RendezVous get(int ligne) {
            return rendezVous.get(ligne);
        }

        @Override public int getRowCount() { return rendezVous.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int ligne, int col) {
            RendezVous r = rendezVous.get(ligne);
            return switch (col) {
                case 0 -> r.getDateHeure().format(FORMAT_JOUR);
                case 1 -> r.getDateHeure().format(FORMAT_HEURE) + " – "
                        + r.getDateHeure().plusMinutes(r.getDuree()).format(FORMAT_HEURE);
                case 2 -> r.getDuree() + " min";
                case 3 -> r.getPatient().getNom().toUpperCase() + " " + r.getPatient().getPrenom();
                case 4 -> "Dr " + r.getDentiste().getNom();
                case 5 -> r.getMotif() == null ? "" : r.getMotif();
                case 6 -> RendezVousService.libelle(r.getStatut());
                default -> "";
            };
        }
    }

    private class RenduStatut extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean selectionne,
                                                       boolean focus, int ligne, int col) {
            Component c = super.getTableCellRendererComponent(t, valeur, selectionne, focus, ligne, col);
            RendezVous r = modeleListe.get(t.convertRowIndexToModel(ligne));
            if (!selectionne) {
                c.setForeground(col == 6 ? PlanningSemainePanel.couleur(r.getStatut()).darker()
                        : r.getStatut() == StatutRendezVous.ANNULE ? Color.GRAY : t.getForeground());
            }
            setFont(col == 6 ? getFont().deriveFont(Font.BOLD) : getFont());
            return c;
        }
    }
}
