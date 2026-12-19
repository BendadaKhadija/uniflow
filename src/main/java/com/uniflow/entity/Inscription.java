package com.uniflow.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
        name = "inscriptions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"etudiant_id", "formation_id"})
)
public class Inscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @Column(name = "date_inscription", nullable = false)
    private LocalDate dateInscription;

    public Inscription() {}

    public Inscription(Etudiant etudiant, Formation formation, LocalDate dateInscription) {
        this.etudiant = etudiant;
        this.formation = formation;
        this.dateInscription = dateInscription;
    }

    @PrePersist
    public void prePersist() {
        if (this.dateInscription == null) {
            this.dateInscription = LocalDate.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Etudiant getEtudiant() { return etudiant; }
    public void setEtudiant(Etudiant etudiant) { this.etudiant = etudiant; }

    public Formation getFormation() { return formation; }
    public void setFormation(Formation formation) { this.formation = formation; }

    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }
}