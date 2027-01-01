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

final class HeartBurstParticle extends Particle {
	private static final int[] RING = { 12, 12, 12, 12, 11, 11, 10, 10, 9, 8, 7, 5, 3 };
	private final Matrix4f transform = new Matrix4f();
	private final Shard[] shards = new Shard[32];

	HeartBurstParticle(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z);
		lifetime = 16;
		setSize(6.0F, 2.0F);
		for (int i = 0; i < shards.length; i++) {
			float angle = Mth.TWO_PI * (i + random.nextFloat()) / shards.length;
			float distance = 0.8F + random.nextFloat() * 1.8F;
			shards[i] = new Shard(Mth.cos(angle) * distance, Mth.sin(angle) * distance,
					random.nextFloat() * 2.0F - 1.0F, 0.035F + random.nextFloat() * 0.045F);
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
		Vec3 pos = camera.getPosition();
		float cx = (float) (x - pos.x);
		float cy = (float) (y - pos.y);
		float cz = (float) (z - pos.z);
		float time = (age + partialTick) / lifetime;
		float fade = 1.0F - time;
		float spread = 1.0F - fade * fade;
		float radius = 0.35F + 2.45F * spread;
		transform.translation(cx, cy, cz).rotateX(Mth.HALF_PI).scale(radius / 12.5F);
		for (int row = -12; row <= 12; row++) {
			int edge = RING[Math.abs(row)];
			int inner = Math.abs(row) == 12 ? 0 : RING[Math.abs(row) + 1];
			for (int side = -1; side <= 1; side += 2) {
				float start = side < 0 ? -edge - 0.5F : inner - 0.5F;
				float width = edge - inner + 1;
				quad(buffer, transform, start, row - 0.5F, width, 1, 0xBF0006, fade);
				quad(buffer, transform, side * edge - 0.5F, row - 0.5F, 1, 1, 0xFFE7EC, fade * fade);
			}
		}
		for (Shard shard : shards) {
			transform.translation(cx + shard.x * spread, cy + shard.y * spread - time * time * 0.7F,
					cz + shard.z * spread).rotate(camera.rotation()).scale(shard.size);
			if (shard.x < 0) {
				transform.rotateZ(Mth.PI);
			}
			HeartShardParticle.drawShard(buffer, transform, fade);
		}
	}

	private record Shard(float x, float z, float y, float size) {
	}
}
