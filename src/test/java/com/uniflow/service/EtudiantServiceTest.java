package com.uniflow.service;

import com.uniflow.entity.Etudiant;
import com.uniflow.exception.ResourceNotFoundException;
import com.uniflow.repository.EtudiantRepository;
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
class EtudiantServiceTest {

    @Mock
    private EtudiantRepository etudiantRepository;

    @InjectMocks
    private EtudiantService etudiantService;

    private Etudiant etudiant(Long id, String nom) {
        Etudiant e = new Etudiant(nom, "Prenom", nom.toLowerCase() + "@uniflow.ma");
        e.setId(id);
        return e;
    }

    @Test
    void findAll_sansFiltre_retourneTousLesEtudiants() {
        when(etudiantRepository.findAll()).thenReturn(List.of(etudiant(1L, "Alaoui"), etudiant(2L, "Bennani")));

        assertThat(etudiantService.findAll(null)).hasSize(2);
        verify(etudiantRepository, never()).findByNomContainingIgnoreCase(any());
    }

    @Test
    void findAll_avecNom_utiliseLaRechercheParNom() {
        when(etudiantRepository.findByNomContainingIgnoreCase("ala")).thenReturn(List.of(etudiant(1L, "Alaoui")));

        List<Etudiant> resultat = etudiantService.findAll("ala");

        assertThat(resultat).extracting(Etudiant::getNom).containsExactly("Alaoui");
        verify(etudiantRepository, never()).findAll();
    }

    @Test
    void findAll_avecNomVide_retourneTousLesEtudiants() {
        when(etudiantRepository.findAll()).thenReturn(List.of());

        etudiantService.findAll("   ");

        verify(etudiantRepository).findAll();
    }

    @Test
    void findById_retourneEtudiant_quandExiste() {
        when(etudiantRepository.findById(1L)).thenReturn(Optional.of(etudiant(1L, "Alaoui")));

        assertThat(etudiantService.findById(1L).getNom()).isEqualTo("Alaoui");
    }

    @Test
    void findById_leveResourceNotFound_quandIntrouvable() {
        when(etudiantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> etudiantService.findById(99L));
    }

    @Test
    void create_sauvegardeEtudiant() {
        Etudiant nouveau = new Etudiant("Alaoui", "Sara", "sara@uniflow.ma");
        when(etudiantRepository.save(nouveau)).thenReturn(etudiant(1L, "Alaoui"));

        assertThat(etudiantService.create(nouveau).getId()).isEqualTo(1L);
    }

    @Test
    void update_modifieLesChamps_quandExiste() {
        Etudiant existant = etudiant(1L, "Alaoui");
        when(etudiantRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(etudiantRepository.save(any(Etudiant.class))).thenAnswer(inv -> inv.getArgument(0));

        Etudiant resultat = etudiantService.update(1L, new Etudiant("Idrissi", "Omar", "omar@uniflow.ma"));

        assertThat(resultat.getId()).isEqualTo(1L);
        assertThat(resultat.getNom()).isEqualTo("Idrissi");
        assertThat(resultat.getPrenom()).isEqualTo("Omar");
        assertThat(resultat.getEmail()).isEqualTo("omar@uniflow.ma");
    }

    @Test
    void update_leveResourceNotFound_quandIntrouvable() {
        when(etudiantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> etudiantService.update(99L, new Etudiant("X", "Y", "x@y.ma")));
        verify(etudiantRepository, never()).save(any());
    }

    @Test
    void delete_supprimeEtudiant_quandExiste() {
        Etudiant existant = etudiant(1L, "Alaoui");
        when(etudiantRepository.findById(1L)).thenReturn(Optional.of(existant));

        etudiantService.delete(1L);

        verify(etudiantRepository).delete(existant);
    }

    @Test
    void delete_leveResourceNotFound_quandIntrouvable() {
        when(etudiantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> etudiantService.delete(99L));
        verify(etudiantRepository, never()).delete(any());
    }
}
