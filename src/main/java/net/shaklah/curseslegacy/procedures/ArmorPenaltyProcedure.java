package net.shaklah.curseslegacy.procedures;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.shaklah.curseslegacy.util.CursePlayerData;
import net.shaklah.curseslegacy.item.CursedEquipment;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class ArmorPenaltyProcedure {
	private static final Set<Player> HOVERING = Collections.newSetFromMap(new WeakHashMap<>());
	private static final Set<Player> SPRINT_HELD = Collections.newSetFromMap(new WeakHashMap<>());

	public static void setSprintHeld(Player player, boolean held) {
		if (held && player.isAlive() && CursedEquipment.hasRing(player)
				&& player.getItemBySlot(EquipmentSlot.CHEST).is(CurseslegacyModItems.CURSED_CHESTPLATE.get())) {
			SPRINT_HELD.add(player);
		} else {
			SPRINT_HELD.remove(player);
		}
	}

	static boolean sprintHeld(Player player) {
		return SPRINT_HELD.contains(player);
	}

	private static final int MAX_SPEED_TICKS = 1200;
	private static final int BURN_INTERVAL = 60;
	private static final int SPEED_EFFECT_DURATION = 10;

	static void execute(Player player, boolean active) {
		CompoundTag data = CursePlayerData.data(player);
		if (!active) {
			SPRINT_HELD.remove(player);
			HOVERING.remove(player);
			data.remove(CursePlayerData.SPEED_TICKS);
			return;
		}
		boolean chest = player.getItemBySlot(EquipmentSlot.CHEST).is(CurseslegacyModItems.CURSED_CHESTPLATE.get());
		boolean leggings = player.getItemBySlot(EquipmentSlot.LEGS).is(CurseslegacyModItems.CURSED_LEGGINGS.get());
		boolean boots = player.getItemBySlot(EquipmentSlot.FEET).is(CurseslegacyModItems.CURSED_BOOTS.get());
		boolean forgiven = (leggings || boots) && CursedEquipment.wearsForgiveness(player);

		if (chest && player instanceof ServerPlayer server) {
			handleChestplate(server);
		} else {
			SPRINT_HELD.remove(player);
			HOVERING.remove(player);
		}

		if (leggings) {
			handleLeggings(player, data, forgiven);
		} else {
			data.remove(CursePlayerData.SPEED_TICKS);
		}

		if (boots) {
			handleBoots(player, forgiven);
		}
	}

	public static boolean chestActive(Player player) {
		return player instanceof ServerPlayer && player.isAlive() && !player.isCreative()
				&& player.getItemBySlot(EquipmentSlot.CHEST).is(CurseslegacyModItems.CURSED_CHESTPLATE.get())
				&& CursedEquipment.hasRing(player);
	}

	public static float exhaustion(float amount, Player player) {
		return chestActive(player) && !CursedEquipment.wearsForgiveness(player) ? amount * 2F : amount;
	}

	private static void handleChestplate(ServerPlayer player) {
		if (!player.isCreative()) HeartManager.tickChest(player, true);

		boolean airborne = !player.onGround() && WingFlight.canUse(player) && WingFlight.hasSpace(player);
		if (airborne && player.isShiftKeyDown() && player.getDeltaMovement().y <= 0D) {
			if (HOVERING.add(player)) WingFlight.playWingSound(player, 0.48F, 1.08F);
			WingFlight.hover(player);
		} else {
			HOVERING.remove(player);
			if (airborne && !player.isShiftKeyDown() && !sprintHeld(player)) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 2, 0, false, false));
			}
		}
	}

	private static void handleLeggings(Player player, CompoundTag data, boolean forgiven) {
		if (!player.isSprinting()) {
			data.remove(CursePlayerData.SPEED_TICKS);
			return;
		}

		int ticks = Math.min(data.getInt(CursePlayerData.SPEED_TICKS) + 1, MAX_SPEED_TICKS);
		data.putInt(CursePlayerData.SPEED_TICKS, ticks);

		int amplifier = Math.min(3, ticks / 100);
		player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SPEED_EFFECT_DURATION, amplifier, false, false));

		if (ticks >= MAX_SPEED_TICKS && !forgiven && player.tickCount % BURN_INTERVAL == 0) {
			player.setSecondsOnFire(3);
		}
	}

	private static void handleBoots(Player player, boolean forgiven) {
		if (player.isInWater()) {
			player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 2, 0, false, false));
		}

		if (player.getBlockStateOn().is(Blocks.POWDER_SNOW) || player.isInPowderSnow) {
			Vec3 movement = player.getDeltaMovement();
			player.setDeltaMovement(movement.x, 0, movement.z);
			player.hurtMarked = true;
		}

		if (player.getTicksFrozen() > 0) {
			player.setTicksFrozen(0);
		}

		if (player.fallDistance >= 3.0F && !forgiven) {
			player.fallDistance = Math.min(player.fallDistance + (float) Math.pow(player.fallDistance, 0.1), 20.0F);
		}
	}
}
