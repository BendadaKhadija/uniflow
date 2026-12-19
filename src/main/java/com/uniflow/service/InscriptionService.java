package com.uniflow.service;

import com.uniflow.entity.Etudiant;
import com.uniflow.entity.Formation;
import com.uniflow.entity.Inscription;
import com.uniflow.exception.ResourceNotFoundException;
import com.uniflow.repository.InscriptionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class InscriptionService {

    private final InscriptionRepository inscriptionRepository;
    private final EtudiantService etudiantService;
    private final FormationService formationService;

    public InscriptionService(
            InscriptionRepository inscriptionRepository,
            EtudiantService etudiantService,
            FormationService formationService
    ) {
        this.inscriptionRepository = inscriptionRepository;
        this.etudiantService = etudiantService;
        this.formationService = formationService;
    }

    public List<Inscription> findAll(Long etudiantId, Long formationId) {
        if (etudiantId != null) {
            return inscriptionRepository.findByEtudiantId(etudiantId);
        }
        if (formationId != null) {
            return inscriptionRepository.findByFormationId(formationId);
        }
        return inscriptionRepository.findAll();
    }

    public Inscription findById(Long id) {
        return inscriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inscription introuvable avec l'id : " + id));
    }

    public Inscription inscrire(Long etudiantId, Long formationId) {
        if (inscriptionRepository.existsByEtudiantIdAndFormationId(etudiantId, formationId)) {
            throw new IllegalStateException("Cet étudiant est déjà inscrit à cette formation");
        }
        Etudiant etudiant = etudiantService.findById(etudiantId);
        Formation formation = formationService.findById(formationId);

        Inscription inscription = new Inscription(etudiant, formation, LocalDate.now());
        return inscriptionRepository.save(inscription);
    }

    public void delete(Long id) {
        Inscription existing = findById(id);
        inscriptionRepository.delete(existing);
    }
}