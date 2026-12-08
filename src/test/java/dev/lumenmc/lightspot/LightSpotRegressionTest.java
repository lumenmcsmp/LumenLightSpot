package dev.lumenmc.lightspot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.lumenmc.lightspot.model.Snapshot;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LightSpotRegressionTest {
	@Test
	void aboveBuildLimitOrInTheVoidThereIsNothingToScan() {
		assertNull(Snapshot.yRange(400, 5, 3, -64, 319));
		assertNull(Snapshot.yRange(-100, 5, 3, -64, 319));
		assertArrayEquals(new int[] {59, 67}, Snapshot.yRange(64, 5, 3, -64, 319));
		assertArrayEquals(new int[] {319, 319}, Snapshot.yRange(324, 5, 3, -64, 319));
	}

	@Test
	void brokenConfigIsNotOverwritten(@TempDir Path dir) throws Exception {
		Path file = Files.writeString(dir.resolve("lumenlightspot.json"), "{\"radius\": 8,,");
		assertEquals(12, LumenLightSpotConfig.load(file).radius);
		assertEquals("{\"radius\": 8,,", Files.readString(file));
		assertEquals("{\"radius\": 8,,", Files.readString(dir.resolve("lumenlightspot.json.broken")));
	}

	@Test
	void notANumberDoesNotCrash(@TempDir Path dir) throws Exception {
		Path file = Files.writeString(dir.resolve("lumenlightspot.json"), "{\"lineWidth\": NaN}");
		assertEquals(2.0f, LumenLightSpotConfig.load(file).lineWidth);
	}
}
