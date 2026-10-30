package org.nem.specific.deploy.appconfig;

import java.io.*;
import java.nio.file.*;
import java.util.Comparator;
import java.util.stream.Stream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.StringContains;
import org.junit.*;
import org.nem.core.test.ExceptionAssert;

public class NisAppConfigTest {
	private Path directory;

	@Before
	public void createDirectory() throws IOException {
		this.directory = Files.createTempDirectory("nis-db");
	}

	@After
	public void deleteDirectory() throws IOException {
		try (Stream<Path> paths = Files.walk(this.directory)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void checkDatabaseIsConvertedFailsWhenOnlyH2DbFileExists() throws IOException {
		// Arrange: a database created before NIS 0.6.98 that was not converted
		this.createFile("nis5_mainnet.h2.db");

		// Act + Assert:
		ExceptionAssert.assertThrows(v -> NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl()), IllegalStateException.class,
				ex -> MatcherAssert.assertThat(ex.getMessage(), StringContains.containsString("migrate-h2.sh")));
	}

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenMvDbFileExists() throws IOException {
		// Arrange:
		this.createFile("nis5_mainnet.mv.db");

		// Act + Assert: no exception
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenH2DbFileExistsNextToMvDbFile() throws IOException {
		// Arrange: migrate-h2.sh keeps the original as a .bak, so both files only exist if an operator restored or copied one
		this.createFile("nis5_mainnet.h2.db");
		this.createFile("nis5_mainnet.mv.db");

		// Act + Assert: no exception, NIS opens the .mv.db as before
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	@Test
	public void checkDatabaseIsConvertedSucceedsWhenNoDatabaseExists() {
		// Act + Assert: no exception, a new node creates the database
		NisAppConfig.checkDatabaseIsConverted(this.jdbcUrl());
	}

	private void createFile(final String name) throws IOException {
		Files.createFile(this.directory.resolve(name));
	}

	private String jdbcUrl() {
		return String.format("jdbc:h2:%s/nis5_mainnet;DB_CLOSE_DELAY=-1", this.directory);
	}
}
