package dev.lumenmc.lightspot.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.lumenmc.lightspot.LumenLightSpotConfig;
import dev.lumenmc.lightspot.client.Scanner;
import dev.lumenmc.lightspot.model.Planner;
import dev.lumenmc.lightspot.model.Snapshot;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws the result of the last scan: a tint on every floor tile by its light level (red 0, yellow
 * 1 to 3, green 4 and up), and a beam and an outline on the suggested spot. It only reads the finished plan, so the cost
 * of a frame is the number of tiles in the box and nothing else. Vertices are written relative to
 * the camera so far from the origin the float coordinates stay precise.
 *
 * <p>There are two ways to get the shapes on screen. The normal one hands them to the game's own
 * submit queue with vanilla render types ({@link #collect}), which is what shader packs (Iris)
 * understand and shade, so the overlay shows with shaders on. The other ({@link #renderSeeThrough})
 * draws straight into the frame with its own pipelines, which is the only way to draw through
 * walls, and is only used for that and only when no shader pack is running.
 */
public final class OverlayRenderer {
	private static final float FLOOR_LIFT = 0.02f;

	private static boolean irisChecked;
	private static java.lang.reflect.Method irisInUse;
	private static Object irisApi;

	private OverlayRenderer() {
	}

	/** What one frame needs, worked out once and shared by every shape. */
	private record Frame(LumenLightSpotConfig config, Snapshot snap, Planner.Result plan, boolean[] covered, Vec3 camera) {
	}

	private static Frame frame() {
		Scanner.State state = Scanner.state();
		Minecraft mc = Minecraft.getInstance();

		if (state == null || mc.player == null) {
			return null;
		}

		Snapshot snap = state.snapshot();
		Planner.Result plan = state.plan();
		boolean[] covered = new boolean[snap.size()];

		for (Planner.Spot spot : plan.spots()) {
			for (int i : spot.covered()) {
				covered[i] = true;
			}
		}

		return new Frame(LumenLightSpotConfig.get(), snap, plan, covered, mc.gameRenderer.mainCamera().position());
	}

	/** Whether a shader pack is running. Iris is optional, so it is asked by name. */
	public static boolean shadersActive() {
		if (!irisChecked) {
			irisChecked = true;

			if (FabricLoader.getInstance().isModLoaded("iris")) {
				try {
					Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
					irisApi = api.getMethod("getInstance").invoke(null);
					irisInUse = api.getMethod("isShaderPackInUse");
				} catch (ReflectiveOperationException | RuntimeException e) {
					irisApi = null;
					irisInUse = null;
				}
			}
		}

		if (irisInUse == null) {
			return false;
		}

		try {
			return (boolean) irisInUse.invoke(irisApi);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	/** Draw through walls with our own pipelines: only when asked for and no shader pack is running. */
	private static boolean legacy(LumenLightSpotConfig config) {
		return config.seeThrough && !shadersActive();
	}

	/** The normal path: vanilla render types through the submit queue, so shaders handle them. */
	public static void collect(LevelRenderContext context) {
		Frame f = frame();
		PoseStack stack = context.poseStack();

		if (f == null || stack == null || legacy(f.config())) {
			return;
		}

		var submit = context.submitNodeCollector();
		var config = f.config();

		if (config.showDarkTiles || config.showGrid) {
			submit.submitCustomGeometry(stack, RenderTypes.debugQuads(),
					(pose, buffer) -> tiles(buffer, pose.pose(), f));
		}

		if (config.showSuggestions && !f.plan().spots().isEmpty()) {
			submit.submitCustomGeometry(stack, RenderTypes.debugQuads(),
					(pose, buffer) -> beams(buffer, pose.pose(), f));
			submit.submitCustomGeometry(stack, RenderTypes.linesTranslucent(),
					(pose, buffer) -> outlines(buffer, pose.pose(), f));
		}
	}

	/** The see-through path, called at the very end of the level pass. */
	public static void renderSeeThrough(LevelRenderContext context) {
		Frame f = frame();
		PoseStack stack = context.poseStack();

		if (f == null || stack == null || !legacy(f.config())) {
			return;
		}

		Matrix4f matrix = stack.last().pose();
		var config = f.config();

		if (config.showDarkTiles || config.showGrid) {
			BufferBuilder quads = Pipelines.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
			finish(quads, tiles(quads, matrix, f), Pipelines.FACES_SEE_THROUGH);
		}

		if (config.showSuggestions && !f.plan().spots().isEmpty()) {
			BufferBuilder quads = Pipelines.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
			finish(quads, beams(quads, matrix, f), Pipelines.FACES_SEE_THROUGH);
			BufferBuilder lines = Pipelines.begin(PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
			finish(lines, outlines(lines, matrix, f), Pipelines.LINES_SEE_THROUGH);
		}
	}

	private static boolean tiles(VertexConsumer b, Matrix4f m, Frame f) {
		LumenLightSpotConfig config = f.config();
		Snapshot snap = f.snap();
		int dark = LumenLightSpotConfig.parseColor(config.darkColor);
		int night = LumenLightSpotConfig.parseColor(config.nightColor);
		int safe = LumenLightSpotConfig.parseColor(config.safeColor);
		int low = LumenLightSpotConfig.parseColor(config.lowColor);
		float reach = config.gridRadius + 0.5f;
		int fixed = LumenLightSpotConfig.parseColor(config.coveredColor);
		Vec3 camera = f.camera();
		boolean any = false;

		for (int i = 0; i < snap.size(); i++) {
			if (!snap.isTile(i)) {
				continue;
			}

			int color;
			float alpha = config.tileOpacity;

			if (snap.blockLight(i) > 0) {
				double dx = snap.x(i) + 0.5 - camera.x;
				double dz = snap.z(i) + 0.5 - camera.z;

				if (!config.showGrid || dx * dx + dz * dz > reach * reach) {
					continue;
				}

				color = snap.blockLight(i) < 4 ? low : safe;
				alpha *= 0.7f;
			} else if (f.covered()[i]) {
				color = fixed;
				alpha *= 0.8f;
			} else if (!config.showDarkTiles) {
				continue;
			} else {
				color = snap.skyLight(i) >= config.daySkyLight ? night : dark;
			}

			float x = (float) (snap.x(i) - camera.x);
			float y = (float) (snap.y(i) - camera.y) + FLOOR_LIFT;
			float z = (float) (snap.z(i) - camera.z);
			Shapes.flat(b, m, x + 0.05f, y, z + 0.05f, x + 0.95f, z + 0.95f, color, alpha);
			any = true;
		}

		return any;
	}

	private static boolean beams(VertexConsumer b, Matrix4f m, Frame f) {
		int color = LumenLightSpotConfig.parseColor(f.config().spotColor);
		Vec3 camera = f.camera();
		int rank = 0;

		for (Planner.Spot spot : f.plan().spots()) {
			float x = (float) (spot.x() - camera.x);
			float y = (float) (spot.y() - camera.y);
			float z = (float) (spot.z() - camera.z);
			float alpha = rank++ == 0 ? 0.6f : 0.35f;
			Shapes.column(b, m, x + 0.35f, y, z + 0.35f, x + 0.65f, y + 2.5f, z + 0.65f, color, alpha);
		}

		return true;
	}

	private static boolean outlines(VertexConsumer b, Matrix4f m, Frame f) {
		Shapes.lineWidth(f.config().lineWidth);
		int color = LumenLightSpotConfig.parseColor(f.config().spotColor);
		Vec3 camera = f.camera();
		int rank = 0;

		for (Planner.Spot spot : f.plan().spots()) {
			float x = (float) (spot.x() - camera.x);
			float y = (float) (spot.y() - camera.y);
			float z = (float) (spot.z() - camera.z);
			Shapes.blockOutline(b, m, x, y, z, color, rank++ == 0 ? 1.0f : 0.6f);
		}

		return true;
	}

	private static void finish(BufferBuilder buffer, boolean any, RenderPipeline pipeline) {
		MeshData mesh = buffer.build();

		if (mesh == null) {
			return;
		}

		if (any) {
			Pipelines.draw(pipeline, mesh);
		} else {
			mesh.close();
		}
	}
}
