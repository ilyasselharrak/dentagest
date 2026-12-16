package com.emsi.dentagest.exception;

import com.emsi.dentagest.model.RendezVous;

/**
 * Levée quand un rendez-vous chevauche un rendez-vous existant
 * (même dentiste ou même patient sur un créneau qui se recoupe).
 */
public class RendezVousChevauchementException extends DentaGestException {

    private final transient RendezVous rendezVousEnConflit;

    public RendezVousChevauchementException(String message, RendezVous rendezVousEnConflit) {
        super(message);
        this.rendezVousEnConflit = rendezVousEnConflit;
    }

    public RendezVous getRendezVousEnConflit() {
        return rendezVousEnConflit;
    }
}
