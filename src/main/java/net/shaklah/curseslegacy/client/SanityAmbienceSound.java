package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.config.CurseConfig;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class SanityAmbienceSound extends AbstractTickableSoundInstance {
	private final float maxVolume;
	private float level;
	private int fadeTicks;

	public SanityAmbienceSound(SoundEvent event, float maxVolume, boolean looping) {
		super(event, SoundSource.AMBIENT, RandomSource.create());
		this.maxVolume = maxVolume;
		this.delay = 0;
		this.looping = looping;
		this.relative = true;
		this.attenuation = SoundInstance.Attenuation.NONE;
		this.volume = 0.0F;
	}

	public void setLevel(float level) {
		this.level = Mth.clamp(level, 0.0F, 1.0F);
		// Set volume before playback so the queued beat starts audible.
		this.volume = this.level * this.maxVolume * CurseConfig.SANITY_SOUND_VOLUME.get().floatValue();
	}

	public void setPitchScale(float pitchScale) {
		this.pitch = pitchScale;
	}

	@Override
	public void tick() {
		if (fadeTicks > 0) {
			level *= (fadeTicks - 1.0F) / fadeTicks;
			if (--fadeTicks == 0) {
				stop();
			}
		}
		float master = CurseConfig.SANITY_SOUND_VOLUME.get().floatValue();
		this.volume = this.level * this.maxVolume * master;
	}

	public void fadeOut(int ticks) {
		fadeTicks = ticks;
	}

	public void requestStop() {
		this.stop();
	}
}
