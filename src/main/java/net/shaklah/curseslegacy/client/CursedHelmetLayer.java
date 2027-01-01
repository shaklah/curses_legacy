package net.shaklah.curseslegacy.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.item.CursedItem;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class CursedHelmetLayer {
	private CursedHelmetLayer() {}

	@SubscribeEvent
	public static void hideCoveredParts(RenderPlayerEvent.Pre event) {
		var player = event.getEntity();
		if (player.isSpectator()) {
			return;
		}
		PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
		if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof CursedItem.Helmet) {
			model.head.visible = false;
			model.hat.visible = false;
		}
		if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CursedItem.Chestplate) {
			model.body.visible = false;
			model.jacket.visible = false;
			model.leftArm.visible = false;
			model.rightArm.visible = false;
			model.leftSleeve.visible = false;
			model.rightSleeve.visible = false;
		}
	}
}
