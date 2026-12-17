#!/usr/bin/env bash

set -e

if [ $# -eq 0 ] || [ -z "$1" ]; then
    echo "Usage: $0 <new-registry>"
    exit 1
fi

reg=$1

echo "Replacing image registry with: $reg"

find ../casual/casual-java-integration-test/src/ -type f -exec sed -i "s/harbor.local:443\/library/$reg/g" {} \;
find ../tekton/pipelinerun/ -type f -exec sed -i "s/harbor.local:443\/library/$reg/g" {} \;

echo "Done."
