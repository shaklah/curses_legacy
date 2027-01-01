package net.shaklah.curseslegacy.hearts;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.init.ModParticles;
import net.shaklah.curseslegacy.init.ModSounds;
import net.shaklah.curseslegacy.network.HeartsSyncMessage;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.shaklah.curseslegacy.util.CursePlayerData;

import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.event.ForgeEventFactory;
import net.shaklah.curseslegacy.procedures.ArmorPenaltyProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Items;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.UUID;

public final class HeartManager {
	static final double SOUL_CAPACITY_RATIO = 0.5D;
	static final double CURSED_CAPACITY_RATIO = 2.0D;
	private static final double SILVER_BARRIER_RATIO = 0.10D;
	private static final double SOUL_HEART_HP = 2.0D;
	private static final double CURSED_HEART_HP = 2.0D;
	static final double CURSED_HEART_BURST_DAMAGE = 5.0D;
	static final double CURSED_HEART_BURST_RADIUS = 5.0D;
	private static final double SILVER_REGEN_DELAY_SECONDS = 10.0D;
	private static final double SILVER_REGEN_PER_SECOND = 0.5D;
	// Remove these legacy modifiers so older saves do not keep inflated max health.
	private static final UUID LEGACY_SOUL_HEALTH_ID = UUID.fromString("3f8a9c2e-6d41-4b7a-9e05-1c2d3e4f5a6b");
	private static final UUID LEGACY_CURSED_HEALTH_ID = UUID.fromString("8b7c6d5e-4f3a-2b1c-9d0e-8f7a6b5c4d3e");
	// This exact float survives the vanilla health packet and NBT round trip.
	private static final float SURVIVAL_HEALTH = Float.MIN_VALUE;
	public static final int DEBT_PER_SOUL_HP = 8;

	private HeartManager() {
	}

	public static double getSoulHp(Player player) {
		return Mth.clamp(CursePlayerData.getSoulHeartHp(player), 0.0D, maxSoulHp(player));
	}

	public static double getCursedHp(Player player) {
		return Mth.clamp(CursePlayerData.getCursedHeartHp(player), 0.0D, maxCursedHp(player));
	}

	public static double maxSoulHp(Player player) {
		return player.getMaxHealth() * SOUL_CAPACITY_RATIO;
	}

	public static double maxCursedHp(Player player) {
		return player.getMaxHealth() * CURSED_CAPACITY_RATIO;
	}

	public static double soulHeartHp() {
		return SOUL_HEART_HP;
	}

	public static double cursedHeartHp() {
		return CURSED_HEART_HP;
	}

	private static int heartsFromHp(double hp, double heartHp) {
		if (hp <= 0.0D || heartHp <= 0.0D) {
			return 0;
		}
		return (int) Math.ceil(hp / heartHp);
	}

	public static int addHearts(ServerPlayer player, HeartKind kind, int requested) {
		if (player == null || requested <= 0 || kind == HeartKind.SILVER) {
			return 0;
		}

		ensureLayers(player);
		double capacity = kind == HeartKind.SOUL ? maxSoulHp(player) : maxCursedHp(player);
		double heartHp = kind == HeartKind.SOUL ? soulHeartHp() : cursedHeartHp();
		double currentHp = kind == HeartKind.SOUL ? getSoulHp(player) : getCursedHp(player);
		int added = Math.min(requested, heartsFromHp(capacity - currentHp, heartHp));
		if (added <= 0) {
			return 0;
		}

		setLayerHp(player, kind, currentHp + added * heartHp);
		sync(player);
		return added;
	}

	public static void setHearts(ServerPlayer player, int soul, int cursed) {
		ensureLayers(player);
		CursePlayerData.removeLegacySoulHearts(player);
		CursePlayerData.removeLegacyCursedHearts(player);
		setLayerHp(player, HeartKind.SOUL, soul * soulHeartHp());
		setLayerHp(player, HeartKind.CURSED, cursed * cursedHeartHp());
		ensureSilver(player);
		checkSurvival(player);
		sync(player);
	}

	public static void resetHearts(ServerPlayer player) {
		CursePlayerData.removeLegacySoulHearts(player);
		CursePlayerData.removeLegacyCursedHearts(player);
		CursePlayerData.setSoulHeartHp(player, 0.0D);
		CursePlayerData.setCursedHeartHp(player, 0.0D);
		CursePlayerData.removeSilverHeartHp(player);
		ensureSilver(player);
		checkSurvival(player);
		sync(player);
	}

	private static boolean ensureLayers(ServerPlayer player) {
		boolean changed = false;

		if (CursePlayerData.hasLegacySoulHearts(player)) {
			if (!CursePlayerData.hasSoulHeartHp(player)) {
				double migrated = CursePlayerData.getLegacySoulHearts(player) * soulHeartHp();
				CursePlayerData.setSoulHeartHp(player, migrated);
			}
			CursePlayerData.removeLegacySoulHearts(player);
			changed = true;
		}
		if (CursePlayerData.hasLegacyCursedHearts(player)) {
			if (!CursePlayerData.hasCursedHeartHp(player)) {
				double migrated = CursePlayerData.getLegacyCursedHearts(player) * cursedHeartHp();
				CursePlayerData.setCursedHeartHp(player, migrated);
			}
			CursePlayerData.removeLegacyCursedHearts(player);
			changed = true;
		}

		double soul = CursePlayerData.getSoulHeartHp(player);
		double soulMax = maxSoulHp(player);
		if (soul < 0.0D || soul > soulMax) {
			CursePlayerData.setSoulHeartHp(player, Mth.clamp(soul, 0.0D, soulMax));
			changed = true;
		}

		double cursed = CursePlayerData.getCursedHeartHp(player);
		double cursedMax = maxCursedHp(player);
		if (cursed < 0.0D || cursed > cursedMax) {
			CursePlayerData.setCursedHeartHp(player, Mth.clamp(cursed, 0.0D, cursedMax));
			changed = true;
		}

		return changed;
	}

	private static void setLayerHp(ServerPlayer player, HeartKind kind, double value) {
		if (kind == HeartKind.SOUL) {
			CursePlayerData.setSoulHeartHp(player, Mth.clamp(value, 0.0D, maxSoulHp(player)));
		} else {
			CursePlayerData.setCursedHeartHp(player, Mth.clamp(value, 0.0D, maxCursedHp(player)));
		}
	}

	public static double silverMax(Player player) {
		return Math.max(0.0D, player.getMaxHealth() * SILVER_BARRIER_RATIO);
	}

	public static double getSilverHp(Player player) {
		double max = silverMax(player);
		if (!CursePlayerData.hasSilverHeart(player)) {
			return max;
		}
		return Mth.clamp(CursePlayerData.getSilverHeartHp(player), 0.0D, max);
	}

	private static boolean ensureSilver(ServerPlayer player) {
		double max = silverMax(player);
		if (!CursePlayerData.hasSilverHeart(player)) {
			CursePlayerData.setSilverHeartHp(player, max);
			return true;
		}
		double current = CursePlayerData.getSilverHeartHp(player);
		if (current > max) {
			CursePlayerData.setSilverHeartHp(player, max);
			return true;
		}
		return false;
	}

	private static void setSilverHp(ServerPlayer player, double value) {
		CursePlayerData.setSilverHeartHp(player, Mth.clamp(value, 0.0D, silverMax(player)));
	}

	public static double currentHealth(LivingEntity entity) {
		double health = ordinaryHealth(entity.getHealth());
		if (entity instanceof ServerPlayer player && ArmorPenaltyProcedure.chestActive(player)) {
			health += getCursedHp(player);
		}
		return health;
	}

	public static float ordinaryHealth(float health) {
		return health == SURVIVAL_HEALTH ? 0.0F : health;
	}

	public static boolean chestHearts(Player player) {
		return CursePlayerData.data(player).getBoolean(CursePlayerData.CHEST_HEARTS);
	}

	public static void tickChest(ServerPlayer player, boolean equipped) {
		if (!player.isAlive() || player.isSpectator()) return;
		var data = CursePlayerData.data(player);
		boolean starting = equipped && !chestHearts(player);
		if (starting) data.putBoolean(CursePlayerData.CHEST_HEARTS, true);
		float health = ordinaryHealth(player.getHealth());
		double cursed = getCursedHp(player);
		double available = equipped ? Math.min(health, maxCursedHp(player) - cursed)
				: Math.min(cursed, player.getMaxHealth() - health);
		if (available <= 0D) {
			data.remove(CursePlayerData.CHEST_COOLDOWN);
			if (!equipped) data.remove(CursePlayerData.CHEST_HEARTS);
			if (starting || !equipped) sync(player);
			return;
		}
		int cooldown = data.getInt(CursePlayerData.CHEST_COOLDOWN) + 1;
		if (cooldown < 5) {
			data.putInt(CursePlayerData.CHEST_COOLDOWN, cooldown);
			if (starting) sync(player);
			return;
		}
		data.remove(CursePlayerData.CHEST_COOLDOWN);
		double transfer = Math.min(1D, available) * (equipped ? 1 : -1);
		setLayerHp(player, HeartKind.CURSED, cursed + transfer);
		float next = (float) (health - transfer);
		player.setHealth(next == 0F ? SURVIVAL_HEALTH : next);
		if (!equipped && available <= 1D) data.remove(CursePlayerData.CHEST_HEARTS);
		sync(player);
	}

	public static boolean canRegenerate(Player player) {
		return player.isHurt() && !chestHearts(player) && !ArmorPenaltyProcedure.chestActive(player);
	}

	public static void instantHeal(LivingEntity target, float amount, MobEffect effect, Entity source) {
		if (effect != MobEffects.HEAL || !(target instanceof ServerPlayer player)
				|| !ArmorPenaltyProcedure.chestActive(player)) {
			target.heal(amount);
			return;
		}
		if (!(source instanceof ThrownPotion || source instanceof AreaEffectCloud
				|| source == player && player.getUseItem().is(Items.POTION))) return;
		float healing = ForgeEventFactory.onLivingHeal(player, amount);
		double cursed = getCursedHp(player);
		double restored = Math.min(healing, maxCursedHp(player) - cursed);
		if (restored > 0D) {
			setLayerHp(player, HeartKind.CURSED, cursed + restored);
			repayRecoil(player, restored);
			sync(player);
		}
	}

	public static float healedHealth(float health, float amount, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) return health + amount;
		if (chestHearts(player) || ArmorPenaltyProcedure.chestActive(player)) return health;
		float ordinary = ordinaryHealth(health);
		if (repayRecoil(player, Math.min(amount, player.getMaxHealth() - ordinary))) sync(player);
		return ordinary + amount;
	}

	private static boolean repayRecoil(ServerPlayer player, double restored) {
		double debt = CursePlayerData.getRecoilDebt(player);
		if (debt <= 0D || restored <= 0D) return false;
		CursePlayerData.setRecoilDebt(player, debt - restored);
		return true;
	}

	record Recoil(float damage, double debt) {}

	static Recoil calculateRecoil(float amount, float health, double debt) {
		float regular = Math.min(amount, health);
		double accumulated = debt + (double) amount - regular;
		int soulCost = (int) (accumulated / DEBT_PER_SOUL_HP);
		return new Recoil(regular + soulCost, accumulated - soulCost * DEBT_PER_SOUL_HP);
	}

	private static boolean hasReserves(ServerPlayer player) {
		return getSoulHp(player) > 0.0D || getCursedHp(player) > 0.0D;
	}

	record DamageResult(double silver, double soul, double cursed, float healthDamage) {
	}

	static DamageResult distribute(HeartDamageRules.Order order, float amount, float health,
			double silver, double soul, double cursed, boolean chest) {
		if (order == HeartDamageRules.Order.BYPASS) {
			return new DamageResult(silver, soul, cursed, amount);
		}
		if (order == HeartDamageRules.Order.POISON) {
			return new DamageResult(silver, soul, cursed, Math.min(amount, Math.max(0.0F, health - 1.0F)));
		}
		if (order == HeartDamageRules.Order.ORDINARY && silver > 0.0D) {
			return new DamageResult(Math.max(0.0D, silver - amount), soul, cursed, 0.0F);
		}

		boolean first = order == HeartDamageRules.Order.HEALTH_FIRST || order == HeartDamageRules.Order.SUNDER;
		double healthFirst = first ? Math.min(health, amount) : 0D;
		double remainder = amount - healthFirst;
		double cursedFirst = first && chest ? Math.min(cursed, remainder) : 0D;
		remainder -= cursedFirst;
		double soulDamage = Math.min(soul, remainder);
		remainder -= soulDamage;
		double ordinary = chest && !first ? Math.min(health, remainder) : 0D;
		remainder -= ordinary;
		double cursedDamage = order == HeartDamageRules.Order.SUNDER ? 0D : Math.min(cursed - cursedFirst, remainder);
		remainder -= cursedDamage;
		return new DamageResult(silver, soul - soulDamage, cursed - cursedFirst - cursedDamage,
				(float) (healthFirst + ordinary + remainder));
	}

	public static float absorbDamage(float amount, Player target, DamageSource source) {
		if (amount <= 0.0F || !(target instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) {
			return amount;
		}
		HeartDamageRules.Order order = HeartDamageRules.order(source);
		if (order == HeartDamageRules.Order.BYPASS) {
			SanityManager.onDamage(player, amount);
			return amount;
		}

		boolean chest = ArmorPenaltyProcedure.chestActive(player);
		if (chest && order == HeartDamageRules.Order.POISON) return 0F;
		amount = HeartDamageRules.limitDamage(source, player, amount);
		if (amount <= 0F) return 0F;
		markHurt(player);
		ensureLayers(player);
		float health = ordinaryHealth(player.getHealth());
		double silver = getSilverHp(player);
		double soul = getSoulHp(player);
		double cursed = getCursedHp(player);
		float incomingDamage = amount;
		if (HeartDamageRules.isRecoil(source)) {
			Recoil recoil = calculateRecoil(amount, health + (chest ? (float) cursed : 0F), CursePlayerData.getRecoilDebt(player));
			CursePlayerData.setRecoilDebt(player, recoil.debt());
			amount = recoil.damage();
		}
		DamageResult result = distribute(order, amount, health, silver, soul, cursed, chest);
		if (result.silver() != silver) {
			setSilverHp(player, result.silver());
		} else {
			SanityManager.onDamage(player, incomingDamage);
		}
		if (result.soul() != soul) {
			CursePlayerData.setSoulHeartHp(player, result.soul());
		}
		if (result.cursed() != cursed) {
			CursePlayerData.setCursedHeartHp(player, result.cursed());
		}
		if (HeartDamageRules.isRecoil(source) || result.silver() != silver || result.soul() != soul || result.cursed() != cursed) {
			sync(player);
		}

		// Exact depletion leaves no damage for Player.actuallyHurt to apply.
		if (health == 0.0F && result.soul() == 0.0D
				&& (result.cursed() == 0.0D || !chest && order == HeartDamageRules.Order.SUNDER)) {
			player.setHealth(0.0F);
		}
		if (heartsFromHp(result.cursed(), cursedHeartHp()) < heartsFromHp(cursed, cursedHeartHp())) {
			burstCursedHearts(player);
		}
		return result.healthDamage();
	}

	public static float healthAfterDamage(float health, Player target, DamageSource source) {
		if (health <= 0.0F && target instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()
				&& hasReserves(player)) {
			HeartDamageRules.Order order = HeartDamageRules.order(source);
			if (order != HeartDamageRules.Order.BYPASS && (order != HeartDamageRules.Order.SUNDER || getSoulHp(player) > 0.0D || ArmorPenaltyProcedure.chestActive(player))) {
				return SURVIVAL_HEALTH;
			}
		}
		return health;
	}

	private static void checkSurvival(ServerPlayer player) {
		if (player.getHealth() != SURVIVAL_HEALTH || hasReserves(player)) {
			return;
		}
		player.setHealth(0.0F);
		DamageSource source = player.damageSources().generic();
		if (!player.checkTotemDeathProtection(source)) {
			player.die(source);
		}
	}

	public static void onDeath(ServerPlayer player) {
		CursePlayerData.data(player).remove(CursePlayerData.CHEST_HEARTS);
		CursePlayerData.data(player).remove(CursePlayerData.CHEST_COOLDOWN);
		CursePlayerData.setRecoilDebt(player, 0.0D);
		CursePlayerData.removeLegacySoulHearts(player);
		CursePlayerData.removeLegacyCursedHearts(player);
		CursePlayerData.setSoulHeartHp(player, 0.0D);
		CursePlayerData.setCursedHeartHp(player, 0.0D);
		sync(player);
	}

	// Credit the burst to the owner so its kills can trigger sanity penalties.
	private static void burstCursedHearts(ServerPlayer player) {
		double damage = CURSED_HEART_BURST_DAMAGE;
		double radius = CURSED_HEART_BURST_RADIUS;
		if (damage <= 0.0D || radius <= 0.0D || !(player.level() instanceof ServerLevel level)) {
			return;
		}

		DamageSource source = player.damageSources().indirectMagic(player, player);
		double radiusSqr = radius * radius;
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
				player.getBoundingBox().inflate(radius),
				target -> target != player && target.isAlive() && !target.isSpectator()
						&& !(target instanceof Player other && (other.isCreative() || other.isSpectator()))
						&& target.distanceToSqr(player) <= radiusSqr);
		for (LivingEntity target : targets) {
			target.invulnerableTime = 0;
			target.hurt(source, (float) damage);
		}

		level.playSound(null, player, ModSounds.HEART_BURST.get(), SoundSource.PLAYERS, 1.0F, 0.84F);
		level.sendParticles(ModParticles.HEART_BURST.get(), player.getX(), player.getY(0.55D), player.getZ(),
				1, 0, 0, 0, 0);
	}

	private static void markHurt(ServerPlayer player) {
		CursePlayerData.setLastHurtTick(player, player.serverLevel().getGameTime());
	}

	public static void tick(ServerPlayer player) {
		if (player.isSpectator() || player.isDeadOrDying()) {
			return;
		}

		boolean changed = ensureLayers(player);
		checkSurvival(player);
		if (player.isDeadOrDying()) {
			return;
		}
		changed |= ensureSilver(player);
		double max = silverMax(player);
		double current = getSilverHp(player);
		if (current >= max) {
			if (changed) {
				sync(player);
			}
			return;
		}

		long now = player.serverLevel().getGameTime();
		long delay = Math.round(SILVER_REGEN_DELAY_SECONDS * 20.0D);
		if (now - CursePlayerData.getLastHurtTick(player) >= delay) {
			double restored = Math.min(max - current, SILVER_REGEN_PER_SECOND);
			if (restored > 0.0D) {
				setSilverHp(player, current + restored);
				changed = true;
			}
		}

		if (changed) {
			sync(player);
		}
	}

	private static void removeLegacyHealthModifiers(ServerPlayer player) {
		AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null) {
			return;
		}
		maxHealth.removeModifier(LEGACY_SOUL_HEALTH_ID);
		maxHealth.removeModifier(LEGACY_CURSED_HEALTH_ID);
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	public static void refreshPlayer(ServerPlayer player) {
		removeLegacyHealthModifiers(player);
		ensureLayers(player);
		ensureSilver(player);
		checkSurvival(player);
		sync(player);
	}

	public static void copyOnClone(ServerPlayer original, ServerPlayer replacement, boolean wasDeath) {
		CursePlayerData.setRecoilDebt(replacement, wasDeath ? 0.0D : CursePlayerData.getRecoilDebt(original));
		CursePlayerData.removeLegacySoulHearts(replacement);
		CursePlayerData.removeLegacyCursedHearts(replacement);
		CursePlayerData.setSoulHeartHp(replacement, wasDeath ? 0.0D : getSoulHp(original));
		CursePlayerData.setCursedHeartHp(replacement, wasDeath ? 0.0D : getCursedHp(original));

		if (!wasDeath) {
			replacement.setHealth(original.getHealth());
			if (chestHearts(original)) {
				CursePlayerData.data(replacement).putBoolean(CursePlayerData.CHEST_HEARTS, true);
			}
		}

		if (!wasDeath && CursePlayerData.hasSilverHeart(original)) {
			CursePlayerData.setSilverHeartHp(replacement, getSilverHp(original));
		} else {
			CursePlayerData.removeSilverHeartHp(replacement);
		}
		CursePlayerData.setLastHurtTick(replacement, 0L);
	}

	public static void sync(ServerPlayer player) {
		if (player == null || player.connection == null) {
			return;
		}
		CurseslegacyMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player),
				new HeartsSyncMessage((float) getSoulHp(player), (float) soulHeartHp(),
						(float) getCursedHp(player), (float) cursedHeartHp(),
						(float) getSilverHp(player), (float) silverMax(player),
						(float) CursePlayerData.getRecoilDebt(player), chestHearts(player)));
	}
}
