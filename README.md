# NIS client

This project contains [NEM Infrastructure Server](nis) and all its dependencies. It is the simplest way to quickly build and launch a [NEM node](https://nemproject.github.io/nem-docs).

## Package Organization

The main folders are:

| Folder    | Content                                                                           |
|-----------|-----------------------------------------------------------------------------------|
| `core`    | The [core](core) dependency.                                                      |
| `deploy`  | The [deploy](deploy) dependency.                                                  |
| `peer`    | The [peer](peer) dependency.                                                      |
| `nis`     | The [nis](nis) dependency.                                                        |
| `openapi` | OpenAPI specification of the NIS REST API implemented by the [`nis`](nis) module. |

## Building the package

The package uses [Apache Maven](https://maven.apache.org/) and  minimum required Java SDK version to build is **Java 21**.

Please make sure that the Java version is 21+ by running the following command:

```bash
java -version
# should print sth similar to: openjdk version "21.0.8" 2025-07-15
```

Build the package as usual:

```bash
mvn clean package
```

Then check that unit tests are passing by running:

```bash
mvn test
```

Optionally, check if the slower integration tests are passing by running:

```bash
mvn failsafe:integration-test
````

## Running the package

NIS nodes are configured through [property files](https://nemproject.github.io/nem-docs/pages/Guides/node-operation/docs.en.html#configuration). Create a folder named `staging` and add any required property files inside.

Then run the node with:

```bash
java -Xms6G -Xmx6G -cp ./staging:./nis/target/libs/*:./nis/target/* org.nem.deploy.CommonStarter
```

Read the [NEM node documentation](https://nemproject.github.io/nem-docs/pages/Guides/node-operation/docs.en.html) to know more about handling NIS nodes.

### Running a testnet node
Create a `config-user.properties` with the following properties

```bash
# update <ReplaceWithYourName> value below
cat >> staging/config-user.properties << EOF
nis.bootName = <ReplaceWithYourName>

nem.network = testnet

nis.treasuryReissuanceForkHeight = 1
nis.treasuryReissuanceForkTransactionHashes =
nis.treasuryReissuanceForkFallbackTransactionHashes =
nis.multisigMOfNForkHeight = 1
nis.mosaicsForkHeight = 1
nis.firstFeeForkHeight = 1
nis.secondFeeForkHeight = 1
nis.remoteAccountForkHeight = 1
nis.mosaicRedefinitionForkHeight = 1
EOF
```

## Upgrading from NIS 0.6.102 or earlier

Unpack the new package into an empty directory instead of over the old one.
The libraries changed, and NIS loads every jar in `libs/`, so old jars left next to the new ones break it.
Then copy your `nis/config-user.properties` from the old directory.
If it sets a relative `nem.folder` (e.g. `./nem`), the database is inside the old directory: move that folder to the same place in the new directory, or set an absolute `nem.folder`, before converting the database and starting NIS.

### Upgrading the database

NIS 0.6.102 and earlier store the chain in an H2 1.4.200 database. Newer releases use H2 2.x, which cannot open the old file, so NIS fails to start on it.
Databases created before NIS 0.6.98 (which used H2 1.3) are a `.h2.db` file instead of `.mv.db`; H2 1.4.200 kept using that file, so long-running nodes may still have one.
If both a `.mv.db` and a `.h2.db` exist, NIS 0.6.102 used the `.mv.db`; the script says which file to move away.
NIS also refuses to start on an unconverted `.h2.db`, or on a `.h2-1.4.200.bak` backup without a `.mv.db` (H2 2.x would ignore them and create a new empty `.mv.db`).
Convert the database once before starting the new version.
Instead of converting, you can replace the `nis/data` folder with the H2 2.x mainnet or testnet database published with the release, or delete the folder and let NIS resync from scratch.
The script needs bash (Linux, macOS, or WSL or Docker on Windows); on Windows without them, use the published database.

The `migrate-h2.sh` script exports the database with H2 1.4.200 and imports it with H2 2.x.
It also updates the Flyway schema history table to the format the new Flyway version expects, and checks that the chain height is the same before and after.
A testnet database at height 848,378 (286 MB) converts in about 15 seconds.

1. Stop NIS. The script must be the only process using the database.
2. Make sure there is free disk space of about twice the size of the `.mv.db` (or `.h2.db`) file, for the compressed export and the new database.
3. Run the script as the user that runs NIS (it refuses a database file owned by another user, so the new file keeps the same owner), with the database path **without** the `.mv.db` or `.h2.db` extension. By default the database is `nis5_<network>` in `~/nem/nis/data`.

   From a release package (the script finds the H2 jars in `migration/` and `libs/` next to it):

   ```bash
   ./migrate-h2.sh ~/nem/nis/data/nis5_mainnet
   ```

   From a source build, after `mvn clean package` (which places both H2 jars under `nis/target`; without `clean`, jars of an earlier build stay in `nis/target/libs` and break NIS):

   ```bash
   cp infra/package/migrate-h2.sh nis/target/
   nis/target/migrate-h2.sh ~/nem/nis/data/nis5_mainnet
   ```

   With Docker, run the script from the new image with the data volume mounted:

   ```bash
   docker run --rm -v <data dir>:/home/nem/nem --entrypoint /app/migrate-h2.sh <image> /home/nem/nem/nis/data/nis5_mainnet
   ```

   If the database files are not owned by the image's `nem` user, run the script as their owner and mount the data outside `/home/nem`, which only `nem` can enter:

   ```bash
   docker run --rm --user <owner uid> -v <data dir>:/data --entrypoint /app/migrate-h2.sh <image> /data/nis/data/nis5_mainnet
   ```

4. Start the new NIS. Once it has started and loaded the chain, delete the backup `nis5_mainnet.mv.db.h2-1.4.200.bak` (or `nis5_mainnet.h2.db.h2-1.4.200.bak`).

The script imports into a temporary database and only renames the original at the end, after the height check, so if any step fails or the script is interrupted the original database stays in place; the next run deletes the temporary files.
It refuses to run on a database that is already converted.
To roll back after a successful run, stop NIS, delete the new `.mv.db`, and rename the `.bak` file back to its original name (`.mv.db` or `.h2.db`).
Opening the database with H2 1.4.200 adds data to the file, so the backup is not byte-identical to the original, but it is a valid 1.4.200 database that NIS 0.6.102 can still use.

## Contributing

Before contributing please [read the CONTRIBUTING instructions](CONTRIBUTING.md).

## Getting Help

- [NEM Developer Documentation](https://nemproject.github.io/nem-docs).
- [NEM Technical Reference](https://nemproject.github.io/nem-docs/pages/Whitepapers/NEM_techRef.pdf).
- Join the community [Discord server](https://discord.gg/xymcity).
- If you found a bug, [open a new issue](https://github.com/NemProject/nem.core/issues).

## License

Copyright (c) 2014-2021 NEM Contributors, licensed under the [MIT license](LICENSE).
