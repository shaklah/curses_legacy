package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.CurseslegacyMod;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class ClientSanityEvents {
	private ClientSanityEvents() {
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		ClientSanityData.clear();
		ClientHeartData.clear();
		ClientHelmetData.clear();
		InsanityClientEffects.reset();
		SanityPostProcessor.reset();
		ClientSanitySounds.reset();
	}
}
