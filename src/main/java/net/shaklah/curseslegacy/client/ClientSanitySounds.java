package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.client.SanityCueScheduler.Cue;
import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.init.ModSounds;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class ClientSanitySounds {
	private static final double INSANITY_SOUND_INTERVAL_MIN_SECONDS = 4.0D;
	private static final double INSANITY_SOUND_INTERVAL_MAX_SECONDS = 9.0D;
	private static final float SILENT = 0.002F;
	private static final float HEARTBEAT_MAX_VOLUME = 0.90F;
	private static final float LOSS_ACCENT_VOLUME = 1.0F;
	private static final float LOSS_ACCENT_PITCH = 0.79F;
	private static final int LOSS_ACCENT_TICKS = 17;
	private static final float MEDIUM_LOSS_VOLUME = 0.30F;
	private static final float VISUAL_HEARTBEAT_ONSET = 0.22F;
	private static final float INSANITY_AMBIENCE_VOLUME = 0.92F;
	private static final float INSANITY_SURGE_VOLUME = 0.52F;
	private static final float INTENSE_SURGE_VOLUME = 0.72F;
	private static final int FIRST_SURGE_DELAY_TICKS = 10;
	private static final int SURGE_INTERVAL_MIN_TICKS = 260;
	private static final int SURGE_INTERVAL_RANGE_TICKS = 160;
	private static final int INTENSE_SURGE_INTERVAL_MIN_TICKS = 200;
	private static final int INTENSE_SURGE_INTERVAL_RANGE_TICKS = 80;
	private static final float HEARTBEAT_PITCH = 0.88F;
	private static final float SLOW_BEAT_INTERVAL = 1.35F;
	private static final float FAST_BEAT_INTERVAL = 0.85F;
	private static final RandomSource RANDOM = RandomSource.create();
	private static final SanityCueScheduler CUES = new SanityCueScheduler();

	private static SanityAmbienceSound heartbeat;
	private static SanityAmbienceSound changeAccent;
	private static int strongAccentTicks;
	private static float visualBeatStrength;
	private static SanityAmbienceSound insanityAmbience;
	private static SanityAmbienceSound insanitySurge;
	private static int insanitySurgeDelay;
	private static boolean insanitySurgeIntense;
	private static float insanityAmbienceLevel;
	private static float heartbeatLevel;
	private static float urgency;
	private static int ticksUntilBeat;
	private static int beatAge = -1;
	private static long beatTickAt;
	private static int cueDelay;
	private static boolean skeletonSteps;
	private static int stepsRemaining;
	private static int stepDelay;
	private static Vec3 stepPosition;
	private static Vec3 stepMotion;

	private ClientSanitySounds() {
	}

	public static void reset() {
		stop(heartbeat);
		heartbeat = null;
		heartbeatLevel = 0.0F;
		stop(changeAccent);
		changeAccent = null;
		strongAccentTicks = 0;
		visualBeatStrength = 0.0F;
		stop(insanityAmbience);
		insanityAmbience = null;
		insanityAmbienceLevel = 0.0F;
		clearInsanitySurge();
		urgency = 0.0F;
		ticksUntilBeat = 0;
		beatAge = -1;
		CUES.reset();
		clearCues();
	}

	private static boolean canPlayAccent(Minecraft minecraft) {
		return InsanityClientEffects.activePlayer() && minecraft.level != null
				&& soundsEnabled() && CurseConfig.SANITY_SOUND_VOLUME.get() > 0.0D;
	}

	static void onMediumLoss() {
		Minecraft minecraft = Minecraft.getInstance();
		if (strongAccentTicks > 0 || !canPlayAccent(minecraft)) {
			return;
		}
		fade(changeAccent, 4);
		changeAccent = playCenteredSound(minecraft, ModSounds.HEARTBEAT.get(), MEDIUM_LOSS_VOLUME, 1.0F, HEARTBEAT_PITCH);
	}

	static void onSuddenLoss() {
		Minecraft minecraft = Minecraft.getInstance();
		if (!canPlayAccent(minecraft)) {
			return;
		}

		fade(heartbeat, 5);
		heartbeat = null;
		fade(changeAccent, 4);
		changeAccent = playCenteredSound(minecraft, ModSounds.HEARTBEAT.get(), LOSS_ACCENT_VOLUME, 1.0F, LOSS_ACCENT_PITCH);
		strongAccentTicks = LOSS_ACCENT_TICKS;
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		ClientLevel level = minecraft.level;
		float master = CurseConfig.SANITY_SOUND_VOLUME.get().floatValue();
		if (!InsanityClientEffects.activePlayer() || level == null
				|| !ClientSanityData.hasValue()) {
			reset();
			return;
		}
		if (minecraft.isPaused()) {
			return;
		}

		boolean effects = CurseConfig.ENABLE_HUD.get() && CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get();
		boolean audible = effects && CurseConfig.ENABLE_SANITY_SOUNDS.get() && master > 0.0F;
		float insanity = effects ? InsanityClientEffects.intensity() : 0.0F;
		boolean insane = insanity >= 0.5F;
		float low = effects ? InsanityClientEffects.lowSeverity() : 0.0F;
		float pressure = effects ? InsanityClientEffects.screenPressure() : 0.0F;
		if (!audible) {
			stop(changeAccent);
			changeAccent = null;
			strongAccentTicks = 0;
		} else if (strongAccentTicks > 0) {
			strongAccentTicks--;
		}

		float heartbeatPressure = Mth.clamp((pressure - VISUAL_HEARTBEAT_ONSET)
				/ (1.0F - VISUAL_HEARTBEAT_ONSET), 0.0F, 1.0F);
		float heartbeatDrive = Math.max(low, heartbeatPressure * heartbeatPressure * 0.72F);
		tickHeartbeat(minecraft, pressure, heartbeatDrive, insanity, audible);
		float ambience = audible ? Math.max(insanity, ambienceTarget(pressure) * Mth.lerp(insanity, 0.76F, 1.0F)) : 0.0F;
		tickInsanityAmbience(minecraft, ambience, level.getGameTime());
		tickInsanitySurge(minecraft, audible && (ambienceTarget(pressure) >= 0.92F || insane), insane);

		float cuePressure = Math.max(low, Mth.clamp((pressure - 0.29F) / 0.71F, 0.0F, 1.0F) * 0.70F);
		cuePressure = Mth.lerp(insanity, cuePressure, 1.0F);
		if (!audible || cuePressure <= SILENT) {
			clearCues();
			return;
		}
		if (SanityHallucinations.hasActiveShadow()) {
			stepsRemaining = 0;
			cueDelay = Math.max(20, cueDelay);
			return;
		}
		if (cueDelay == 0) {
			cueDelay = insane ? 35 + RANDOM.nextInt(36) : 55 + RANDOM.nextInt(55);
		}
		if (strongAccentTicks == 0 && (cuePressure >= 0.08F || stepsRemaining > 0)) {
			tickCues(level, player, cuePressure, insane, master * Mth.clamp(cuePressure / 0.18F, 0.0F, 1.0F));
		}
	}

	private static float heartbeatTarget(float pressure, float insanity) {
		float level = pressure * (2.0F - pressure);
		return Mth.lerp(insanity, Math.min(1.0F, 1.18F * level), 1.0F);
	}

	private static float ambienceTarget(float pressure) {
		float fade = Mth.clamp((pressure - 0.27F) / 0.23F, 0.0F, 1.0F);
		return fade * fade * (3.0F - 2.0F * fade);
	}

	private static void tickHeartbeat(Minecraft minecraft, float pressure, float drive, float insanity, boolean audible) {
		urgency = approach(urgency, Mth.lerp(insanity, drive, 1.0F), 0.045F);
		float target = audible ? heartbeatTarget(pressure, insanity) : 0.0F;
		heartbeatLevel = approach(heartbeatLevel, target, 0.085F);
		if (heartbeat != null) {
			heartbeat.setLevel(heartbeatLevel);
			if (heartbeatLevel <= SILENT) {
				stop(heartbeat);
				heartbeat = null;
			}
		}

		visualBeatStrength = Mth.clamp(Math.max(insanity, Mth.sqrt(drive) * 0.78F) / 0.2F, 0.0F, 1.0F);
		if (visualBeatStrength <= SILENT && heartbeatLevel <= SILENT) {
			ticksUntilBeat = 0;
			beatAge = -1;
			return;
		}

		beatTickAt = Util.getMillis();
		if (ticksUntilBeat > 0) {
			ticksUntilBeat--;
			beatAge++;
			return;
		}

		beatAge = 0;
		float interval = Mth.lerp(urgency, SLOW_BEAT_INTERVAL, FAST_BEAT_INTERVAL);
		int earlyGap = Math.round(12.0F * Mth.clamp(1.0F - pressure / VISUAL_HEARTBEAT_ONSET, 0.0F, 1.0F));
		ticksUntilBeat = Math.round(20.0F * interval) - 1 + earlyGap;
		if (audible && heartbeatLevel > SILENT && strongAccentTicks == 0) {
			fade(heartbeat, 3);
			heartbeat = playCenteredSound(minecraft, ModSounds.HEARTBEAT.get(), HEARTBEAT_MAX_VOLUME, heartbeatLevel, HEARTBEAT_PITCH);
		}
	}

	private static SanityAmbienceSound playCenteredSound(Minecraft minecraft, SoundEvent event, float volume,
			float level, float pitch) {
		SanityAmbienceSound sound = new SanityAmbienceSound(event, volume, false);
		sound.setLevel(level);
		sound.setPitchScale(pitch);
		minecraft.getSoundManager().play(sound);
		return sound;
	}

	private static void tickInsanityAmbience(Minecraft minecraft, float target, long gameTime) {
		insanityAmbienceLevel = approach(insanityAmbienceLevel, target, 0.045F);
		if (insanityAmbienceLevel <= SILENT) {
			stop(insanityAmbience);
			insanityAmbience = null;
			return;
		}

		float wave = 0.5F + 0.5F * Mth.sin((gameTime % 170L) * (Mth.TWO_PI / 170.0F));
		float depth = insanityAmbienceLevel * insanityAmbienceLevel;
		float level = insanityAmbienceLevel * (1.0F - 0.18F * depth * (1.0F - wave));
		float pitch = Mth.lerp(depth, 0.86F, 0.69F + 0.08F * wave);
		boolean start = insanityAmbience == null;
		if (start) {
			insanityAmbience = new SanityAmbienceSound(ModSounds.INSANITY.get(), INSANITY_AMBIENCE_VOLUME, true);
		}
		insanityAmbience.setLevel(level);
		insanityAmbience.setPitchScale(pitch);
		if (start) {
			minecraft.getSoundManager().play(insanityAmbience);
		}
	}

	private static void tickInsanitySurge(Minecraft minecraft, boolean active, boolean intense) {
		if (!active) {
			fadeSurge();
			insanitySurgeDelay = 0;
			return;
		}

		if (insanitySurgeDelay == 0) {
			insanitySurgeIntense = intense;
			insanitySurgeDelay = FIRST_SURGE_DELAY_TICKS;
			return;
		}
		if (intense != insanitySurgeIntense) {
			fadeSurge();
			insanitySurgeIntense = intense;
			insanitySurgeDelay = intense ? FIRST_SURGE_DELAY_TICKS : SURGE_INTERVAL_MIN_TICKS;
			return;
		}
		if (--insanitySurgeDelay > 0) {
			return;
		}

		SoundEvent event = intense ? ModSounds.INSANITY_SURGE_INTENSE.get() : ModSounds.INSANITY_SURGE.get();
		float volume = intense ? INTENSE_SURGE_VOLUME : INSANITY_SURGE_VOLUME;
		float pitch = intense ? 1.0F : 0.78F + RANDOM.nextFloat() * 0.10F;
		insanitySurge = playCenteredSound(minecraft, event, volume, 1.0F, pitch);
		int minDelay = intense ? INTENSE_SURGE_INTERVAL_MIN_TICKS : SURGE_INTERVAL_MIN_TICKS;
		int range = intense ? INTENSE_SURGE_INTERVAL_RANGE_TICKS : SURGE_INTERVAL_RANGE_TICKS;
		insanitySurgeDelay = minDelay + RANDOM.nextInt(range + 1);
	}

	private static void fadeSurge() {
		fade(insanitySurge, 20);
		insanitySurge = null;
	}

	private static void clearInsanitySurge() {
		stop(insanitySurge);
		insanitySurge = null;
		insanitySurgeDelay = 0;
		insanitySurgeIntense = false;
	}

	static float heartbeatPulse(long now) {
		return heartbeatPulse(now, 0.0F);
	}

	static float heartbeatPulse(long now, float delaySeconds) {
		if (visualBeatStrength <= SILENT || beatAge < 0) {
			return 0.0F;
		}
		// The sound has two attacks, at the beginning and 0.28 seconds into the clip.
		float age = ((beatAge + Mth.clamp((now - beatTickAt) / 50.0F, 0.0F, 1.0F)) * 0.05F - delaySeconds) * HEARTBEAT_PITCH;
		return visualBeatStrength * Math.max(pulseEnvelope(age), 0.63F * pulseEnvelope(age - 0.28F));
	}

	private static float pulseEnvelope(float age) {
		float rise = Mth.clamp(age / 0.052F, 0.0F, 1.0F);
		float release = Mth.clamp(1.0F - (age - 0.052F) / 0.36F, 0.0F, 1.0F);
		return rise * release * release;
	}

	private static void clearCues() {
		cueDelay = 0;
		stepsRemaining = 0;
		stepPosition = null;
		stepMotion = null;
	}

	private static boolean soundsEnabled() {
		return CurseConfig.ENABLE_HUD.get() && CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()
				&& CurseConfig.ENABLE_SANITY_SOUNDS.get();
	}

	static void playShadowAction(Vec3 position, SoundEvent sound, float volume, float pitch) {
		playShadowAction(position, sound, volume, pitch, 0);
	}

	static void playShadowAction(Vec3 position, SoundEvent sound, float volume, float pitch, int delayTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		float master = CurseConfig.SANITY_SOUND_VOLUME.get().floatValue();
		if (!InsanityClientEffects.activePlayer() || !soundsEnabled() || master <= 0.0F || minecraft.level == null) {
			return;
		}
		float presence = Math.max(InsanityClientEffects.lowSeverity(), InsanityClientEffects.intensity());
		float fade = Mth.clamp(presence / 0.18F, 0.0F, 1.0F);
		if (delayTicks > 0) {
			minecraft.getSoundManager().playDelayed(new SimpleSoundInstance(sound, SoundSource.AMBIENT,
					master * volume * fade, pitch, RANDOM, position.x, position.y, position.z) {
				@Override
				public boolean canPlaySound() {
					return InsanityClientEffects.activePlayer() && soundsEnabled();
				}
			}, delayTicks);
			return;
		}
		minecraft.level.playLocalSound(position.x, position.y, position.z, sound,
				SoundSource.AMBIENT, master * volume * fade, pitch, false);
	}

	private static void tickCues(ClientLevel level, LocalPlayer player, float low, boolean insane, float master) {
		if (stepsRemaining > 0 && --stepDelay <= 0) {
			playStep(level, player, low, master);
			stepPosition = stepPosition.add(stepMotion);
			stepDelay = 5 + RANDOM.nextInt(4);
			stepsRemaining--;
		}
		if (--cueDelay > 0) {
			return;
		}
		if (stepsRemaining > 0) {
			cueDelay = 1;
			return;
		}

		Cue cue = CUES.choose(low, RANDOM);
		if (cue == null) {
			cueDelay = 20;
			return;
		}

		double side = RANDOM.nextBoolean() ? 1.0D : -1.0D;
		double angle = Math.toRadians(player.getYRot()) + side * Math.PI * (0.18D + 0.31D * RANDOM.nextDouble());
		Vec3 towardsPlayer = new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
		double distance = Mth.lerp(low, 3.8D, 2.8D) + RANDOM.nextDouble() * 1.8D;
		Vec3 origin = player.position().subtract(towardsPlayer.scale(distance));
		switch (cue) {
			case FOOTSTEPS, SKELETON_STEPS -> startSteps(origin, towardsPlayer.scale(0.61D), insane, cue == Cue.SKELETON_STEPS);
			case RUSTLE -> playRustle(level, origin.add(0.0D, player.getEyeHeight(), 0.0D),
					master * (0.34F + 0.23F * low), insane);
			case WOOD_HIT -> level.playLocalSound(origin.x, origin.y + 0.55D, origin.z, SoundEvents.WOOD_HIT,
					SoundSource.AMBIENT, master * (0.15F + 0.15F * low), 0.59F + RANDOM.nextFloat() * 0.25F, false);
			case TRAPDOOR -> level.playLocalSound(origin.x, origin.y + 0.6D, origin.z, SoundEvents.WOODEN_TRAPDOOR_CLOSE,
					SoundSource.AMBIENT, master * (0.20F + 0.12F * low), 0.9F + RANDOM.nextFloat() * 0.12F, false);
			case LANDING -> level.playLocalSound(origin.x, origin.y, origin.z, SoundEvents.HOSTILE_BIG_FALL,
					SoundSource.AMBIENT, master * 0.38F, 0.86F + RANDOM.nextFloat() * 0.12F, false);
			case CREEPER -> level.playLocalSound(origin.x, origin.y + 0.5D, origin.z, SoundEvents.CREEPER_PRIMED,
					SoundSource.AMBIENT, master * (0.32F + 0.14F * low), 0.5F, false);
		}
		cueDelay = nextCueDelay(low, insane);
	}

	private static void playStep(ClientLevel level, LocalPlayer player, float low, float master) {
		SoundEvent sound = SoundEvents.SKELETON_STEP;
		float pitch = 1.0F;
		if (!skeletonSteps) {
			BlockState ground = level.getBlockState(BlockPos.containing(stepPosition.x, stepPosition.y - 0.14D, stepPosition.z));
			if (ground.isAir()) {
				ground = level.getBlockState(player.blockPosition().below());
			}
			SoundType material = ground.getSoundType();
			sound = material.getStepSound();
			pitch = material.getPitch() * 0.85F;
		}
		level.playLocalSound(stepPosition.x, stepPosition.y + 0.3D, stepPosition.z, sound,
				SoundSource.AMBIENT, master * (0.33F + 0.16F * low), pitch * (0.93F + RANDOM.nextFloat() * 0.18F), false);
	}

	private static void startSteps(Vec3 position, Vec3 motion, boolean insane, boolean skeleton) {
		skeletonSteps = skeleton;
		stepPosition = position;
		stepMotion = motion;
		stepDelay = 1;
		stepsRemaining = skeleton ? 2 : 2 + RANDOM.nextInt(insane ? 3 : 2);
	}

	private static void playRustle(ClientLevel level, Vec3 origin, float volume, boolean insane) {
		level.playLocalSound(origin.x, origin.y, origin.z, ModSounds.SWISH.get(), SoundSource.AMBIENT,
				volume, (insane ? 0.66F : 0.82F) + RANDOM.nextFloat() * 0.16F, false);
	}

	private static int nextCueDelay(float low, boolean insane) {
		if (insane) {
			double min = INSANITY_SOUND_INTERVAL_MIN_SECONDS;
			double max = Math.max(min, INSANITY_SOUND_INTERVAL_MAX_SECONDS);
			return Math.max(20, (int) Math.round((min + RANDOM.nextDouble() * (max - min)) * 20.0D));
		}
		return Math.round(Mth.lerp(low, 390.0F, 145.0F)) + RANDOM.nextInt(125);
	}

	private static void fade(SanityAmbienceSound sound, int ticks) {
		if (sound != null) {
			sound.fadeOut(ticks);
		}
	}

	private static void stop(SanityAmbienceSound loop) {
		if (loop != null) {
			loop.requestStop();
		}
	}

	private static float approach(float current, float target, float maxStep) {
		return current + Mth.clamp(target - current, -maxStep, maxStep);
	}
}
