#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
    echo "Usage: $0 pi-user@raspberrypi.local" >&2
    exit 2
fi

TARGET=$1
SCRIPT_DIR=$(cd -- "$(dirname -- "$0")" && pwd)
CREDENTIAL_FILE=${FAVORITE_MATCH_SERVICE_ACCOUNT:-"$HOME/Library/Application Support/OFCAppFavoriteMatchCollector/service-account.json"}

if [[ ! -f "$CREDENTIAL_FILE" ]]; then
    echo "Service-account credential not found at: $CREDENTIAL_FILE" >&2
    exit 1
fi
if [[ $(node -e 'process.stdout.write(require(process.argv[1]).project_id)' "$CREDENTIAL_FILE") != ofcapp ]]; then
    echo "The service-account credential does not belong to ofcapp." >&2
    exit 1
fi

STAGING_DIR=".cache/ofcapp-collector-setup-$(date +%s)-$$"
cleanup_remote_credential() {
    ssh "$TARGET" "rm -f '$STAGING_DIR/service-account.json'" >/dev/null 2>&1 || true
}
trap cleanup_remote_credential EXIT

ssh "$TARGET" "umask 077; mkdir -p '$STAGING_DIR'; chmod 700 '$STAGING_DIR'"
scp \
    "$SCRIPT_DIR/install-on-pi.sh" \
    "$SCRIPT_DIR/package.json" \
    "$SCRIPT_DIR/package-lock.json" \
    "$SCRIPT_DIR/../favorite-match-collector.js" \
    "$CREDENTIAL_FILE" \
    "$TARGET:$STAGING_DIR/"

echo "The Pi will install the collector as a disabled service; the Mac collector remains active."
ssh -t "$TARGET" "sudo bash '$STAGING_DIR/install-on-pi.sh' \"\$HOME/$STAGING_DIR\""
