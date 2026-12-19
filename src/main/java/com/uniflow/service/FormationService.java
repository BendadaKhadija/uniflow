package com.uniflow.service;

import com.uniflow.entity.Formation;
import com.uniflow.exception.ResourceNotFoundException;
import com.uniflow.repository.FormationRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class FormationService {

    private final FormationRepository formationRepository;

    public FormationService(FormationRepository formationRepository) {
        this.formationRepository = formationRepository;
    }

    public List<Formation> findAll() {
        return formationRepository.findAll();
    }

    public Formation findById(Long id) {
        return formationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Formation introuvable avec l'id : " + id));
    }

    public Formation create(Formation formation) {
        return formationRepository.save(formation);
    }

    public Formation update(Long id, Formation details) {
        Formation existing = findById(id);
        existing.setTitre(details.getTitre());
        existing.setDuree(details.getDuree());
        return formationRepository.save(existing);
    }

    public void delete(Long id) {
        Formation existing = findById(id);
        formationRepository.delete(existing);
    }
}