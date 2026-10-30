Default cache size for db in standalone, has been set to 128M,
if you need to lower that, you'll need to edit nis/db.properties

For NIS we've also added initial and max memory that java process can get.
You can modify this using the switches:
-Xms4G
-Xmx6G

Upgrading from NIS 0.6.102 or earlier: unpack this package into an empty directory, not over
the old one; NIS loads every jar in libs/, and old jars left there break it.
Then copy your nis/config-user.properties from the old directory.
The database moved from H2 1.4.200 to H2 2.x,
which cannot open the old database file. Stop NIS and, as the user that runs NIS, convert the file once (takes minutes):
  ./migrate-h2.sh ~/nem/nis/data/nis5_mainnet
This also converts nis5_mainnet.h2.db files from databases created before NIS 0.6.98.
Convert a .h2.db before starting the new NIS: H2 2.x ignores it, creates an empty
nis5_mainnet.mv.db and NIS resyncs from scratch (if so, stop NIS, delete that .mv.db and run the script).
The old file is kept as nis5_mainnet.mv.db.h2-1.4.200.bak (or .h2.db.h2-1.4.200.bak); delete it after NIS has started.
Docker: run the script inside the new image with the data volume mounted, e.g.
  docker run --rm -v <data dir>:/home/nem/nem --entrypoint /app/migrate-h2.sh <image> /home/nem/nem/nis/data/nis5_mainnet
(add --user <owner uid> if the data files are not owned by the image's nem user)
Alternatively delete the data folder and let NIS resync from scratch.
