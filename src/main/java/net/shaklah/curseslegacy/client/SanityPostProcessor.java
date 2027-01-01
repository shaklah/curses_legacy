package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.AbstractUniform;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.config.CurseConfig;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class SanityPostProcessor {
	private static final String SANITY_PASS = CurseslegacyMod.MODID + ":sanity";
	private static final String CHROMATIC_PASS = CurseslegacyMod.MODID + ":chromatic";

	private static final String U_DESATURATE = "DesaturateFactor";
	private static final String U_SPREAD = "SpreadFactor";
	private static final String U_DARKEN = "DarkenFactor";
	private static final String U_TINT = "TintFactor";
	private static final String U_TINT_COLOR = "TintColor";
	private static final String U_PULSE = "Pulse";
	private static final String U_FACTOR = "Factor";
	private static final String U_CHROMA = "Chroma";

	private static final Matrix4f ORTHO_MATRIX = new Matrix4f();

	private static TextureTarget swapTarget;
	private static TextureTarget entityColors;
	private static boolean captured;
	private static PostPass sanityPass;
	private static PostPass chromaticPass;

	// Latch errors to avoid logging the same shader failure every frame.
	private static boolean disabled;
	private static boolean loggedReady;

	private SanityPostProcessor() {
	}

	static boolean needsPaletteMask() {
		Minecraft minecraft = Minecraft.getInstance();
		return !disabled && minecraft.player != null && minecraft.level != null && !minecraft.options.hideGui
				&& InsanityClientEffects.activePlayer() && ClientSanityData.hasValue()
				&& CurseConfig.ENABLE_HUD.get() && CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()
				&& CurseConfig.ENABLE_SCREEN_SHADERS.get()
				&& Math.max(InsanityClientEffects.screenPressure(), InsanityClientEffects.intensity()) > 0.001F;
	}

	public static void reset() {
		captured = false;
		if (entityColors != null) {
			entityColors.destroyBuffers();
			entityColors = null;
		}
		if (sanityPass != null) {
			try {
				sanityPass.close();
			} catch (Throwable ignored) {
			}
			sanityPass = null;
		}
		if (chromaticPass != null) {
			try {
				chromaticPass.close();
			} catch (Throwable ignored) {
			}
			chromaticPass = null;
		}
		if (swapTarget != null) {
			try {
				swapTarget.destroyBuffers();
			} catch (Throwable ignored) {
			}
			swapTarget = null;
		}
		disabled = false;
		loggedReady = false;
	}

	@SubscribeEvent
	public static void captureEntityColors(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		captured = false;
		Minecraft minecraft = Minecraft.getInstance();
		RenderTarget particles = minecraft.levelRenderer.getParticlesTarget();
		if (particles == null || !needsPaletteMask()) return;
		RenderTarget main = minecraft.getMainRenderTarget();
		if (main.width <= 0 || main.height <= 0) return;
		try {
			if (entityColors == null) {
				entityColors = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
			} else if (entityColors.width != main.width || entityColors.height != main.height) {
				entityColors.resize(main.width, main.height, Minecraft.ON_OSX);
			}
			// Fabulous compositing replaces the alpha channel of the main target.
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, entityColors.frameBufferId);
			GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
					GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
			captured = true;
		} finally {
			particles.bindWrite(true);
		}
	}

	@SubscribeEvent
	public static void onRenderGuiPre(RenderGuiEvent.Pre event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!needsPaletteMask()) return;

		float pressure = InsanityClientEffects.screenPressure();
		float insanity = InsanityClientEffects.intensity();
		RenderTarget main = minecraft.getMainRenderTarget();
		float distortion = minecraft.options.screenEffectScale().get().floatValue();
		if (!ensureReady(minecraft, main, distortion > 0.0F)) {
			return;
		}

		try {
			float heartbeat = InsanityClientEffects.heartbeatPulse(Util.getMillis()) * distortion;
			applySanityUniforms(pressure, insanity, heartbeat);
			RenderTarget particles = minecraft.levelRenderer.getParticlesTarget();
			RenderTarget entities = captured && particles != null ? entityColors : main;
			sanityPass.getEffect().setSampler("EntitySampler", entities::getColorTextureId);
			sanityPass.getEffect().setSampler("ParticleSampler", particles == null ? main::getColorTextureId
					: particles::getColorTextureId);
			sanityPass.getEffect().safeGetUniform("SeparateParticles").set(particles == null ? 0F : 1F);
			sanityPass.process(event.getPartialTick());
			if (distortion > 0.0F) {
				chromaticPass.getEffect().safeGetUniform(U_PULSE).set(heartbeat);
				chromaticPass.getEffect().safeGetUniform(U_FACTOR).set((0.52F * pressure + 0.42F * insanity) * distortion);
				chromaticPass.getEffect().safeGetUniform(U_CHROMA).set(1.0F - insanity);
				chromaticPass.process(event.getPartialTick());
			} else {
				copyColorToMain(main);
			}
		} catch (Throwable failure) {
			disable(failure);
			return;
		} finally {
			// PostPass unbinds its output, so restore the main target and viewport before drawing the HUD.
			main.bindWrite(true);
		}
	}

	private static void copyColorToMain(RenderTarget main) {
		GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, swapTarget.frameBufferId);
		GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
		GlStateManager._glBlitFrameBuffer(0, 0, swapTarget.width, swapTarget.height,
				0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
	}

	private static boolean ensureReady(Minecraft minecraft, RenderTarget main, boolean chromatic) {
		if (main == null || main.width <= 0 || main.height <= 0) {
			return false;
		}
		try {
			if (sanityPass == null) {
				swapTarget = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
				swapTarget.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
				sanityPass = new PostPass(minecraft.getResourceManager(), SANITY_PASS, main, swapTarget);
				updateOrtho(main);
			}
			if (swapTarget.width != main.width || swapTarget.height != main.height) {
				swapTarget.resize(main.width, main.height, Minecraft.ON_OSX);
				updateOrtho(main);
			}
			if (chromatic && chromaticPass == null) {
				chromaticPass = new PostPass(minecraft.getResourceManager(), CHROMATIC_PASS, swapTarget, main);
				chromaticPass.setOrthoMatrix(ORTHO_MATRIX);
			}
			if (!loggedReady) {
				loggedReady = true;
				CurseslegacyMod.LOGGER.info("Sanity post-processing ready ({})", SANITY_PASS);
			}
			return true;
		} catch (Throwable failure) {
			disable(failure);
			return false;
		}
	}

	private static void updateOrtho(RenderTarget main) {
		ORTHO_MATRIX.setOrtho(0.0F, (float) main.width, 0.0F, (float) main.height, 0.1F, 1000.0F);
		if (sanityPass != null) {
			sanityPass.setOrthoMatrix(ORTHO_MATRIX);
		}
		if (chromaticPass != null) {
			chromaticPass.setOrthoMatrix(ORTHO_MATRIX);
		}
	}

	private static void disable(Throwable failure) {
		if (!disabled) {
			CurseslegacyMod.LOGGER.warn("Sanity screen post-processing disabled: the shader pipeline failed", failure);
		}
		reset();
		disabled = true;
	}

	private static void applySanityUniforms(float pressure, float insanity, float heartbeat) {
		float desaturate = Mth.lerp(insanity, 0.86F * pressure, 1.0F);
		float spread = 0.26F * pressure + 0.30F * insanity;
		float darken = 0.07F * pressure + 0.16F * insanity + 0.045F * heartbeat * insanity;
		float tint = 0.29F * pressure * (1.0F - insanity);

		sanityPass.getEffect().safeGetUniform(U_DESATURATE).set(desaturate);
		sanityPass.getEffect().safeGetUniform(U_SPREAD).set(spread);
		sanityPass.getEffect().safeGetUniform(U_DARKEN).set(darken);
		sanityPass.getEffect().safeGetUniform(U_TINT).set(tint);
		AbstractUniform tintColor = sanityPass.getEffect().safeGetUniform(U_TINT_COLOR);
		tintColor.set(0.52F, 0.19F, 0.28F);
	}
}
