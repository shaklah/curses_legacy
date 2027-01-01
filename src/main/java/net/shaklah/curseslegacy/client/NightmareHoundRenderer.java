package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.entity.NightmareHound;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class NightmareHoundRenderer extends MobRenderer<NightmareHound, NightmareHoundModel> {
	private static final ResourceLocation TEXTURE = new ResourceLocation(CurseslegacyMod.MODID,
			"textures/entity/nightmare_hound.png");
	private static final ResourceLocation EYES_TEXTURE = new ResourceLocation(CurseslegacyMod.MODID,
			"textures/entity/nightmare_hound_eyes.png");

	private static final ResourceLocation ENAMEL = new ResourceLocation("minecraft", "textures/misc/white.png");
	private static final RenderType BODY_DEPTH = BodyPass.depth();
	private static final RenderType BODY_COLOR = RenderType.entityTranslucentCull(TEXTURE);

	public NightmareHoundRenderer(EntityRendererProvider.Context context) {
		super(context, new NightmareHoundModel(context.bakeLayer(NightmareHoundModel.LAYER)), 0.0F);
		this.addLayer(new RenderLayer<NightmareHound, NightmareHoundModel>(this) {
			@Override
			public void render(PoseStack pose, MultiBufferSource buffers, int light, NightmareHound entity,
					float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
				if (!entity.isInvisible()) {
					renderBody(pose, buffers, light, entity);
					getParentModel().renderDetails(pose, buffers, RenderType.eyes(EYES_TEXTURE),
						RenderType.entityCutoutNoCull(ENAMEL), light);
				}
			}
		});
	}

	private void renderBody(PoseStack pose, MultiBufferSource buffers, int light, NightmareHound entity) {
		// Finish the depth pass before blending the nearest surfaces of this hound.
		MultiBufferSource.BufferSource source = buffers instanceof MultiBufferSource.BufferSource batch ? batch : null;
		if (source != null) {
			source.endBatch(BODY_DEPTH);
		}
		int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
		model.renderToBuffer(pose, buffers.getBuffer(BODY_COLOR), light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
		if (source != null) {
			source.endBatch(BODY_COLOR);
		}
	}

	@Override
	public ResourceLocation getTextureLocation(NightmareHound entity) {
		return TEXTURE;
	}

	@Override
	protected RenderType getRenderType(NightmareHound entity, boolean bodyVisible, boolean translucent, boolean glowing) {
		return bodyVisible ? BODY_DEPTH
				: super.getRenderType(entity, false, translucent, glowing);
	}

	private abstract static class BodyPass extends RenderType {
		private BodyPass() {
			super("hound_depth", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256,
					false, false, () -> {}, () -> {});
		}

		static RenderType depth() {
			return create("curseslegacy_hound_depth", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
					256, false, false, CompositeState.builder()
							.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_CULL_SHADER)
							.setTextureState(new TextureStateShard(TEXTURE, false, false))
							.setLightmapState(LIGHTMAP)
							.setOverlayState(OVERLAY)
							.setWriteMaskState(DEPTH_WRITE)
							.createCompositeState(false));
		}
	}

	@Override
	protected void scale(NightmareHound entity, PoseStack poseStack, float partialTickTime) {
		float progress = Mth.clamp((entity.tickCount + partialTickTime) / NightmareHound.ARRIVAL_TICKS, 0.0F, 1.0F);
		float rise = Mth.lerp(progress * progress * (3.0F - 2.0F * progress), 0.58F, 1.0F);
		poseStack.scale(1.08F, rise, 1.10F);
	}
}
