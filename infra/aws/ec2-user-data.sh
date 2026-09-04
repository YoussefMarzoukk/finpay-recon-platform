#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="/opt/finpay"
REPO_URL="${FINPAY_REPO_URL:-}"

dnf update -y
dnf install -y docker git
systemctl enable --now docker
usermod -aG docker ec2-user

if [ -z "${REPO_URL}" ]; then
  echo "Set FINPAY_REPO_URL before using this script." >&2
  exit 1
fi

if [ ! -d "${PROJECT_DIR}/.git" ]; then
  git clone "${REPO_URL}" "${PROJECT_DIR}"
else
  git -C "${PROJECT_DIR}" pull --ff-only
fi

if [ ! -f "${PROJECT_DIR}/.env" ]; then
  cp "${PROJECT_DIR}/.env.example" "${PROJECT_DIR}/.env"
  echo "Edit ${PROJECT_DIR}/.env with production secrets, then rerun docker compose." >&2
  exit 1
fi

docker compose \
  --env-file "${PROJECT_DIR}/.env" \
  -f "${PROJECT_DIR}/docker-compose.aws.yml" \
  up -d --build
