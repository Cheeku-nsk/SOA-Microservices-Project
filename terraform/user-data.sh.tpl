#!/bin/bash
set -euo pipefail

apt-get update -y
apt-get install -y awscli ca-certificates curl gnupg

install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
chmod a+r /etc/apt/keyrings/docker.gpg

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null

apt-get update -y
apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
systemctl enable docker
systemctl start docker

install -d -m 0755 /opt/precisionauto
install -d -m 0700 /run/precisionauto-docker-config
export DOCKER_CONFIG=/run/precisionauto-docker-config
trap 'docker logout >/dev/null 2>&1 || true' EXIT

get_secret() {
  aws ssm get-parameter \
    --region "${aws_region}" \
    --name "${ssm_parameter_path}/$1" \
    --with-decryption \
    --query 'Parameter.Value' \
    --output text
}

cd /opt/precisionauto
install -d -m 0755 docker/postgres-init
printf '%s' '${docker_compose_base64}' | base64 --decode > docker-compose.yml
printf '%s' '${postgres_init_sql_base64}' | base64 --decode > docker/postgres-init/init-dbs.sql

env_file=/opt/precisionauto/.env
umask 077
cat > "$env_file" <<EOF
DOCKERHUB_USERNAME=${dockerhub_username}
IMAGE_TAG=${image_tag}
GATEWAY_PORT=8080
FRONTEND_PORT=80
VITE_API_URL=
EOF

printf 'POSTGRES_PASSWORD=%s\n' "$(get_secret POSTGRES_PASSWORD)" >> "$env_file"
printf 'JWT_SECRET=%s\n' "$(get_secret JWT_SECRET)" >> "$env_file"
printf 'INTERNAL_SERVICE_SECRET=%s\n' "$(get_secret INTERNAL_SERVICE_SECRET)" >> "$env_file"
printf 'ADMIN_PASSWORD=%s\n' "$(get_secret ADMIN_PASSWORD)" >> "$env_file"

get_secret DOCKERHUB_TOKEN | docker login --username "${dockerhub_username}" --password-stdin
docker compose pull
docker compose up -d --no-build
