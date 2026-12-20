# Déroulé de la démo (≈ 15 min)

**Avant le passage**
- Démarrer Docker Desktop, puis `minikube start`
- Vérifier : `kubectl get pods -n uniflow` (tout doit être `Running`)
- Lancer dans un terminal à part : `kubectl port-forward -n uniflow svc/uniflow-api 18080:8080`
- Ouvrir à l'avance : GitHub (dépôt, onglet Pull requests, onglet Actions), Trello/Jira, http://localhost:18080/swagger-ui.html

## 1. Organisation et backlog (2 min)
- Montrer le tableau Trello/Jira : les tickets UNIFLOW-1 à 9.
- Montrer le diagramme de données dans le README.

## 2. Git (3 min)
```bash
git log --oneline --graph --all
```
- Les branches `main`, `develop`, `feature/UNIFLOW-x` et les commits `type(UNIFLOW-x): ...`.
- Sur GitHub : les Pull Requests vers `develop`, avec la relecture d'un autre membre.
- **Le conflit** : le commit de fusion `f3c1b7e`, et `docs/conflit-readme-avant-resolution.txt` (les marqueurs `<<<<<<<`).
- `.gitignore` contient `.env`, seul `.env.example` est versionné : aucun mot de passe dans Git.

## 3. Application et tests (3 min)
- Swagger : `POST /api/etudiants` valide (201), puis un email invalide (400), puis `GET /api/etudiants/999` (404).
- `./mvnw test` : 34 tests au vert.
- GitHub → onglet Actions : le pipeline vert (tests puis image Docker).

## 4. Docker (2 min)
```bash
docker compose up --build -d
docker compose ps
docker compose logs api --tail=20
docker compose down && docker compose up -d     # les données sont toujours là
curl http://localhost:8081/api/etudiants
```

## 5. Kubernetes (5 min)
```bash
kubectl get pods,svc,deploy,statefulset,pvc -n uniflow

kubectl scale deployment uniflow-api -n uniflow --replicas=3
kubectl get pods -n uniflow

kubectl set image deployment/uniflow-api uniflow-api=uniflow:1.1 -n uniflow
kubectl rollout status deployment/uniflow-api -n uniflow
kubectl rollout history deployment/uniflow-api -n uniflow

kubectl apply -f kubernetes/demo/deployment-en-echec.yaml
kubectl get pods -n uniflow -w                      # 0/1 puis redémarrages (attendre ~1 min)
kubectl logs -n uniflow -l app=uniflow-api-en-echec --previous | grep -E "ERROR|Caused by"
kubectl delete -f kubernetes/demo/deployment-en-echec.yaml

curl http://localhost:18080/api/etudiants          # noter les données
kubectl delete pod postgres-0 -n uniflow
kubectl get pods -n uniflow -w                      # postgres-0 recréé
# relancer le port-forward si besoin, puis :
curl http://localhost:18080/api/etudiants          # mêmes données
```

**Questions probables du prof**
- *Pourquoi un StatefulSet pour PostgreSQL ?* Nom de pod stable (`postgres-0`) et même PVC à chaque recréation.
- *Différence entre startup, readiness et liveness ?* Startup : laisse à Spring le temps de démarrer. Readiness : le pod ne reçoit du trafic que s'il est prêt. Liveness : redémarre un conteneur bloqué.
- *Pourquoi le multi-stage ?* L'image finale ne contient que le JRE et le jar, pas Maven ni les sources.
- *Où est le mot de passe ?* Dans `.env` en local (non versionné) et dans un Secret Kubernetes créé depuis ce fichier.

## Captures d'écran à mettre dans `docs/captures/`
1. Tableau Trello/Jira
2. `git log --oneline --graph --all`
3. La liste des Pull Requests sur GitHub, et une PR avec la relecture
4. Le commit de résolution du conflit
5. Swagger
6. `./mvnw test` (BUILD SUCCESS) et l'onglet Actions vert
7. `docker compose ps`, puis les données présentes après le redémarrage
8. `kubectl get pods,svc,deploy`
9. Le scale à 3 réplicas
10. Le rolling update (`rollout status` et `rollout history`)
11. Le pod en échec et ses logs
12. Les données présentes après la suppression de `postgres-0`
