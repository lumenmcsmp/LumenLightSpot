package dev.lumenmc.lightspot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** One-time copy of the config from before the rename to LumenLightSpot. No Minecraft types, so it is unit tested. */
public final class ConfigMigration {
	private ConfigMigration() {
	}

	/** Keeps a copy of an unreadable config, so a later save cannot lose it. */
	public static void keepBroken(Path file) {
		try {
			Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			System.err.println("[LumenLightSpot] Could not keep a copy of the broken config: " + e);
		}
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
