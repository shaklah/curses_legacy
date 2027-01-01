package net.shaklah.curseslegacy.hearts;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.procedures.ArmorPenaltyProcedure;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.server.level.ServerPlayer;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID)
public final class HeartEvents {
	private HeartEvents() {
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
			return;
		}
		if (HeartManager.chestHearts(player) && !ArmorPenaltyProcedure.chestActive(player)) {
			HeartManager.tickChest(player, false);
		}
		if (player.tickCount % 20 == 0) {
			HeartManager.tick(player);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onLivingDeath(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			HeartManager.onDeath(player);
		}
	}

	@SubscribeEvent
	public static void onClone(PlayerEvent.Clone event) {
		if (event.getOriginal() instanceof ServerPlayer original && event.getEntity() instanceof ServerPlayer replacement) {
			HeartManager.copyOnClone(original, replacement, event.isWasDeath());
		}
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			HeartManager.refreshPlayer(player);
		}
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			HeartManager.refreshPlayer(player);
		}
	}

	@SubscribeEvent
	public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			HeartManager.refreshPlayer(player);
		}
	}
}
