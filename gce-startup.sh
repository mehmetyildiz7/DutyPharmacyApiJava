#!/bin/bash
set -euo pipefail

APP_ROOT=/opt/duty-pharmacy
APP_JAR="$APP_ROOT/app.jar"
DATA_DIR=/var/lib/duty-pharmacy
SERVICE_FILE=/etc/systemd/system/duty-pharmacy.service

export DEBIAN_FRONTEND=noninteractive

apt-get update
apt-get install -y ca-certificates openjdk-21-jdk-headless

mkdir -p "$APP_ROOT" "$DATA_DIR"

if [ ! -f "$APP_JAR" ]; then
  echo "Missing application jar at $APP_JAR"
  echo "Copy duty-pharmacy-api-java-0.0.1-SNAPSHOT.jar to that path before starting the service."
  exit 1
fi

cat > "$SERVICE_FILE" <<EOF
[Unit]
Description=Duty Pharmacy API
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
WorkingDirectory=$DATA_DIR
Environment=JAVA_OPTS=-Xms128m -Xmx512m
ExecStart=/usr/bin/java \$JAVA_OPTS -jar $APP_JAR --server.port=80 --collector.run-on-startup=true
Restart=always
RestartSec=10
User=root

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable duty-pharmacy.service
systemctl restart duty-pharmacy.service
