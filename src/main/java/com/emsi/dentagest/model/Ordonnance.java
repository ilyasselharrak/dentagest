package com.emsi.dentagest.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ordonnances")
public class Ordonnance extends DocumentMedical {

    @Column(name = "posologie_resume", columnDefinition = "TEXT")
    private String posologieResume;

    public Ordonnance() {
    }

    public Ordonnance(int id, LocalDateTime date, String contenu,
            Consultation consultation, String posologieResume) {
        super(id, date, contenu, consultation);
        this.posologieResume = posologieResume;
    }

    public String getPosologieResume() {
        return posologieResume;
    }

    public void setPosologieResume(String posologieResume) {
        this.posologieResume = posologieResume;
    }
}