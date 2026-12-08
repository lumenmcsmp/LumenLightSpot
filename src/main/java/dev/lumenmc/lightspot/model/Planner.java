package dev.lumenmc.lightspot.model;

import java.util.List;

/**
 * Picks where the next light goes, the way a player does it by hand with a light level overlay:
 * find the dark zone (block light 0), start at the first dark tile next to a lit one, and go a few
 * tiles into the dark. The light goes there. It is one suggestion, not an optimal cover: once it
 * is placed the dark zone is smaller and the next suggestion appears.
 *
 * <p>"Depth" is how many tiles a dark tile is from the lit area, counting the first dark tile as
 * 1. The suggestion is a placeable dark tile at depth {@code 1 + inside}; when no dark zone is
 * that deep, the deepest one is used. When nothing nearby is lit at all there is no edge to
 * measure from, so the dark tile nearest the player is used.
 */
public final class Planner {
	private Planner() {
	}

	/** One suggested spot, and the dark tiles its light reaches. */
	public record Spot(int x, int y, int z, int gain, int[] covered) {
	}

	public record Result(int tiles, int dark, List<Spot> spots) {
		public static final Result EMPTY = new Result(0, 0, List.of());

		/** Dark tiles left once the suggested light is placed. */
		public int darkAfter() {
			int fixed = 0;

			for (Spot spot : spots) {
				fixed += spot.gain();
			}

			return dark - fixed;
		}
	}

	/**
	 * @param emission light level of the source that will be placed (a torch is 14)
	 * @param inside how many tiles past the first dark tile the light goes
	 * @param px player position, used to pick the nearest of equally good tiles
	 */
	public static Result plan(Snapshot s, int emission, int inside, int px, int py, int pz) {
		return plan(s, emission, inside, px, py, pz, null);
	}

	/**
	 * @param keep the spot suggested last time as {x, y, z}, or null. It is kept for as long as it
	 *        is still a dark, placeable tile inside the scan, so the mark stays put while you walk
	 *        and only moves once you place the light or the tile gets lit.
	 */
	public static Result plan(Snapshot s, int emission, int inside, int px, int py, int pz, int[] keep) {
		int n = s.size();
		int tiles = 0;
		int dark = 0;

		for (int i = 0; i < n; i++) {
			if (s.isTile(i)) {
				tiles++;

				if (s.blockLight(i) == 0) {
					dark++;
				}
			}
		}

		if (dark == 0 || emission < 1) {
			return new Result(tiles, dark, List.of());
		}

		if (keep != null && s.contains(keep[0], keep[1], keep[2])) {
			int k = s.index(keep[0], keep[1], keep[2]);

			if (s.isPlaceable(k) && s.isDark(k)) {
				return single(s, emission, tiles, dark, k);
			}
		}

		int[] depth = depths(s);
		int target = 1 + Math.max(0, inside);
		int deepest = 0;

		for (int i = 0; i < n; i++) {
			if (s.isPlaceable(i) && s.isDark(i) && depth[i] > deepest) {
				deepest = depth[i];
			}
		}

		// deepest == 0: nothing is lit nearby, so every dark tile is as good as any other.
		int want = deepest == 0 ? 0 : Math.min(target, deepest);
		int best = -1;
		long bestDist = Long.MAX_VALUE;

		for (int i = 0; i < n; i++) {
			if (!s.isPlaceable(i) || !s.isDark(i) || depth[i] != want) {
				continue;
			}

			long dx = s.x(i) - px;
			long dy = s.y(i) - py;
			long dz = s.z(i) - pz;
			long dist = dx * dx + dy * dy + dz * dz;

			if (dist < bestDist) {
				best = i;
				bestDist = dist;
			}
		}

		if (best < 0) {
			return new Result(tiles, dark, List.of());
		}

		return single(s, emission, tiles, dark, best);
	}

	private static Result single(Snapshot s, int emission, int tiles, int dark, int at) {
		int[] reached = new Spread(s, emission).darkReachedFrom(at);
		return new Result(tiles, dark, List.of(new Spot(s.x(at), s.y(at), s.z(at), reached.length, reached)));
	}

	/**
	 * Depth of every dark tile: 1 for a dark tile next to a lit one, then one more per step into
	 * the dark. Steps are to the four sides, one block up or down allowed. 0 means not reached.
	 */
	private static int[] depths(Snapshot s) {
		int n = s.size();
		int[] depth = new int[n];
		int[] queue = new int[n];
		int head = 0;
		int tail = 0;

		for (int i = 0; i < n; i++) {
			if (s.isDark(i) && touchesLit(s, i)) {
				depth[i] = 1;
				queue[tail++] = i;
			}
		}

		while (head < tail) {
			int cell = queue[head++];

			for (int dir = 0; dir < 4; dir++) {
				int side = s.neighbour(cell, dir);

				if (side < 0) {
					continue;
				}

				for (int step = -1; step <= 1; step++) {
					int next = step == 0 ? side : s.neighbour(side, step < 0 ? 5 : 4);

					if (next >= 0 && s.isDark(next) && depth[next] == 0) {
						depth[next] = depth[cell] + 1;
						queue[tail++] = next;
					}
				}
			}
		}

		return depth;
	}

	private static boolean touchesLit(Snapshot s, int cell) {
		for (int dir = 0; dir < 4; dir++) {
			int side = s.neighbour(cell, dir);

			if (side < 0) {
				continue;
			}

			for (int step = -1; step <= 1; step++) {
				int next = step == 0 ? side : s.neighbour(side, step < 0 ? 5 : 4);

				if (next >= 0 && s.isTile(next) && s.blockLight(next) > 0) {
					return true;
				}
			}
		}

		return false;
	}

	/** Spreads light from one cell. Scratch space is reused between calls. */
	private static final class Spread {
		private final Snapshot s;
		private final int emission;
		private final byte[] level;
		private final int[] touched;
		private int touchedCount;
		private final int[][] buckets = new int[16][];
		private final int[] counts = new int[16];

		Spread(Snapshot s, int emission) {
			this.s = s;
			this.emission = Math.min(emission, 15);
			this.level = new byte[s.size()];
			this.touched = new int[s.size()];

			for (int l = 0; l < buckets.length; l++) {
				buckets[l] = new int[64];
			}
		}

		/** Dark tiles that would end up with light level 1 or more, as snapshot indices. */
		int[] darkReachedFrom(int start) {
			touchedCount = 0;
			java.util.Arrays.fill(counts, 0);
			push(start, emission);
			int[] out = new int[16];
			int found = 0;

			for (int l = emission; l >= 1; l--) {
				for (int q = 0; q < counts[l]; q++) {
					int cell = buckets[l][q];

					if (level[cell] != l) {
						continue;
					}

					if (s.isDark(cell)) {
						if (found == out.length) {
							out = java.util.Arrays.copyOf(out, found * 2);
						}

						out[found++] = cell;
					}

					for (int dir = 0; dir < 6; dir++) {
						int next = s.neighbour(cell, dir);

						if (next < 0 || s.dampen(next) >= Snapshot.OPAQUE) {
							continue;
						}

						int nl = l - Math.max(1, s.dampen(next));

						if (nl >= 1 && nl > level[next]) {
							push(next, nl);
						}
					}
				}
			}

			for (int t = 0; t < touchedCount; t++) {
				level[touched[t]] = 0;
			}

			return java.util.Arrays.copyOf(out, found);
		}

		private void push(int cell, int l) {
			if (level[cell] == 0) {
				touched[touchedCount++] = cell;
			}

			level[cell] = (byte) l;

			if (counts[l] == buckets[l].length) {
				buckets[l] = java.util.Arrays.copyOf(buckets[l], counts[l] * 2);
			}

			buckets[l][counts[l]++] = cell;
		}
	}
}
