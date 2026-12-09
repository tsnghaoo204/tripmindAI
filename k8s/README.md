# Deploy TripMind lên VPS (Azure VM) bằng Kubernetes (k3s)

Một VPS chạy **k3s** (Kubernetes gọn nhẹ, một node). Image được `docker build` ngay trên VPS rồi nạp vào k3s, nên không cần registry.

```
Internet ──► Traefik (Ingress, HTTPS Let's Encrypt)
               ├── /api/*  ──► backend  (Spring Boot :8088) ──► postgres, redis, minio
               └── /*      ──► frontend (nginx, SPA)
```

| Tệp | Nội dung |
|---|---|
| `namespace.yaml` | Namespace `tripmind` |
| `configmap.yaml` | Cấu hình không bí mật: tên miền (CORS), LLM, host các service |
| `secret.example.yaml` | Mẫu mật khẩu và khóa API → chép thành `secret.yaml` (không đưa lên git) |
| `postgres.yaml` | StatefulSet + PVC 5Gi; lần đầu tự nạp `schema.sql` |
| `redis.yaml` | StatefulSet + PVC 1Gi, có mật khẩu |
| `minio.yaml` | StatefulSet + PVC 10Gi, chỉ dùng nội bộ (ảnh trả qua `/api/files`) |
| `backend.yaml` | Deployment Spring Boot, chờ Postgres sẵn sàng rồi mới chạy |
| `frontend.yaml` | Deployment nginx phục vụ bản build Vite |
| `ingress.yaml` | Định tuyến theo tên miền, HTTPS và chuyển HTTP → HTTPS |
| `cluster-issuer.yaml` | cert-manager xin chứng chỉ Let's Encrypt |
| `traefik-config.yaml` | Giữ IP thật của người dùng (cho rate limit) |
| `kustomization.yaml` | Gom các tệp trên cho `kubectl apply -k` |
| `deploy.sh` | Build image, nạp vào k3s, áp dụng manifest |

## 1. Tạo VPS trên Azure

Chạy trong **Azure Cloud Shell** (biểu tượng `>_` trên portal.azure.com, chọn Bash):

```bash
RG=tripmind
LOCATION=japaneast

az group create -n $RG -l $LOCATION        # bỏ qua nếu resource group đã có

# Ubuntu 24.04, 2 vCPU / 8 GB RAM (B2ms). Muốn tiết kiệm credit: Standard_B2s (4 GB, cần swap ở bước 3)
az vm create -g $RG -n tripmind-vm \
  --image Ubuntu2404 --size Standard_B2ms \
  --os-disk-size-gb 64 \
  --admin-username azureuser --generate-ssh-keys \
  --public-ip-sku Standard                 # IP tĩnh, không đổi khi khởi động lại VM

# Mở HTTP/HTTPS trên tường lửa Azure (NSG). SSH (22) đã được mở sẵn khi tạo VM.
# KHÔNG mở 6443 (API Kubernetes).
az vm open-port -g $RG -n tripmind-vm --port 80  --priority 1010
az vm open-port -g $RG -n tripmind-vm --port 443 --priority 1020

# IP công khai của VM
az vm show -d -g $RG -n tripmind-vm --query publicIps -o tsv

ssh azureuser@<IP>                          # khóa SSH nằm trong Cloud Shell (~/.ssh)
```

NSG của Azure đã đóng vai trò tường lửa, nên không cần bật `ufw` trên VM (ufw dễ chặn mạng nội bộ của k3s).

**Tiết kiệm credit:** VM chỉ tính tiền khi chạy. Khi không cần demo, tắt hẳn bằng `az vm deallocate -g tripmind -n tripmind-vm` (dừng trong hệ điều hành thì Azure vẫn tính tiền), rồi bật lại bằng `az vm start`. IP tĩnh và ổ đĩa vẫn tính một khoản nhỏ khi VM tắt.

## 2. Trỏ tên miền (Name.com) về VPS

Name.com → **My Domains** → chọn tên miền → **Manage DNS Records**:

| Type | Host | Answer |
|---|---|---|
| A | để trống (tên miền gốc) | IP của VM |

Xóa các bản ghi mặc định trùng tên miền gốc (URL Forwarding, parking page). Nhà cung cấp khác (Namecheap...) làm tương tự: một bản ghi A cho Host `@`. Kiểm tra bằng `nslookup <tên-miền>`: thấy IP của VM là được, thường mất 5–30 phút.

Muốn dùng thêm `www.<tên-miền>` thì phải thêm host đó vào `ingress.yaml`. Hiện cấu hình chỉ phục vụ tên miền gốc.

## 3. Cài đặt trên VPS (một lần)

```bash
# Swap 4 GB (bắt buộc nếu RAM <= 4 GB, tránh build Maven bị kill)
sudo fallocate -l 4G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# Docker (để build image)
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER        # đăng xuất rồi SSH lại để có hiệu lực

# k3s (đã kèm Traefik, StorageClass local-path và lệnh kubectl)
curl -sfL https://get.k3s.io | sh -s - --write-kubeconfig-mode 644
echo 'export KUBECONFIG=/etc/rancher/k3s/k3s.yaml' >> ~/.bashrc && source ~/.bashrc
kubectl get nodes                    # STATUS = Ready

# cert-manager (xem bản mới nhất tại github.com/cert-manager/cert-manager/releases)
kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.19.1/cert-manager.yaml
kubectl -n cert-manager rollout status deploy/cert-manager-webhook
```

## 4. Lấy code và điền cấu hình

```bash
git clone <url-repo> tripmind && cd tripmind     # repo private: dùng deploy key hoặc rsync từ máy bạn

# Tên miền và email
sed -i 's/tripmind\.example\.com/tripmind.vn/g' k8s/configmap.yaml k8s/ingress.yaml
nano k8s/cluster-issuer.yaml        # sửa email
nano k8s/configmap.yaml             # sửa LLM_BASE_URL, LLM_MODEL

# Mật khẩu và khóa API
cp k8s/secret.example.yaml k8s/secret.yaml
nano k8s/secret.yaml                # thay mọi CHANGE_ME (openssl rand -base64 48)
```

`deploy.sh` sẽ dừng nếu còn `example.com` hoặc `CHANGE_ME`.

**Trợ lý AI:** `LLM_BASE_URL` phải gọi được từ trong pod. Nếu chạy 9router ngay trên VPS, cho nó nghe trên IP nội bộ của VPS và đặt `LLM_BASE_URL=http://<IP-nội-bộ-VPS>:20128/v1`. Không mở cổng 20128 ra Internet.

## 5. Deploy

```bash
chmod +x k8s/deploy.sh
./k8s/deploy.sh
```

Lần đầu mất khoảng 5–10 phút (tải image, build Maven, khởi tạo CSDL). Khi xong:

```bash
kubectl -n tripmind get pods          # tất cả Running, READY 1/1
kubectl -n tripmind get certificate   # READY = True
```

Mở `https://<tên-miền>`. Tài khoản ADMIN được tạo theo `ADMIN_EMAILS` và `ADMIN_BOOTSTRAP_PASSWORD` trong secret.

## 6. Vận hành

```bash
# Cập nhật phiên bản mới
git pull && ./k8s/deploy.sh

# Xem log
kubectl -n tripmind logs deploy/backend -f
kubectl -n tripmind logs postgres-0

# Sao lưu CSDL
kubectl -n tripmind exec postgres-0 -- pg_dump -U postgres tripmind > backup-$(date +%F).sql

# Khôi phục
kubectl -n tripmind exec -i postgres-0 -- psql -U postgres tripmind < backup.sql

# MinIO console: chạy trên VPS, rồi từ máy bạn: ssh -L 9001:localhost:9001 <vps>
kubectl -n tripmind port-forward svc/minio 9001:9001
```

Dữ liệu (CSDL, Redis, ảnh MinIO) nằm trong PVC tại `/var/lib/rancher/k3s/storage` trên VPS. Xóa pod hoặc chạy lại deploy không làm mất dữ liệu. Chỉ `kubectl delete namespace tripmind` mới xóa PVC.

## Xử lý sự cố

| Hiện tượng | Kiểm tra |
|---|---|
| Pod `backend` kẹt ở `Init:0/1` | Postgres chưa sẵn sàng: `kubectl -n tripmind logs postgres-0` |
| Backend `CrashLoopBackOff`, log báo thiếu bảng | Volume Postgres có từ trước nên `schema.sql` không chạy. Nạp tay: `kubectl -n tripmind exec -i postgres-0 -- psql -U postgres tripmind < backend/src/main/resources/db/schema.sql` (lệnh này **xóa sạch** bảng cũ) |
| Pod báo `ErrImageNeverPull` | Image chưa được nạp vào k3s: chạy lại `./k8s/deploy.sh` |
| Certificate không READY | `kubectl -n tripmind describe certificate,challenge`: thường do DNS chưa trỏ đúng hoặc NSG của Azure chưa mở cổng 80 |
| Bản đồ Google không hiện | Thêm tên miền vào giới hạn HTTP referrer của khóa Maps trong Google Cloud Console |
