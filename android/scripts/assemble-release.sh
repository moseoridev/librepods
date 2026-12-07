#!/bin/zsh
# Builds the signed FOSS release APK on macOS.
# The keystore stays outside the repository and its password stays in the login Keychain.
# Both reach Gradle only as environment variables of this one non-daemon build.
set -euo pipefail
: "${LIBREPODS_RELEASE_KEYSTORE:=$HOME/.config/librepods-release/release.p12}"
[[ -r "$LIBREPODS_RELEASE_KEYSTORE" ]] || { print -u2 "Keystore not found: $LIBREPODS_RELEASE_KEYSTORE"; exit 1; }
pw="$(security find-generic-password -s librepods-release-signing -a store-password -w)"
cd "${0:A:h}/.."
RELEASE_STORE_FILE="$LIBREPODS_RELEASE_KEYSTORE" \
RELEASE_STORE_PASSWORD="$pw" RELEASE_KEY_PASSWORD="$pw" \
RELEASE_KEY_ALIAS=librepods-release \
  ./gradlew --no-daemon :app:assembleFossRelease "$@"
