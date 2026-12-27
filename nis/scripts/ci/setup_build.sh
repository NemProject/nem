#!/bin/bash

set -ex

# build deps
for folder in core deploy peer
do
pushd "../${folder}"
 mvn clean install -DskipTests=true -DskipITs -B
popd
done
