package net.shaklah.curseslegacy.client;

import net.minecraft.util.Mth;

final class WingMotion {
	private WingMotion() {}

	static float smooth(float value) {
		float t = Mth.clamp(value, 0F, 1F);
		return t * t * (3F - 2F * t);
	}

	static float hoverSway(float age) {
		return 0.012F * Mth.sin(age * 0.16F);
	}

	static float lift(float time, float lag, boolean dash) {
		float t = time - lag;
		if (dash) {
			return 0.56F * smooth(t / 2F) - 0.98F * smooth((t - 2F) / 4F)
					+ 0.42F * smooth((t - 6F) / 3F);
		}
		return 0.96F * smooth(t / 2.5F) - 1.52F * smooth((t - 2.5F) / 3F)
				+ 0.56F * smooth((t - 5.5F) / 4F);
	}

	static float fold(float time) {
		return smooth((time - 5.5F) / 3F) * (1F - smooth((time - 8.5F) / 3.5F));
	}

	static float dashSweep(float time) {
		float drive = smooth((time - 2F) / 4F);
		float recover = smooth((time - 6F) / 4F);
		return -0.42F + 1.05F * drive - 0.42F * recover;
	}

	static float dashTilt(float time) {
		return 0.28F + 0.88F * smooth((time - 1F) / 3F) - 0.98F * smooth((time - 5F) / 4F);
	}
}
