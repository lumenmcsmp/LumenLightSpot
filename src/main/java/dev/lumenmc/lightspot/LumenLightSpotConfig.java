package dev.lumenmc.lightspot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** All settings, in {@code config/lumenlightspot.json}. */
public final class LumenLightSpotConfig {
	/** When the overlay shows. */
	public enum Mode {
		/** Only while a light source is in either hand. */
		HOLDING,
		/** Always, planning for {@link LumenLightSpotConfig#defaultLevel} when nothing is held. */
		ALWAYS,
		OFF
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lumenlightspot.json");
	private static LumenLightSpotConfig instance;

	public Mode mode = Mode.HOLDING;

	/** How far from you, in blocks, tiles are looked at. */
	public int radius = 12;
	public int blocksBelow = 5;
	public int blocksAbove = 3;

	/** Light level assumed when nothing is held and the mode is ALWAYS. A torch is 14. */
	public int defaultLevel = 14;
	/** How many tiles past the first dark tile the suggested light goes. */
	public int insideDepth = 4;

	public boolean showSuggestions = true;
	/** Colour the lit tiles too (yellow 1-3, green 4 and up), like a light level overlay. */
	public boolean showGrid = true;
	public boolean showDarkTiles = true;
	public boolean showHud = true;
	public boolean seeThrough = false;

	/** Tiles with block light 0 and at least this much sky light only spawn mobs at night. */
	public int daySkyLight = 8;

	public float tileOpacity = 0.35f;
	public float lineWidth = 2.0f;
	/** How far from you, in blocks, the floor grid is drawn. */
	public int gridRadius = 8;

	public String lowColor = "#FFE14A";
	public String darkColor = "#FF3B30";
	public String nightColor = "#FF8A1F";
	public String safeColor = "#34C759";
	public String spotColor = "#4AE3FF";
	public String coveredColor = "#34C759";

	public static LumenLightSpotConfig get() {
		if (instance == null) {
			instance = load();
		}

		return instance;
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LumenLightSpotClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}

	private static LumenLightSpotConfig load() {
		LumenLightSpotConfig config = new LumenLightSpotConfig();

		try {
			// Renamed from LightSpot: copy the old config once, the old file stays.
			if (ConfigMigration.migrate(FILE.resolveSibling("lightspot.json"), FILE)) {
				LumenLightSpotClient.LOGGER.info("Copied lightspot.json to {}", FILE.getFileName());
			}
		} catch (IOException e) {
			LumenLightSpotClient.LOGGER.warn("Could not migrate the old config", e);
		}

		if (Files.isRegularFile(FILE)) {
			try {
				LumenLightSpotConfig read = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), LumenLightSpotConfig.class);

				if (read != null) {
					config = read;
				}
			} catch (IOException | RuntimeException e) {
				LumenLightSpotClient.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}

		config.sanitise();
		config.save();
		return config;
	}

	/** Keeps a hand edited file from crashing the scanner. */
	private void sanitise() {
		if (mode == null) {
			mode = Mode.HOLDING;
		}

		radius = Math.clamp(radius, 4, 32);
		blocksBelow = Math.clamp(blocksBelow, 1, 16);
		blocksAbove = Math.clamp(blocksAbove, 1, 16);
		defaultLevel = Math.clamp(defaultLevel, 1, 15);
		insideDepth = Math.clamp(insideDepth, 0, 12);
		daySkyLight = Math.clamp(daySkyLight, 1, 15);
		tileOpacity = Math.clamp(tileOpacity, 0.05f, 1.0f);
		lineWidth = Math.clamp(lineWidth, 0.5f, 8.0f);
		gridRadius = Math.clamp(gridRadius, 2, 32);
	}

	public void cycleMode() {
		mode = switch (mode) {
			case HOLDING -> Mode.ALWAYS;
			case ALWAYS -> Mode.OFF;
			case OFF -> Mode.HOLDING;
		};
	}

	/** {@code "#RRGGBB"} to a packed int, white when it does not parse. */
	public static int parseColor(String text) {
		try {
			return Integer.parseInt(text.startsWith("#") ? text.substring(1) : text, 16) & 0xFFFFFF;
		} catch (RuntimeException e) {
			return 0xFFFFFF;
		}
	}
}
