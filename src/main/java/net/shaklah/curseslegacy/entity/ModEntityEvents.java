package net.shaklah.curseslegacy.entity;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.init.CurseslegacyModEntities;

import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// Entity attributes must be registered on both physical sides.
@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntityEvents {
	private ModEntityEvents() {
	}

	@SubscribeEvent
	public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
		event.put(CurseslegacyModEntities.NIGHTMARE_HOUND.get(), NightmareHound.createAttributes().build());
	}
}
