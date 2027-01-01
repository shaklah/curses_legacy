package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.item.CursedItem;

final class ChestplateHeartLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final RenderType HEART = CursedPalette.energyType(new ResourceLocation(
			CurseslegacyMod.MODID, "textures/entities/cursed_chestplate_heart.png"));
	private static final RenderType CORE = CursedPalette.energyType(new ResourceLocation(
			CurseslegacyMod.MODID, "textures/entities/cursed_chestplate_core.png"));
	private static final int[][] OUTLINE = {
			{0, 0}, {3, 0}, {3, 2}, {6, 2}, {6, 0}, {9, 0},
			{9, 4}, {8, 4}, {8, 5}, {7, 5}, {7, 6}, {6, 6}, {6, 7}, {5, 7}, {5, 8}, {4, 8},
			{4, 7}, {3, 7}, {3, 6}, {2, 6}, {2, 5}, {1, 5}, {1, 4}, {0, 4}
	};

	ChestplateHeartLayer(PlayerRenderer renderer) {
		super(renderer);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
		if (player.isSpectator() || !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CursedItem.Chestplate)) {
			return;
		}
		VertexConsumer consumer = buffers.getBuffer(HEART);
		int frame = Mth.floor(age * 0.5F) % 8;
		float pulse = 0.5F + 0.5F * Mth.cos(age * Mth.TWO_PI / 36F);
		drawArm(pose, consumer, getParentModel().rightArm, -1, 0.5F, pulse, frame);
		drawArm(pose, consumer, getParentModel().leftArm, 1, 0.75F, pulse, frame);
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		draw(pose.last(), consumer, frame, 0.78F + pulse * 0.22F);
		drawHeart(pose, buffers.getBuffer(CORE), age, frame);
		pose.popPose();
	}

	private static void drawHeart(PoseStack pose, VertexConsumer consumer, float age, int frame) {
		float phase = age % 24F;
		float beat = pulse(phase, 2F, 2F) + 0.55F * pulse(phase, 7F, 2.5F);
		pose.pushPose();
		pose.translate(0, 6.6F / 16F, -0.35F / 16F);
		pose.scale(0.61F + 0.08F * beat, 0.68F + 0.08F * beat, 0.85F + 0.35F * beat);
		PoseStack.Pose transform = pose.last();
		for (int side : new int[]{-1, 1}) {
			heartVertex(transform, consumer, frame, 0, 0, side, 0, 0, 0, 0, side);
			heartVertex(transform, consumer, frame, 0, 8, side, 0, 8, 0, 0, side);
			heartVertex(transform, consumer, frame, 9, 8, side, 9, 8, 0, 0, side);
			heartVertex(transform, consumer, frame, 9, 0, side, 9, 0, 0, 0, side);
		}
		for (int i = 0; i < OUTLINE.length; i++) {
			int[] a = OUTLINE[i];
			int[] b = OUTLINE[(i + 1) % OUTLINE.length];
			int nx = Integer.signum(b[1] - a[1]);
			int ny = Integer.signum(a[0] - b[0]);
			float u = nx == 0 ? 9.5F : 10.5F;
			heartVertex(transform, consumer, frame, a[0], a[1], -1, u, 0, nx, ny, 0);
			heartVertex(transform, consumer, frame, a[0], a[1], 1, u, 2, nx, ny, 0);
			heartVertex(transform, consumer, frame, b[0], b[1], 1, u, 2, nx, ny, 0);
			heartVertex(transform, consumer, frame, b[0], b[1], -1, u, 0, nx, ny, 0);
		}
		pose.popPose();
	}

	private static float pulse(float phase, float center, float width) {
		float t = Math.max(0, 1F - Math.abs(phase - center) / width);
		return t * t * (3F - 2F * t);
	}

	private static void heartVertex(PoseStack.Pose pose, VertexConsumer consumer, int frame, float x, float y, float z,
			float u, float v, int nx, int ny, int nz) {
		consumer.vertex(pose.pose(), (x - 4.5F) / 16F, (y - 4F) / 16F, z / 16F)
				.color(255, 255, 255, 255).uv(u / 16F, (frame * 8F + v) / 64F)
				.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
				.normal(pose.normal(), nx, ny, nz).endVertex();
	}

	private static void drawArm(PoseStack pose, VertexConsumer consumer, ModelPart arm, int side, float u, float pulse, int frame) {
		pose.pushPose();
		arm.translateAndRotate(pose);
		float inner = side * -0.65F;
		float outer = side * 2.8F;
		int color = Math.round(215 + 40 * pulse);
		quad(pose.last(), consumer, frame, inner, -1.9F, outer, -1.9F, u, u + 0.125F, color, -2);
		quad(pose.last(), consumer, frame, outer, -1.9F, outer, 1.9F, u + 0.125F, u + 0.25F, color, -2);
		pose.popPose();
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, int frame, float brightness) {
		int color = Math.round(brightness * 255);
		float depth = 1.35F;
		float width = 3.35F;
		quad(pose, consumer, frame, -width, depth, -width, -depth, 0, 0.125F, color, 0);
		quad(pose, consumer, frame, -width, -depth, width, -depth, 0.125F, 0.375F, color, 0);
		quad(pose, consumer, frame, width, -depth, width, depth, 0.375F, 0.5F, color, 0);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int frame, float x0, float z0, float x1, float z1,
			float u0, float u1, int color, float top) {
		float v = frame / 8F;
		float normalX = Math.signum(z1 - z0) * (x0 < 0 ? -1 : 1);
		float normalZ = z0 == z1 ? -1 : 0;
		vertex(pose, consumer, x0, top, z0, u0, v, color, normalX, normalZ);
		vertex(pose, consumer, x0, top + 12, z0, u0, v + 0.125F, color, normalX, normalZ);
		vertex(pose, consumer, x1, top + 12, z1, u1, v + 0.125F, color, normalX, normalZ);
		vertex(pose, consumer, x1, top, z1, u1, v, color, normalX, normalZ);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, float u,
			float v, int color, float normalX, float normalZ) {
		consumer.vertex(pose.pose(), x / 16F, y / 16F, z / 16F)
				.color(255, 255, 255, color).uv(u, v)
				.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
				.normal(pose.normal(), normalX, 0, normalZ).endVertex();
	}
}
