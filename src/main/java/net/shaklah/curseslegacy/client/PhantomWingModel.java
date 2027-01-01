package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.shaklah.curseslegacy.network.WingBeatMessage.Kind;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class PhantomWingModel {
	private static final float[][] REST = {
			{0, 0, 1}, {5, 0, 3}, {9, -1, 2}, {21, -2, 0}, {18, -1, 5},
			{22, 0, 9}, {16, 0, 10}, {17, 1, 16}, {10, 1, 12}, {6, 1, 14}, {2, 0, 8}
	};
	private static final int[][] FACES = {
			{0, 1, 10}, {1, 2, 10}, {2, 3, 4}, {2, 4, 5}, {2, 5, 6}, {2, 6, 7},
			{2, 7, 8}, {2, 8, 9}, {2, 9, 10}
	};
	private final ModelPart bone = createBone();
	private final Quaternionf rotation = new Quaternionf();
	private final Vector3f[] points = new Vector3f[REST.length];
	private final Vector3f normal = new Vector3f();
	private final Vector3f edge = new Vector3f();

	private static ModelPart createBone() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("bone", CubeListBuilder.create().texOffs(20, 20)
				.addBox(-1F, 0F, -1F, 2F, 2F, 2F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 32, 256).bakeRoot().getChild("bone");
	}

	PhantomWingModel() {
		for (int i = 0; i < points.length; i++) points[i] = new Vector3f();
	}

	void animate(Kind kind, float time, float strength, float hover) {
		boolean dash = kind.dash();
		float power = strength * (kind == Kind.AIR ? 0.72F : 1F);
		float hoverLift = hover * 0.32F;
		float shoulder = hoverLift + power * WingMotion.lift(time, 0F, dash);
		float elbow = hoverLift + power * WingMotion.lift(time, 0.55F, dash);
		float wrist = hoverLift + power * WingMotion.lift(time, 1.1F, dash);
		float tip = hoverLift + power * WingMotion.lift(time, 1.7F, dash);
		float fold = hover * 0.04F + strength * (0.32F * (1F - WingMotion.smooth(time / 2.5F))
				+ 0.85F * WingMotion.fold(time));
		float sweep = hover * 0.08F + strength * 0.16F;
		if (dash) {
			sweep = strength * WingMotion.dashSweep(time);
		}
		points[0].zero();
		segment(1, 0, sweep + 0.22F * fold, shoulder);
		segment(2, 1, sweep - 0.34F * fold, elbow);
		segment(3, 2, sweep + 0.62F * fold, wrist);
		segment(5, 2, sweep + 0.26F * fold, tip);
		segment(7, 2, sweep - 0.14F * fold, tip * 0.72F);
		segment(9, 2, sweep - 0.18F * fold, wrist * 0.4F);
		segment(10, 0, sweep, shoulder * 0.35F);
		notch(4, 3, 5, 0.3F, 0.5F, fold);
		notch(6, 5, 7, 0.3F, 0.4F, fold);
		notch(8, 7, 9, 0.36F, 0.36F, fold);
	}

	private void segment(int index, int parent, float sweep, float lift) {
		float[] a = REST[parent];
		float[] b = REST[index];
		points[index].set(b[0] - a[0], b[1] - a[1], b[2] - a[2])
				.rotateZ(-lift).rotateY(-sweep).add(points[parent]);
	}

	private void notch(int index, int first, int second, float a, float b, float fold) {
		Vector3f point = points[index];
		point.set(points[2]).mul(1F - a - b).fma(a, points[first]).fma(b, points[second]);
		point.y += 0.45F + 0.75F * fold;
	}

	void render(PoseStack stack, VertexConsumer consumer, int side, float size, float opacity, float age) {
		PoseStack.Pose pose = stack.last();
		int frame = (Mth.floor(age * 0.5F) + (side > 0 ? 3 : 0)) % 8;
		for (int[] face : FACES) {
			Vector3f a = points[face[0]];
			normal.set(points[face[1]]).sub(a).cross(edge.set(points[face[2]]).sub(a)).normalize();
			for (int i = 0; i < 4; i++) {
				int index = face[Math.min(i, 2)];
				Vector3f point = points[index];
				float[] uv = REST[index];
				consumer.vertex(pose.pose(), side * point.x * size / 16F, point.y * size / 16F, point.z * size / 16F)
						.color(1F, 1F, 1F, opacity).uv((uv[0] + 0.5F) / 32F, (frame * 32F + uv[2] + 0.5F) / 256F)
						.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
						.normal(pose.normal(), side * normal.x, normal.y, normal.z).endVertex();
			}
		}
		drawBone(stack, consumer, side, size, opacity, 0, 1, 1.65F);
		drawBone(stack, consumer, side, size, opacity, 1, 2, 1.65F);
		drawBone(stack, consumer, side, size, opacity, 2, 3, 1.45F);
		drawBone(stack, consumer, side, size, opacity, 2, 5, 1.2F);
		drawBone(stack, consumer, side, size, opacity, 2, 7, 1.2F);
		for (int i = 0; i < 3; i++) {
			float clock = age + i * 3F + (side > 0 ? 4F : 0F);
			float life = clock % 10F / 10F;
			Vector3f origin = points[3 + i * 2];
			float x = side * (origin.x * size + life * 3F) / 16F;
			float y = (origin.y * size - life * (2F + i)) / 16F;
			float z = (origin.z * size + life * 5F) / 16F;
			float radius = (1F - life) * 0.055F;
			float alpha = opacity * (1F - life);
			for (int corner = 0; corner < 4; corner++) {
				int u = corner == 0 || corner == 3 ? 0 : 1;
				int v = corner < 2 ? 0 : 1;
				consumer.vertex(pose.pose(), x + (2 * u - 1) * radius, y + (2 * v - 1) * radius,
						z + (2 * v - 1) * radius)
						.color(1F, 1F, 1F, alpha).uv((i * 5F + u * 5F) / 32F, (24F + v * 5F) / 256F)
						.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
						.normal(pose.normal(), 0, 0, 1).endVertex();
			}
		}
	}

	private void drawBone(PoseStack stack, VertexConsumer consumer, int side, float size, float opacity,
			int start, int end, float thickness) {
		Vector3f root = points[start];
		edge.set(points[end]).sub(root);
		edge.x *= side;
		float length = edge.length();
		edge.div(length);
		stack.pushPose();
		stack.translate(side * root.x * size / 16F, root.y * size / 16F, root.z * size / 16F);
		stack.mulPose(rotation.rotationTo(0F, 1F, 0F, edge.x, edge.y, edge.z));
		float width = thickness * size * 0.5F;
		stack.scale(width, length * size * 0.5F, width);
		bone.render(stack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, opacity);
		stack.popPose();
	}
}
