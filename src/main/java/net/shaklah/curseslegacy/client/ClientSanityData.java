package net.shaklah.curseslegacy.client;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.shaklah.curseslegacy.network.SanitySyncMessage.Trend;

public final class ClientSanityData {
	private static final long METER_TRANSITION_MS = 260L;
	private static final long TREND_DURATION_MS = 1100L;
	private static final float MEDIUM_CHANGE = 1.0F;
	private static final float LARGE_CHANGE = 5.0F;
	private static final long PULSE_RISE_MS = 75L;
	private static final long STRONG_PULSE_MS = 1000L;
	private static final long WEAK_PULSE_MS = 550L;
	private static final float WEAK_PULSE_STRENGTH = 0.36F;
	private static float sanity = Float.NaN;
	private static float maxSanity = 100.0F;
	private static float fromFraction;
	private static long meterChangedAt;
	private static int trendStrength;
	private static long trendStartedAt;
	private static long pulseStartedAt = Long.MIN_VALUE;
	private static boolean strongPulse;

	private ClientSanityData() {
	}

	public static void accept(float value, float maxValue, Trend trend) {
		long now = Util.getMillis();
		float newMax = Math.max(1.0F, maxValue);
		if (!hasValue() || newMax != maxSanity) {
			fromFraction = Mth.clamp(value / newMax, 0.0F, 1.0F);
			trendStrength = 0;
			clearPulse();
			meterChangedAt = now;
		} else if (value != sanity) {
			fromFraction = displayedFraction(now);
			meterChangedAt = now;
			float delta = value - sanity;
			int strength = switch (trend) {
				case HIDDEN -> 0;
				case SMALL -> 1;
				case MEDIUM -> 2;
				case LARGE -> 3;
				case INSTANT -> instantStrength(delta);
			};
			if (trend == Trend.INSTANT && delta < 0.0F && InsanityClientEffects.activePlayer()) {
				playLossFeedback(now, strength);
			}
			if (strength > 0 && strength >= Math.abs(trend(now))) {
				trendStrength = delta > 0.0F ? strength : -strength;
				trendStartedAt = now;
			}
		}
		sanity = value;
		maxSanity = newMax;
	}

	private static void playLossFeedback(long now, int strength) {
		if (strength == 3) {
			pulseStartedAt = now;
			strongPulse = true;
			ClientSanitySounds.onSuddenLoss();
		} else if (strength == 2 && (!strongPulse || now - pulseStartedAt >= STRONG_PULSE_MS)) {
			pulseStartedAt = now;
			strongPulse = false;
			ClientSanitySounds.onMediumLoss();
		}
	}

	public static void clear() {
		sanity = Float.NaN;
		maxSanity = 100.0F;
		fromFraction = 0.0F;
		meterChangedAt = 0L;
		trendStrength = 0;
		trendStartedAt = 0L;
		clearPulse();
	}

	public static boolean hasValue() {
		return !Float.isNaN(sanity);
	}

	public static float sanity() {
		return sanity;
	}

	public static float maxSanity() {
		return maxSanity;
	}

	public static float fraction() {
		return Mth.clamp(sanity / maxSanity, 0.0F, 1.0F);
	}

	public static float displayedFraction(long now) {
		float progress = Mth.clamp((now - meterChangedAt) / (float) METER_TRANSITION_MS, 0.0F, 1.0F);
		return Mth.lerp(1.0F - (1.0F - progress) * (1.0F - progress), fromFraction, fraction());
	}

	static void clearPulse() {
		pulseStartedAt = Long.MIN_VALUE;
		strongPulse = false;
	}

	static float capillaryPulse(long now) {
		if (pulseStartedAt == Long.MIN_VALUE) {
			return 0.0F;
		}
		long elapsed = now - pulseStartedAt;
		long duration = strongPulse ? STRONG_PULSE_MS : WEAK_PULSE_MS;
		float rise = Mth.clamp(elapsed / (float) PULSE_RISE_MS, 0.0F, 1.0F);
		float release = Mth.clamp((duration - elapsed)
				/ (float) (duration - PULSE_RISE_MS), 0.0F, 1.0F);
		return rise * release * release * (strongPulse ? 1.0F : WEAK_PULSE_STRENGTH);
	}

	private static int instantStrength(float delta) {
		float magnitude = Math.abs(delta) + Math.ulp(maxSanity);
		if (magnitude >= LARGE_CHANGE) {
			return 3;
		}
		return magnitude >= MEDIUM_CHANGE ? 2 : 1;
	}

	static int trend(long now) {
		return now - trendStartedAt < TREND_DURATION_MS ? trendStrength : 0;
	}

	static float trendOpacity(long now) {
		float remaining = 1.0F - (now - trendStartedAt) / (float) TREND_DURATION_MS;
		return Mth.clamp(remaining * 1.6F, 0.0F, 1.0F);
	}
}
