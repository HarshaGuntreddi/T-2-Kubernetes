# Task 2 — Kubernetes

Build
```bash
docker build -t tasks-api:0.0.1 .
```

Deploy
```bash
kubectl apply -f k8s/
```

Check
```bash
kubectl get pods -n kaiburr
kubectl get svc -n kaiburr tasks-api-svc
```

Use
```bash
curl http://localhost:30080/api/tasks
```

Screenshots
- kubectl apply
- pods and services
- curl to an endpoint
- Mongo data persists after MongoDB pod restart
