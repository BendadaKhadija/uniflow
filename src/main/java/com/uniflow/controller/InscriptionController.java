package com.uniflow.controller;

import com.uniflow.entity.Inscription;
import com.uniflow.service.InscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inscriptions")
public class InscriptionController {

    private final InscriptionService inscriptionService;

    public InscriptionController(InscriptionService inscriptionService) {
        this.inscriptionService = inscriptionService;
    }

    public record InscriptionRequest(
            @NotNull(message = "L'id de l'étudiant est obligatoire") Long etudiantId,
            @NotNull(message = "L'id de la formation est obligatoire") Long formationId
    ) {}

    @GetMapping
    public List<Inscription> getAll(
            @RequestParam(required = false) Long etudiantId,
            @RequestParam(required = false) Long formationId
    ) {
        return inscriptionService.findAll(etudiantId, formationId);
    }

    @GetMapping("/{id}")
    public Inscription getById(@PathVariable Long id) {
        return inscriptionService.findById(id);
    }

    @PostMapping
    public ResponseEntity<Inscription> create(@Valid @RequestBody InscriptionRequest request) {
        Inscription saved = inscriptionService.inscrire(request.etudiantId(), request.formationId());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        inscriptionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}