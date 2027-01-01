package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class HoundSmokeParticle extends Particle {
	private final Matrix4f billboard = new Matrix4f();
	private final float size;

	HoundSmokeParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
		super(level, x, y, z);
		lifetime = 12 + random.nextInt(7);
		size = 0.024F + random.nextFloat() * 0.015F;
		hasPhysics = false;
		friction = 0.94F;
		xd = dx + (random.nextFloat() - 0.5F) * 0.02F;
		yd = dy + random.nextFloat() * 0.015F;
		zd = dz + (random.nextFloat() - 0.5F) * 0.02F;
	}

	@Override
	public ParticleRenderType getRenderType() {
		return HoundAshParticle.RENDER_TYPE;
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Vec3 pos = camera.getPosition();
		float t = Mth.clamp((age + partialTick) / lifetime, 0, 1);
		billboard.translation((float) (Mth.lerp(partialTick, xo, x) - pos.x),
				(float) (Mth.lerp(partialTick, yo, y) - pos.y),
				(float) (Mth.lerp(partialTick, zo, z) - pos.z))
				.rotate(camera.rotation()).scale(size * (0.8F + 0.7F * t));
		HoundAshParticle.drawAsh(buffer, billboard, 0.72F * (1 - t) * (1 - t));
	}
}
