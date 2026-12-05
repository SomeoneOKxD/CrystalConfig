#!/usr/bin/env bash
# Run as a separate process, never source this file in JitPack's build shell.
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

: "${VERSION:?JitPack did not provide VERSION}"
if [[ "${JITPACK:-}" != "true" ]]; then
    echo "Expected JITPACK=true for Maven publication" >&2
    exit 1
fi

MOD_VERSION="$(awk -F= '$1 == "mod_version" { gsub(/\r/, "", $2); print $2; exit }' gradle.properties)"
if [[ -z "$MOD_VERSION" ]]; then
    echo "gradle.properties has no mod_version" >&2
    exit 1
fi

# Verification needs no pip packages. Prefer an existing modern interpreter.
PYTHON=""
for candidate in python3 python3.16 python3.15 python3.14 python3.13 python3.12 python3.11 python3.10; do
    if command -v "$candidate" >/dev/null 2>&1 &&
        "$candidate" -c 'import sys; sys.exit(0 if sys.version_info >= (3, 10) else 1)' >/dev/null 2>&1; then
        PYTHON="$candidate"
        break
    fi
done

if [[ -z "$PYTHON" ]]; then
    # The legacy JitPack image can have Python 3.5. Bootstrap a pinned,
    # checksum-verified portable CPython only if no suitable Python exists.
    # Digests: https://github.com/astral-sh/python-build-standalone/releases/expanded_assets/20261201
    if [[ "$(uname -s)" != "Linux" ]]; then
        echo "Python 3.10+ is required on non-Linux hosts" >&2
        exit 1
    fi
    ARCH="$(uname -m)"
    case "$ARCH" in
        x86_64) SHA256="6b9a3ca15bd1a14613d89ad374d7bd2e020e7a5ac7df2ad0159fd10d8605a182" ;;
        aarch64) SHA256="13df21530cd9a7b6eb08dc9ee3d8a20ddfc68bf4ab8b06c209d026d59a893291" ;;
        *)
            echo "Python 3.10+ is required on unsupported architecture: $ARCH" >&2
            exit 1
            ;;
    esac
    PYTHON_TMP="$(mktemp -d)"
    trap 'rm -rf -- "$PYTHON_TMP"' EXIT
    ARCHIVE="cpython-3.13.18+20261201-${ARCH}-unknown-linux-gnu-install_only_stripped.tar.gz"
    echo "No Python 3.10+ found; downloading pinned portable CPython 3.13.18"
    curl --fail --location --silent --show-error --retry 3 \
        --connect-timeout 15 --max-time 180 --proto '=https' --proto-redir '=https' \
        --output "$PYTHON_TMP/$ARCHIVE" \
        "https://github.com/astral-sh/python-build-standalone/releases/download/20261201/$ARCHIVE"
    printf '%s  %s\n' "$SHA256" "$PYTHON_TMP/$ARCHIVE" | sha256sum --check
    tar -xzf "$PYTHON_TMP/$ARCHIVE" -C "$PYTHON_TMP"
    PYTHON="$PYTHON_TMP/python/bin/python3"
fi

"$PYTHON" --version
java -version

# Build all six distributable JARs, then publish the versioned modules
# and Minecraft 26.1 compatibility alias. Do not mask failures.
./gradlew --no-daemon buildModWithSources publishModToMavenLocal --stacktrace
"$PYTHON" tools/verify_release_artifacts.py --mod-version "$MOD_VERSION" --maven-version "$VERSION"
