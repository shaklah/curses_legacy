package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static net.shaklah.curseslegacy.client.HoundAshParticle.quad;

final class HeartShardParticle extends Particle {
	private final Matrix4f transform = new Matrix4f();

	HeartShardParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
		super(level, x, y, z);
		lifetime = 12 + random.nextInt(5);
		hasPhysics = false;
		xd = dx;
		yd = dy + 0.045D;
		zd = dz;
	}

	@Override
	public ParticleRenderType getRenderType() {
		return HoundAshParticle.RENDER_TYPE;
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Vec3 pos = camera.getPosition();
		transform.translation((float) (Mth.lerp(partialTick, xo, x) - pos.x),
				(float) (Mth.lerp(partialTick, yo, y) - pos.y),
				(float) (Mth.lerp(partialTick, zo, z) - pos.z))
				.rotate(camera.rotation()).scale(0.035F);
		drawShard(buffer, transform, 1.0F - (age + partialTick) / lifetime);
	}

	static void drawShard(VertexConsumer buffer, Matrix4f transform, float fade) {
		quad(buffer, transform, -1, -1, 2, 2, 0x4E0600, fade);
		quad(buffer, transform, -1, 0, 1, 2, 0xBF0006, fade);
		quad(buffer, transform, 0, 0, 1, 1, 0xFF4C5C, fade);
		quad(buffer, transform, -1, 1, 1, 1, 0xFFE7EC, fade * fade);
	}
}
