package net.shaklah.curseslegacy.client;

import net.minecraft.util.RandomSource;

final class SanityCueScheduler {
	enum Cue {
		FOOTSTEPS(0.08F, 26),
		RUSTLE(0.08F, 24),
		SKELETON_STEPS(0.28F, 16),
		WOOD_HIT(0.48F, 13),
		TRAPDOOR(0.35F, 10),
		LANDING(1.0F, 7),
		CREEPER(0.48F, 4);

		final float minPressure;
		final int weight;

		Cue(float minPressure, int weight) {
			this.minPressure = minPressure;
			this.weight = weight;
		}
	}

	private static final Cue[] CUES = Cue.values();
	private Cue last;

	void reset() {
		last = null;
	}

	Cue choose(float pressure, RandomSource random) {
		int total = 0;
		for (Cue cue : CUES) {
			if (eligible(cue, pressure)) {
				total += cue.weight;
			}
		}
		if (total == 0) {
			return null;
		}

		int roll = random.nextInt(total);
		for (Cue cue : CUES) {
			if (!eligible(cue, pressure)) {
				continue;
			}
			roll -= cue.weight;
			if (roll < 0) {
				last = cue;
				return cue;
			}
		}
		throw new IllegalStateException("Missing weighted sanity cue");
	}

	private boolean eligible(Cue cue, float pressure) {
		return cue != last && pressure >= cue.minPressure;
	}
}
