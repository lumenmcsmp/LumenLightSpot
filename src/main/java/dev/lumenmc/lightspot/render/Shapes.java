package dev.lumenmc.lightspot.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** Just the shapes the overlay needs: flat quads, boxes and straight lines. */
final class Shapes {
	private static float lineWidth = 1.0f;

	private Shapes() {
	}

	static void lineWidth(float width) {
		lineWidth = width;
	}

	static float red(int rgb) {
		return (rgb >> 16 & 0xFF) / 255.0f;
	}

	static float green(int rgb) {
		return (rgb >> 8 & 0xFF) / 255.0f;
	}

	static float blue(int rgb) {
		return (rgb & 0xFF) / 255.0f;
	}

	/** A horizontal quad. Culling is off, so winding does not matter. */
	static void flat(VertexConsumer b, Matrix4f m, float x0, float y, float z0, float x1, float z1,
			int rgb, float a) {
		float r = red(rgb);
		float g = green(rgb);
		float bl = blue(rgb);
		b.addVertex(m, x0, y, z0).setColor(r, g, bl, a);
		b.addVertex(m, x0, y, z1).setColor(r, g, bl, a);
		b.addVertex(m, x1, y, z1).setColor(r, g, bl, a);
		b.addVertex(m, x1, y, z0).setColor(r, g, bl, a);
	}

	/** A vertical column, four sides, no caps: it reads as a beam and costs 16 vertices. */
	static void column(VertexConsumer b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
			int rgb, float a) {
		float r = red(rgb);
		float g = green(rgb);
		float bl = blue(rgb);
		side(b, m, x0, y0, z0, x1, y1, z0, r, g, bl, a);
		side(b, m, x0, y0, z1, x1, y1, z1, r, g, bl, a);
		side(b, m, x0, y0, z0, x0, y1, z1, r, g, bl, a);
		side(b, m, x1, y0, z0, x1, y1, z1, r, g, bl, a);
	}

	private static void side(VertexConsumer b, Matrix4f m, float x0, float y0, float z0, float x1, float y1,
			float z1, float r, float g, float bl, float a) {
		b.addVertex(m, x0, y0, z0).setColor(r, g, bl, a);
		b.addVertex(m, x1, y0, z1).setColor(r, g, bl, a);
		b.addVertex(m, x1, y1, z1).setColor(r, g, bl, a);
		b.addVertex(m, x0, y1, z0).setColor(r, g, bl, a);
	}

	/**
	 * One segment. Both ends carry the direction as their normal and the width in pixels, which is
	 * how vanilla's line shader thickens it. A zero length segment has no direction and is dropped.
	 */
	static void line(VertexConsumer b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
			int rgb, float a) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float dz = z1 - z0;
		float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

		if (length == 0.0f) {
			return;
		}

		dx /= length;
		dy /= length;
		dz /= length;
		float r = red(rgb);
		float g = green(rgb);
		float bl = blue(rgb);
		b.addVertex(m, x0, y0, z0).setColor(r, g, bl, a).setNormal(dx, dy, dz).setLineWidth(lineWidth);
		b.addVertex(m, x1, y1, z1).setColor(r, g, bl, a).setNormal(dx, dy, dz).setLineWidth(lineWidth);
	}

	/** The outline of a 1x1 block at (x, y, z), for marking a beacon position. */
	static void blockOutline(VertexConsumer b, Matrix4f m, float x, float y, float z, int rgb, float a) {
		float x1 = x + 1;
		float y1 = y + 1;
		float z1 = z + 1;
		line(b, m, x, y, z, x1, y, z, rgb, a);
		line(b, m, x1, y, z, x1, y, z1, rgb, a);
		line(b, m, x1, y, z1, x, y, z1, rgb, a);
		line(b, m, x, y, z1, x, y, z, rgb, a);
		line(b, m, x, y1, z, x1, y1, z, rgb, a);
		line(b, m, x1, y1, z, x1, y1, z1, rgb, a);
		line(b, m, x1, y1, z1, x, y1, z1, rgb, a);
		line(b, m, x, y1, z1, x, y1, z, rgb, a);
		line(b, m, x, y, z, x, y1, z, rgb, a);
		line(b, m, x1, y, z, x1, y1, z, rgb, a);
		line(b, m, x1, y, z1, x1, y1, z1, rgb, a);
		line(b, m, x, y, z1, x, y1, z1, rgb, a);
	}
}
