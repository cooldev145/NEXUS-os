#!/usr/bin/env bash
set -eo pipefail
kit="$(cd "$(dirname "$0")" && pwd)"
cd "${1:?Supply an isolated Linux checkout directory}"
[[ "$(uname -s)" == Linux && "$(uname -m)" == x86_64 ]] || exit 1
for tool in repo git git-lfs python3; do command -v "$tool" >/dev/null || exit 1; done
if [[ "${2:-}" == sync ]]; then
    if [[ ! -d .repo ]]; then
        [[ -z "$(ls -A)" ]] || { echo 'Choose an empty checkout directory'; exit 1; }
        repo init -u https://github.com/LineageOS/android.git -b lineage-24.0 --git-lfs --no-clone-bundle
    fi
    repo sync -j4
fi
source build/envsetup.sh
breakfast a53x || { echo 'Check vendor extraction and device sources per README'; exit 1; }
python3 "$kit/integrate.py" "$PWD"
breakfast a53x
[[ "$(get_build_var TARGET_PRODUCT)" == lineage_a53x ]] || exit 1
m NexusHome
marker="$(mktemp)"
trap 'rm -f "$marker"' EXIT
brunch a53x
out="$(get_build_var PRODUCT_OUT)"
python3 "$kit/verify.py" "$out" "$marker"
repo manifest -r -o "$out/nexus-manifest.xml"
