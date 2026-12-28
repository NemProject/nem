#!/bin/bash

if [ $# -gt 0 ]; then
    mode=mainnet
fi

echo -n " [+] CREATING >>"
echo -n $mode | tr '[:lower:]' '[:upper:]'
echo "<< PACKAGE"

rm -rf package/libs/*.jar package/nis/*.jar package/migration

cp -r ../nis/target/libs/*.jar package/libs
rm package/libs/nem-*
cp -r ../nis/target/libs/nem-*.jar package/nis
cp -r ../nis/target/nem-*.jar package/nis
mkdir -p package/migration
# migrate-h2.sh needs the legacy H2 jar; a package without it cannot convert old databases
cp ../nis/target/migration/h2-1.4.200.jar package/migration || exit 1

cd package/nis
sed -i "s/nem.network = .*/nem.network = $mode\r/" config.properties
cd ../..
