package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.config.CurseConfig;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class InsanityClientEffects {
	private static final float ZERO_SANITY_EPSILON = 1.0E-4F;
	private static final long TRANSITION_MS = 1500L;
	private static final float SCREEN_EFFECT_ONSET = 60.0F;
	private static final Ramp PRESSURE = new Ramp();
	private static final Ramp LOW_SEVERITY = new Ramp();
	private static final Ramp INSANITY = new Ramp();

	private InsanityClientEffects() {
	}

	public static float intensity() {
		return INSANITY.value(Util.getMillis());
	}

	public static void reset() {
		PRESSURE.reset();
		LOW_SEVERITY.reset();
		INSANITY.reset();
		ClientSanityData.clearPulse();
		SanityHallucinations.reset();
	}

	public static boolean isZeroSanity() {
		return ClientSanityData.hasValue() && ClientSanityData.sanity() <= ZERO_SANITY_EPSILON;
	}

	public static float lowSeverity() {
		return LOW_SEVERITY.value(Util.getMillis());
	}

	public static float screenPressure() {
		return PRESSURE.value(Util.getMillis());
	}

	private static void updateTargets(long now) {
		float sanity = ClientSanityData.sanity();
		float onset = Math.min(ClientSanityData.maxSanity(), SCREEN_EFFECT_ONSET);
		float threshold = CurseConfig.LOW_SANITY_THRESHOLD.get().floatValue();
		float low = threshold > 0.0F ? Mth.clamp(1.0F - sanity / threshold, 0.0F, 1.0F) : 0.0F;
		PRESSURE.target(now, Mth.clamp(1.0F - sanity / onset, 0.0F, 1.0F));
		LOW_SEVERITY.target(now, low * low * (3.0F - 2.0F * low));
		INSANITY.target(now, isZeroSanity() ? 1.0F : 0.0F);
	}

	public static float heartbeatPulse(long now) {
		return ClientSanitySounds.heartbeatPulse(now);
	}

	static boolean activePlayer() {
		var player = Minecraft.getInstance().player;
		return player != null && !player.isCreative() && !player.isSpectator() && !player.isDeadOrDying();
	}

	private static boolean visualsEnabled() {
		return CurseConfig.ENABLE_HUD.get() && CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()
				&& ClientSanityData.hasValue() && activePlayer();
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		if (!visualsEnabled()) {
			reset();
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.isPaused()) {
			return;
		}
		long now = Util.getMillis();
		updateTargets(now);
		SanityHallucinations.tick(minecraft, LOW_SEVERITY.value(now), INSANITY.value(now));
	}

	@SubscribeEvent
	public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
		float intensity = intensity();
		if (intensity <= 0.001F) {
			return;
		}
		double t = Util.getMillis() / 1000.0D;
		float strength = intensity * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
		float roll = (float) (Math.sin(t * 0.85D) * 0.23D);
		float yaw = (float) (Math.sin(t * 1.1D + 0.5D) * 0.055D);
		float pitch = (float) (Math.sin(t * 1.7D + 2.1D) * 0.045D);
		event.setRoll(event.getRoll() + roll * strength);
		event.setYaw(event.getYaw() + yaw * strength);
		event.setPitch(event.getPitch() + pitch * strength);
	}

	@SubscribeEvent
	public static void onComputeFov(ViewportEvent.ComputeFov event) {
		if (!event.usedConfiguredFov()) {
			return;
		}
		double t = Util.getMillis() / 1000.0D;
		double strength = intensity() * Minecraft.getInstance().options.screenEffectScale().get();
		double renderedFov = event.getFOV() * (1.0D + 0.003D * strength * Math.sin(t * 2.1D));
		event.setFOV(renderedFov);
		SanityHallucinations.setFov(renderedFov);
	}

	private static final class Ramp {
		private float start;
		private float target;
		private long startedAt;

		void reset() {
			start = 0.0F;
			target = 0.0F;
			startedAt = 0L;
		}

		void target(long now, float next) {
			if (next != target) {
				start = value(now);
				target = next;
				startedAt = now;
			}
		}

		float value(long now) {
			float progress = Mth.clamp((now - startedAt) / (float) TRANSITION_MS, 0.0F, 1.0F);
			return Mth.lerp(progress * progress * (3.0F - 2.0F * progress), start, target);
		}
	}
}
