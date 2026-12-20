# Rapport de projet DevOps : UniFlow

> Brouillon : à compléter avec les noms de l'équipe, les captures d'écran (`docs/captures/`) et vos propres mots.

## 1. Le projet

UniFlow est une API REST de gestion des étudiants, des formations et des inscriptions.
Nous avons choisi ce sujet parce que son code métier est simple (du CRUD sur 3 entités), ce qui nous a permis de nous
concentrer sur la partie DevOps, identique pour tous les sujets : Git, Docker et Kubernetes.

## 2. Choix techniques

| Domaine | Choix | Pourquoi |
|---|---|---|
| Application | Spring Boot 3.5, Java 21, Spring Data JPA | Standard du marché, CRUD très rapide avec les repositories JPA |
| Base de données | PostgreSQL 16 (H2 en mémoire pour les tests) | Base relationnelle adaptée aux relations `@ManyToOne` ; H2 rend les tests indépendants de toute infrastructure |
| Validation / erreurs | `@NotBlank`, `@Email`, `@Positive` + `@RestControllerAdvice` | Réponses d'erreur homogènes : 400, 404, 409 |
| Documentation API | springdoc-openapi | Swagger généré automatiquement sur `/swagger-ui.html` |
| Tests | JUnit 5 + Mockito (services), `@SpringBootTest` + MockMvc (API) | 34 tests ; les tests d'API vérifient les vrais codes HTTP avec une vraie base |
| Image Docker | Dockerfile multi-stage, `eclipse-temurin:21-jre-alpine` à l'exécution | L'image finale ne contient ni Maven ni le JDK : plus légère et plus sûre |
| Orchestration locale | Docker Compose (API + PostgreSQL + volume nommé) | Lancement de toute l'application en une commande, données conservées |
| Kubernetes | Minikube ; PostgreSQL en StatefulSet + PVC ; API en Deployment | Le StatefulSet garde le même volume quand le pod est recréé |
| Secrets | `.env` non versionné, `.env.example` versionné, Secret Kubernetes créé depuis `.env` | Aucun mot de passe dans Git |
| Git | `main` / `develop` / `feature/UNIFLOW-x`, Pull Requests vers `develop` | Une branche par user story, code relu avant intégration |
| CI | GitHub Actions : `mvn test` puis `docker build` | Chaque push est testé automatiquement |

## 3. Problèmes rencontrés et solutions

| # | Problème | Cause | Solution |
|---|---|---|---|
| 1 | La branche `develop` était en retard de 4 PR | Les premières Pull Requests avaient été fusionnées directement dans `main` | `develop` avancée jusqu'à `main` (fast-forward) ; ensuite, toutes les PR visent `develop` |
| 2 | Mots de passe en clair dans `docker-compose.yml` et `application.properties` | Valeurs écrites directement dans les fichiers | Variables `${POSTGRES_PASSWORD}` lues depuis `.env` (ignoré par Git) + `.env.example` ; mot de passe par défaut supprimé |
| 3 | `mvn test` échouait sans PostgreSQL | `@SpringBootTest` démarre tout le contexte et cherche la vraie base | `src/test/resources/application.properties` avec H2 en mémoire |
| 4 | Le pipeline CI ne pouvait pas lancer `./mvnw` | Fichier commité sous Windows, sans le droit d'exécution | `git update-index --chmod=+x mvnw` |
| 5 | Sur Kubernetes, l'API pouvait démarrer avant PostgreSQL et planter | Les pods démarrent en parallèle | `initContainer` qui attend `pg_isready` avant de lancer l'API |
| 6 | Risque que PostgreSQL refuse de démarrer sur le volume | Le volume monté contient `lost+found` | Données dans un sous-dossier : `PGDATA=/var/lib/postgresql/data/pgdata` |
| 7 | Le pod de démo « en échec » s'affichait `1/1 Running` | Sans sonde, Kubernetes croit le conteneur prêt dès qu'il tourne (Spring met ~45 s à abandonner la connexion) | Ajout d'une `readinessProbe` : le pod affiche `0/1` ; lecture des logs du crash avec `kubectl logs --previous` |
| 8 | `minikube service --url` bloquait le terminal | Sous Windows avec le driver Docker, Minikube ouvre un tunnel qui reste au premier plan | `kubectl port-forward svc/uniflow-api 18080:8080` |
| 9 | Le `port-forward` s'est coupé après le rolling update | Il reste attaché à un pod précis, qui a été remplacé | Relancer le `port-forward` après chaque mise à jour |
| 10 | Conflit de fusion sur `README.md` | Les branches UNIFLOW-8 (CI) et UNIFLOW-9 (documentation) créaient toutes les deux le fichier | Résolution manuelle : README complet conservé + badge et section CI ajoutés (commit de fusion `f3c1b7e`, fichier avant résolution dans `docs/conflit-readme-avant-resolution.txt`) |
| 11 | Sous Docker Compose, l'API plantait : `password authentication failed` | Le volume `pgdata` avait été créé avant le passage au `.env` ; PostgreSQL n'applique `POSTGRES_PASSWORD` qu'à la première initialisation | `ALTER USER uniflow WITH PASSWORD ...` dans le conteneur (ou `docker compose down -v` si les données peuvent être perdues) |

## 4. Résultats

- **Tests** : 34 tests au vert (`./mvnw test`), en local et dans GitHub Actions.
- **Docker** : `docker compose up --build` démarre l'API et PostgreSQL ; les données survivent à `docker compose down` puis `up`.
- **Kubernetes** (testé sur Minikube) :
  - 2 puis 3 réplicas de l'API (`kubectl scale`) ;
  - rolling update `uniflow:1.0` → `uniflow:1.1` sans interruption (`maxUnavailable: 0`) ;
  - pod volontairement en échec : `Exit Code 1`, redémarrages, `PSQLException: The connection attempt failed` dans les logs ;
  - suppression du pod `postgres-0` : le pod est recréé et les données sont toujours présentes grâce au PVC.

## 5. Ce que nous ferions ensuite

- Publier l'image sur un registre (GitHub Container Registry) depuis la CI.
- Utiliser Flyway pour gérer le schéma au lieu de `ddl-auto=update`.
- Ajouter un Ingress plutôt qu'un NodePort.
