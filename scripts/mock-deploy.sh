#!/usr/bin/env sh
set -eu

image_ref=${1:?"Usage: mock-deploy.sh <image-reference>"}

docker image inspect "${image_ref}" >/dev/null
echo "Mock deployment succeeded for ${image_ref}."
