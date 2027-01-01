package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.systems.RenderSystem;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.config.CurseConfig;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SanityVignetteOverlay implements IGuiOverlay {
	private static final ResourceLocation TEXTURE = new ResourceLocation(CurseslegacyMod.MODID,
			"textures/gui/sanity_vignette.png");
	private static final ResourceLocation CAPILLARIES = new ResourceLocation(CurseslegacyMod.MODID,
			"textures/gui/sanity_capillaries.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int CAPILLARY_WIDTH = 320;
	private static final int CAPILLARY_LAYER_HEIGHT = 180;
	private static final int CAPILLARY_LAYERS = 6;

	@SubscribeEvent
	public static void registerOverlay(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "sanity_vignette", new SanityVignetteOverlay());
	}

	// Vanilla does not reload these passes, so release them when resources reload.
	@SubscribeEvent
	public static void registerReloadListener(RegisterClientReloadListenersEvent event) {
		event.registerReloadListener((ResourceManagerReloadListener) resourceManager -> Minecraft.getInstance()
				.execute(() -> {
					SanityPostProcessor.reset();
					ClientSanitySounds.reset();
				}));
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!CurseConfig.ENABLE_HUD.get() || !CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()
				|| minecraft.player == null || minecraft.options.hideGui
				|| !InsanityClientEffects.activePlayer() || !ClientSanityData.hasValue()) {
			return;
		}

		float pressure = InsanityClientEffects.screenPressure();
		float insanity = InsanityClientEffects.intensity();
		long now = Util.getMillis();
		float distortion = minecraft.options.screenEffectScale().get().floatValue();
		float capillaryPulse = ClientSanityData.capillaryPulse(now) * distortion;
		if (Math.max(Math.max(pressure, insanity), capillaryPulse) <= 0.001F) {
			return;
		}
		float pulse = InsanityClientEffects.heartbeatPulse(now) * distortion;
		float alpha = pressure * (0.19F + 0.23F * pressure) + insanity * (0.27F + 0.055F * pulse);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		try {
			if (alpha > 0.001F) {
				graphics.setColor(Mth.lerp(insanity, 0.11F, 0.022F), Mth.lerp(insanity, 0.036F, 0.020F),
						Mth.lerp(insanity, 0.062F, 0.027F), alpha);
				graphics.blit(TEXTURE, 0, 0, width, height, 0.0F, 0.0F,
						TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
			}
			for (int layer = 0; layer < CAPILLARY_LAYERS; layer++) {
				float beat = ClientSanitySounds.heartbeatPulse(now, 0.033F * layer) * distortion;
				float coverage = pressure * Mth.lerp(pressure, 0.10F, 0.49F)
						+ 0.58F * insanity + 0.032F * beat * pressure;
				coverage = Math.max(coverage, 0.60F * capillaryPulse);
				float shown = Mth.clamp((coverage - (0.05F + 0.15F * layer)) / 0.25F, 0.0F, 1.0F);
				float strength = shown * shown * (3.0F - 2.0F * shown);
				float opacity = strength * Math.max(0.34F + 0.24F * pressure + 0.24F * insanity + 0.09F * beat, 0.71F * capillaryPulse);
				int v = layer * CAPILLARY_LAYER_HEIGHT;
				blitCapillaries(graphics, width, height, 0, v, opacity);
				float glint = Mth.clamp((beat - 0.20F) / 0.80F, 0.0F, 1.0F);
				float highlight = glint * (0.25F + 0.16F * pressure + 0.31F * insanity);
				blitCapillaries(graphics, width, height, CAPILLARY_WIDTH, v,
						strength * Math.max(highlight, 0.65F * capillaryPulse));
			}
		} finally {
			graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
			RenderSystem.disableBlend();
		}
	}

	private static void blitCapillaries(GuiGraphics graphics, int width, int height, int u, int v, float alpha) {
		if (alpha <= 0.004F) {
			return;
		}
		graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(CAPILLARIES, 0, 0, width, height, u, v,
				CAPILLARY_WIDTH, CAPILLARY_LAYER_HEIGHT, CAPILLARY_WIDTH * 2, CAPILLARY_LAYER_HEIGHT * CAPILLARY_LAYERS);
	}
}
