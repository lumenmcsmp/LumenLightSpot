package dev.lumenmc.lightspot.model;

/**
 * A copy of the blocks around the player, as plain arrays. It holds no Minecraft types, so the
 * planner can run on another thread and be tested without a game.
 */
public final class Snapshot {
	public static final byte TILE = 1;
	public static final byte PLACEABLE = 2;
	/** Light dampening at or above this stops light completely. */
	public static final int OPAQUE = 15;

	private final int ox;
	private final int oy;
	private final int oz;
	private final int w;
	private final int h;
	private final int d;
	private final byte[] dampen;
	private final byte[] blockLight;
	private final byte[] skyLight;
	private final byte[] flags;

	public Snapshot(int ox, int oy, int oz, int w, int h, int d) {
		this.ox = ox;
		this.oy = oy;
		this.oz = oz;
		this.w = w;
		this.h = h;
		this.d = d;
		int n = w * h * d;
		this.dampen = new byte[n];
		this.blockLight = new byte[n];
		this.skyLight = new byte[n];
		this.flags = new byte[n];
	}

	/**
	 * The levels to scan around {@code centerY}, as {min, max} inclusive, clamped to the world.
	 * Null when the whole box is outside it (flying above the build limit, or in the void).
	 */
	public static int[] yRange(int centerY, int below, int above, int worldMin, int worldMax) {
		int min = Math.max(worldMin, centerY - below);
		int max = Math.min(worldMax, centerY + above);
		return max < min ? null : new int[] {min, max};
	}

	public int size() {
		return w * h * d;
	}

	public int originX() {
		return ox;
	}

	public int originY() {
		return oy;
	}

	public int originZ() {
		return oz;
	}

	public boolean contains(int x, int y, int z) {
		int lx = x - ox;
		int ly = y - oy;
		int lz = z - oz;
		return lx >= 0 && lx < w && ly >= 0 && ly < h && lz >= 0 && lz < d;
	}

	/** Index of a world position, which must be inside. */
	public int index(int x, int y, int z) {
		return ((y - oy) * d + (z - oz)) * w + (x - ox);
	}

	public int x(int index) {
		return index % w + ox;
	}

	public int z(int index) {
		return (index / w) % d + oz;
	}

	public int y(int index) {
		return index / (w * d) + oy;
	}

	public void set(int x, int y, int z, int dampening, int block, int sky, int flag) {
		int i = index(x, y, z);
		dampen[i] = (byte) dampening;
		blockLight[i] = (byte) block;
		skyLight[i] = (byte) sky;
		flags[i] = (byte) flag;
	}

	public int dampen(int i) {
		return dampen[i];
	}

	public int blockLight(int i) {
		return blockLight[i];
	}

	public int skyLight(int i) {
		return skyLight[i];
	}

	/** A tile is a spot a mob could spawn on: solid floor, two blocks of room. */
	public boolean isTile(int i) {
		return (flags[i] & TILE) != 0;
	}

	/** A light source can be put here. */
	public boolean isPlaceable(int i) {
		return (flags[i] & PLACEABLE) != 0;
	}

	/** A tile that no light reaches. */
	public boolean isDark(int i) {
		return isTile(i) && blockLight[i] == 0;
	}

	int neighbour(int i, int dir) {
		int lx = i % w;
		int lz = (i / w) % d;
		int ly = i / (w * d);

		switch (dir) {
			case 0 -> lx++;
			case 1 -> lx--;
			case 2 -> lz++;
			case 3 -> lz--;
			case 4 -> ly++;
			default -> ly--;
		}

		if (lx < 0 || lx >= w || lz < 0 || lz >= d || ly < 0 || ly >= h) {
			return -1;
		}

		return (ly * d + lz) * w + lx;
	}
}
