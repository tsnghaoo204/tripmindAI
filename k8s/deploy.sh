#!/usr/bin/env bash
# Build image tren VPS, nap vao k3s va ap dung toan bo manifest.
# Chay tu bat ky dau trong repo:  ./k8s/deploy.sh
# Chay lai moi khi co code moi (git pull && ./k8s/deploy.sh).
set -euo pipefail

cd "$(dirname "$0")/.."
NS=tripmind
KUBECTL="${KUBECTL:-kubectl}"

# --- Kiem tra truoc -----------------------------------------------------------
for cmd in docker "$KUBECTL" k3s; do
  command -v "$cmd" >/dev/null || { echo "Thieu lenh: $cmd" >&2; exit 1; }
done

if [ ! -f k8s/secret.yaml ]; then
  echo "Thieu k8s/secret.yaml: cp k8s/secret.example.yaml k8s/secret.yaml roi dien gia tri." >&2
  exit 1
fi
if grep -q "CHANGE_ME" k8s/secret.yaml; then
  echo "k8s/secret.yaml van con CHANGE_ME." >&2
  exit 1
fi
if grep -l "example\.com" k8s/configmap.yaml k8s/ingress.yaml k8s/cluster-issuer.yaml; then
  echo "Cac tep tren van con example.com: thay bang ten mien va email that." >&2
  exit 1
fi

# --- Build image ---------------------------------------------------------------
echo ">> Build backend"
docker build -t tripmind-backend:latest backend

echo ">> Build frontend"
docker build \
  --build-arg VITE_GOOGLE_MAPS_API_KEY="${VITE_GOOGLE_MAPS_API_KEY:-}" \
  -t tripmind-frontend:latest frontend

# k3s dung containerd rieng, khong thay image cua Docker: phai nap vao
echo ">> Nap image vao k3s"
docker save tripmind-backend:latest tripmind-frontend:latest | sudo k3s ctr images import -

# --- Ap dung manifest ------------------------------------------------------------
echo ">> Ap dung cau hinh cap cum"
"$KUBECTL" apply -f k8s/traefik-config.yaml
"$KUBECTL" apply -f k8s/cluster-issuer.yaml
"$KUBECTL" apply -f k8s/namespace.yaml

# schema.sql chi duoc Postgres chay khi volume con rong (lan deploy dau)
"$KUBECTL" -n "$NS" create configmap postgres-initdb \
  --from-file=schema.sql=backend/src/main/resources/db/schema.sql \
  --dry-run=client -o yaml | "$KUBECTL" apply -f -

echo ">> Ap dung manifest ung dung"
"$KUBECTL" apply -k k8s

# Tag latest khong doi nen phai khoi dong lai de pod dung image vua nap
"$KUBECTL" -n "$NS" rollout restart deployment/backend deployment/frontend

echo ">> Cho cac service san sang"
for s in statefulset/postgres statefulset/redis statefulset/minio deployment/backend deployment/frontend; do
  "$KUBECTL" -n "$NS" rollout status "$s" --timeout=600s
done

# Don image cu khong con dung de khoi day dia
docker image prune -f >/dev/null

echo
"$KUBECTL" -n "$NS" get pods,ingress
echo
echo "Chung chi HTTPS: $KUBECTL -n $NS get certificate  (READY=True la xong, thuong mat 1-2 phut)"
