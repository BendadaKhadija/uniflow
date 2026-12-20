# Déploiement Kubernetes (Minikube)

| Fichier | Rôle |
|---|---|
| `namespace.yaml` | Namespace `uniflow` |
| `configmap.yaml` | Configuration non sensible (nom de la base, URL JDBC, port) |
| `secret.example.yaml` | **Modèle** du Secret ; le vrai Secret est créé depuis `.env` |
| `postgres-service.yaml` | Service headless `postgres` (DNS stable) |
| `postgres-statefulset.yaml` | PostgreSQL + PVC de 1 Gi (`volumeClaimTemplates`) |
| `deployment.yaml` | API UniFlow (2 réplicas, sondes startup / readiness / liveness, rolling update) |
| `service.yaml` | Service NodePort `30080` vers l'API |
| `demo/deployment-en-echec.yaml` | Pod volontairement en échec, pour la démo `kubectl logs` |

## 1. Démarrage

```bash
minikube start
minikube image build -t uniflow:1.0 .                     # construit l'image directement dans Minikube

kubectl apply -f kubernetes/namespace.yaml
kubectl create secret generic uniflow-secret -n uniflow --from-env-file=.env
kubectl apply -k kubernetes/

kubectl get pods,svc,deploy,statefulset,pvc -n uniflow
kubectl port-forward -n uniflow svc/uniflow-api 18080:8080  # puis http://localhost:18080/swagger-ui.html
# (sous Windows avec le driver Docker, `minikube service --url` bloque le terminal : préférer port-forward)
```

## 2. Démos

**Scaling**
```bash
kubectl scale deployment uniflow-api -n uniflow --replicas=3
kubectl get pods -n uniflow -w
```

**Rolling update**
```bash
minikube image build -t uniflow:1.1 .
kubectl set image deployment/uniflow-api uniflow-api=uniflow:1.1 -n uniflow
kubectl rollout status deployment/uniflow-api -n uniflow
kubectl rollout history deployment/uniflow-api -n uniflow
kubectl rollout undo deployment/uniflow-api -n uniflow       # retour arrière si besoin
```

**Pod en échec + logs**
```bash
kubectl apply -f kubernetes/demo/deployment-en-echec.yaml
kubectl get pods -n uniflow -w                               # 0/1, RESTARTS augmente, puis CrashLoopBackOff
kubectl describe pod -n uniflow -l app=uniflow-api-en-echec  # Last State: Terminated, Exit Code 1
# l'appli abandonne au bout d'environ 45 s ; --previous lit les logs du conteneur qui vient de planter
kubectl logs -n uniflow -l app=uniflow-api-en-echec --previous | grep -E "ERROR|Caused by"
#   -> PSQLException: The connection attempt failed
kubectl delete -f kubernetes/demo/deployment-en-echec.yaml
```

**Persistance des données PostgreSQL**
```bash
URL=http://localhost:18080          # port-forward lancé dans un autre terminal
curl -X POST $URL/api/etudiants -H "Content-Type: application/json" \
     -d '{"nom":"Alaoui","prenom":"Sara","email":"sara@uniflow.ma"}'

kubectl delete pod postgres-0 -n uniflow                     # le StatefulSet recrée le pod
kubectl get pods -n uniflow -w                               # attendre postgres-0 Running
curl $URL/api/etudiants                                      # Sara est toujours là (PVC conservé)
```

## 3. Nettoyage

```bash
kubectl delete namespace uniflow        # supprime aussi le PVC et donc les données
minikube stop
```
