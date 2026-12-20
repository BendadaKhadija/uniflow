# UniFlow

[![CI](https://github.com/BendadaKhadija/uniflow/actions/workflows/ci.yml/badge.svg)](https://github.com/BendadaKhadija/uniflow/actions/workflows/ci.yml)

API REST de gestion des **étudiants**, des **formations** et des **inscriptions**, avec une chaîne DevOps complète :
Git (GitFlow + Pull Requests), Docker (multi-stage + Compose), Kubernetes (Minikube).

**Stack :** Java 21 · Spring Boot 3.5 · Spring Data JPA · PostgreSQL 16 · springdoc-openapi (Swagger) · JUnit 5 / Mockito / MockMvc · Docker · Kubernetes

---

## 1. Modèle de données

```mermaid
erDiagram
    ETUDIANT ||--o{ INSCRIPTION : "s'inscrit"
    FORMATION ||--o{ INSCRIPTION : "reçoit"
    ETUDIANT {
        Long id PK
        String nom
        String prenom
        String email "unique"
    }
    FORMATION {
        Long id PK
        String titre
        Integer duree "positive"
    }
    INSCRIPTION {
        Long id PK
        LocalDate dateInscription
        Long etudiant_id FK
        Long formation_id FK
    }
```

Un étudiant ne peut être inscrit qu'une fois à une même formation (sinon `409 Conflict`).

## 2. API

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/etudiants?nom=ala` | Liste des étudiants (recherche par nom, insensible à la casse) |
| GET / PUT / DELETE | `/api/etudiants/{id}` | Lire / modifier / supprimer un étudiant |
| POST | `/api/etudiants` | Créer un étudiant |
| GET / POST | `/api/formations` | Lister / créer des formations |
| GET / PUT / DELETE | `/api/formations/{id}` | Lire / modifier / supprimer une formation |
| GET | `/api/inscriptions?formationId=1` | Inscriptions (filtre par `etudiantId` ou `formationId`) |
| POST | `/api/inscriptions` | Inscrire : `{"etudiantId":1,"formationId":1}` |
| DELETE | `/api/inscriptions/{id}` | Désinscrire |

Codes d'erreur gérés par `GlobalExceptionHandler` (`@RestControllerAdvice`) : **400** (validation), **404** (introuvable), **409** (doublon).
Documentation interactive : **`/swagger-ui.html`**.

## 3. Configuration et secrets

Aucun mot de passe n'est versionné. Les identifiants sont dans un fichier `.env` (ignoré par Git) :

```bash
cp .env.example .env      # puis remplacer POSTGRES_PASSWORD
```

## 4. Lancer les tests

```bash
./mvnw test
```

34 tests, sans PostgreSQL (H2 en mémoire, voir `src/test/resources/application.properties`) :

| Classe | Type | Tests |
|---|---|---|
| `EtudiantServiceTest`, `FormationServiceTest`, `InscriptionServiceTest` | Unitaires (JUnit 5 + Mockito) | 21 |
| `UniflowApiTest` | API (`@SpringBootTest` + MockMvc) : 201, 200, 204, 400, 404, 409 | 12 |
| `UniflowApplicationTests` | Démarrage du contexte Spring | 1 |

## 5. Docker

Dockerfile multi-stage : étape 1 compilation Maven (JDK 21), étape 2 exécution (`eclipse-temurin:21-jre-alpine`).

```bash
docker compose up --build -d          # API sur http://localhost:8081, PostgreSQL sur localhost:5433
docker compose logs -f api            # lire les logs

# test de persistance
curl -X POST http://localhost:8081/api/etudiants -H "Content-Type: application/json" \
     -d '{"nom":"Alaoui","prenom":"Sara","email":"sara@uniflow.ma"}'
docker compose down                   # arrête et supprime les conteneurs (le volume reste)
docker compose up -d
curl http://localhost:8081/api/etudiants   # Sara est toujours là (volume uniflow_pgdata)

docker compose down -v                # supprime aussi le volume (remise à zéro)
```

> PostgreSQL n'applique `POSTGRES_PASSWORD` qu'à la création du volume. Si vous changez le mot de passe dans `.env`
> après coup, faites `docker compose down -v` (perte des données) ou changez-le dans la base avec `ALTER USER`.

## 6. Kubernetes (Minikube)

Manifestes dans [`kubernetes/`](kubernetes/) : namespace, configmap, secret (créé depuis `.env`), deployment
(sondes startup / readiness / liveness, rolling update), service NodePort, StatefulSet PostgreSQL avec PVC.

```bash
minikube start
minikube image build -t uniflow:1.0 .
kubectl apply -f kubernetes/namespace.yaml
kubectl create secret generic uniflow-secret -n uniflow --from-env-file=.env
kubectl apply -k kubernetes/
kubectl get pods,svc,deploy -n uniflow
```

Toutes les démos (scale, rolling update, pod en échec, persistance) : **[kubernetes/README.md](kubernetes/README.md)**.

## 7. Intégration continue

`.github/workflows/ci.yml` : à chaque push et à chaque Pull Request, GitHub Actions lance `mvn test`
puis, si les tests passent, construit l'image Docker.

## 8. Organisation Git

- `main` : versions stables · `develop` : intégration · `feature/UNIFLOW-x-...` : une branche par user story
- Chaque fonctionnalité passe par une **Pull Request vers `develop`**, relue par un autre membre
- Messages de commit : `type(UNIFLOW-x): description` (`feat`, `fix`, `test`, `chore`, `ci`)

## 9. Backlog

| Ticket | User story |
|---|---|
| UNIFLOW-1 | En tant qu'administrateur, je veux gérer les étudiants et les formations (CRUD) |
| UNIFLOW-2 | En tant qu'administrateur, je veux inscrire un étudiant à une formation |
| UNIFLOW-3 | En tant que développeur, je veux lancer l'application avec Docker Compose |
| UNIFLOW-4 | En tant que développeur, je veux tester la logique d'inscription |
| UNIFLOW-5 | En tant qu'équipe, je veux qu'aucun mot de passe ne soit dans Git |
| UNIFLOW-6 | En tant que développeur, je veux des tests unitaires et des tests d'API |
| UNIFLOW-7 | En tant qu'équipe, je veux déployer l'application sur Kubernetes |
| UNIFLOW-8 | En tant qu'équipe, je veux que chaque push lance les tests et le build Docker |
| UNIFLOW-9 | En tant qu'enseignant, je veux une documentation qui permet de tout relancer |
