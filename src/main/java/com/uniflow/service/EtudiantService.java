package com.uniflow.service;

import com.uniflow.entity.Etudiant;
import com.uniflow.exception.ResourceNotFoundException;
import com.uniflow.repository.EtudiantRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class EtudiantService {

    private final EtudiantRepository etudiantRepository;

    public EtudiantService(EtudiantRepository etudiantRepository) {
        this.etudiantRepository = etudiantRepository;
    }

    public List<Etudiant> findAll(String nom) {
        if (nom != null && !nom.isBlank()) {
            return etudiantRepository.findByNomContainingIgnoreCase(nom);
        }
        return etudiantRepository.findAll();
    }

    public Etudiant findById(Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant introuvable avec l'id : " + id));
    }

    public Etudiant create(Etudiant etudiant) {
        return etudiantRepository.save(etudiant);
    }

    public Etudiant update(Long id, Etudiant details) {
        Etudiant existing = findById(id);
        existing.setNom(details.getNom());
        existing.setPrenom(details.getPrenom());
        existing.setEmail(details.getEmail());
        return etudiantRepository.save(existing);
    }

    public void delete(Long id) {
        Etudiant existing = findById(id);
        etudiantRepository.delete(existing);
    }
}