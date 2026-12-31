package org.nem.specific.deploy.appconfig;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Comparator;
import java.util.stream.Stream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.StringContains;
import org.junit.jupiter.api.*;
import org.nem.core.test.ExceptionAssert;

public class NisAppConfigTest {
	// the start of .mv.db files written by H2 1.4.200 and H2 2.x
	private static final String H2_V1_HEADER = "H:2,block:7,blockSize:1000,chunk:9,created:18a2bd65dcf,format:1,version:9,fletcher:bcc3dc18";
	private static final String H2_V2_HEADER = "H:2,block:7,blockSize:1000,chunk:9,clean:1,created:1a2bd65dcf8,format:3,version:9,fletcher:bcc3dc18";

	private Path directory;

	@BeforeEach
	public void createDirectory() throws IOException {
		// in the home directory, so that a jdbc url starting with ~ can point to it
		this.directory = Files.createTempDirectory(Paths.get(System.getProperty("user.home")), "nis-db");
	}

	@AfterEach
	public void deleteDirectory() throws IOException {
		try (Stream<Path> paths = Files.walk(this.directory)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	// region fails

	@Test
	public void checkDatabaseIsConvertedFailsWhenOnlyH2DbFileExists() throws IOException {
		// Arrange: a database created before NIS 0.6.98 that was not converted
		this.createFile("nis5_mainnet.h2.db");

		// Act + Assert:
		assertCheckFails(this.jdbcUrl(), "nis5_mainnet.h2.db");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenOnlyMvDbBackupExists() throws IOException {
		// Arrange: migrate-h2.sh stopped between renaming the original and moving the new database in place
		this.createFile("nis5_mainnet.mv.db.h2-1.4.200.bak");

		// Act + Assert:
		assertCheckFails(this.jdbcUrl(), "nis5_mainnet.mv.db.h2-1.4.200.bak");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenOnlyH2DbBackupExists() throws IOException {
		// Arrange:
		this.createFile("nis5_mainnet.h2.db.h2-1.4.200.bak");

		// Act + Assert:
		assertCheckFails(this.jdbcUrl(), "nis5_mainnet.h2.db.h2-1.4.200.bak");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenH2DbFileExistsNextToMvDbFile() throws IOException {
		// Arrange: e.g. an H2 2.x tool opened the path of an unconverted .h2.db and created an empty .mv.db
		this.createFile("nis5_mainnet.h2.db");
		this.createFile("nis5_mainnet.mv.db", H2_V2_HEADER);

		// Act + Assert:
		assertCheckFails(this.jdbcUrl(), "nis5_mainnet.h2.db");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenMvDbFileWasWrittenByH2Version1() throws IOException {
		// Arrange: the database of NIS 0.6.102, which was not converted
		this.createFile("nis5_mainnet.mv.db", H2_V1_HEADER);

		// Act + Assert:
		assertCheckFails(this.jdbcUrl(), "nis5_mainnet.mv.db");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenMvDbFileWasWrittenByH2Version1NextToBackup() throws IOException {
		// Arrange: a rollback that copied the backup back but kept it
		this.createFile("nis5_mainnet.mv.db", H2_V1_HEADER);
		this.createFile("nis5_mainnet.mv.db.h2-1.4.200.bak", H2_V1_HEADER);

		// Act + Assert:
		assertCheckFails(this.jdbcUrl(), "nis5_mainnet.mv.db");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenUrlHasFilePrefix() throws IOException {
		// Arrange:
		this.createFile("nis5_mainnet.h2.db");

		// Act + Assert:
		assertCheckFails(String.format("jdbc:h2:file:%s/nis5_mainnet", this.directory), "nis5_mainnet.h2.db");
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenUrlStartsWithHomeDirectory() throws IOException {
		// Arrange: H2 replaces a leading ~ with the home directory, e.g. for nem.folder = ~/nem
		this.createFile("nis5_mainnet.h2.db");

		// Act + Assert:
		assertCheckFails(String.format("jdbc:h2:~/%s/nis5_mainnet;DB_CLOSE_DELAY=-1", this.directory.getFileName()), "nis5_mainnet.h2.db");
	}

	private static void assertCheckFails(final String jdbcUrl, final String file) {
		ExceptionAssert.assertThrows(v -> NisAppConfig.checkDatabaseIsConverted(jdbcUrl), IllegalStateException.class, ex -> {
			MatcherAssert.assertThat(ex.getMessage(), StringContains.containsString(file));
			MatcherAssert.assertThat(ex.getMessage(), StringContains.containsString("migrate-h2.sh"));
		});
	}

	// endregion

	// region succeeds

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenMvDbFileExists() throws IOException {
		// Arrange:
		this.createFile("nis5_mainnet.mv.db", H2_V2_HEADER);

		// Act + Assert: no exception
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenMvDbFileExistsNextToBackup() throws IOException {
		// Arrange: a finished migration, before the operator deleted the backup
		this.createFile("nis5_mainnet.mv.db", H2_V2_HEADER);
		this.createFile("nis5_mainnet.mv.db.h2-1.4.200.bak", H2_V1_HEADER);

		// Act + Assert: no exception
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenMvDbFileIsEmpty() throws IOException {
		// Arrange: H2 2.x writes the header when it creates the file
		this.createFile("nis5_mainnet.mv.db");

		// Act + Assert: no exception
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenNoDatabaseExists() {
		// Act + Assert: no exception, a new node creates the database
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	// endregion

	private void createFile(final String name) throws IOException {
		Files.createFile(this.directory.resolve(name));
	}

	private void createFile(final String name, final String content) throws IOException {
		Files.writeString(this.directory.resolve(name), content, StandardCharsets.ISO_8859_1);
	}

	private String jdbcUrl() {
		return String.format("jdbc:h2:%s/nis5_mainnet;DB_CLOSE_DELAY=-1", this.directory);
	}
}
