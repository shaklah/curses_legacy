package net.shaklah.curseslegacy.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.procedures.WingFlight;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.shaklah.curseslegacy.network.JumpingMessage;
import net.shaklah.curseslegacy.network.WingBeatMessage;
import net.shaklah.curseslegacy.network.FastFallMessage;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class CursedJumpEvents {
	private static boolean jumpHeld;
	private static boolean airJumpBlocked;

	static boolean airJumpBlocked() {
		return airJumpBlocked;
	}
	private static LocalPlayer sprintPlayer;
	private static final WeakHashMap<LivingEntity, Beat> BEATS = new WeakHashMap<>();

	record Beat(int tick, WingBeatMessage.Kind kind, float yaw) {}

	public static void onJumpConfirmed(WingBeatMessage message) {
		var level = Minecraft.getInstance().level;
		if (level != null && level.getEntity(message.entityId()) instanceof LivingEntity living) {
			BEATS.put(living, new Beat(living.tickCount, message.kind(), message.yaw()));
		}
	}

	static Beat beat(LivingEntity living) {
		return BEATS.get(living);
	}

	static boolean sprintHeld(LocalPlayer player) {
		return player == sprintPlayer;
	}

	@SubscribeEvent
	public static void onJump(LivingEvent.LivingJumpEvent event) {
		if (event.getEntity() instanceof LocalPlayer player && WingFlight.canUse(player)
				&& WingFlight.hasSpace(player, player.isShiftKeyDown() || sprintHeld(player))) {
			WingFlight.jump(player, false, sprintHeld(player));
		}
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		Minecraft minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		if (event.phase == TickEvent.Phase.END) {
			airJumpBlocked = false;
			if (player != null && !player.onGround() && WingFlight.canUse(player)) {
				boolean hovering = player.isShiftKeyDown();
				if (hovering || !player.getCooldowns().isOnCooldown(CurseslegacyModItems.CURSED_CHESTPLATE.get())) {
					airJumpBlocked = !WingFlight.hasSpace(player, true);
					if (hovering && !airJumpBlocked) WingFlight.hover(player);
				}
			}
			return;
		}
		boolean sprint = player != null && minecraft.screen == null && minecraft.options.keySprint.isDown()
				&& WingFlight.canUse(player);
		if (sprintPlayer != (sprint ? player : null)) {
			if (player != null && (sprint || sprintPlayer == player)) {
				CurseslegacyMod.PACKET_HANDLER.sendToServer(new FastFallMessage(sprint));
			}
			sprintPlayer = sprint ? player : null;
		}
		boolean pressed = minecraft.screen == null && minecraft.options.keyJump.isDown();
		if (pressed && !jumpHeld && player != null && !player.onGround() && WingFlight.canUse(player)
				&& WingFlight.hasSpace(player, true)) {
			CurseslegacyMod.PACKET_HANDLER.sendToServer(new JumpingMessage());
		}
		jumpHeld = pressed;
	}
}
