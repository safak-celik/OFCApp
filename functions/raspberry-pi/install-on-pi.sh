#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! "$1" =~ ^/ ]]; then
    echo "Usage: sudo bash install-on-pi.sh /absolute/path/to/staging-directory" >&2
    exit 2
fi

STAGING_DIR=$1
SERVICE_NAME=ofcapp-favorite-match-collector
SERVICE_USER=ofcapp-collector
SERVICE_GROUP=ofcapp-collector
APP_DIR=/opt/ofcapp/favorite-match-collector
CREDENTIAL_DIR=/etc/ofcapp-favorite-match-collector
CREDENTIAL_FILE=$CREDENTIAL_DIR/service-account.json
NODE_ROOT=/opt/ofcapp/node-v22
WORK_DIR=$(mktemp -d)

cleanup() {
    rm -f "$STAGING_DIR/service-account.json"
    rm -rf "$WORK_DIR"
}
trap cleanup EXIT

if [[ $(id -u) -ne 0 ]]; then
    echo "Run this installer with sudo." >&2
    exit 1
fi
if [[ $(dpkg --print-architecture) != arm64 ]]; then
    echo "A 64-bit Raspberry Pi OS installation is required (arm64)." >&2
    exit 1
fi
if ! grep -qi debian /etc/os-release; then
    echo "This installer supports Raspberry Pi OS or another Debian-based OS." >&2
    exit 1
fi
for file in favorite-match-collector.js package.json package-lock.json service-account.json; do
    if [[ ! -f "$STAGING_DIR/$file" ]]; then
        echo "Missing staged file: $file" >&2
        exit 1
    fi
done
if systemctl is-active --quiet "$SERVICE_NAME"; then
    echo "The collector service is already running; refusing to overwrite it." >&2
    exit 1
fi

PROJECT_ID=$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["project_id"])' "$STAGING_DIR/service-account.json")
if [[ "$PROJECT_ID" != ofcapp ]]; then
    echo "The service-account credential is not for the expected Firebase project." >&2
    exit 1
fi

apt-get update
DEBIAN_FRONTEND=noninteractive apt-get install -y ca-certificates curl python3 xz-utils

NODE_VERSION=$(curl --fail --silent --show-error https://nodejs.org/dist/index.json |
    python3 -c 'import json,sys; print(next(release["version"] for release in json.load(sys.stdin) if release["version"].startswith("v22.") and "linux-arm64" in release["files"]))')
NODE_ARCHIVE="node-${NODE_VERSION}-linux-arm64.tar.xz"
NODE_URL="https://nodejs.org/dist/$NODE_VERSION"
curl --fail --silent --show-error --location "$NODE_URL/$NODE_ARCHIVE" --output "$WORK_DIR/$NODE_ARCHIVE"
curl --fail --silent --show-error --location "$NODE_URL/SHASUMS256.txt" --output "$WORK_DIR/SHASUMS256.txt"
grep -F "  $NODE_ARCHIVE" "$WORK_DIR/SHASUMS256.txt" | (cd "$WORK_DIR" && sha256sum --check --status)

install -d -m 755 /opt/ofcapp
install -d -m 755 "$NODE_ROOT"
tar -xJf "$WORK_DIR/$NODE_ARCHIVE" --strip-components=1 -C "$NODE_ROOT"
ln -sfn "$NODE_ROOT" /opt/ofcapp/node-current

if ! getent group "$SERVICE_GROUP" >/dev/null; then
    groupadd --system "$SERVICE_GROUP"
fi
if ! id "$SERVICE_USER" >/dev/null 2>&1; then
    useradd --system --gid "$SERVICE_GROUP" --home-dir /var/lib/ofcapp-collector \
        --create-home --shell /usr/sbin/nologin "$SERVICE_USER"
fi

if [[ -e "$APP_DIR" ]]; then
    echo "Collector application directory already exists; refusing to overwrite it." >&2
    exit 1
fi
install -d -o "$SERVICE_USER" -g "$SERVICE_GROUP" -m 750 "$APP_DIR"
install -o "$SERVICE_USER" -g "$SERVICE_GROUP" -m 640 "$STAGING_DIR/favorite-match-collector.js" "$APP_DIR/"
install -o "$SERVICE_USER" -g "$SERVICE_GROUP" -m 640 "$STAGING_DIR/package.json" "$APP_DIR/"
install -o "$SERVICE_USER" -g "$SERVICE_GROUP" -m 640 "$STAGING_DIR/package-lock.json" "$APP_DIR/"

install -d -o root -g "$SERVICE_GROUP" -m 750 "$CREDENTIAL_DIR"
install -o "$SERVICE_USER" -g "$SERVICE_GROUP" -m 640 \
    "$STAGING_DIR/service-account.json" "$CREDENTIAL_FILE"
cat >"$CREDENTIAL_DIR/collector.env" <<EOF
GOOGLE_CLOUD_PROJECT=ofcapp
GOOGLE_APPLICATION_CREDENTIALS=$CREDENTIAL_FILE
EOF
chown root:"$SERVICE_GROUP" "$CREDENTIAL_DIR/collector.env"
chmod 640 "$CREDENTIAL_DIR/collector.env"

runuser -u "$SERVICE_USER" -- env HOME=/var/lib/ofcapp-collector \
    "$NODE_ROOT/bin/npm" ci --omit=dev --prefix "$APP_DIR" --no-audit --no-fund

cat >"/etc/systemd/system/$SERVICE_NAME.service" <<EOF
[Unit]
Description=OFCApp favorite match push collector
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User=$SERVICE_USER
Group=$SERVICE_GROUP
WorkingDirectory=$APP_DIR
EnvironmentFile=$CREDENTIAL_DIR/collector.env
ExecStart=$NODE_ROOT/bin/node $APP_DIR/favorite-match-collector.js
Restart=always
RestartSec=10
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=strict
ProtectHome=true

[Install]
WantedBy=multi-user.target
EOF
chmod 644 "/etc/systemd/system/$SERVICE_NAME.service"
systemctl daemon-reload
systemctl disable "$SERVICE_NAME" >/dev/null 2>&1 || true

echo "Collector prepared for ofcapp with Node.js $NODE_VERSION."
echo "The service is intentionally disabled and not running yet."
echo "After switching off the Mac collector, start it with:"
echo "  sudo systemctl enable --now $SERVICE_NAME"
