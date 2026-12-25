#!/usr/bin/env bash
set -euo pipefail

# Securely decode, validate, and expose an existing Android signing keystore
# (.jks / .keystore / .p12) for Gradle release signing inside GitHub Actions.
#
# Expected environment variables:
#   SECRET_KEYSTORE_B64  - Repository secret ANDROID_KEYSTORE_BASE64 (preferred)
#   INPUT_KEYSTORE_B64   - Optional workflow_dispatch Base64 fallback
#   SECRET_STORE_PASS    - Repository secret STORE_PASSWORD (preferred)
#   INPUT_STORE_PASS     - Optional workflow_dispatch fallback
#   SECRET_KEY_PASS      - Repository secret KEY_PASSWORD (optional)
#   INPUT_KEY_PASS       - Optional workflow_dispatch fallback
#   REQUIRED_KEY_ALIAS   - Expected alias in app/build.gradle.kts (default: upload)
#   RUNNER_TEMP          - GitHub Actions temp directory (fallback: /tmp)
#   GITHUB_ENV           - Optional GitHub Actions env file to export variables

REQUIRED_KEY_ALIAS="${REQUIRED_KEY_ALIAS:-upload}"
TARGET_DIR="${RUNNER_TEMP:-/tmp}"
KEYSTORE_OUT="${TARGET_DIR}/upload-keystore.jks"
umask 077

cleanup_on_error() {
  local exit_code=$?
  if [ "$exit_code" -ne 0 ]; then
    rm -f "$KEYSTORE_OUT"
  fi
  exit "$exit_code"
}
trap cleanup_on_error EXIT

mask_value() {
  local val="$1"
  if [ -n "$val" ] && [ -n "${GITHUB_ACTIONS:-}" ]; then
    printf '::add-mask::%s\n' "$val"
  fi
}

log_notice() {
  if [ -n "${GITHUB_ACTIONS:-}" ]; then
    echo "::notice::$1"
  else
    echo "INFO: $1"
  fi
}

log_error() {
  if [ -n "${GITHUB_ACTIONS:-}" ]; then
    echo "::error::$1"
  else
    echo "ERROR: $1" >&2
  fi
}

# 1. Resolve Base64 keystore content (Secret takes priority over manual input)
RAW_B64=""
KEY_SOURCE=""
if [ -n "${SECRET_KEYSTORE_B64:-}" ]; then
  RAW_B64="$SECRET_KEYSTORE_B64"
  KEY_SOURCE="GitHub Secret (ANDROID_KEYSTORE_BASE64)"
elif [ -n "${INPUT_KEYSTORE_B64:-}" ]; then
  RAW_B64="$INPUT_KEYSTORE_B64"
  KEY_SOURCE="workflow_dispatch input (keystore_base64)"
else
  log_error "No keystore found. Add your .jks file encoded as Base64 to GitHub Secret 'ANDROID_KEYSTORE_BASE64' (recommended), or paste it in the 'keystore_base64' input when running the workflow."
  exit 1
fi

# 2. Resolve passwords (Secret takes priority over manual input)
FINAL_STORE_PASS="${SECRET_STORE_PASS:-${INPUT_STORE_PASS:-}}"
FINAL_KEY_PASS="${SECRET_KEY_PASS:-${INPUT_KEY_PASS:-$FINAL_STORE_PASS}}"

mask_value "$FINAL_STORE_PASS"
mask_value "$FINAL_KEY_PASS"

if [ -z "$FINAL_STORE_PASS" ]; then
  log_error "Missing keystore password. Set the 'STORE_PASSWORD' secret or provide 'store_password' in Run workflow."
  exit 1
fi

# 3. Clean Base64 (strip optional data URI prefix, quotes, spaces, CR/LF) and decode safely
CLEAN_B64="$(printf '%s' "$RAW_B64" | sed 's/^data:[^;]*;base64,//' | tr -d ' \t\r\n"'"'")"
if [ -z "$CLEAN_B64" ]; then
  log_error "Keystore Base64 value is empty after stripping whitespace."
  exit 1
fi
mask_value "$CLEAN_B64"

rm -f "$KEYSTORE_OUT"
if ! printf '%s' "$CLEAN_B64" | base64 -d > "$KEYSTORE_OUT" 2>/dev/null; then
  log_error "Failed to decode Base64 keystore. Ensure you encoded the raw .jks file properly (e.g. 'base64 -w 0 my-upload-key.jks')."
  exit 1
fi
chmod 600 "$KEYSTORE_OUT"

KEY_SIZE=$(wc -c < "$KEYSTORE_OUT" | tr -d ' ')
if [ "$KEY_SIZE" -lt 100 ]; then
  log_error "Decoded keystore file is too small (${KEY_SIZE} bytes). It does not look like a valid JKS/PKCS12 keystore."
  exit 1
fi

# 4. Validate password and keystore integrity using keytool (never exposing passwords in CLI args)
export KEYTOOL_STORE_PASS="$FINAL_STORE_PASS"
export KEYTOOL_KEY_PASS="$FINAL_KEY_PASS"

LIST_OUTPUT=""
if ! LIST_OUTPUT="$(keytool -list -keystore "$KEYSTORE_OUT" -storepass:env KEYTOOL_STORE_PASS 2>&1)"; then
  log_error "Unable to open keystore with the provided password. Verify that STORE_PASSWORD matches your .jks file."
  echo "$LIST_OUTPUT" | grep -vi "pass" >&2 || true
  exit 1
fi

# 5. Confirm required alias exists (app/build.gradle.kts uses keyAlias = "upload")
if ! keytool -list -keystore "$KEYSTORE_OUT" -storepass:env KEYTOOL_STORE_PASS -alias "$REQUIRED_KEY_ALIAS" >/dev/null 2>&1; then
  FOUND_ALIASES="$(printf '%s\n' "$LIST_OUTPUT" | awk -F',' '/PrivateKeyEntry|KeyEntry|trustedCertEntry/ {print $1}' | paste -sd ', ' -)"
  log_error "Alias '${REQUIRED_KEY_ALIAS}' not found in your keystore (required by app/build.gradle.kts). Found alias(es): ${FOUND_ALIASES:-none}. Either use a keystore containing alias '${REQUIRED_KEY_ALIAS}' or rename the alias with 'keytool -changealias'."
  exit 1
fi

# 6. Export PKCS12 vs JKS key password notice safely
STORE_TYPE="$(printf '%s\n' "$LIST_OUTPUT" | sed -n 's/^Keystore type: *//p' | head -n1 | tr -d '\r')"
if [ "${STORE_TYPE^^}" = "PKCS12" ] && [ "$FINAL_KEY_PASS" != "$FINAL_STORE_PASS" ]; then
  log_notice "PKCS12 keystore detected; aligning KEY_PASSWORD with STORE_PASSWORD."
  FINAL_KEY_PASS="$FINAL_STORE_PASS"
fi

# 7. Export variables to subsequent workflow steps
if [ -n "${GITHUB_ENV:-}" ]; then
  {
    echo "KEYSTORE_PATH=$KEYSTORE_OUT"
    echo "STORE_PASSWORD=$FINAL_STORE_PASS"
    echo "KEY_PASSWORD=$FINAL_KEY_PASS"
  } >> "$GITHUB_ENV"
fi

log_notice "Keystore loaded from ${KEY_SOURCE} (${KEY_SIZE} bytes, type: ${STORE_TYPE:-unknown}) and alias '${REQUIRED_KEY_ALIAS}' verified."
unset KEYTOOL_STORE_PASS KEYTOOL_KEY_PASS RAW_B64 CLEAN_B64
