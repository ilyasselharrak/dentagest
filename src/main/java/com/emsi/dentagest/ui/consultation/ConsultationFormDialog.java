package com.emsi.dentagest.ui.consultation;

import com.emsi.dentagest.exception.DentaGestException;
import com.emsi.dentagest.model.Acte;
import com.emsi.dentagest.model.ActeRealise;
import com.emsi.dentagest.model.Consultation;
import com.emsi.dentagest.model.Dentiste;
import com.emsi.dentagest.model.Patient;
import com.emsi.dentagest.model.RendezVous;
import com.emsi.dentagest.model.Utilisateur;
import com.emsi.dentagest.service.ActeService;
import com.emsi.dentagest.service.ConsultationService;
import com.emsi.dentagest.service.PatientService;
import com.emsi.dentagest.ui.dashboard.components.DashboardUi;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Saisie ou modification d'une consultation et de ses actes (EF-14, EF-15). */
public class ConsultationFormDialog extends JDialog {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ConsultationService service;
    private final Utilisateur utilisateur;
    private final Consultation existante;
    private final boolean facturee;
    private final List<Acte> catalogue;
    private final List<ActeRealise> actes = new ArrayList<>();

    private final JComboBox<Patient> patientCombo = new JComboBox<>();
    private final JComboBox<Object> rdvCombo = new JComboBox<>();
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JTextArea observations = Composants.zoneTexte(5);
    private final JLabel alerte = DashboardUi.label("", 12, Font.BOLD, DashboardUi.ROUGE);
    private final JLabel total = DashboardUi.label("", 15, Font.BOLD, DashboardUi.VERT_FONCE);
    private final DefaultTableModel modele = Composants.modele("Code", "Acte", "Dent", "Prix");
    private final JTable table = Composants.table(modele);
    private Consultation resultat;

    ConsultationFormDialog(Window parent, ConsultationService service, Utilisateur utilisateur,
                           Consultation existante, Patient patientChoisi) {
        super(parent, existante == null ? "Nouvelle consultation" : "Consultation", ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.utilisateur = utilisateur;
        this.existante = existante;
        this.facturee = existante != null && service.estFacturee(existante.getId());
        this.catalogue = new ActeService().lister();

        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "dd/MM/yyyy HH:mm"));
        dateSpinner.setPreferredSize(new Dimension(0, 30));
        patientCombo.setPreferredSize(new Dimension(0, 30));
        rdvCombo.setPreferredSize(new Dimension(0, 30));
        rdvCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Object texte = v instanceof RendezVous r
                        ? r.getDateHeure().format(FORMAT) + " - " + Composants.texte(r.getMotif()) : v;
                return super.getListCellRendererComponent(l, texte, i, s, f);
            }
        });

        int[] largeurs = {60, 230, 50, 90};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }

        remplir(patientChoisi);
        setContentPane(construire());
        setSize(860, 640);
        setLocationRelativeTo(parent);
    }

    /** Ouvre la fenêtre ; renvoie la consultation enregistrée, ou null. patientChoisi peut être null. */
    public static Consultation afficher(Component parent, ConsultationService service, Utilisateur utilisateur,
                                        Consultation existante, Patient patientChoisi) {
        ConsultationFormDialog dialog = new ConsultationFormDialog(SwingUtilities.getWindowAncestor(parent),
                service, utilisateur, existante, patientChoisi);
        dialog.setVisible(true);
        return dialog.resultat;
    }

    private void remplir(Patient patientChoisi) {
        if (existante != null) {
            patientCombo.addItem(existante.getPatient());
            patientCombo.setEnabled(false);
            rdvCombo.addItem(existante.getRendezVous() == null ? "Sans rendez-vous" : existante.getRendezVous());
            rdvCombo.setEnabled(false);
            dateSpinner.setValue(versDate(existante.getDate()));
            dateSpinner.setEnabled(!facturee);
            observations.setText(existante.getObservations());
            actes.addAll(service.actes(existante.getId()));
        } else {
            dateSpinner.setValue(new Date());
            if (patientChoisi != null) {
                patientCombo.addItem(patientChoisi);
                patientCombo.setEnabled(false);
            } else {
                patientCombo.addItem(null);
                for (Patient p : new PatientService().listerActifs()) {
                    patientCombo.addItem(p);
                }
            }
            patientCombo.addActionListener(e -> patientChange());
        }
        patientChange();
        actualiserActes();
    }

    private void patientChange() {
        Patient p = (Patient) patientCombo.getSelectedItem();
        boolean allergie = p != null && p.getAllergies() != null && !p.getAllergies().isBlank();
        alerte.setText(allergie ? "ALLERGIES : " + p.getAllergies() : " ");
        if (existante != null) {
            return;
        }
        rdvCombo.removeAllItems();
        rdvCombo.addItem("Sans rendez-vous");
        if (p != null) {
            for (RendezVous r : service.rendezVousDisponibles(p.getId(), utilisateur.getId())) {
                rdvCombo.addItem(r);
            }
        }
    }

    private JPanel construire() {
        JPanel gauche = new JPanel(new GridBagLayout());
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(330, 0));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 6, 0);
        for (JComponent champ : new JComponent[]{Composants.titreChamp("Patient"), patientCombo, alerte,
                Composants.titreChamp("Rendez-vous associé"), rdvCombo,
                Composants.titreChamp("Date et heure"), dateSpinner,
                Composants.titreChamp("Observations")}) {
            gauche.add(champ, c);
        }
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        gauche.add(Composants.defilement(observations), c);

        JButton ajouter = Composants.bouton("Ajouter un acte", FontAwesomeSolid.PLUS, DashboardUi.VERT);
        JButton retirer = Composants.bouton("Retirer", FontAwesomeSolid.TRASH, DashboardUi.ROUGE);
        ajouter.setEnabled(!facturee);
        retirer.setEnabled(false);
        ajouter.addActionListener(e -> ajouterActe());
        retirer.addActionListener(e -> {
            actes.remove(table.getSelectedRow());
            actualiserActes();
        });
        table.getSelectionModel().addListSelectionListener(e ->
                retirer.setEnabled(!facturee && table.getSelectedRow() >= 0));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(Composants.titreChamp("Actes réalisés"), BorderLayout.WEST);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(ajouter);
        boutons.add(retirer);
        haut.add(boutons, BorderLayout.EAST);

        JPanel droite = new JPanel(new BorderLayout(0, 10));
        droite.setOpaque(false);
        droite.add(haut, BorderLayout.NORTH);
        droite.add(Composants.defilement(table), BorderLayout.CENTER);
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        droite.add(total, BorderLayout.SOUTH);

        JButton enregistrer = Composants.bouton("Enregistrer", FontAwesomeSolid.SAVE, DashboardUi.VERT);
        JButton annuler = Composants.bouton("Fermer", FontAwesomeSolid.TIMES, DashboardUi.TEXTE_CLAIR);
        enregistrer.addActionListener(e -> enregistrer());
        annuler.addActionListener(e -> dispose());
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(DashboardUi.label(facturee
                ? "Consultation déjà facturée : seules les observations sont modifiables." : " ",
                12, Font.PLAIN, DashboardUi.ORANGE), BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(annuler);
        actions.add(enregistrer);
        bas.add(actions, BorderLayout.EAST);

        JPanel contenu = new JPanel(new BorderLayout(22, 16));
        contenu.setBackground(Color.WHITE);
        contenu.setBorder(new EmptyBorder(20, 22, 18, 22));
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(droite, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        return contenu;
    }

    private void ajouterActe() {
        if (catalogue.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Le catalogue est vide : l'administrateur doit ajouter des actes.");
            return;
        }
        ActeRealise a = ActeRealiseDialog.choisir(table, catalogue);
        if (a != null) {
            actes.add(a);
            actualiserActes();
        }
    }

    private void actualiserActes() {
        modele.setRowCount(0);
        for (ActeRealise a : actes) {
            modele.addRow(new Object[]{a.getActe().getCode(), a.getActe().getLibelle(),
                    Composants.texte(a.getDent()), DashboardUi.formaterDh(a.getPrixApplique())});
        }
        total.setText("Total : " + DashboardUi.formaterDh(ConsultationService.total(actes)));
    }

    private void enregistrer() {
        try {
            dateSpinner.commitEdit();
            LocalDateTime date = LocalDateTime.ofInstant(((Date) dateSpinner.getValue()).toInstant(),
                    ZoneId.systemDefault());
            if (existante != null) {
                resultat = service.modifier(utilisateur, existante.getId(), date, observations.getText().trim(), actes);
            } else {
                RendezVous rdv = rdvCombo.getSelectedItem() instanceof RendezVous r ? r : null;
                resultat = service.enregistrer(utilisateur, new Consultation(0, date, observations.getText().trim(),
                        (Patient) patientCombo.getSelectedItem(), (Dentiste) utilisateur, rdv), actes);
            }
            dispose();
        } catch (java.text.ParseException e) {
            JOptionPane.showMessageDialog(this, "Date invalide : écrivez jj/mm/aaaa hh:mm.");
        } catch (DentaGestException e) {
            Composants.erreur(this, e);
        }
    }

    private static Date versDate(LocalDateTime d) {
        return Date.from(d.atZone(ZoneId.systemDefault()).toInstant());
    }
}
