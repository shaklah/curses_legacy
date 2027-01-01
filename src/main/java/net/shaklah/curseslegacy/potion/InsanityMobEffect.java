package net.shaklah.curseslegacy.potion;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.client.InsanityEffectClientExtensions;
import net.shaklah.curseslegacy.compat.IronsSpellsCompat;
import net.shaklah.curseslegacy.network.HelmetPulseMessage;
import net.minecraftforge.network.PacketDistributor;
import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.hearts.HeartDamageRules;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.shaklah.curseslegacy.util.CursePlayerData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.fml.ModList;

import java.util.function.Consumer;
import java.util.Map;
import java.util.WeakHashMap;

public class InsanityMobEffect extends MobEffect {
	private static final Map<ServerPlayer, MobEffectInstance> CONFUSION = new WeakHashMap<>();
	private static final Map<ServerPlayer, MobEffectInstance> DARKNESS = new WeakHashMap<>();
	private static final double INSANITY_CONFUSION_INTERVAL_SECONDS = 18.0D;
	private static final double INSANITY_CONFUSION_DURATION_SECONDS = 3.5D;
	private static final double INSANITY_DRAIN_PERCENT = 0.1D;
	private static final double INSANITY_DRAIN_INTERVAL_SECONDS = 10.0D;
	public InsanityMobEffect() {
		super(MobEffectCategory.HARMFUL, 0x6E0A1C);
	}

	@Override
	public boolean isDurationEffectTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public void applyEffectTick(LivingEntity entity, int amplifier) {
		if (!(entity instanceof ServerPlayer player) || player.connection == null) {
			return;
		}
		if (!SanityManager.affected(player) || !CurseConfig.ENABLE_INSANITY.get()
				|| CursePlayerData.getSanity(player) > SanityManager.ZERO_SANITY_EPSILON) {
			return;
		}

		long now = player.serverLevel().getGameTime();
		CompoundTag data = CursePlayerData.data(player);
		RandomSource random = player.getRandom();

		double confusionDuration = INSANITY_CONFUSION_DURATION_SECONDS;
		if (confusionDuration > 0.0D) {
			if (!data.contains(CursePlayerData.INSANITY_NEXT_CONFUSION)) {
				data.putLong(CursePlayerData.INSANITY_NEXT_CONFUSION, now + nextConfusionDelay(random));
			} else if (now >= data.getLong(CursePlayerData.INSANITY_NEXT_CONFUSION)) {
				int duration = Math.max(1, (int) Math.round(confusionDuration * 20.0D));
				MobEffectInstance existing = player.getEffect(MobEffects.CONFUSION);
				if (existing == null || existing.getDuration() < duration) {
					applyTransientEffect(player, new MobEffectInstance(MobEffects.CONFUSION, duration, 0, true, false, false));
				}
				data.putLong(CursePlayerData.INSANITY_NEXT_CONFUSION, now + nextConfusionDelay(random));
			}
		}

		double drainPercent = INSANITY_DRAIN_PERCENT;
		if (drainPercent > 0.0D) {
			if (!data.contains(CursePlayerData.INSANITY_NEXT_DRAIN)) {
				// The first drain pulse is immediate.
				drainPulse(player, drainPercent);
				data.putLong(CursePlayerData.INSANITY_NEXT_DRAIN, now + drainDelay());
			} else if (now >= data.getLong(CursePlayerData.INSANITY_NEXT_DRAIN)) {
				drainPulse(player, drainPercent);
				data.putLong(CursePlayerData.INSANITY_NEXT_DRAIN, now + drainDelay());
			}
		}
	}

	private static void drainPulse(ServerPlayer player, double percent) {
		drainHealth(player, percent);
		if (SanityManager.helmetActive(player)) {
			CurseslegacyMod.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
					new HelmetPulseMessage(player.getId()));
		}
		if (ModList.get().isLoaded(CurseslegacyMod.IRONS_SPELLBOOKS_MOD_ID)) {
			IronsSpellsCompat.onInsanityPulse(player, percent);
		}
	}

	private static long drainDelay() {
		double seconds = Math.max(1.0D, INSANITY_DRAIN_INTERVAL_SECONDS);
		return Math.round(seconds * 20.0D);
	}

	private static void drainHealth(ServerPlayer player, double percent) {
		if (player.isDeadOrDying() || player.isCreative() || player.isSpectator()) {
			return;
		}
		double health = HeartManager.currentHealth(player);
		if (health <= 1.0F) {
			return;
		}
		float amount = (float) Math.min(Math.max(1.0D, health * percent), health - 1.0D);
		player.invulnerableTime = 0;
		player.hurt(HeartDamageRules.insanity(player.damageSources().magic()), amount);
	}

	private static long nextConfusionDelay(RandomSource random) {
		double base = INSANITY_CONFUSION_INTERVAL_SECONDS;
		double seconds = base * (0.75D + random.nextDouble() * 0.5D);
		return Math.max(20L, Math.round(seconds * 20.0D));
	}

	@Override
	public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
		consumer.accept(InsanityEffectClientExtensions.create());
	}

	public static void applyTransientEffect(ServerPlayer player, MobEffectInstance effect) {
		if (player.addEffect(effect) && player.getEffect(effect.getEffect()) == effect) {
			(effect.getEffect() == MobEffects.CONFUSION ? CONFUSION : DARKNESS).put(player, effect);
		}
	}

	public static void clearTransientEffects(ServerPlayer player) {
		clearEffect(player, CONFUSION.remove(player));
		clearEffect(player, DARKNESS.remove(player));
	}

	private static void clearEffect(ServerPlayer player, MobEffectInstance effect) {
		if (effect != null && player.getEffect(effect.getEffect()) == effect) {
			player.removeEffect(effect.getEffect());
		}
	}

	public static void clearTimers(ServerPlayer player) {
		CompoundTag data = CursePlayerData.data(player);
		if (!data.contains(CursePlayerData.INSANITY_NEXT_CONFUSION)
				&& !data.contains(CursePlayerData.INSANITY_NEXT_DRAIN)
				&& !data.contains(CursePlayerData.INSANITY_MANA_BLOCK_UNTIL)) {
			return;
		}
		data.remove(CursePlayerData.INSANITY_NEXT_CONFUSION);
		data.remove(CursePlayerData.INSANITY_NEXT_DRAIN);
		data.remove(CursePlayerData.INSANITY_MANA_BLOCK_UNTIL);
	}
}
