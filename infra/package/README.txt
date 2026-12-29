Default cache size for db in standalone, has been set to 128M,
if you need to lower that, you'll need to edit nis/db.properties

For NIS we've also added initial and max memory that java process can get.
You can modify this using the switches:
-Xms4G
-Xmx6G

Upgrading from NIS 0.6.102 or earlier: unpack this package into an empty directory, not over
the old one; NIS loads every jar in libs/, and old jars left there break it.
Then copy your nis/config-user.properties from the old directory.
If it sets a relative nem.folder (e.g. ./nem), the database is inside the old directory: move that
folder to the same place in the new directory, or set an absolute nem.folder, before going on.
The database moved from H2 1.4.200 to H2 2.x,
which cannot open the old database file. Stop NIS and, as the user that runs NIS, convert the file once (takes minutes):
  ./migrate-h2.sh ~/nem/nis/data/nis5_mainnet
This also converts nis5_mainnet.h2.db files from databases created before NIS 0.6.98.
The old file is kept as nis5_mainnet.mv.db.h2-1.4.200.bak (or .h2.db.h2-1.4.200.bak); delete it after NIS has started.
Docker: run the script inside the new image with the data volume mounted, e.g.
  docker run --rm -v <data dir>:/home/nem/nem --entrypoint /app/migrate-h2.sh <image> /home/nem/nem/nis/data/nis5_mainnet
If the data files are not owned by the image's nem user, run as their owner and mount outside /home/nem:
  docker run --rm --user <owner uid> -v <data dir>:/data --entrypoint /app/migrate-h2.sh <image> /data/nis/data/nis5_mainnet
Instead of converting, replace the data folder with the H2 2.x mainnet or testnet database published
with the release, or delete it and let NIS resync from scratch.
The script needs bash (Linux, macOS, or WSL or Docker on Windows); on Windows without them, use the published database.
