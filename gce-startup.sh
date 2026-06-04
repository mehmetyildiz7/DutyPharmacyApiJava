#!/bin/bash
set -euo pipefail

APP_ROOT=/opt/duty-pharmacy
REPO_DIR="$APP_ROOT/nobetci_eczane_v2"
APP_DIR="$REPO_DIR/duty-pharmacy-api-java"
DATA_DIR=/var/lib/duty-pharmacy
SERVICE_FILE=/etc/systemd/system/duty-pharmacy.service
REPO_URL=https://github.com/mehmetyildiz7/nobetci_eczane_v2.git
REPO_BRANCH=deploy-backend

export DEBIAN_FRONTEND=noninteractive

apt-get update
apt-get install -y ca-certificates git openjdk-21-jdk-headless

mkdir -p "$APP_ROOT" "$DATA_DIR"

if [ -d "$REPO_DIR/.git" ]; then
  cd "$REPO_DIR"
  git fetch origin "$REPO_BRANCH"
  git checkout "$REPO_BRANCH"
  git pull --ff-only origin "$REPO_BRANCH"
else
  git clone --branch "$REPO_BRANCH" --single-branch "$REPO_URL" "$REPO_DIR"
fi

cd "$APP_DIR"
chmod +x gradlew
./gradlew bootJar --no-daemon

cat > "$SERVICE_FILE" <<EOF
[Unit]
Description=Duty Pharmacy API
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
WorkingDirectory=$DATA_DIR
ExecStart=/usr/bin/java -jar $APP_DIR/build/libs/duty-pharmacy-api-java-0.0.1-SNAPSHOT.jar --server.port=8080 --collector.run-on-startup=true
Restart=always
RestartSec=10
User=root

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable duty-pharmacy.service
systemctl restart duty-pharmacy.service
