package com.uniflow.service;

import com.uniflow.entity.Etudiant;
import com.uniflow.entity.Formation;
import com.uniflow.entity.Inscription;
import com.uniflow.exception.ResourceNotFoundException;
import com.uniflow.repository.InscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InscriptionServiceTest {

    @Mock
    private InscriptionRepository inscriptionRepository;

    @Mock
    private EtudiantService etudiantService;

    @Mock
    private FormationService formationService;

    @InjectMocks
    private InscriptionService inscriptionService;

    @Test
    void inscrire_devraitSauvegarderInscription_quandNonDoublon() {
        Etudiant etudiant = new Etudiant();
        Formation formation = new Formation();

        when(inscriptionRepository.existsByEtudiantIdAndFormationId(1L, 2L)).thenReturn(false);
        when(etudiantService.findById(1L)).thenReturn(etudiant);
        when(formationService.findById(2L)).thenReturn(formation);
        when(inscriptionRepository.save(any(Inscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inscription result = inscriptionService.inscrire(1L, 2L);

        assertNotNull(result);
        assertEquals(etudiant, result.getEtudiant());
        assertEquals(formation, result.getFormation());
        assertNotNull(result.getDateInscription());
        verify(inscriptionRepository).save(any(Inscription.class));
    }

    @Test
    void inscrire_devraitLeverException_quandDejaInscrit() {
        when(inscriptionRepository.existsByEtudiantIdAndFormationId(1L, 2L)).thenReturn(true);

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> inscriptionService.inscrire(1L, 2L)
        );

        assertTrue(ex.getMessage().contains("déjà inscrit"));
        verify(inscriptionRepository, never()).save(any());
    }

    @Test
    void findById_devraitLeverResourceNotFound_quandIntrouvable() {
        when(inscriptionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> inscriptionService.findById(99L)
        );
    }
}