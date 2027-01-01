package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.shaklah.curseslegacy.procedures.CursedSwordCombo;
import org.joml.Matrix4f;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

final class CurseParticle extends Particle {
	private static final ParticleRenderType CURSE_SHEET = new ParticleRenderType() {
		@Override
		public void begin(BufferBuilder buffer, TextureManager textures) {
			Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
			PARTICLE_SHEET_TRANSLUCENT.begin(buffer, textures);
		}

		@Override
		public void end(Tesselator tessellator) {
			BufferBuilder.RenderedBuffer data = tessellator.getBuilder().end();
			if (data.isEmpty()) {
				data.release();
				return;
			}
			var buffer = data.drawState().format().getImmediateDrawVertexBuffer();
			BufferUploader.drawWithShader(data);
			if (!SanityPostProcessor.needsPaletteMask()) return;
			try {
				RenderSystem.colorMask(false, false, false, true);
				RenderSystem.depthMask(false);
				RenderSystem.setShader(() -> CursedPalette.mask);
				RenderSystem.enableBlend();
				RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE,
						GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
				buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(),
						RenderSystem.getShader());
			} finally {
				RenderSystem.colorMask(true, true, true, true);
				RenderSystem.depthMask(true);
				RenderSystem.enableBlend();
				RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getParticleShader);
				RenderSystem.defaultBlendFunc();
			}
		}
	};
	private static final int CHARGE_FRAMES = 8;
	private static final int PULSE_FRAMES = 4;
	private static final int BLAST_FRAMES = 16;
	private static final int COLUMNS = CHARGE_FRAMES + PULSE_FRAMES + BLAST_FRAMES;
	private static final Map<Entity, WeakReference<CurseParticle>> CHARGES = new WeakHashMap<>();

	private final TextureAtlasSprite sheet;
	private final Entity target;
	private boolean blast;
	private final Matrix4f billboard = new Matrix4f();
	private int hits;

	static CurseParticle create(ClientLevel level, double x, double y, double z, TextureAtlasSprite sheet,
			boolean blast, double power, int targetId, int attackerId) {
		Entity target = targetId > 0 ? level.getEntity(targetId) : null;
		Entity attacker = attackerId > 0 ? level.getEntity(attackerId) : null;
		int hits = Mth.clamp((int) Math.round(power * CursedSwordCombo.MAX_SERIES), 0, CursedSwordCombo.MAX_SERIES);
		if (attacker != null) {
			WeakReference<CurseParticle> reference = CHARGES.get(attacker);
			CurseParticle active = reference == null ? null : reference.get();
			if (active != null && active.isAlive()) {
				if (hits > 0 && active.target == target && target != null) {
					active.hits = hits;
					active.age = 0;
					if (blast) {
						active.blast = true;
						active.lifetime = BLAST_FRAMES;
						CHARGES.remove(attacker);
					}
					return null;
				}
				active.remove();
			}
			CHARGES.remove(attacker);
		}
		if (hits == 0 || !blast && target == null) {
			return null;
		}
		CurseParticle particle = new CurseParticle(level, x, y, z, sheet, blast, hits, target);
		if (!blast && attacker != null) {
			CHARGES.put(attacker, new WeakReference<>(particle));
		}
		if (!blast) {
			Minecraft.getInstance().getSoundManager().play(new SunderHoldSound(particle, target));
		}
		return particle;
	}

	float chargeLevel() {
		return isAlive() && !blast && target.isAlive() ? hits / (float) CursedSwordCombo.MAX_SERIES : 0.0F;
	}

	float chargePulse() {
		return switch (frameColumn()) {
			case 2, CHARGE_FRAMES -> 1.0F;
			case 1, 3, 6, CHARGE_FRAMES + 2 -> 0.7F;
			case 5, 7, CHARGE_FRAMES + 3 -> 0.3F;
			default -> 0.0F;
		};
	}

	private int frameColumn() {
		if (blast) {
			return CHARGE_FRAMES + PULSE_FRAMES + age;
		}
		return age < CHARGE_FRAMES ? age : CHARGE_FRAMES + (age - CHARGE_FRAMES) % PULSE_FRAMES;
	}

	private CurseParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sheet,
			boolean blast, int hits, Entity target) {
		super(level, x, y, z);
		this.sheet = sheet;
		this.blast = blast;
		this.hits = hits;
		this.target = target;
		lifetime = blast ? BLAST_FRAMES : CursedSwordCombo.COMBO_WINDOW + 2;
		hasPhysics = false;
		setSize(3.0F, 3.0F);
	}

	@Override
	public void tick() {
		if (++age >= lifetime || !blast && !target.isAlive()) {
			remove();
			return;
		}
		xo = x;
		yo = y;
		zo = z;
		if (target != null && !target.isRemoved()) {
			Vec3 center = target.getBoundingBox().getCenter();
			setPos(center.x, center.y, center.z);
		}
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Vec3 pos = camera.getPosition();
		double dx = Mth.lerp(partialTick, xo, x) - pos.x;
		double dy = Mth.lerp(partialTick, yo, y) - pos.y;
		double dz = Mth.lerp(partialTick, zo, z) - pos.z;
		float scale = 1.8F;
		if (target == camera.getEntity() && !camera.isDetached()) {
			dx = camera.getLookVector().x - camera.getUpVector().x * 0.32;
			dy = camera.getLookVector().y - camera.getUpVector().y * 0.32;
			dz = camera.getLookVector().z - camera.getUpVector().z * 0.32;
			scale = 0.64F;
		} else if (target != null) {
			Vec3 center = pos.add(dx, dy, dz);
			if (level.clip(new ClipContext(pos, center, ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, camera.getEntity())).getType() != HitResult.Type.MISS) {
				return;
			}
			var forward = camera.getLookVector();
			double depth = dx * forward.x + dy * forward.y + dz * forward.z;
			if (depth <= 0.0) {
				return;
			}
			double extent = (Math.abs(forward.x) + Math.abs(forward.z)) * target.getBbWidth() * 0.5
					+ Math.abs(forward.y) * target.getBbHeight() * 0.5;
			double factor = Math.max(0.25, 1.0 - (extent + 0.5) / depth);
			dx *= factor;
			dy *= factor;
			dz *= factor;
			scale *= (float) factor;
		}
		billboard.translation((float) dx, (float) dy, (float) dz).rotate(camera.rotation()).scale(scale);
		int column = frameColumn();
		float u0 = Mth.lerp(column / (float) COLUMNS, sheet.getU0(), sheet.getU1());
		float u1 = Mth.lerp((column + 1) / (float) COLUMNS, sheet.getU0(), sheet.getU1());
		float v0 = Mth.lerp((hits - 1) / (float) CursedSwordCombo.MAX_SERIES, sheet.getV0(), sheet.getV1());
		float v1 = Mth.lerp(hits / (float) CursedSwordCombo.MAX_SERIES, sheet.getV0(), sheet.getV1());
		float alpha = blast ? Mth.clamp((lifetime - age - partialTick) / 4.0F, 0.0F, 1.0F) : 1.0F;
		vertex(buffer, -1, -1, u1, v1, alpha);
		vertex(buffer, -1, 1, u1, v0, alpha);
		vertex(buffer, 1, 1, u0, v0, alpha);
		vertex(buffer, 1, -1, u0, v1, alpha);
	}

	private void vertex(VertexConsumer buffer, float x, float y, float u, float v, float alpha) {
		buffer.vertex(billboard, x, y, 0).uv(u, v).color(1.0F, 1.0F, 1.0F, alpha)
				.uv2(LightTexture.FULL_BRIGHT).endVertex();
	}

	@Override
	public ParticleRenderType getRenderType() {
		return CURSE_SHEET;
	}
}
