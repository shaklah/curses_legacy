package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.init.CurseslegacyModEntities;
import net.shaklah.curseslegacy.init.ModParticles;
import net.shaklah.curseslegacy.client.model.Modelcursedarmor;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientEntityRenderers {
	private ClientEntityRenderers() {
	}

	@SubscribeEvent
	public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
		event.registerLayerDefinition(Modelcursedarmor.LAYER_LOCATION, Modelcursedarmor::createBodyLayer);
		event.registerLayerDefinition(NightmareHoundModel.LAYER, NightmareHoundModel::createLayer);
	}

	@SubscribeEvent
	public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
		for (String skin : event.getSkins()) {
			if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
				renderer.addLayer(new HelmetFireLayer(renderer));
				renderer.addLayer(new ChestplateHeartLayer(renderer));
				renderer.addLayer(new PhantomWingLayer(renderer));
			}
		}
	}

	@SubscribeEvent
	public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(CurseslegacyModEntities.NIGHTMARE_HOUND.get(), NightmareHoundRenderer::new);
	}

	@SubscribeEvent
	public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
		event.registerSpecial(ModParticles.HEART_BURST.get(), (type, level, x, y, z, dx, dy, dz) ->
				new HeartBurstParticle(level, x, y, z));
		event.registerSpecial(ModParticles.HEART_SHARD.get(), (type, level, x, y, z, dx, dy, dz) ->
				new HeartShardParticle(level, x, y, z, dx, dy, dz));
		registerCurse(event, ModParticles.CURSEABSORB.get(), false);
		registerCurse(event, ModParticles.CURSEABSORBLIT.get(), false);
		registerCurse(event, ModParticles.CURSEDBLAST.get(), true);
		registerCurse(event, ModParticles.CURSEDBLASTLIT.get(), true);
		event.registerSpecial(ModParticles.HOUND_SMOKE.get(), (type, level, x, y, z, dx, dy, dz) ->
				new HoundSmokeParticle(level, x, y, z, dx, dy, dz));
		event.registerSpecial(ModParticles.HOUND_ASH.get(), (type, level, x, y, z, dx, dy, dz) ->
				new HoundAshParticle(level, x, y, z));
	}

	private static void registerCurse(RegisterParticleProvidersEvent event, SimpleParticleType type,
			boolean blast) {
		event.registerSpriteSet(type, sprites ->
				(ignored, level, x, y, z, power, targetId, attackerId) ->
						CurseParticle.create(level, x, y, z, sprites.get(0, 1), blast, power, (int) targetId, (int) attackerId));
	}
}
