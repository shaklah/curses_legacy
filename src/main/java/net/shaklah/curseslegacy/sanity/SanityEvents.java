package net.shaklah.curseslegacy.sanity;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.init.ModTags;
import net.shaklah.curseslegacy.util.CursePlayerData;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID)
public final class SanityEvents {
	public static final float SWEET_FOOD_GAIN = 1.0F;
	private static final float SLEEP_GAIN = 10.0F;
	private static final float TAME_GAIN = 5.0F;
	private static final float KILL_PET_LOSS = 10.0F;
	private static final float KILL_VILLAGER_LOSS = 10.0F;
	private static final double VISION_RANGE = 20.0D;
	private SanityEvents() {
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
			return;
		}
		if (player.tickCount % 20 == 0 || player.isCreative() || player.isSpectator()) {
			SanityManager.tickPlayer(player);
		}
	}

	@SubscribeEvent
	public static void onLivingDeath(LivingDeathEvent event) {
		LivingEntity victim = event.getEntity();
		boolean pet = isPet(victim);
		boolean villager = victim instanceof AbstractVillager;
		if (!pet && !villager || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
			return;
		}
		if (player.isSpectator() || player.isDeadOrDying()) {
			return;
		}

		float loss = pet ? KILL_PET_LOSS : KILL_VILLAGER_LOSS;
		if (loss <= 0.0F) {
			return;
		}

		if (SanityVision.canSee(player, victim, VISION_RANGE)) {
			SanityManager.addSanity(player, -loss);
		}
	}

	@SubscribeEvent
	public static void onAnimalTame(AnimalTameEvent event) {
		if (event.getTamer() instanceof ServerPlayer player) {
			SanityManager.addSanity(player, TAME_GAIN);
		}
	}

	@SubscribeEvent
	public static void onFoodFinished(LivingEntityUseItemEvent.Finish event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) {
			return;
		}
		ItemStack stack = event.getItem();
		if (!stack.isEmpty() && stack.isEdible() && stack.is(ModTags.SWEET_FOODS)) {
			SanityManager.addSanity(player, SWEET_FOOD_GAIN);
		}
	}

	// Cake is consumed through block interaction, outside the item-finish event.
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onCakeEaten(PlayerInteractEvent.RightClickBlock event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) {
			return;
		}
		if (event.getHand() != InteractionHand.MAIN_HAND || player.isShiftKeyDown()) {
			return;
		}
		if (event.isCanceled() || event.getUseBlock() == Event.Result.DENY) {
			return;
		}
		BlockState state = event.getLevel().getBlockState(event.getPos());
		if (state.getBlock() instanceof CakeBlock && player.canEat(true)) {
			SanityManager.addSanity(player, SWEET_FOOD_GAIN);
		}
	}

	@SubscribeEvent
	public static void onSleepInBed(PlayerSleepInBedEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && event.getResultStatus() == null) {
			CursePlayerData.data(player).putLong(CursePlayerData.SLEEP_START_DAY,
					player.serverLevel().getDayTime() / 24000L);
		}
	}

	@SubscribeEvent
	public static void onWakeUp(PlayerWakeUpEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}

		CompoundTag data = CursePlayerData.data(player);
		// Use the bedtime day because successful sleep advances the clock to the next day.
		long day = data.contains(CursePlayerData.SLEEP_START_DAY)
				? data.getLong(CursePlayerData.SLEEP_START_DAY)
				: player.serverLevel().getDayTime() / 24000L;
		data.remove(CursePlayerData.SLEEP_START_DAY);
		if (event.wakeImmediately()) {
			return;
		}
		if (data.contains(CursePlayerData.LAST_SLEEP_DAY) && data.getLong(CursePlayerData.LAST_SLEEP_DAY) == day) {
			return;
		}
		data.putLong(CursePlayerData.LAST_SLEEP_DAY, day);
		SanityManager.addSanity(player, SLEEP_GAIN);
	}

	@SubscribeEvent
	public static void onClone(PlayerEvent.Clone event) {
		if (event.isWasDeath()) {
			CursePlayerData.copyOnDeath(event.getOriginal(), event.getEntity());
		}
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			SanityManager.sync(player);
		}
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			SanityManager.sync(player);
		}
	}

	@SubscribeEvent
	public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			SanityManager.sync(player);
		}
	}

	private static boolean isPet(Entity entity) {
		if (entity instanceof TamableAnimal tame) {
			return tame.isTame();
		}
		if (entity instanceof AbstractHorse horse) {
			return horse.isTamed();
		}
		return false;
	}
}
