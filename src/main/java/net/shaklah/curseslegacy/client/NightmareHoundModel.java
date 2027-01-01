package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.entity.NightmareHound;

import java.util.Set;

final class NightmareHoundModel extends HierarchicalModel<NightmareHound> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(
			new ResourceLocation(CurseslegacyMod.MODID, "nightmare_hound"), "main");
	private static final Patch COAT = new Patch(21, 0, 6, 6, 7);
	private static final Patch LEG = new Patch(0, 18, 2, 8, 2);
	private static final float TAIL_LENGTH = 11.75F / 3.0F;
	private static final FurRow[] MANE = {
			new FurRow(-5.85F, -2.1F, 2.0F, 3.4F, 43.545F, 31.428F, 17.606F, 37.155F),
			new FurRow(-4.3F, -2.3F, 2.53333F, 4.25F, 36.045F, 24.163F, 15.081F, 43.456F),
			new FurRow(-2.81667F, -1.6F, 2.73333F, 4.55F, 33.545F, 21.115F, 15.204F, 48.707F),
			new FurRow(-1.55F, -1.2F, 2.65F, 4.3F, 28.545F, 16.721F, 12.907F, 54.368F),
			new FurRow(0.45F, -0.95F, 2.43333F, 3.76667F, 23.545F, 12.969F, 9.985F, 59.854F),
			new FurRow(2.61667F, -0.7F, 1.93333F, 3.0F, 21.045F, 12.027F, 7.307F, 57.582F),
			new FurRow(4.55F, -0.7F, 1.4F, 2.0F, 21.045F, 11.702F, 7.821F, 60.05F)
	};
	private static final float[] TAIL_RADII = {1.2F, 1.45F, 1.1F};
	private static final float[] FUR_LENGTHS = {3.02F, 2.88F, 3.04F, 2.91F, 2.76F, 2.46F};

	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart eyeLayer;
	private final ModelPart jaw;
	private final ModelPart teeth;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart[] tail = new ModelPart[TAIL_RADII.length];
	private final ModelPart[][] mane = new ModelPart[MANE.length][3];
	private final ModelPart[][] fur = new ModelPart[FUR_LENGTHS.length][6];
	private final ModelPart[] front = new ModelPart[2];
	private final ModelPart[] hind = new ModelPart[2];
	private float bodyOpacity;

	NightmareHoundModel(ModelPart root) {
		this.root = root;
		body = root.getChild("body");
		for (int i = 0; i < MANE.length; i++) {
			bindRow(body, mane[i], i, MANE[i].width, MANE[i].length);
		}
		head = body.getChild("head");
		eyeLayer = head.getChild("eyes");
		eyeLayer.visible = false;
		jaw = head.getChild("jaw");
		teeth = head.getChild("teeth");
		teeth.visible = false;
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail[0] = body.getChild("tail");
		tail[1] = tail[0].getChild("middle");
		tail[2] = tail[1].getChild("tip");
		for (int i = 0; i < fur.length; i++) {
			bindRow(tail[i / 2], fur[i], i, TAIL_RADII[i / 2] * 1.84F, FUR_LENGTHS[i]);
		}
		for (int i = 0; i < 2; i++) {
			front[i] = root.getChild("front_" + i);
			hind[i] = root.getChild("hind_" + i);
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", COAT.box(-2.875F, 0, -6.8F, 5.75F, 5.7F, 16.6F),
				PartPose.offset(0, 9.35F, 0));
		body.addOrReplaceChild("shoulders", new Patch(21, 0, 8, 6, 7).box(-3.36F, 0, 0, 6.72F, 7.9F, 7.8F),
				PartPose.offsetAndRotation(0, -2, -6.7F, -0.13F, 0, 0));
		body.addOrReplaceChild("hips", new Patch(18, 14, 6, 6, 6).box(-2.95F, 0.05F, 5.2F, 5.9F, 5.7F, 4.7F),
				PartPose.ZERO);
		body.addOrReplaceChild("neck", new Patch(21, 0, 5, 5, 4).box(-2.65F, -0.7F, -8.4F, 5.3F, 6.1F, 3.8F),
				PartPose.ZERO);
		body.addOrReplaceChild("back", COAT.box(-3.1F, 0, 0, 6.2F, 5.75F, 8.8F),
				PartPose.offsetAndRotation(0, -1.6F, -2.4F, -0.24F, 0, 0));
		addMane(body);
		addHead(body);
		addTail(body);
		for (int i = 0; i < 2; i++) {
			float side = i == 0 ? -1 : 1;
			PartDefinition fore = root.addOrReplaceChild("front_" + i, leg(1.74F, 4.7F, 1.95F),
					PartPose.offset(side * 1.9F, 13.7F, -4.1F));
			fore.addOrReplaceChild("lower", leg(1.5F, 5.74F, 1.62F), PartPose.offset(0, 4.7F, 0));
			PartDefinition thigh = root.addOrReplaceChild("hind_" + i, leg(2.55F, 4.2F, 3.85F),
					PartPose.offset(side * 1.55F, 13.7F, 7.8F));
			PartDefinition shin = thigh.addOrReplaceChild("shin", leg(1.8F, 3.55F, 2.05F), PartPose.offset(0, 4.2F, 0));
			shin.addOrReplaceChild("lower", leg(1.48F, 4.1F, 1.55F), PartPose.offset(0, 3.55F, 0));
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static CubeListBuilder leg(float width, float length, float depth) {
		return LEG.box(-width / 2, -0.55F, -depth / 2, width, length + 0.95F, depth);
	}

	private static void addMane(PartDefinition body) {
		for (int i = 0; i < MANE.length; i++) {
			FurRow row = MANE[i];
			for (int side = -1; side <= 1; side++) {
				float offset = Math.abs(side);
				addStrand(body, i, side + 1, row, side * row.width * 0.91F,
						row.y + offset * 0.9F, row.z - offset * 0.2F, false);
			}
		}
	}

	private static void addStrand(PartDefinition parent, int row, int index, FurRow angles,
			float x, float y, float z, boolean underside) {
		int side = index % 3 - 1;
		float pitch = side == 0 ? angles.centerPitch : angles.sidePitch;
		float roll = side * angles.roll + (underside ? 180.0F : 0.0F);
		parent.addOrReplaceChild("strand_" + row + "_" + index,
				CubeListBuilder.create().texOffs(25, 0)
						.addBox(-1.5F, 0, -0.4F, 3, 0, 4, Set.of(Direction.UP, Direction.DOWN)),
				PartPose.offsetAndRotation(x, y, z, pitch * Mth.DEG_TO_RAD,
						-side * angles.yaw * Mth.DEG_TO_RAD, roll * Mth.DEG_TO_RAD));
	}

	private static void bindRow(ModelPart parent, ModelPart[] strands, int row, float width, float length) {
		float sideScale = strands.length == 3 ? 1.15F : 1.56F / 1.84F;
		for (int i = 0; i < strands.length; i++) {
			ModelPart strand = parent.getChild("strand_" + row + "_" + i);
			strand.xScale = width * (i % 3 == 1 ? 1.0F : sideScale) / 3.0F;
			strand.zScale = length / 4.0F;
			strands[i] = strand;
		}
	}

	private static void addHead(PartDefinition body) {
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, 2.25F, -8.5F));
		head.addOrReplaceChild("skull", new Patch(0, 0, 6, 6, 4).box(-2.65F, -3, -2.1F, 5.3F, 5.9F, 4.5F),
				PartPose.ZERO);
		head.addOrReplaceChild("eyes", CubeListBuilder.create()
				.texOffs(5, 6).addBox(-1.82F, -1.03F, -2.12F, 1, 2, 0, Set.of(Direction.NORTH))
				.texOffs(8, 6).addBox(0.82F, -1.03F, -2.12F, 1, 2, 0, Set.of(Direction.NORTH)),
				PartPose.ZERO);
		Patch muzzle = new Patch(0, 10, 3, 2, 4);
		head.addOrReplaceChild("muzzle", muzzle.box(-1.5F, -0.05F, -7.2F, 3, 1.75F, 5.35F), PartPose.ZERO);
		head.addOrReplaceChild("nose", muzzle.box(-1.45F, -0.08F, -7.35F, 2.9F, 1.18F, 0.7F), PartPose.ZERO);
		head.addOrReplaceChild("jaw", new Patch(0, 10, 3, 1, 4).box(-1.4F, 0, -5.25F, 2.8F, 1, 5.3F),
				PartPose.offset(0, 1.92F, -1.7F));
		CubeListBuilder teeth = CubeListBuilder.create().texOffs(0, 0);
		for (int side : new int[]{-1, 1}) {
			head.addOrReplaceChild(side == 1 ? "left_ear" : "right_ear",
					new Patch(16, 14, 2, 2, 1).box(-0.7F, -4.3F, -0.6F, 1.4F, 4.7F, 1.2F),
					PartPose.offsetAndRotation(side * 1.82F, -2.75F, 0.3F, -0.35F, 0, side * 0.12F));
			teeth.addBox(side * 1.22F - 0.19F, 1.64F, -7.1F, 0.38F, 0.8F, 0.38F)
					.addBox(side * 1.22F - 0.19F, 1.64F, -5.9F, 0.38F, 0.54F, 0.38F)
					.addBox(side * 0.46F - 0.15F, 1.63F, -7.22F, 0.3F, 0.39F, 0.32F);
		}
		head.addOrReplaceChild("teeth", teeth, PartPose.ZERO);
	}

	private static void addTail(PartDefinition body) {
		PartDefinition parent = body;
		String[] names = {"tail", "middle", "tip"};
		for (int i = 0; i < TAIL_RADII.length; i++) {
			float radius = TAIL_RADII[i];
			float width = radius * 2.0F;
			parent = parent.addOrReplaceChild(names[i],
					new Patch(9, 18, 2, 3, 2).box(-radius, -radius, -0.4F, width, width, TAIL_LENGTH + 0.4F),
					i == 0 ? PartPose.offset(0, 2.3F, 9.05F) : PartPose.offset(0, 0, TAIL_LENGTH));
			for (int row = 0; row < 2; row++) {
				int index = i * 2 + row;
				float z = row == 0 ? 0.12F : 1.94F;
				for (int strand = 0; strand < 6; strand++) {
					int side = strand % 3 - 1;
					boolean underside = strand >= 3;
					float sign = underside ? -1.0F : 1.0F;
					float height = side == 0 ? 0.9F : 0.54F;
					addStrand(parent, index, strand, MANE[index + 1], sign * side * radius * 0.91F,
							-sign * radius * height, z - Math.abs(side) * 0.14F, underside);
				}
			}
		}
	}

	@Override
	public ModelPart root() {
		return root;
	}

	@Override
	public void setupAnim(NightmareHound entity, float limbSwing, float limbSwingAmount, float age,
			float yaw, float pitch) {
		float arrival = Mth.clamp(age / NightmareHound.ARRIVAL_TICKS, 0, 1);
		bodyOpacity = Mth.lerp(arrival, 0.24F, 0.52F);
		float leap = entity.leapProgress(age - entity.tickCount);
		float speed = Mth.clamp(limbSwingAmount, 0, 1);
		float stride = speed * speed * (3.0F - 2.0F * speed) * (1 - leap);
		float phase = limbSwing * 0.78F;
		float swing = Mth.sin(phase) * stride;
		float breath = Mth.sin(age * 0.16F);
		float lift = swing * swing * 0.35F;
		animateFur(age, phase, stride, leap);
		body.y = 9.35F - lift + 0.1F * breath;
		body.xRot = 0.045F * swing - 0.14F * leap;
		head.yRot = Mth.clamp(Mth.wrapDegrees(yaw) * Mth.DEG_TO_RAD, -0.7F, 0.7F) * (1 - leap);
		head.xRot = 0.04F + Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.28F, 0.28F) + 0.08F * stride;
		head.zRot = 0.035F * breath * (1 - stride);
		jaw.xRot = 0.09F + 0.025F * breath + 0.12F * stride + 0.24F * leap;
		leftEar.xRot = rightEar.xRot = -0.35F - 0.18F * stride - 0.15F * leap;
		leftEar.zRot = 0.12F + 0.03F * breath;
		rightEar.zRot = -0.12F - 0.03F * breath;
		tail[0].xRot = 0.12F + 0.07F * breath + 0.1F * leap;
		tail[1].xRot = -0.18F + 0.04F * Mth.sin(age * 0.16F - 0.7F);
		tail[2].xRot = -0.23F + 0.05F * Mth.sin(age * 0.16F - 1.4F);
		for (int i = 0; i < tail.length; i++) {
			tail[i].yRot = 0.08F * Mth.sin(age * 0.12F - i * 0.7F) + 0.05F * swing;
		}
		for (int i = 0; i < 2; i++) {
			float side = i == 0 ? -1 : 1;
			float step = swing * side;
			float bend = Math.max(0, side * Mth.cos(phase));
			bend = bend * bend * stride;
			front[i].xRot = 0.19F - 0.38F * step + 0.14F * bend + 0.52F * leap;
			front[i].getChild("lower").xRot = -0.37F - 0.32F * bend + 0.26F * leap;
			hind[i].xRot = -0.54F + 0.34F * step - 0.15F * bend + 0.12F * leap;
			ModelPart shin = hind[i].getChild("shin");
			shin.xRot = 1.15F + 0.26F * bend - 0.58F * leap;
			shin.getChild("lower").xRot = -0.74F - 0.18F * bend + 0.35F * leap;
		}
	}

	private void animateFur(float age, float phase, float stride, float leap) {
		for (int i = 0; i < mane.length; i++) {
			float ripple = Mth.sin(age * 0.16F - i * 0.42F) * 0.022F;
			float motion = Mth.sin(phase - i * 0.35F) * stride * 0.035F;
			float tilt = ripple + motion - leap * 0.055F;
			for (ModelPart strand : mane[i]) {
				strand.xRot = strand.getInitialPose().xRot + tilt;
			}
		}
		for (int i = 0; i < fur.length; i++) {
			float ripple = Mth.sin(age * 0.16F - 1.1F - i * 0.4F) * 0.018F;
			float motion = Mth.sin(phase - 1.4F - i * 0.35F) * stride * 0.026F;
			float tilt = ripple + motion - leap * 0.035F;
			for (ModelPart strand : fur[i]) {
				strand.xRot = strand.getInitialPose().xRot + tilt;
			}
		}
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay,
			float red, float green, float blue, float alpha) {
		super.renderToBuffer(pose, vertices, light, overlay, red, green, blue, alpha * bodyOpacity);
	}

	void renderDetails(PoseStack pose, MultiBufferSource buffers, RenderType eyes, RenderType enamel, int light) {
		pose.pushPose();
		body.translateAndRotate(pose);
		head.translateAndRotate(pose);
		eyeLayer.visible = true;
		eyeLayer.render(pose, buffers.getBuffer(eyes), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		eyeLayer.visible = false;
		teeth.visible = true;
		teeth.render(pose, buffers.getBuffer(enamel), light, OverlayTexture.NO_OVERLAY, 0.96F, 0.95F, 0.9F, 1.0F);
		teeth.visible = false;
		pose.popPose();
	}

	private record FurRow(float z, float y, float width, float length, float centerPitch,
			float sidePitch, float yaw, float roll) {
	}

	private record Patch(int u, int v, int width, int height, int depth) {
		CubeListBuilder box(float x, float y, float z, float w, float h, float d) {
			float dx = (w - width) / 2;
			float dy = (h - height) / 2;
			float dz = (d - depth) / 2;
			return CubeListBuilder.create().texOffs(u, v).addBox(x + dx, y + dy, z + dz,
					width, height, depth, new CubeDeformation(dx, dy, dz));
		}
	}
}
