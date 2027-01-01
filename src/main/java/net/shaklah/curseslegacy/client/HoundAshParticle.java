package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.shaklah.curseslegacy.entity.NightmareHound;

import org.joml.Matrix4f;

final class HoundAshParticle extends Particle {
	private static final int ASH_COUNT = 38;
	private static final int SPARK_COUNT = 26;
	static final ParticleRenderType RENDER_TYPE = new ParticleRenderType() {
		@Override
		public void begin(BufferBuilder buffer, TextureManager textures) {
			RenderSystem.setShader(GameRenderer::getPositionColorShader);
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.depthMask(false);
			RenderSystem.disableCull();
			buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		}

		@Override
		public void end(Tesselator tesselator) {
			tesselator.end();
			RenderSystem.depthMask(true);
			RenderSystem.enableCull();
			RenderSystem.disableBlend();
		}
	};

	private final Mote[] motes = new Mote[ASH_COUNT + SPARK_COUNT];
	private final Matrix4f billboard = new Matrix4f();

	HoundAshParticle(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z);
		lifetime = NightmareHound.ARRIVAL_TICKS;
		setSize(2.4F, 1.8F);
		for (int i = 0; i < motes.length; i++) {
			boolean spark = i >= ASH_COUNT;
			float angle = random.nextFloat() * Mth.TWO_PI;
			float radius = 0.48F + random.nextFloat() * 0.67F;
			float size = spark ? 0.023F : random.nextInt(4) == 0 ? 0.036F : 0.021F;
			motes[i] = new Mote(Mth.cos(angle) * radius, Mth.sin(angle) * radius,
					0.12F + random.nextFloat() * 0.36F, 0.32F + random.nextFloat() * 0.68F,
					random.nextFloat() * 0.27F, size, spark);
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return RENDER_TYPE;
	}

	@Override
	public void tick() {
		if (++age >= lifetime) {
			remove();
		}
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Vec3 cameraPos = camera.getPosition();
		float progress = (age + partialTick) / lifetime;
		for (Mote mote : motes) {
			float t = (progress - mote.delay) / (1.0F - mote.delay);
			if (t <= 0.0F || t >= 1.0F) {
				continue;
			}
			float spread = 0.25F + 0.62F * t;
			billboard.translation((float) (x - cameraPos.x) + mote.x * spread,
					(float) (y - cameraPos.y) + mote.height + mote.rise * t,
					(float) (z - cameraPos.z) + mote.z * spread)
					.rotate(camera.rotation()).scale(mote.size);
			float alpha = Mth.sin(t * Mth.PI);
			if (mote.spark) {
				quad(buffer, billboard, -1.5F, -1.5F, 3.0F, 3.0F, 0xFA9D2B, alpha * 0.32F);
				quad(buffer, billboard, -0.5F, -0.5F, 1.0F, 1.0F, 0xFFDE63, alpha);
			} else {
				drawAsh(buffer, billboard, alpha);
			}
		}
	}

	static void drawAsh(VertexConsumer buffer, Matrix4f billboard, float alpha) {
		quad(buffer, billboard, -2.5F, -1.5F, 5.0F, 3.0F, 0x191425, alpha * 0.68F);
		quad(buffer, billboard, -1.5F, -2.5F, 3.0F, 5.0F, 0x191425, alpha * 0.68F);
		quad(buffer, billboard, -1.0F, 1.5F, 2.0F, 1.0F, 0x59486D, alpha * 0.56F);
		quad(buffer, billboard, -2.5F, -0.5F, 1.0F, 2.0F, 0x443753, alpha * 0.52F);
	}

	static void quad(VertexConsumer buffer, Matrix4f billboard, float x, float y, float width, float height, int rgb, float alpha) {
		int color = (Math.round(alpha * 255.0F) << 24) | rgb;
		buffer.vertex(billboard, x, y, 0.0F).color(color).endVertex();
		buffer.vertex(billboard, x + width, y, 0.0F).color(color).endVertex();
		buffer.vertex(billboard, x + width, y + height, 0.0F).color(color).endVertex();
		buffer.vertex(billboard, x, y + height, 0.0F).color(color).endVertex();
	}

	private record Mote(float x, float z, float height, float rise, float delay, float size, boolean spark) {
	}
}
