package net.shaklah.curseslegacy.procedures;
import net.shaklah.curseslegacy.item.CursedEquipment;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.hearts.HeartDamageRules;
import net.minecraft.core.registries.Registries;
import net.shaklah.curseslegacy.init.ModParticles;
import net.shaklah.curseslegacy.init.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class CursedSwordCombo {
	public static final int COMBO_WINDOW = 16;
	public static final int MAX_SERIES = 10;
	private static final float MAX_BURST_FRACTION = 0.90F;
	private static final double SERIES_MIDPOINT = MAX_SERIES / 2.0;
	private static final double CURVE_RANGE = Math.tanh(SERIES_MIDPOINT / 2.0);
	private static final float RECOIL_FRACTION = 0.25F;
	private static final float MAX_RECOIL = 7.5F;

	private static final Map<ServerPlayer, Combo> COMBOS = new WeakHashMap<>();

	record Combo(UUID target, int hits, long lastHit) {
		static Combo next(Combo previous, UUID id, long now) {
			if (previous == null || !previous.target.equals(id) || now < previous.lastHit
					|| now - previous.lastHit > COMBO_WINDOW) {
				return new Combo(id, 1, now);
			}
			return new Combo(id, Math.min(previous.hits + 1, MAX_SERIES), now);
		}
	}

	private CursedSwordCombo() {}

	static float burstDamage(float currentHealth, int hits) {
		double centered = Math.tanh((hits - SERIES_MIDPOINT) / 2.0);
		double progress = (centered + CURVE_RANGE) / (2.0 * CURVE_RANGE);
		return (float) (currentHealth * MAX_BURST_FRACTION * progress);
	}

	static float recoilDamage(float burst) {
		return Math.min(burst * RECOIL_FRACTION, MAX_RECOIL);
	}

	public static void hit(ServerPlayer player, LivingEntity target) {
		if (!target.isAlive() || !player.isAlive() || target == player || target.level() != player.level()) {
			return;
		}

		ServerLevel level = player.serverLevel();
		Combo previous = COMBOS.get(player);
		Combo combo = Combo.next(previous, target.getUUID(), level.getGameTime());
		if (previous != null && !previous.target().equals(combo.target())) {
			cancelCharge(player, previous);
		}
		COMBOS.put(player, combo);
		playEffect(player, target, combo.hits(), false);
	}

	static boolean pending(ServerPlayer player) {
		return COMBOS.containsKey(player);
	}

	static void tick(ServerPlayer player, boolean enabled) {
		Combo combo = COMBOS.get(player);
		if (combo == null) {
			return;
		}
		ServerLevel level = player.serverLevel();
		long elapsed = level.getGameTime() - combo.lastHit();
		if (enabled && elapsed >= 0 && elapsed <= COMBO_WINDOW) {
			return;
		}
		COMBOS.remove(player);
		if (!enabled || elapsed != COMBO_WINDOW + 1) {
			cancelCharge(player, combo);
			return;
		}

		Entity target = level.getEntity(combo.target());
		if (!(target instanceof LivingEntity living) || !living.isAlive() || living == player) {
			return;
		}

		float damage = burstDamage((float) HeartManager.currentHealth(living), combo.hits());
		if (damage <= 0.0F) {
			return;
		}
		var type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HeartDamageRules.SUNDER);
		if (!living.hurt(HeartDamageRules.sunder(type, player, damage), damage)) {
			return;
		}

		playEffect(player, living, combo.hits(), true);
		if (player.isAlive() && !CursedEquipment.wearsForgiveness(player)) {
			float recoil = recoilDamage(damage);
			if (recoil > 0.0F) {
				player.hurt(HeartDamageRules.recoil(type), recoil);
			}
		}
	}

	static void clear(ServerPlayer player) {
		Combo combo = COMBOS.remove(player);
		if (combo != null) {
			cancelCharge(player, combo);
		}
	}

	private static void cancelCharge(ServerPlayer player, Combo combo) {
		ServerLevel level = player.serverLevel();
		Entity target = level.getEntity(combo.target());
		if (target != null) {
			var origin = target.getBoundingBox().getCenter();
			level.sendParticles(ModParticles.CURSEABSORB.get(), origin.x, origin.y, origin.z,
					0, 0, target.getId(), player.getId(), 1);
		}
	}

	private static void playEffect(ServerPlayer player, LivingEntity target, int hits, boolean burst) {
		ServerLevel level = player.serverLevel();
		float power = hits / (float) MAX_SERIES;
		var origin = target.getBoundingBox().getCenter();
		var sound = burst ? ModSounds.CURSED_BLAST.get() : ModSounds.CURSE_ABSORBE.get();
		float volume = burst ? 0.76F + 0.44F * power : 0.35F + 0.2F * power;
		float pitch = burst ? 1.06F - 0.24F * power : 1.04F + 0.34F * power;
		level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.PLAYERS, volume, pitch);

		// A zero count preserves the exact charge and entity IDs in the particle packet.
		var particle = burst ? ModParticles.CURSEDBLAST.get() : ModParticles.CURSEABSORB.get();
		level.sendParticles(particle, origin.x, origin.y, origin.z, 0, power, target.getId(), player.getId(), 1);
	}
}
