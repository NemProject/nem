#!/bin/bash
#
# One-shot migration of a NIS database from H2 1.4.200 (used by NIS 0.6.102 and earlier) to H2 2.x.
# H2 2.x cannot open 1.4.200 files, so the database is exported with the old H2 jar and imported with the new one.
#
# Stop NIS first, then pass the database path without the .mv.db or .h2.db extension:
#   ./migrate-h2.sh ~/nem/nis/data/nis5_mainnet
#
# Databases created before NIS 0.6.98 (H2 1.3.x) are <name>.h2.db (PageStore) files, which H2 1.4.200 kept using;
# the script converts those too, and NIS then uses the new <name>.mv.db.
#
# The import goes into a temporary database and the original file is only renamed at the end, to
# <name>.mv.db.h2-1.4.200.bak (or <name>.h2.db.h2-1.4.200.bak), so an interrupted run leaves the original in place
# (a run that stops between the two final renames moves the original back; NIS refuses to start on a lone backup).
# H2 1.4.200 appends to a file even when it only reads it, so the backup is a valid 1.4.200 database but not
# byte-identical; delete it once NIS runs on the new file.

set -euo pipefail

if [ $# -ne 1 ]; then
	echo "usage: $0 <database path without .mv.db or .h2.db>, e.g. ~/nem/nis/data/nis5_mainnet"
	exit 1
fi

db="${1%.mv.db}"
db="${db%.h2.db}"
# H2 refuses relative paths that do not start with ./
case "${db}" in
	/*) ;;
	*) db="${PWD}/${db}" ;;
esac
new_file="${db}.mv.db"
page_file="${db}.h2.db"
tmp_db="${db}.h2-migration-new"
dump_file="${db}.h2-migration.sql.zip"
history_file="${db}.h2-migration-history.sql"

package_dir="$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)"
old_jar="${package_dir}/migration/h2-1.4.200.jar"
new_jar="$(ls "${package_dir}"/libs/h2-2.*.jar 2>/dev/null | head -n 1 || true)"

# H2 1.4.200 writes ',format:1,' into the .mv.db header (H2 2.x writes format:3)
is_h2_1_mv_db() {
	head -c 200 "$1" | grep -qF -e ',format:1,'
}

# a backup means a previous run got as far as renaming the original
for backup in "${new_file}.h2-1.4.200.bak" "${page_file}.h2-1.4.200.bak"; do
	if [ -e "${backup}" ]; then
		original="${backup%.h2-1.4.200.bak}"
		if [ -e "${new_file}" ] && is_h2_1_mv_db "${new_file}"; then
			echo "found ${backup} next to ${new_file}, which is still an H2 1.4.200 database (rolled back?);"
			echo "the backup is stale: move it away and run again"
		elif [ -e "${new_file}" ]; then
			echo "found ${backup}: ${new_file} is already migrated; delete the backup once NIS runs on it"
		elif [ -e "${original}" ]; then
			echo "found both ${backup} and ${original}; move away the one that is not the current database and run again"
		else
			echo "found ${backup} but no ${new_file}: a previous run stopped while renaming files;"
			echo "put the original back with: mv \"${backup}\" \"${original}\" and run again"
		fi
		exit 1
	fi
done

# scratch files of an interrupted run; the original database is untouched until the end
remove_scratch_files() {
	rm -f "${tmp_db}.mv.db" "${tmp_db}.trace.db" "${dump_file}" "${history_file}"
}
remove_scratch_files

if [ -e "${new_file}" ] && [ -e "${page_file}" ]; then
	echo "found both ${new_file} and ${page_file}:"
	if is_h2_1_mv_db "${new_file}"; then
		echo "NIS 0.6.102 (H2 1.4.200) uses ${new_file}, so ${page_file} is stale; move it away and run again"
	else
		echo "${new_file} was written by H2 2.x (e.g. an empty file created by opening the database with H2 2.x before converting it);"
		echo "if NIS has not run on it, move it away and run again to convert ${page_file}"
	fi
	exit 1
fi

if [ -f "${page_file}" ]; then
	db_file="${page_file}"
	format_marker='-- H2 0.5/B --'
else
	db_file="${new_file}"
	format_marker=',format:1,'
fi
backup_file="${db_file}.h2-1.4.200.bak"

if [ ! -f "${db_file}" ]; then
	echo "database file ${new_file} (or ${page_file}) does not exist"
	exit 1
fi

# the script renames and creates files next to the link, which would move the database onto the link's volume
if [ -L "${db_file}" ]; then
	echo "${db_file} is a symbolic link; pass the path of the file it points to without the extension, or link the directory instead"
	exit 1
fi

# the new database is created by the user running this script, so another user (e.g. root via sudo) would leave NIS unable to open it
if [ ! -O "${db_file}" ]; then
	echo "${db_file} is owned by another user; run this script as the user that runs NIS, e.g. sudo -u <owner> $0 ${db}"
	echo "(with Docker, add --user <owner uid> and mount the data outside /home/nem, e.g. -v <data dir>:/data)"
	exit 1
fi

if ! head -c 200 "${db_file}" | grep -qF -e "${format_marker}"; then
	echo "${db_file} is not a database written by NIS 0.6.102 or earlier (already migrated?)"
	exit 1
fi

if [ ! -f "${old_jar}" ] || [ -z "${new_jar}" ]; then
	echo "could not find ${old_jar} and libs/h2-2.*.jar; run this script from the NIS package directory"
	exit 1
fi

# prints the chain height of database $2 using H2 jar $1 (the H2 shell prints a header line, the value, then a row count)
query_height() {
	local height
	height="$(java -cp "$1" org.h2.tools.Shell -url "jdbc:h2:$2" -sql "SELECT MAX(height) FROM blocks" | sed -n 2p)" || return 1
	if ! [[ "${height}" =~ ^[0-9]+$ ]]; then
		echo " [!] could not read the chain height: ${height}" >&2
		return 1
	fi
	echo "${height}"
}

# put the original back if the run stops after renaming it but before the new database is in place
restore_original() {
	if [ -e "${backup_file}" ] && [ ! -e "${new_file}" ]; then
		mv "${backup_file}" "${db_file}"
		echo " [!] stopped before the new database was in place; ${db_file} is unchanged" >&2
	fi
}

trap 'restore_original; remove_scratch_files' EXIT

echo " [+] reading chain height with H2 1.4.200"
old_height="$(query_height "${old_jar}" "${db}")"
echo "     height ${old_height}"

echo " [+] exporting to ${dump_file}"
java -cp "${old_jar}" org.h2.tools.Script -url "jdbc:h2:${db}" -script "${dump_file}" -options compression zip

echo " [+] importing with $(basename "${new_jar}")"
java -cp "${new_jar}" org.h2.tools.RunScript -url "jdbc:h2:${tmp_db}" -script "${dump_file}" -options compression zip FROM_1X

# Flyway 3 wrote schema_version with a version_rank column and a primary key on version; Flyway 4+ cannot insert
# into that table, so convert it to the current format and store the checksums current Flyway computes for the
# shipped migrations
echo " [+] upgrading the Flyway schema history table"
cat >"${history_file}" <<'EOF'
DROP INDEX "PUBLIC"."schema_version_vr_idx";
ALTER TABLE "schema_version" DROP COLUMN "version_rank";
ALTER TABLE "schema_version" DROP CONSTRAINT "schema_version_pk";
ALTER TABLE "schema_version" ADD CONSTRAINT "schema_version_pk" PRIMARY KEY ("installed_rank");
ALTER TABLE "schema_version" ALTER COLUMN "version" SET NULL;
UPDATE "schema_version" SET "checksum" = CASE "version"
	WHEN '1.0.0' THEN 1398293077
	WHEN '1.0.1' THEN -1083108641
	WHEN '1.0.2' THEN 1259780587
	WHEN '1.0.3' THEN 2121746869
	WHEN '1.0.4' THEN -1534127850
	WHEN '1.0.5' THEN -378188078
	WHEN '1.0.6' THEN -1095467556
	WHEN '1.0.7' THEN -1269544226
	ELSE "checksum" END;
EOF
java -cp "${new_jar}" org.h2.tools.RunScript -url "jdbc:h2:${tmp_db}" -script "${history_file}"

new_height="$(query_height "${new_jar}" "${tmp_db}")"
if [ "${new_height}" != "${old_height}" ]; then
	echo " [!] height after import (${new_height}) does not match height before (${old_height}); ${db_file} is unchanged"
	exit 1
fi

mv "${db_file}" "${backup_file}"
mv "${tmp_db}.mv.db" "${new_file}"
echo " [+] done, height ${new_height}; start NIS, and once it has started delete ${backup_file}"
