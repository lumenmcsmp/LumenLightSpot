package dev.lumenmc.lightspot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** One-time copy of the config from before the rename to LumenLightSpot. No Minecraft types, so it is unit tested. */
public final class ConfigMigration {
	private ConfigMigration() {
	}

	/** Copies {@code oldFile} to {@code newFile} when only the old one exists. The old file is kept. */
	public static boolean migrate(Path oldFile, Path newFile) throws IOException {
		if (!Files.isRegularFile(oldFile) || Files.exists(newFile)) {
			return false;
		}

		Files.createDirectories(newFile.getParent());
		Files.copy(oldFile, newFile);
		return true;
	}
}
