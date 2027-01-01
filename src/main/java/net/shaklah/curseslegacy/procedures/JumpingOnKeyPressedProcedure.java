package net.shaklah.curseslegacy.procedures;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.minecraft.world.entity.player.Player;

public class JumpingOnKeyPressedProcedure {
	public static void execute(Player player) {
		if (player.onGround() || !WingFlight.canUse(player)) {
			return;
		}
		var chest = CurseslegacyModItems.CURSED_CHESTPLATE.get();
		if (player.getCooldowns().isOnCooldown(chest)
				|| !WingFlight.hasSpace(player, true)) {
			return;
		}
		WingFlight.jump(player, true, ArmorPenaltyProcedure.sprintHeld(player));
		player.hurtMarked = true;
		player.getCooldowns().addCooldown(chest, WingFlight.AIR_JUMP_COOLDOWN);
	}
}
