package dev.lumenmc.lightspot.client;

import dev.lumenmc.lightspot.LumenLightSpotConfig;
import dev.lumenmc.lightspot.model.Planner;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LightLayer;

/** A few lines of text: what you hold, the light you stand in, and where the next light goes. */
public final class Hud {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFFAAAAAA;
	private static final int GREEN = 0xFF5BE37D;
	private static final int RED = 0xFFFF6B5E;

	private Hud() {
	}

	public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LumenLightSpotConfig config = LumenLightSpotConfig.get();
		Scanner.State state = Scanner.state();

		if (!config.showHud || state == null || mc.player == null || mc.level == null || mc.gui.hud.isHidden()
				|| mc.gui.screen() != null) {
			return;
		}

		BlockPos feet = mc.player.blockPosition();
		int block = mc.level.getBrightness(LightLayer.BLOCK, feet);
		int sky = mc.level.getBrightness(LightLayer.SKY, feet);
		Planner.Result plan = state.plan();
		int y = 4;

		y = line(graphics, mc, state.held()
				? Component.translatable("lumenlightspot.hud.holding", state.sourceName(), state.level())
				: Component.translatable("lumenlightspot.hud.planning", state.level()), y, WHITE);
		y = line(graphics, mc, Component.translatable("lumenlightspot.hud.light", block, sky), y, block == 0 ? RED : GREY);

		if (plan.dark() == 0) {
			line(graphics, mc, Component.translatable("lumenlightspot.hud.all_safe", plan.tiles()), y, GREEN);
			return;
		}

		y = line(graphics, mc, Component.translatable("lumenlightspot.hud.dark", plan.dark(), plan.tiles()), y, GREY);

		if (!config.showSuggestions) {
			return;
		}

		if (plan.spots().isEmpty()) {
			line(graphics, mc, Component.translatable("lumenlightspot.hud.no_spot"), y, GREY);
			return;
		}

		int rank = 1;

		for (Planner.Spot spot : plan.spots()) {
			double dist = Math.sqrt(mc.player.distanceToSqr(spot.x() + 0.5, spot.y() + 0.5, spot.z() + 0.5));
			y = line(graphics, mc, Component.translatable("lumenlightspot.hud.spot", rank++, spot.x(), spot.y(), spot.z(),
					(int) Math.round(dist), spot.gain()), y, rank == 2 ? GREEN : GREY);
		}
	}

	private static int line(GuiGraphicsExtractor graphics, Minecraft mc, Component text, int y, int color) {
		graphics.text(mc.font, text, 4, y, color, true);
		return y + 10;
	}
}
