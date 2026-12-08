package dev.lumenmc.lightspot.client.gui;

import dev.lumenmc.lightspot.LumenLightSpotConfig;
import dev.lumenmc.ui.config.ConfigBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The one settings screen, from Mod Menu or from its key. Built with LumenUI's ConfigBuilder. */
public final class SettingsScreen {
	private SettingsScreen() {
	}

	public static void open() {
		Minecraft mc = Minecraft.getInstance();
		mc.setScreenAndShow(create(mc.gui.screen()));
	}

	public static Screen create(Screen parent) {
		LumenLightSpotConfig c = LumenLightSpotConfig.get();
		return ConfigBuilder.create(Component.translatable("lumenlightspot.title"))
				.onSave(c::save)
				.choice(Component.translatable("lumenlightspot.settings.mode"), List.of(LumenLightSpotConfig.Mode.values()),
						() -> c.mode, v -> c.mode = v, LumenLightSpotConfig.Mode.HOLDING,
						m -> Component.translatable("lumenlightspot.mode." + m.name().toLowerCase(Locale.ROOT)))
				.toggle(Component.translatable("lumenlightspot.settings.suggestions"), () -> c.showSuggestions,
						v -> c.showSuggestions = v, true)
				.toggle(Component.translatable("lumenlightspot.settings.dark"), () -> c.showDarkTiles,
						v -> c.showDarkTiles = v, true)
				.toggle(Component.translatable("lumenlightspot.settings.grid"), () -> c.showGrid, v -> c.showGrid = v, true)
				.toggle(Component.translatable("lumenlightspot.settings.hud"), () -> c.showHud, v -> c.showHud = v, true)
				.toggle(Component.translatable("lumenlightspot.settings.see_through"), () -> c.seeThrough,
						v -> c.seeThrough = v, false)
				.integer(Component.translatable("lumenlightspot.settings.radius"), () -> c.radius, v -> c.radius = v, 12, 4, 32)
				.integer(Component.translatable("lumenlightspot.settings.grid_radius"), () -> c.gridRadius, v -> c.gridRadius = v, 8, 2, 32)
				.integer(Component.translatable("lumenlightspot.settings.inside"), () -> c.insideDepth,
						v -> c.insideDepth = v, 4, 0, 12)
				.integer(Component.translatable("lumenlightspot.settings.default_level"), () -> c.defaultLevel,
						v -> c.defaultLevel = v, 14, 1, 15)
				.integer(Component.translatable("lumenlightspot.settings.day_sky"), () -> c.daySkyLight,
						v -> c.daySkyLight = v, 8, 1, 15)
				.build(parent);
	}
}
