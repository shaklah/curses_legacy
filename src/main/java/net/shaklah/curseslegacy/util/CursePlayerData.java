package net.shaklah.curseslegacy.util;

import net.shaklah.curseslegacy.config.CurseConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class CursePlayerData {
	public static final String CHEST_HEARTS = "cl_chest_hearts";
	public static final String CHEST_COOLDOWN = "cl_chest_cd";
	public static final String SPEED_TICKS = "cl_speed_ticks";
	private static final String SWORD_SERIES = "cl_sword_series";
	private static final String SWORD_TARGET = "cl_sword_target";
	private static final String SWORD_HIT = "cl_sword_hit";
	public static final String SANITY = "cl_sanity";
	public static final String LAST_SLEEP_DAY = "cl_last_sleep_day";
	public static final String SLEEP_START_DAY = "cl_sleep_start_day";
	public static final String SOUL_HEART_HP = "cl_soul_heart_hp";
	private static final String RECOIL_DEBT = "cl_recoil_debt";
	public static final String CURSED_HEART_HP = "cl_cursed_heart_hp";
	public static final String SILVER_HEART_HP = "cl_silver_heart_hp";
	public static final String LAST_HURT_TICK = "cl_last_hurt_tick";
	public static final String INSANITY_NEXT_CONFUSION = "cl_insanity_next_confusion";
	public static final String INSANITY_NEXT_DRAIN = "cl_insanity_next_drain";
	public static final String INSANITY_MANA_BLOCK_UNTIL = "cl_insanity_mana_block_until";
	public static final String CONTINUOUS_CAST_SPELL = "cl_continuous_cast_spell";
	public static final String CONTINUOUS_CAST_TICK = "cl_continuous_cast_tick";
	public static final String CONTINUOUS_CAST_REMAINING = "cl_continuous_cast_remaining";
	public static final String NIGHTMARE_NEXT = "cl_nightmare_next";
	public static final String NIGHTMARE_INTERVAL_SCALE = "cl_nightmare_interval_scale";

	// Legacy integer heart counts are migrated on login.
	public static final String LEGACY_SOUL_HEARTS = "cl_soul_hearts";
	public static final String LEGACY_CURSED_HEARTS = "cl_cursed_hearts";

	private CursePlayerData() {
	}

	public static CompoundTag data(Player player) {
		return player.getPersistentData();
	}

	public static void clearLegacySwordCombo(Player player) {
		CompoundTag data = data(player);
		data.remove(SWORD_SERIES);
		data.remove(SWORD_TARGET);
		data.remove(SWORD_HIT);
	}

	public static float getSanity(Player player) {
		CompoundTag data = data(player);
		float max = maxSanity();
		if (data.contains(SANITY)) {
			return Mth.clamp(data.getFloat(SANITY), 0.0F, max);
		}
		return max;
	}

	public static void setSanity(Player player, float value) {
		data(player).putFloat(SANITY, Mth.clamp(value, 0.0F, maxSanity()));
	}

	public static boolean addSanity(Player player, float delta, float limit) {
		float before = getSanity(player);
		float after = Mth.clamp(before + delta, 0.0F, Math.min(limit, maxSanity()));
		if (after == before) {
			return false;
		}
		data(player).putFloat(SANITY, after);
		return true;
	}

	public static void resetSanity(Player player) {
		data(player).remove(SANITY);
	}

	public static float maxSanity() {
		return CurseConfig.MAX_SANITY.get().floatValue();
	}

	public static boolean hasSoulHeartHp(Player player) {
		return data(player).contains(SOUL_HEART_HP, Tag.TAG_DOUBLE);
	}

	public static double getSoulHeartHp(Player player) {
		return Math.max(0.0D, data(player).getDouble(SOUL_HEART_HP));
	}

	public static double getRecoilDebt(Player player) {
		double debt = data(player).getDouble(RECOIL_DEBT);
		return Double.isFinite(debt) && debt > 0.0D ? debt : 0.0D;
	}

	public static void setRecoilDebt(Player player, double debt) {
		if (debt > 0.0D) {
			data(player).putDouble(RECOIL_DEBT, debt);
		} else {
			data(player).remove(RECOIL_DEBT);
		}
	}

	public static void setSoulHeartHp(Player player, double value) {
		data(player).putDouble(SOUL_HEART_HP, Math.max(0.0D, value));
	}

	public static boolean hasCursedHeartHp(Player player) {
		return data(player).contains(CURSED_HEART_HP, Tag.TAG_DOUBLE);
	}

	public static double getCursedHeartHp(Player player) {
		return Math.max(0.0D, data(player).getDouble(CURSED_HEART_HP));
	}

	public static void setCursedHeartHp(Player player, double value) {
		data(player).putDouble(CURSED_HEART_HP, Math.max(0.0D, value));
	}

	public static boolean hasLegacySoulHearts(Player player) {
		return data(player).contains(LEGACY_SOUL_HEARTS);
	}

	public static int getLegacySoulHearts(Player player) {
		return Math.max(0, data(player).getInt(LEGACY_SOUL_HEARTS));
	}

	public static void removeLegacySoulHearts(Player player) {
		data(player).remove(LEGACY_SOUL_HEARTS);
	}

	public static boolean hasLegacyCursedHearts(Player player) {
		return data(player).contains(LEGACY_CURSED_HEARTS);
	}

	public static int getLegacyCursedHearts(Player player) {
		return Math.max(0, data(player).getInt(LEGACY_CURSED_HEARTS));
	}

	public static void removeLegacyCursedHearts(Player player) {
		data(player).remove(LEGACY_CURSED_HEARTS);
	}

	public static boolean hasSilverHeart(Player player) {
		return data(player).contains(SILVER_HEART_HP, Tag.TAG_DOUBLE);
	}

	public static double getSilverHeartHp(Player player) {
		return data(player).getDouble(SILVER_HEART_HP);
	}

	public static void setSilverHeartHp(Player player, double value) {
		data(player).putDouble(SILVER_HEART_HP, value);
	}

	public static void removeSilverHeartHp(Player player) {
		data(player).remove(SILVER_HEART_HP);
	}

	public static long getLastHurtTick(Player player) {
		return data(player).getLong(LAST_HURT_TICK);
	}

	public static void setLastHurtTick(Player player, long tick) {
		data(player).putLong(LAST_HURT_TICK, tick);
	}

	// Copy only our keys so persistence does not depend on Forge's clone behavior.
	public static void copyOnDeath(Player original, Player replacement) {
		CompoundTag from = data(original);
		CompoundTag to = data(replacement);
		resetSanity(replacement);
		if (from.contains(LAST_SLEEP_DAY)) {
			to.putLong(LAST_SLEEP_DAY, from.getLong(LAST_SLEEP_DAY));
		}
	}
}
