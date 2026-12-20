package com.uniflow.service;

import com.uniflow.entity.Formation;
import com.uniflow.exception.ResourceNotFoundException;
import com.uniflow.repository.FormationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FormationServiceTest {

    @Mock
    private FormationRepository formationRepository;

    @InjectMocks
    private FormationService formationService;

    private Formation formation(Long id, String titre, int duree) {
        Formation f = new Formation(titre, duree);
        f.setId(id);
        return f;
    }

    @Test
    void findAll_retourneToutesLesFormations() {
        when(formationRepository.findAll()).thenReturn(List.of(formation(1L, "DevOps", 30), formation(2L, "Java", 40)));

        assertThat(formationService.findAll()).hasSize(2);
    }

    @Test
    void findById_retourneFormation_quandExiste() {
        when(formationRepository.findById(1L)).thenReturn(Optional.of(formation(1L, "DevOps", 30)));

        assertThat(formationService.findById(1L).getTitre()).isEqualTo("DevOps");
    }

    @Test
    void findById_leveResourceNotFound_quandIntrouvable() {
        when(formationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> formationService.findById(99L));
    }

    @Test
    void create_sauvegardeFormation() {
        Formation nouvelle = new Formation("DevOps", 30);
        when(formationRepository.save(nouvelle)).thenReturn(formation(1L, "DevOps", 30));

        assertThat(formationService.create(nouvelle).getId()).isEqualTo(1L);
    }

    @Test
    void update_modifieLesChamps_quandExiste() {
        when(formationRepository.findById(1L)).thenReturn(Optional.of(formation(1L, "DevOps", 30)));
        when(formationRepository.save(any(Formation.class))).thenAnswer(inv -> inv.getArgument(0));

        Formation resultat = formationService.update(1L, new Formation("Kubernetes", 20));

        assertThat(resultat.getId()).isEqualTo(1L);
        assertThat(resultat.getTitre()).isEqualTo("Kubernetes");
        assertThat(resultat.getDuree()).isEqualTo(20);
    }

    @Test
    void update_leveResourceNotFound_quandIntrouvable() {
        when(formationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> formationService.update(99L, new Formation("X", 1)));
        verify(formationRepository, never()).save(any());
    }

    @Test
    void delete_supprimeFormation_quandExiste() {
        Formation existante = formation(1L, "DevOps", 30);
        when(formationRepository.findById(1L)).thenReturn(Optional.of(existante));

        formationService.delete(1L);

        verify(formationRepository).delete(existante);
    }

    @Test
    void delete_leveResourceNotFound_quandIntrouvable() {
        when(formationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> formationService.delete(99L));
        verify(formationRepository, never()).delete(any());
    }
}
