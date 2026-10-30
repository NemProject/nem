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
cp ../nis/target/migration/h2-1.4.200.jar package/migration

cd package/nis
sed -i "s/nem.network = .*/nem.network = $mode\r/" config.properties
cd ../..
