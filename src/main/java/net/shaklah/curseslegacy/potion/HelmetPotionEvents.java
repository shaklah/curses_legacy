package net.shaklah.curseslegacy.potion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.sanity.SanityManager;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID)
public final class HelmetPotionEvents {
	private static final double SPLASH_RADIUS = ThrownPotion.SPLASH_RANGE * 1.2D;
	private static final Map<ServerPlayer, CompoundTag> DRINK_TAGS = new WeakHashMap<>();

	private HelmetPotionEvents() {}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void startDrink(LivingEntityUseItemEvent.Start event) {
		if (!(event.getEntity() instanceof Player player)) return;
		ItemStack stack = event.getItem();
		if (!stack.is(Items.POTION) && !(stack.getItem() instanceof SoulPotionItem)) return;
		if (SanityManager.helmetActive(player)) event.setDuration(Math.max(1, event.getDuration() / 2));
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void prepareDrink(LivingEntityUseItemEvent.Tick event) {
		if (event.getDuration() != 1 || !event.getItem().is(Items.POTION)
				|| !(event.getEntity() instanceof ServerPlayer player) || !SanityManager.helmetActive(player)) return;
		ItemStack stack = event.getItem();
		List<MobEffectInstance> effects = PotionUtils.getMobEffects(stack);
		List<MobEffectInstance> boosted = effects.stream().map(HelmetPotionEvents::boost).toList();
		if (boosted.equals(effects)) return;
		// Vanilla consumes this stack immediately after the final use tick.
		DRINK_TAGS.put(player, stack.getTag());
		ItemStack dose = stack.copy();
		PotionUtils.setPotion(dose, Potions.EMPTY);
		dose.removeTagKey(PotionUtils.TAG_CUSTOM_POTION_EFFECTS);
		PotionUtils.setCustomEffects(dose, boosted);
		stack.setTag(dose.getTag());
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void finishDrink(LivingEntityUseItemEvent.Finish event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !DRINK_TAGS.containsKey(player)) return;
		CompoundTag original = DRINK_TAGS.remove(player);
		event.getItem().setTag(original);
		if (event.getResultStack().is(Items.POTION)) event.getResultStack().setTag(original);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void splash(ProjectileImpactEvent event) {
		if (!(event.getProjectile() instanceof ThrownPotion potion) || !potion.getItem().is(Items.SPLASH_POTION)
				|| !(potion.getOwner() instanceof ServerPlayer player) || !SanityManager.helmetActive(player)) return;
		ItemStack stack = potion.getItem();
		List<MobEffectInstance> effects = PotionUtils.getMobEffects(stack);
		if (effects.isEmpty()) return;
		if (event.getImpactResult() != ProjectileImpactEvent.ImpactResult.DEFAULT) return;
		event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
		List<MobEffectInstance> boosted = effects.stream().map(HelmetPotionEvents::boost).toList();
		var direct = event.getRayTraceResult() instanceof EntityHitResult hit ? hit.getEntity() : null;
		var area = potion.getBoundingBox().inflate(SPLASH_RADIUS, SPLASH_RADIUS / 2, SPLASH_RADIUS);
		for (LivingEntity target : potion.level().getEntitiesOfClass(LivingEntity.class, area,
				LivingEntity::isAffectedByPotions)) {
			double distance = potion.distanceTo(target);
			double factor = splashFactor(distance, target == direct);
			if (factor <= 0D) continue;
			for (MobEffectInstance effect : boosted) {
				if (effect.getEffect().isInstantenous()) {
					effect.getEffect().applyInstantenousEffect(potion, player, target, effect.getAmplifier(), factor);
				} else {
					int duration = effect.mapDuration(ticks -> (int) (ticks * factor + 0.5D));
					MobEffectInstance scaled = copy(effect, duration, effect.getAmplifier());
					if (!scaled.endsWithin(20)) target.addEffect(scaled, potion.getEffectSource());
				}
			}
		}
		int visual = PotionUtils.getPotion(stack).hasInstantEffects() ? 2007 : 2002;
		potion.level().levelEvent(visual, potion.blockPosition(), PotionUtils.getColor(stack));
		potion.discard();
	}

	static double splashFactor(double distance, boolean direct) {
		if (distance >= SPLASH_RADIUS) return 0D;
		return direct ? 1D : 1D - distance / SPLASH_RADIUS;
	}

	static MobEffectInstance boost(MobEffectInstance effect) {
		MobEffect type = effect.getEffect();
		int base = effect.getAmplifier();
		int amplifier = base;
		if (type == MobEffects.HEAL || type == MobEffects.HARM || type == MobEffects.REGENERATION
				|| type == MobEffects.POISON || type == MobEffects.WITHER) {
			if (base < 4) amplifier++;
		} else if (type == MobEffects.MOVEMENT_SPEED || type == MobEffects.DAMAGE_BOOST
				|| type == MobEffects.JUMP || type == MobEffects.DIG_SPEED || type == MobEffects.WEAKNESS
				|| type == MobEffects.MOVEMENT_SLOWDOWN || type == MobEffects.ABSORPTION
				|| type == MobEffects.HEALTH_BOOST || type == MobEffects.DAMAGE_RESISTANCE) {
			if (base < 3) amplifier = Math.min(3, (base + 1) * 2 - 1);
		}
		return amplifier == base ? effect : copy(effect, effect.getDuration(), amplifier);
	}

	private static MobEffectInstance copy(MobEffectInstance effect, int duration, int amplifier) {
		MobEffectInstance result = new MobEffectInstance(effect.getEffect(), duration, amplifier,
				effect.isAmbient(), effect.isVisible(), effect.showIcon());
		result.setCurativeItems(effect.getCurativeItems());
		return result;
	}
}
