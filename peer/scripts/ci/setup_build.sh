#!/bin/bash

set -ex

# build core
pushd ../core
 mvn clean install -DskipTests=true -DskipITs -B
popd
