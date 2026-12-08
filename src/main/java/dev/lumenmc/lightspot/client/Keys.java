package dev.lumenmc.lightspot.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lumenmc.lightspot.LumenLightSpotClient;
import dev.lumenmc.lightspot.LumenLightSpotConfig;
import dev.lumenmc.lightspot.client.gui.SettingsScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class Keys {
	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LumenLightSpotClient.MOD_ID, "main"));

	private static final KeyMapping CYCLE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.lumenlightspot.cycle", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));
	private static final KeyMapping SETTINGS = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.lumenlightspot.settings", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(),
					CATEGORY));

	private Keys() {
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(Keys::tick);
	}

	private static void tick(Minecraft mc) {
		LumenLightSpotConfig config = LumenLightSpotConfig.get();

		while (CYCLE.consumeClick()) {
			config.cycleMode();
			config.save();

			if (mc.player != null) {
				mc.player.sendOverlayMessage(Component.translatable("lumenlightspot.mode_changed", Component.translatable("lumenlightspot.mode." + config.mode.name().toLowerCase(java.util.Locale.ROOT))));
			}
		}

		while (SETTINGS.consumeClick()) {
			SettingsScreen.open();
		}
	}
}
