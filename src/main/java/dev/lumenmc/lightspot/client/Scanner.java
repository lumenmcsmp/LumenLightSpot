package dev.lumenmc.lightspot.client;

import dev.lumenmc.lightspot.LumenLightSpotConfig;
import dev.lumenmc.lightspot.model.Planner;
import dev.lumenmc.lightspot.model.Snapshot;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Looks at the world a few times a second. The blocks are copied on the game thread into a
 * {@link Snapshot}, and the planning runs on one worker thread, so a big cave never stalls a
 * frame. The latest finished plan is what the renderer and the HUD read.
 */
public final class Scanner {
	/** Ticks between scans. */
	private static final int PERIOD = 10;

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "lumenlightspot-planner");
		t.setDaemon(true);
		return t;
	});

	/** What the last scan found, or null when the overlay is off. */
	public record State(Planner.Result plan, Snapshot snapshot, int level, String sourceName, boolean held) {
	}

	private static volatile State state;
	private static volatile boolean busy;
	private static int ticks;

	private Scanner() {
	}

	public static State state() {
		return state;
	}

	/** The block light a held item would give off, or 0 when it is not a light source. */
	public static int emissionOf(ItemStack stack) {
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) {
			return 0;
		}

		return item.getBlock().defaultBlockState().getLightEmission();
	}

	/** Whether the overlay should be drawn this frame. */
	public static boolean active() {
		return state != null;
	}

	public static void tick(Minecraft mc) {
		LumenLightSpotConfig config = LumenLightSpotConfig.get();
		ClientLevel level = mc.level;

		if (mc.player == null || level == null || config.mode == LumenLightSpotConfig.Mode.OFF) {
			state = null;
			return;
		}

		ItemStack main = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
		ItemStack off = mc.player.getItemInHand(InteractionHand.OFF_HAND);
		int emission = emissionOf(main);
		ItemStack source = main;

		if (emission == 0) {
			emission = emissionOf(off);
			source = off;
		}

		boolean held = emission > 0;

		if (!held && config.mode == LumenLightSpotConfig.Mode.HOLDING) {
			state = null;
			return;
		}

		if (!held) {
			emission = config.defaultLevel;
		}

		if (++ticks < PERIOD && state != null) {
			return;
		}

		if (busy) {
			return;
		}

		ticks = 0;
		int[] range = Snapshot.yRange(mc.player.getBlockY(), config.blocksBelow, config.blocksAbove, level.getMinY(),
				level.getMaxY());

		if (range == null) {
			state = null;
			return;
		}

		Snapshot snapshot = capture(level, mc.player.blockPosition(), config, range[0], range[1]);
		int levelOut = emission;
		String name = held ? source.getHoverName().getString() : null;
		int px = mc.player.getBlockX();
		int py = mc.player.getBlockY();
		int pz = mc.player.getBlockZ();
		int inside = config.insideDepth;
		boolean suggest = config.showSuggestions;
		State before = state;
		int[] keep = null;

		if (before != null && before.level() == emission && !before.plan().spots().isEmpty()) {
			Planner.Spot last = before.plan().spots().get(0);
			keep = new int[] {last.x(), last.y(), last.z()};
		}

		int[] keepFinal = keep;
		busy = true;

		WORKER.execute(() -> {
			try {
				Planner.Result plan = Planner.plan(snapshot, suggest ? levelOut : 0, inside, px, py, pz, keepFinal);
				state = new State(plan, snapshot, levelOut, name, held);
			} catch (RuntimeException e) {
				dev.lumenmc.lightspot.LumenLightSpotClient.LOGGER.warn("Planning failed", e);
			} finally {
				busy = false;
			}
		});
	}

	private static Snapshot capture(ClientLevel level, BlockPos center, LumenLightSpotConfig config, int minY, int maxY) {
		int r = config.radius;
		int w = 2 * r + 1;
		int h = maxY - minY + 1;
		Snapshot s = new Snapshot(center.getX() - r, minY, center.getZ() - r, w, h, w);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();

		for (int y = minY; y <= maxY; y++) {
			for (int z = center.getZ() - r; z <= center.getZ() + r; z++) {
				for (int x = center.getX() - r; x <= center.getX() + r; x++) {
					pos.set(x, y, z);
					BlockState state = level.getBlockState(pos);
					int flags = 0;
					boolean open = state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();

					if (open && y > level.getMinY()) {
						below.set(x, y - 1, z);

						if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
							above.set(x, y + 1, z);
							BlockState up = level.getBlockState(above);

							if (up.getCollisionShape(level, above).isEmpty() && up.getFluidState().isEmpty()) {
								flags |= Snapshot.TILE;
							}

							if (state.isAir() || state.canBeReplaced()) {
								flags |= Snapshot.PLACEABLE;
							}
						}
					}

					s.set(x, y, z, state.getLightDampening(), level.getBrightness(LightLayer.BLOCK, pos),
							level.getBrightness(LightLayer.SKY, pos), flags);
				}
			}
		}

		return s;
	}
}
