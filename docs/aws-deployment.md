# AWS EC2 Deployment

This project is designed for a simple portfolio deployment on one EC2 instance
with Docker Compose. It is not a high-availability production architecture.

## Instance

Recommended starting point:

- Amazon Linux 2023;
- at least 2 vCPU and 4 GB RAM;
- 20 GB or more gp3 storage.

## Security Group

Open only:

| Port | Source | Purpose |
|---|---|---|
| 22 | your IP | SSH |
| 80 | `0.0.0.0/0` | Nginx HTTP |

Do not expose PostgreSQL, Redis, or Kafka publicly.

## Setup

Install Docker, clone the repository, create `.env`, and start the AWS compose
stack:

```bash
sudo dnf update -y
sudo dnf install -y docker git
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
newgrp docker

git clone <repo-url> /opt/finpay
cd /opt/finpay
cp .env.example .env
```

Edit `.env` with real values:

```env
POSTGRES_USER=finpay
POSTGRES_PASSWORD=<strong-password>
JWT_SECRET=<at-least-32-random-characters>
INTERNAL_API_KEY=<random-value>
SEED_ADMIN_ENABLED=false
GRAFANA_ADMIN_USER=admin
GRAFANA_ADMIN_PASSWORD=<strong-password>
```

Start:

```bash
docker compose --env-file .env -f docker-compose.aws.yml up -d --build
```

## Routes

Nginx exposes:

| Route | Upstream |
|---|---|
| `/health` | core health endpoint |
| `/core/**` | core API service |
| `/ledger/**` | ledger service |
| `/recon/**` | reconciliation service |

Example:

```text
http://<ec2-public-ip>/core/swagger-ui/index.html
```

Grafana binds to `127.0.0.1:3000` in the AWS compose file. Use an SSH tunnel:

```bash
ssh -L 3000:127.0.0.1:3000 ec2-user@<ec2-public-ip>
```

Then open:

```text
http://localhost:3000
```

## Operations

View services:

```bash
docker compose --env-file .env -f docker-compose.aws.yml ps
```

Read logs:

```bash
docker compose --env-file .env -f docker-compose.aws.yml logs -f core-api-service
```

Update:

```bash
git pull --ff-only
docker compose --env-file .env -f docker-compose.aws.yml up -d --build
```

## GitHub Actions Deployment

The manual `Deploy EC2` workflow runs the same update commands over SSH.

Required repository secrets:

- `EC2_HOST`: public IP or DNS name of the EC2 instance;
- `EC2_SSH_KEY`: private SSH key allowed to connect to the instance.

Optional repository secrets:

- `EC2_USER`: SSH user, defaults to `ec2-user`;
- `EC2_APP_DIR`: repository directory on the instance, defaults to `/opt/finpay`.
