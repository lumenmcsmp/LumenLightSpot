package dev.lumenmc.lightspot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigMigrationTest {
	@Test
	void copiesOldConfigOnceAndKeepsIt(@TempDir Path dir) throws Exception {
		Path old = dir.resolve("lightspot.json");
		Path next = dir.resolve("lumenlightspot.json");
		Files.writeString(old, "{\"radius\":20}");

		assertTrue(ConfigMigration.migrate(old, next));
		assertEquals("{\"radius\":20}", Files.readString(next));
		assertTrue(Files.exists(old));

		Files.writeString(next, "{\"radius\":5}");
		assertFalse(ConfigMigration.migrate(old, next));
		assertEquals("{\"radius\":5}", Files.readString(next));
	}

	@Test
	void doesNothingWithoutOldFile(@TempDir Path dir) throws Exception {
		assertFalse(ConfigMigration.migrate(dir.resolve("lightspot.json"), dir.resolve("lumenlightspot.json")));
		assertFalse(Files.exists(dir.resolve("lumenlightspot.json")));
	}
}
