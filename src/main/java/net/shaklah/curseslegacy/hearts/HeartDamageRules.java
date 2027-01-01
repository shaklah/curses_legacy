package net.shaklah.curseslegacy.hearts;

import net.shaklah.curseslegacy.CurseslegacyMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;

public final class HeartDamageRules {
	public static final ResourceKey<DamageType> SUNDER = ResourceKey.create(Registries.DAMAGE_TYPE,
			new ResourceLocation(CurseslegacyMod.MODID, "sunder"));
	private static final TagKey<DamageType> HEALTH_FIRST = tag("health_first");
	private static final TagKey<DamageType> BYPASS = tag("bypass_hearts");

	enum Order {
		ORDINARY, HEALTH_FIRST, SUNDER, POISON, BYPASS
	}

	private HeartDamageRules() {
	}

	public static DamageSource sunder(Holder<DamageType> type, ServerPlayer attacker, float damage) {
		return new SunderHit(type, attacker, damage);
	}

	public static DamageSource insanity(DamageSource magic) {
		return new InsanityPulse(magic);
	}

	static float limitDamage(DamageSource source, ServerPlayer target, float amount) {
		if (source instanceof SunderHit hit) return Math.min(amount, hit.damage);
		if (source instanceof InsanityPulse) {
			return Math.min(amount, (float) Math.max(0D, HeartManager.currentHealth(target) - 1D));
		}
		return amount;
	}

	private static final class SunderHit extends DamageSource {
		private final float damage;

		private SunderHit(Holder<DamageType> type, ServerPlayer attacker, float damage) {
			super(type, attacker);
			this.damage = damage;
		}
	}

	private static final class InsanityPulse extends DamageSource {
		private InsanityPulse(DamageSource magic) {
			super(magic.typeHolder());
		}
	}

	public static DamageSource recoil(Holder<DamageType> type) {
		return new SunderRecoil(type);
	}

	static boolean isRecoil(DamageSource source) {
		return source instanceof SunderRecoil;
	}

	private static final class SunderRecoil extends DamageSource {
		private SunderRecoil(Holder<DamageType> type) {
			super(type);
		}
	}

	public static float absorptionForDamage(float absorption, DamageSource source) {
		return source.is(SUNDER) ? 0.0F : absorption;
	}

	public static float remainingAbsorption(float remaining, LivingEntity target, DamageSource source) {
		return source.is(SUNDER) ? target.getAbsorptionAmount() : remaining;
	}

	private static TagKey<DamageType> tag(String name) {
		return TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(CurseslegacyMod.MODID, name));
	}

	static Order order(DamageSource source) {
		if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(BYPASS)) {
			return Order.BYPASS;
		}
		Order specific = specificSourceRule(source);
		if (specific != null) {
			return specific;
		}
		return source.is(HEALTH_FIRST) ? Order.HEALTH_FIRST : Order.ORDINARY;
	}

	private static Order specificSourceRule(DamageSource source) {
		if (source.is(SUNDER)) {
			return Order.SUNDER;
		}
		return source instanceof PoisonTick ? Order.POISON : null;
	}

	// Vanilla reuses the same magic source for unrelated effects.
	public static DamageSource effectSource(DamageSource source, MobEffect effect, LivingEntity target) {
		if (target instanceof ServerPlayer && effect == MobEffects.POISON && source.is(DamageTypes.MAGIC)) {
			return new PoisonTick(source);
		}
		return source;
	}

	private static final class PoisonTick extends DamageSource {
		private PoisonTick(DamageSource source) {
			super(source.typeHolder());
		}
	}
}
