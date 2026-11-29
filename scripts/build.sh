#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export TEMPER_MINECRAFT_TARGET="${TEMPER_MINECRAFT_TARGET:-1.21.1}"
for option in "$@"; do
    case "$option" in
        -PminecraftTarget=*) export TEMPER_MINECRAFT_TARGET="${option#*=}" ;;
        -Pmod_version=*) export TEMPER_BUILD_VERSION="${option#*=}" ;;
    esac
done
./gradlew "-PminecraftTarget=$TEMPER_MINECRAFT_TARGET" check build --console=plain "$@"
python3 scripts/verify_resources.py
python3 scripts/verify_models.py
python3 scripts/verify_artifacts.py
python3 scripts/prepare_release.py
