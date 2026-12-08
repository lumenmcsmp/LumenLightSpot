package dev.lumenmc.lightspot.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlannerTest {
	/** A flat room: stone floor at y = 0 (not a tile), air above it, tiles at y = 1, stone ceiling at y = 3. */
	private static Snapshot room(int size) {
		Snapshot s = new Snapshot(0, 0, 0, size, 4, size);

		for (int x = 0; x < size; x++) {
			for (int z = 0; z < size; z++) {
				s.set(x, 0, z, 15, 0, 0, 0);
				s.set(x, 1, z, 0, 0, 0, Snapshot.TILE | Snapshot.PLACEABLE);
				s.set(x, 2, z, 0, 0, 0, 0);
				s.set(x, 3, z, 15, 0, 0, 0);
			}
		}

		return s;
	}

	/** A 1-wide corridor of 20 tiles; the first {@code litCount} tiles from x = 0 have light 8. */
	private static Snapshot corridor(int litCount) {
		Snapshot s = new Snapshot(0, 0, 0, 20, 4, 1);

		for (int x = 0; x < 20; x++) {
			s.set(x, 0, 0, 15, 0, 0, 0);
			s.set(x, 1, 0, 0, x < litCount ? 8 : 0, 0, Snapshot.TILE | Snapshot.PLACEABLE);
			s.set(x, 2, 0, 0, 0, 0, 0);
			s.set(x, 3, 0, 15, 0, 0, 0);
		}

		return s;
	}

	@Test
	void theLightGoesFourTilesPastTheFirstDarkOne() {
		// Lit up to x = 4, so the first dark tile is x = 5 and four more in is x = 9.
		Planner.Result r = Planner.plan(corridor(5), 14, 4, 0, 1, 0);
		assertEquals(1, r.spots().size());
		assertEquals(9, r.spots().get(0).x());
	}

	@Test
	void theSpotStaysWhereItWasWhileThePlayerWalks() {
		Snapshot s = corridor(5);
		Planner.Spot first = Planner.plan(s, 14, 4, 20, 1, 0).spots().get(0);
		assertEquals(9, first.x());
		// Same dark zone, player somewhere else: still the same tile.
		Planner.Spot again = Planner.plan(s, 14, 4, 6, 1, 0, new int[] {first.x(), first.y(), first.z()}).spots().get(0);
		assertEquals(9, again.x());
		// Once that tile is lit the suggestion moves on.
		s.set(9, 1, 0, 0, 14, 0, Snapshot.TILE | Snapshot.PLACEABLE);
		assertTrue(Planner.plan(s, 14, 4, 6, 1, 0, new int[] {9, 1, 0}).spots().isEmpty()
				|| Planner.plan(s, 14, 4, 6, 1, 0, new int[] {9, 1, 0}).spots().get(0).x() != 9);
	}

	@Test
	void insideDepthIsConfigurable() {
		assertEquals(7, Planner.plan(corridor(5), 14, 2, 0, 1, 0).spots().get(0).x());
	}

	@Test
	void aDarkZoneShallowerThanTheDepthUsesItsDeepestTile() {
		Snapshot s = corridor(17);
		Planner.Result r = Planner.plan(s, 14, 4, 0, 1, 0);
		assertEquals(19, r.spots().get(0).x());
	}

	@Test
	void theNearestOfTheEdgeTilesWins() {
		// Lit in the middle: two dark arms, the player on the right one.
		Snapshot s = new Snapshot(0, 0, 0, 21, 4, 1);

		for (int x = 0; x < 21; x++) {
			s.set(x, 0, 0, 15, 0, 0, 0);
			s.set(x, 1, 0, 0, x == 10 ? 8 : 0, 0, Snapshot.TILE | Snapshot.PLACEABLE);
			s.set(x, 2, 0, 0, 0, 0, 0);
			s.set(x, 3, 0, 15, 0, 0, 0);
		}

		assertEquals(15, Planner.plan(s, 14, 4, 12, 1, 0).spots().get(0).x());
		assertEquals(5, Planner.plan(s, 14, 4, 2, 1, 0).spots().get(0).x());
	}

	@Test
	void withNothingLitTheTileNearestThePlayerIsUsed() {
		Planner.Result r = Planner.plan(room(9), 14, 4, 3, 1, 6);
		assertEquals(3, r.spots().get(0).x());
		assertEquals(6, r.spots().get(0).z());
	}

	@Test
	void lightDoesNotPassThroughWallsWhenCounting() {
		Snapshot s = room(9);

		for (int y = 1; y <= 2; y++) {
			for (int z = 0; z < 9; z++) {
				s.set(4, y, z, 15, 0, 0, 0);
			}
		}

		Planner.Result r = Planner.plan(s, 14, 4, 0, 1, 0);
		assertEquals(72, r.dark());
		assertEquals(36, r.spots().get(0).gain(), "only its own side of the wall");
	}

	@Test
	void anAllLitAreaHasNoSuggestion() {
		Planner.Result r = Planner.plan(lit(), 14, 4, 0, 1, 0);
		assertEquals(0, r.dark());
		assertTrue(r.spots().isEmpty());
	}

	private static Snapshot lit() {
		Snapshot s = new Snapshot(0, 0, 0, 3, 4, 3);

		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				s.set(x, 0, z, 15, 0, 0, 0);
				s.set(x, 1, z, 0, 5, 0, Snapshot.TILE | Snapshot.PLACEABLE);
				s.set(x, 2, z, 0, 5, 0, 0);
				s.set(x, 3, z, 15, 0, 0, 0);
			}
		}

		return s;
	}
}
