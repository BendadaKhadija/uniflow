package com.uniflow.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'API de bout en bout : vrai contexte Spring, vraie base (H2 en mémoire),
 * requêtes HTTP simulées avec MockMvc. Chaque test est annulé (rollback) à la fin.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UniflowApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long creer(String url, String json) throws Exception {
        String reponse = mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(reponse);
        return node.get("id").asLong();
    }

    private long creerEtudiant(String nom, String email) throws Exception {
        return creer("/api/etudiants",
                "{\"nom\":\"" + nom + "\",\"prenom\":\"Test\",\"email\":\"" + email + "\"}");
    }

    private long creerFormation(String titre) throws Exception {
        return creer("/api/formations", "{\"titre\":\"" + titre + "\",\"duree\":30}");
    }

    // ---------- Étudiants ----------

    @Test
    void creerEtudiant_retourne201_etLEtudiantEstLisible() throws Exception {
        long id = creerEtudiant("Alaoui", "alaoui@uniflow.ma");

        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Alaoui"))
                .andExpect(jsonPath("$.email").value("alaoui@uniflow.ma"));
    }

    @Test
    void creerEtudiant_invalide_retourne400_avecLesErreursDeChamps() throws Exception {
        mockMvc.perform(post("/api/etudiants").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"\",\"prenom\":\"Sara\",\"email\":\"pas-un-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nom").exists())
                .andExpect(jsonPath("$.errors.email").value("Format d'email invalide"));
    }

    @Test
    void getEtudiant_inexistant_retourne404() throws Exception {
        mockMvc.perform(get("/api/etudiants/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Étudiant introuvable avec l'id : 999999"));
    }

    @Test
    void rechercheParNom_retourneSeulementLesEtudiantsCorrespondants() throws Exception {
        creerEtudiant("Alaoui", "a1@uniflow.ma");
        creerEtudiant("Bennani", "b1@uniflow.ma");

        mockMvc.perform(get("/api/etudiants").param("nom", "ALA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nom").value("Alaoui"));
    }

    @Test
    void modifierPuisSupprimerEtudiant() throws Exception {
        long id = creerEtudiant("Alaoui", "maj@uniflow.ma");

        mockMvc.perform(put("/api/etudiants/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Idrissi\",\"prenom\":\"Omar\",\"email\":\"omar@uniflow.ma\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Idrissi"));

        mockMvc.perform(delete("/api/etudiants/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isNotFound());
    }

    // ---------- Formations ----------

    @Test
    void creerFormation_retourne201() throws Exception {
        long id = creerFormation("DevOps");

        mockMvc.perform(get("/api/formations/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("DevOps"))
                .andExpect(jsonPath("$.duree").value(30));
    }

    @Test
    void creerFormation_dureeNegative_retourne400() throws Exception {
        mockMvc.perform(post("/api/formations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"DevOps\",\"duree\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.duree").exists());
    }

    @Test
    void supprimerFormation_inexistante_retourne404() throws Exception {
        mockMvc.perform(delete("/api/formations/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    // ---------- Inscriptions ----------

    @Test
    void inscrireEtudiant_retourne201_etFiltreParFormation() throws Exception {
        long etudiantId = creerEtudiant("Alaoui", "insc@uniflow.ma");
        long formationId = creerFormation("DevOps");

        mockMvc.perform(post("/api/inscriptions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etudiantId\":" + etudiantId + ",\"formationId\":" + formationId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etudiant.id").value(etudiantId))
                .andExpect(jsonPath("$.formation.id").value(formationId));

        mockMvc.perform(get("/api/inscriptions").param("formationId", String.valueOf(formationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void inscrireDeuxFois_retourne409() throws Exception {
        long etudiantId = creerEtudiant("Alaoui", "double@uniflow.ma");
        long formationId = creerFormation("DevOps");
        String json = "{\"etudiantId\":" + etudiantId + ",\"formationId\":" + formationId + "}";

        mockMvc.perform(post("/api/inscriptions").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/inscriptions").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void inscrire_etudiantInexistant_retourne404() throws Exception {
        long formationId = creerFormation("DevOps");

        mockMvc.perform(post("/api/inscriptions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etudiantId\":999999,\"formationId\":" + formationId + "}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void inscrire_sansIds_retourne400() throws Exception {
        mockMvc.perform(post("/api/inscriptions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.etudiantId").exists())
                .andExpect(jsonPath("$.errors.formationId").exists());
    }
}
