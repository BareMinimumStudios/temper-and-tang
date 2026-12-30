#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export TEMPER_MINECRAFT_TARGET="${TEMPER_MINECRAFT_TARGET:-1.21.1}"
# Git Bash can resolve python3 to a Windows Store alias even with Python installed.
python_bin=python3
if ! "$python_bin" -c 'import tomllib' 2>/dev/null; then
    python_bin=python
    "$python_bin" -c 'import tomllib' 2>/dev/null || { echo "Python 3.11+ is required." >&2; exit 1; }
fi
args=()
for option in "$@"; do
    case "$option" in
        -PminecraftTarget=*) export TEMPER_MINECRAFT_TARGET="${option#*=}" ;;
        -Pmod_version=*) export TEMPER_BUILD_VERSION="${option#*=}"; args+=("$option") ;;
        *) args+=("$option") ;;
    esac
done
"$python_bin" scripts/release_targets.py "$TEMPER_MINECRAFT_TARGET"
"$python_bin" scripts/prepare_release.py --check
./gradlew "-PminecraftTarget=$TEMPER_MINECRAFT_TARGET" check build --console=plain "${args[@]}"
"$python_bin" scripts/verify_resources.py
"$python_bin" scripts/verify_models.py
"$python_bin" scripts/verify_artifacts.py
"$python_bin" scripts/prepare_release.py
