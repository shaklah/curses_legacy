package net.shaklah.curseslegacy.client;

import net.minecraft.Util;
public final class ClientHeartData {
	public static final int LAYER_SOUL = 0;
	public static final int LAYER_CURSED = 1;
	public static final int LAYER_SILVER = 2;
	private static final int LAYER_COUNT = 3;
	private static final float HP_EPSILON = 1.0E-4F;
	private static final long EFFECT_DURATION_MS = 440L;

	private static boolean valid;
	private static boolean chestHearts;
	private static float soulHp;
	private static float soulHeartHp = 2.0F;
	private static float cursedHp;
	private static float cursedHeartHp = 2.0F;
	private static float silver;
	private static float silverMax = 1.0F;
	private static float recoilDebt;

	private static final long[] changedAt = new long[LAYER_COUNT];
	private static final float[] previousHp = new float[LAYER_COUNT];

	private ClientHeartData() {
	}

	public static void accept(float soulHp, float soulHeartHp, float cursedHp, float cursedHeartHp,
			float silverHp, float silverMaxHp, float debt, boolean chest) {
		chestHearts = chest;
		float newSoulHp = Math.max(0.0F, soulHp);
		float newSoulHeartHp = Math.max(0.0F, soulHeartHp);
		float newCursedHp = Math.max(0.0F, cursedHp);
		float newCursedHeartHp = Math.max(0.0F, cursedHeartHp);
		float newSilver = Math.max(0.0F, silverHp);
		float newSilverMax = Math.max(0.0F, silverMaxHp);

		if (valid) {
			long now = Util.getMillis();
			track(LAYER_SOUL, ClientHeartData.soulHp, newSoulHp, ClientHeartData.soulHeartHp == newSoulHeartHp, now);
			track(LAYER_CURSED, ClientHeartData.cursedHp, newCursedHp, ClientHeartData.cursedHeartHp == newCursedHeartHp, now);
			track(LAYER_SILVER, ClientHeartData.silver, newSilver, ClientHeartData.silverMax == newSilverMax, now);
		}

		ClientHeartData.soulHp = newSoulHp;
		ClientHeartData.soulHeartHp = newSoulHeartHp;
		ClientHeartData.cursedHp = newCursedHp;
		ClientHeartData.cursedHeartHp = newCursedHeartHp;
		ClientHeartData.silver = newSilver;
		ClientHeartData.silverMax = newSilverMax;
		recoilDebt = Float.isFinite(debt) ? Math.max(0.0F, debt) : 0.0F;
		valid = true;
	}

	private static void track(int layer, float oldHp, float newHp, boolean sameCapacity, long now) {
		if (!sameCapacity) {
			changedAt[layer] = 0L;
		} else if (Math.abs(newHp - oldHp) > HP_EPSILON) {
			changedAt[layer] = now;
			previousHp[layer] = oldHp;
		}
	}

	public static void clear() {
		valid = false;
		chestHearts = false;
		soulHp = 0.0F;
		soulHeartHp = 2.0F;
		cursedHp = 0.0F;
		cursedHeartHp = 2.0F;
		silver = 0.0F;
		silverMax = 1.0F;
		recoilDebt = 0.0F;
		for (int layer = 0; layer < LAYER_COUNT; layer++) {
			changedAt[layer] = 0L;
			previousHp[layer] = 0.0F;
		}
	}

	public static boolean hasValue() {
		return valid;
	}

	public static boolean chestHearts() {
		return chestHearts;
	}

	public static float soulHp() {
		return soulHp;
	}

	public static float soulHeartHp() {
		return soulHeartHp;
	}

	public static float cursedHp() {
		return cursedHp;
	}

	public static float cursedHeartHp() {
		return cursedHeartHp;
	}

	public static float silver() {
		return silver;
	}

	public static float silverMax() {
		return silverMax;
	}

	public static float recoilDebt() {
		return recoilDebt;
	}

	public static float previousHp(int layer) {
		return previousHp[layer];
	}

	public static float effect(int layer, long now) {
		long elapsed = now - changedAt[layer];
		if (changedAt[layer] == 0L || elapsed < 0L || elapsed >= EFFECT_DURATION_MS) {
			return 0.0F;
		}
		return 1.0F - elapsed / (float) EFFECT_DURATION_MS;
	}
}
