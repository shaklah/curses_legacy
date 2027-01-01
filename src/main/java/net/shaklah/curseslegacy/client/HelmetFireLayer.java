package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import net.minecraft.util.Mth;
import net.shaklah.curseslegacy.init.CurseslegacyModMobEffects;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.item.CursedItem;

final class HelmetFireLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final RenderType FIRE = CursedPalette.fireType(new ResourceLocation(
			CurseslegacyMod.MODID, "textures/entities/cursed_helmet_fire.png"));
	private record Opening(float x, float y, float z, float outwardX, float outwardZ) {}

	private static final Opening[] CRACKS = {
			new Opening(-4.9F, -3.4F, -2.35F, -1F, 0F),
			new Opening(-4.2F, -4.1F, -5.45F, -0.6F, -0.8F),
			new Opening(4.85F, -3.3F, -1.35F, 1F, 0F)
	};
	private static final Opening[] VENTS = {
			new Opening(-1.5F, -5.2F, -7.17F, 0F, -1F),
			new Opening(1.5F, -5.2F, -7.17F, 0F, -1F),
			new Opening(3.38F, -2F, -5.23F, 0F, -1F)
	};

	HelmetFireLayer(PlayerRenderer renderer) {
		super(renderer);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
		if (player.isSpectator() || !(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof CursedItem.Helmet)) {
			return;
		}
		pose.pushPose();
		getParentModel().head.translateAndRotate(pose);
		VertexConsumer consumer = buffers.getBuffer(FIRE);
		int id = player.getId();
		long now = Util.getMillis();
		float cast = ClientHelmetData.flashProgress(id, now);
		float pulse = ClientHelmetData.pulseProgress(id, now);
		float strength = ClientHelmetData.flash(id, now);
		boolean insane = player.hasEffect(CurseslegacyModMobEffects.INSANITY.get());
		int tick = player.tickCount + Math.floorMod(id * 31, 83);
		int frame = insane ? tick % 8 : tick / 2 % 8;
		float power = strength;
		if (pulse >= 0) {
			power = Math.max(power, 1F - pulse);
			frame = (int) (pulse * 16) % 8;
		} else if (cast >= 0) {
			frame = (int) (cast * 16) % 8;
		}
		float radius = 1.04F + 0.12F * power + 0.04F * Mth.sin((tick + partialTick) * 0.42F);
		drawPlane(pose.last(), consumer, frame, 0, -4.35F, -7.9F, 0, 4.35F, -0.1F, 0, radius);
		drawPlane(pose.last(), consumer, (frame + 3) % 8, 0, 0, -7.9F, -4.35F, 0, -0.1F, 4.35F, radius);
		drawPlane(pose.last(), consumer, frame, 32, -4.35F, -4F, -4.35F, 4.35F, -4F, 4.35F, radius);

		var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Matrix3f inverse = new Matrix3f(pose.last().normal()).transpose();
		Vector3f right = inverse.transform(new Vector3f(camera.getLeftVector()).negate()).normalize();
		Vector3f up = inverse.transform(new Vector3f(camera.getUpVector())).normalize();
		int index = Math.floorMod(id + tick / 83, CRACKS.length);
		if (pulse >= 0) {
			for (int i = 0; i < CRACKS.length; i++) {
				drawFlare(pose.last(), consumer, right, up, CRACKS[(index + i) % CRACKS.length], pulse - i * 0.09F, 1.15F);
			}
		} else if (cast >= 0) {
			drawFlare(pose.last(), consumer, right, up, CRACKS[index], cast, 1.05F + strength * 0.42F);
			if (strength > 0.4F) {
				drawFlare(pose.last(), consumer, right, up, CRACKS[(index + 1) % CRACKS.length], cast - 0.1F, 0.95F);
			}
		} else {
			int interval = insane ? 32 : 83;
			int cycle = tick / interval;
			float progress = (tick % interval + partialTick) / 14F;
			if (cycle % 4 == 3) {
				drawFlare(pose.last(), consumer, right, up, VENTS[Math.floorMod(cycle + id, VENTS.length)], progress, 0.48F);
			} else {
				drawFlare(pose.last(), consumer, right, up, CRACKS[Math.floorMod(cycle + id, CRACKS.length)], progress, 0.92F);
			}
		}
		pose.popPose();
	}

	private static void drawPlane(PoseStack.Pose pose, VertexConsumer consumer, int frame, int row,
			float x0, float y0, float z0, float x1, float y1, float z1, float radius) {
		float inset = Math.max(0F, 8F - 8F / radius);
		float u = frame % 4 * 16 + inset;
		float v = row + frame / 4 * 16 + inset;
		boolean horizontal = y0 == y1;
		float zRight = horizontal ? z0 : z1;
		float zLeft = horizontal ? z1 : z0;
		vertex(pose, consumer, x0, y0, z0, u, v);
		vertex(pose, consumer, x1, y0, zRight, u + 16 - 2 * inset, v);
		vertex(pose, consumer, x1, y1, z1, u + 16 - 2 * inset, v + 16 - 2 * inset);
		vertex(pose, consumer, x0, y1, zLeft, u, v + 16 - 2 * inset);
	}

	private static void drawFlare(PoseStack.Pose pose, VertexConsumer consumer, Vector3f right, Vector3f up,
			Opening opening, float progress, float size) {
		if (progress < 0F || progress >= 1F) return;
		float direction = Math.copySign(1F, opening.x());
		for (int i = 0; i < 3; i++) {
			float t = (progress - i * 0.16F) / 0.65F;
			if (t < 0F || t >= 1F) continue;
			float reach = (0.45F + 3.3F * t) * size;
			float offset = (i - 1) * 0.9F * size + 0.3F * Mth.sin(t * Mth.PI * 2F + i);
			float x = opening.x() + opening.outwardX() * reach - opening.outwardZ() * offset;
			float z = opening.z() + opening.outwardZ() * reach + opening.outwardX() * offset;
			float y = Math.max(-6.6F, opening.y() - (1.25F + 1.65F * t - i * 0.35F) * size);
			float radius = (i == 0 ? 2.8F : 1.95F) * size * (1F - 0.22F * t);
			int frame = Math.min(7, (int) (t * 8));
			int u = frame % 4 * 16;
			int v = 64 + frame / 4 * 16;
			drawSprite(pose, consumer, right, up, x, y, z, radius, u, v, 16, direction > 0);
		}
		for (int i = 0; i < 3; i++) {
			float t = (progress - 0.2F - i * 0.1F) / (0.8F - i * 0.1F);
			if (t <= 0F || t >= 1F) continue;
			float travel = (1F + t * (3.3F + i * 0.5F)) * size;
			float offset = direction * (i - 1) * t * 1.7F;
			float x = opening.x() + opening.outwardX() * travel - opening.outwardZ() * offset;
			float z = opening.z() + opening.outwardZ() * travel + opening.outwardX() * offset;
			float y = Math.max(-7.8F, opening.y() - t * (4.6F + i * 0.65F) * size);
			drawSprite(pose, consumer, right, up, x, y, z, 0.28F * (1F - t), i * 2, 96, 2, false);
		}
	}

	private static void drawSprite(PoseStack.Pose pose, VertexConsumer consumer, Vector3f right, Vector3f up,
			float x, float y, float z, float radius, int u, int v, int width, boolean mirror) {
		float left = mirror ? u + width : u;
		float end = mirror ? u : u + width;
		float rx = right.x * radius, ry = right.y * radius, rz = right.z * radius;
		float ux = up.x * radius, uy = up.y * radius, uz = up.z * radius;
		vertex(pose, consumer, x - rx + ux, y - ry + uy, z - rz + uz, left, v);
		vertex(pose, consumer, x + rx + ux, y + ry + uy, z + rz + uz, end, v);
		vertex(pose, consumer, x + rx - ux, y + ry - uy, z + rz - uz, end, v + width);
		vertex(pose, consumer, x - rx - ux, y - ry - uy, z - rz - uz, left, v + width);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, float u, float v) {
		consumer.vertex(pose.pose(), x / 16F, y / 16F, z / 16F)
				.color(255, 255, 255, 255).uv(u / 64F, v / 112F)
				.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
				.normal(pose.normal(), 0, 0, -1).endVertex();
	}
}
