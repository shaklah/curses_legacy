package net.shaklah.curseslegacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.shaklah.curseslegacy.init.ModSounds;

final class SunderHoldSound extends AbstractTickableSoundInstance {
	private final CurseParticle charge;
	private final Entity target;

	SunderHoldSound(CurseParticle charge, Entity target) {
		super(ModSounds.SUNDER_HOLD.get(), SoundSource.PLAYERS, RandomSource.create());
		this.charge = charge;
		this.target = target;
		looping = true;
		delay = 0;
		volume = 0.10F;
		pitch = 0.94F;
		updatePosition();
	}

	@Override
	public void tick() {
		float power = charge.chargeLevel();
		if (power <= 0.0F || target.level() != Minecraft.getInstance().level) {
			volume *= 0.08F;
			if (volume < 0.01F) {
				stop();
			}
			return;
		}
		updatePosition();
		float pulse = charge.chargePulse();
		float level = 0.14F + power * 0.16F + pulse * (0.06F + power * 0.10F);
		volume = Mth.lerp(0.7F, volume, level);
		pitch = Mth.lerp(0.3F, pitch, 0.93F + power * 0.15F);
	}

	private void updatePosition() {
		x = target.getX();
		y = target.getY(0.5D);
		z = target.getZ();
	}
}
