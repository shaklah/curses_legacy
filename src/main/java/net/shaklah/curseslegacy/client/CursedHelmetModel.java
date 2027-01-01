package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

final class CursedHelmetModel extends HumanoidModel<LivingEntity> {
	private static final List<Face> FACES = createFaces();

	private static List<Face> createFaces() {
		float[][] mesh = CursedHelmetMesh.FACES;
		List<Face> faces = new java.util.ArrayList<>(mesh.length);
		for (int i = 0; i < mesh.length; i++) {
			Vector3f normal = Face.normalOf(mesh[i]);
			if (i < 52) {
				normal.add(Face.normalOf(mesh[i ^ 1])).normalize();
			}
			faces.add(new Face(mesh[i], normal));
		}
		return List.copyOf(faces);
	}

	CursedHelmetModel() {
		super(new ModelPart(List.of(), Map.of(
				"head", emptyPart(), "hat", emptyPart(), "body", emptyPart(),
				"left_arm", emptyPart(), "right_arm", emptyPart(), "left_leg", emptyPart(), "right_leg", emptyPart())));
	}

	private static ModelPart emptyPart() {
		return new ModelPart(List.of(), Map.of());
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay,
			float red, float green, float blue, float alpha) {
		pose.pushPose();
		head.translateAndRotate(pose);
		PoseStack.Pose transform = pose.last();
		for (Face face : FACES) {
			face.render(transform, consumer, light, overlay, red, green, blue, alpha);
		}
		pose.popPose();
	}

	private record Face(float[] vertices, Vector3f normal) {
		private static Vector3f normalOf(float[] v) {
			Vector3f edge = new Vector3f(v[5] - v[0], v[6] - v[1], v[7] - v[2]);
			return edge.cross(v[10] - v[0], v[11] - v[1], v[12] - v[2]).normalize();
		}

		void render(PoseStack.Pose pose, VertexConsumer consumer, int light, int overlay,
				float red, float green, float blue, float alpha) {
			for (int i = 0; i < vertices.length; i += 5) {
				consumer.vertex(pose.pose(), vertices[i] / 16F, vertices[i + 1] / 16F, vertices[i + 2] / 16F)
						.color(red, green, blue, alpha)
						.uv(vertices[i + 3] / 64F, vertices[i + 4] / 64F)
						.overlayCoords(overlay).uv2(light)
						.normal(pose.normal(), normal.x, normal.y, normal.z).endVertex();
			}
		}
	}
}
