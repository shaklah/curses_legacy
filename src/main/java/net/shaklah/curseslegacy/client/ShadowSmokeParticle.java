package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class ShadowSmokeParticle extends Particle {
	private final Matrix4f billboard = new Matrix4f();
	private final Puff[] puffs = new Puff[32];

	ShadowSmokeParticle(ClientLevel level, Vec3 feet) {
		super(level, feet.x, feet.y, feet.z);
		lifetime = 18;
		setSize(1.6F, 2.8F);
		for (int i = 0; i < puffs.length; i++) {
			float height = (i + random.nextFloat()) / puffs.length * 1.8F;
			float radius = height > 1.4F ? 0.18F : 0.29F;
			float angle = random.nextFloat() * Mth.TWO_PI;
			puffs[i] = new Puff(height, radius * random.nextFloat(), angle,
					0.04F + random.nextFloat() * 0.035F, 0.5F + random.nextFloat() * 0.55F);
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return HoundAshParticle.RENDER_TYPE;
	}

	@Override
	public void tick() {
		if (++age >= lifetime) {
			remove();
		}
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Vec3 eye = camera.getPosition();
		float t = (age + partialTick) / lifetime;
		float alpha = 0.85F * (1.0F - t) * (1.0F - t);
		for (Puff puff : puffs) {
			float angle = puff.angle + t * 1.9F;
			float radius = puff.radius + t * 0.38F;
			billboard.translation((float) (x - eye.x) + Mth.cos(angle) * radius,
					(float) (y - eye.y) + puff.height + t * puff.rise,
					(float) (z - eye.z) + Mth.sin(angle) * radius)
					.rotate(camera.rotation()).scale(puff.size * (1.0F + t * 0.8F));
			HoundAshParticle.drawAsh(buffer, billboard, alpha);
		}
	}

	private record Puff(float height, float radius, float angle, float size, float rise) {
	}
}
