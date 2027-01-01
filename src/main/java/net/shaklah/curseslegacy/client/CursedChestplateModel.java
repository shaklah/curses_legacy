package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.shaklah.curseslegacy.procedures.WingFlight;
import net.shaklah.curseslegacy.network.WingBeatMessage;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class CursedChestplateModel extends HumanoidModel<LivingEntity> {
	private static final float ROOT_X = 2.15F;
	private static final float ROOT_Y = 0.5F;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final Fingers leftFingers;
	private final Fingers rightFingers;
	private final ModelPart leftTail;
	private final ModelPart rightTail;
	private final ModelPart leftFringe;
	private final ModelPart rightFringe;
	private final WeakHashMap<LivingEntity, Motion> motion = new WeakHashMap<>();

	CursedChestplateModel() {
		super(createLayer().bakeRoot());
		leftWing = body.getChild("wing_1");
		rightWing = body.getChild("wing_-1");
		leftFingers = new Fingers(leftWing, 1);
		rightFingers = new Fingers(rightWing, -1);
		leftTail = body.getChild("tail_1");
		rightTail = body.getChild("tail_-1");
		leftFringe = body.getChild("front_fringe_1");
		rightFringe = body.getChild("front_fringe_-1");
	}

	private static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		for (String name : new String[]{"head", "hat", "left_leg", "right_leg"}) {
			root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
		}
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.35F)), PartPose.ZERO);
		addArm(root, false);
		addArm(root, true);
		for (int side : new int[]{-1, 1}) {
			addScarf(body, side);
			addWing(body, side);
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static void addArm(PartDefinition root, boolean leather) {
		float x = leather ? -1 : -3;
		int u = leather ? 16 : 0;
		CubeListBuilder arm = CubeListBuilder.create().texOffs(u, 24)
				.addBox(x, -2, -2, 4, 12, 4, new CubeDeformation(0.3F))
				.texOffs(u, 40).addBox(x, 6, -2, 4, 4, 4, new CubeDeformation(0.55F))
				.texOffs(32, leather ? 34 : 24)
				.addBox(x - 0.5F, -2, -2.5F, 5, 4, 5, new CubeDeformation(0.1F));
		PartDefinition part = root.addOrReplaceChild(leather ? "left_arm" : "right_arm", arm,
				PartPose.offset(leather ? 5 : -5, 2, 0));
		if (leather) {
			addShoulderCloth(part);
		} else {
			part.addOrReplaceChild("pauldron", CubeListBuilder.create()
					.texOffs(32, 44).addBox(-2.5F, -1, -2.5F, 5, 2, 5, new CubeDeformation(0.35F))
					.texOffs(32, 51).addBox(-2.5F, 0.55F, -2.5F, 5, 1, 5, new CubeDeformation(0.45F)),
					PartPose.offsetAndRotation(-1.35F, -1.65F, 0, 0, 0, -0.32F));
			part.addOrReplaceChild("lower_plate", CubeListBuilder.create()
					.texOffs(32, 57).addBox(-2.5F, -1, -2.5F, 5, 2, 5, new CubeDeformation(0.15F)),
					PartPose.offsetAndRotation(-1.15F, 2.45F, 0, 0, 0, -0.16F));
		}
	}

	private static void addShoulderCloth(PartDefinition arm) {
		arm.addOrReplaceChild("buckle", CubeListBuilder.create().texOffs(20, 16)
				.addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1),
				PartPose.offsetAndRotation(0.15F, 1.45F, -3.1F, 0, 0, 0.14F));
		for (int side : new int[]{-1, 1}) {
			arm.addOrReplaceChild("fringe_" + side, CubeListBuilder.create().texOffs(0, 16)
					.addBox(-2.5F, 0, 0, 5, 4, 0),
					PartPose.offsetAndRotation(1, 1.85F, side * 2.67F, side * 0.08F, 0, 0));
		}
		arm.addOrReplaceChild("outer_fringe", CubeListBuilder.create().texOffs(10, 16)
				.addBox(-2.5F, 0, 0, 5, 4, 0),
				PartPose.offsetAndRotation(3.67F, 1.85F, 0, 0, (float) Math.PI / 2, -0.08F));
	}

	private static void addScarf(PartDefinition body, int side) {
		float angle = side == 1 ? -0.39F : 0.32F;
		body.addOrReplaceChild("scarf_" + side, CubeListBuilder.create().texOffs(0, 50)
				.addBox(-2.5F, -1.5F, -4, 5, 3, 7),
				PartPose.offsetAndRotation(side * 2.15F, 2.8F, side == 1 ? -0.08F : 0, 0, 0, angle));
		body.addOrReplaceChild("front_fringe_" + side, CubeListBuilder.create().texOffs(0, 20)
				.mirror(side < 0).addBox(-2, 0, 0, 4, 4, 0),
				PartPose.offsetAndRotation(side * 2.1F, 4.15F, -3.55F, -0.05F, 0, angle * 0.35F));
		body.addOrReplaceChild("tail_" + side, CubeListBuilder.create().texOffs(24, 50)
				.addBox(-1.5F, 0, 0, 3, side == 1 ? 12 : 11, 1),
				PartPose.offsetAndRotation(side * 1.75F, 3.2F, 3.05F, 0.3F, 0, -side * 0.035F));
	}

	private static void addWing(PartDefinition body, int side) {
		PartDefinition wing = body.addOrReplaceChild("wing_" + side, CubeListBuilder.create(),
				PartPose.offsetAndRotation(side * ROOT_X, 3.6F, 2.25F, 0.16F, 0, 0));
		addBone(wing, "upper", side, ROOT_X, ROOT_Y, 3.25F, 4.4F, 4, 0.05F);
		addBone(wing, "middle", side, 3.25F, 4.4F, 6.55F, 6.2F, 4, 0.05F);
		addFinger(wing, "outer", side, 7.45F, 12.35F, 6, 0);
		addFinger(wing, "central", side, 3.85F, 12.45F, 7, -0.1F);
		addFinger(wing, "inner", side, 1.55F, 8.6F, 6, -0.1F);
	}

	private static void addFinger(PartDefinition wing, String name, int side, float x, float y,
			int length, float thickness) {
		float angle = (float) Math.atan2(side * (6.55F - x), y - 6.2F);
		wing.addOrReplaceChild(name, CubeListBuilder.create().texOffs(36, 0)
				.addBox(-0.5F, 0, -0.5F, 1, length, 1, new CubeDeformation(thickness)),
				PartPose.offsetAndRotation(side * (6.55F - ROOT_X), 6.2F - ROOT_Y, 0.35F, 0, 0, angle));
	}

	private static final float[][] MEMBRANE = {
			{ROOT_X, ROOT_Y}, {1.55F, 7.1F}, {1.22F, 8.5F}, {2.8F, 9.7F},
			{3.9F, 13.1F}, {5.3F, 11.05F}, {7.7F, 13.35F}, {6.55F, 6.2F},
			{3.25F, 4.4F}, {5.55F, 5.2F}
	};
	private static final int[][] TRIANGLES = {
			{0, 1, 8}, {8, 1, 7}, {1, 2, 7}, {2, 3, 7},
			{3, 4, 7}, {4, 5, 7}, {5, 6, 7},
			{0, 8, 9}, {8, 7, 9}
	};

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay,
			float red, float green, float blue, float alpha) {
		super.renderToBuffer(pose, consumer, light, overlay, red, green, blue, alpha);
		if (!body.visible || body.skipDraw) return;
		pose.pushPose();
		body.translateAndRotate(pose);
		drawMembrane(pose, consumer, leftWing, leftFingers, light, overlay, red, green, blue, alpha);
		drawMembrane(pose, consumer, rightWing, rightFingers, light, overlay, red, green, blue, alpha);
		pose.popPose();
	}

	private static void drawMembrane(PoseStack pose, VertexConsumer consumer, ModelPart wing, Fingers fingers,
			int light, int overlay, float red, float green, float blue, float alpha) {
		if (!wing.visible) return;
		pose.pushPose();
		wing.translateAndRotate(pose);
		PoseStack.Pose transform = pose.last();
		for (int[] triangle : TRIANGLES) {
			for (int i = 0; i < 4; i++) {
				int index = triangle[Math.min(i, 2)];
				float[] vertex = MEMBRANE[index];
				float u = (fingers.side == 1 ? 48F : 56F) + vertex[0];
				consumer.vertex(transform.pose(), fingers.side * (fingers.x[index] - ROOT_X) / 16F,
						(fingers.y[index] - ROOT_Y) / 16F, fingers.z[index] / 16F)
						.color(red, green, blue, alpha).uv(u / 64F, vertex[1] / 64F).overlayCoords(overlay).uv2(light)
						.normal(transform.normal(), 0, 0, 1).endVertex();
			}
		}
		pose.popPose();
	}

	private static final class Fingers {
		private final int side;
		private final ModelPart upper;
		private final ModelPart middle;
		private final ModelPart outer;
		private final ModelPart central;
		private final ModelPart inner;
		private final float[] x = new float[MEMBRANE.length];
		private final float[] y = new float[MEMBRANE.length];
		private final float[] z = new float[MEMBRANE.length];

		Fingers(ModelPart wing, int side) {
			this.side = side;
			upper = wing.getChild("upper");
			middle = wing.getChild("middle");
			outer = wing.getChild("outer");
			central = wing.getChild("central");
			inner = wing.getChild("inner");
			for (int i = 0; i < MEMBRANE.length; i++) {
				x[i] = MEMBRANE[i][0];
				y[i] = MEMBRANE[i][1];
			}
		}

		void spread(float amount, float age, float jump, boolean hovering, boolean dash) {
			float load = smooth(amount, 0.35F, 1F);
			float gust = hovering ? 0F : Mth.sin(age * 0.33F + side * 0.25F) * load;
			float upperAngle = -0.72F * smooth(amount, 0, 0.7F);
			float middleAngle = -0.32F * smooth(amount, 0.12F, 0.83F) + gust * 0.025F;
			float outerAngle = -0.85F * smooth(amount, 0.18F, 0.86F) + gust * 0.045F;
			float centerAngle = -0.20F * smooth(amount, 0.27F, 0.94F) + gust * 0.025F;
			float innerAngle = 0.02F * load;

			float bend = dash ? 0F : 1F;
			float elbowLift = bend * 0.85F * pulse(amount, 0, 0.32F, 0.78F) + 0.18F * load
					+ 0.48F * WingMotion.lift(jump, 0.55F, dash);
			float wristLift = bend * 0.55F * pulse(amount, 0.12F, 0.48F, 0.92F) + 0.12F * load
					+ 0.42F * WingMotion.lift(jump, 1.1F, dash);
			float tipLift = 0.24F * load + 0.10F * gust - bend * 0.42F * pulse(amount, 0.12F, 0.45F, 0.84F)
					+ 0.42F * WingMotion.lift(jump, 1.7F, dash);

			if (dash) {
				float flex = WingMotion.fold(jump);
				middleAngle += 0.3F * flex;
				outerAngle += 0.42F * flex;
				centerAngle += 0.18F * flex;
			}
			rotateVertex(8, 0, upperAngle, elbowLift);
			rotateVertex(7, 8, middleAngle, wristLift);
			rotateVertex(9, 8, middleAngle, wristLift);
			rotateVertex(2, 7, innerAngle, tipLift * 0.38F);
			rotateVertex(3, 7, (innerAngle + centerAngle) * 0.5F, tipLift * 0.55F);
			rotateVertex(4, 7, centerAngle, tipLift * 0.72F);
			rotateVertex(5, 7, (centerAngle + outerAngle) * 0.5F, tipLift * 0.86F);
			rotateVertex(6, 7, outerAngle, tipLift);
			x[1] = x[2] * 0.8F + ROOT_X * 0.16F + x[7] * 0.04F;
			y[1] = y[2] * 0.8F + ROOT_Y * 0.16F + y[7] * 0.04F;
			z[1] = z[2] * 0.8F + z[7] * 0.04F;
			z[3] += 0.23F * load;
			z[5] += 0.35F * load + 0.08F * gust;

			placeBone(upper, 0, 8, upperAngle, elbowLift);
			placeBone(middle, 8, 7, middleAngle, wristLift);
			placeFinger(outer, outerAngle, tipLift);
			placeFinger(central, centerAngle, tipLift * 0.72F);
			placeFinger(inner, innerAngle, tipLift * 0.38F);
		}

		private void placeBone(ModelPart bone, int start, int end, float angle, float lift) {
			bone.x = side * ((x[start] + x[end]) * 0.5F - ROOT_X);
			bone.y = (y[start] + y[end]) * 0.5F - ROOT_Y;
			bone.z = 0.35F + (z[start] + z[end]) * 0.5F;
			bone.zRot = bone.getInitialPose().zRot + side * angle;
			bone.xRot = lift;
		}

		private void placeFinger(ModelPart finger, float angle, float lift) {
			finger.x = side * (x[7] - ROOT_X);
			finger.y = y[7] - ROOT_Y;
			finger.z = 0.35F + z[7];
			finger.zRot = finger.getInitialPose().zRot + side * angle;
			finger.xRot = lift;
		}

		private void rotateVertex(int index, int pivot, float angle, float lift) {
			float dx = MEMBRANE[index][0] - MEMBRANE[pivot][0];
			float dy = MEMBRANE[index][1] - MEMBRANE[pivot][1];
			float sin = Mth.sin(angle);
			float cos = Mth.cos(angle);
			float projection = Mth.cos(lift);
			x[index] = x[pivot] + (dx * cos - dy * sin) * projection;
			y[index] = y[pivot] + (dx * sin + dy * cos) * projection;
			z[index] = z[pivot] + Mth.sqrt(dx * dx + dy * dy) * Mth.sin(lift);
		}

		private static float pulse(float value, float start, float peak, float end) {
			return smooth(value, start, peak) * (1F - smooth(value, peak, end));
		}

		private static float smooth(float value, float start, float end) {
			float t = Mth.clamp((value - start) / (end - start), 0F, 1F);
			return t * t * (3F - 2F * t);
		}
	}

	void animate(LivingEntity living, float partialTick) {
		Motion state = motion.computeIfAbsent(living, ignored -> new Motion());
		state.update(living);
		float age = living.tickCount + partialTick;
		float stride = living.walkAnimation.speed(partialTick);
		float step = Mth.sin(living.walkAnimation.position(partialTick)) * stride;
		float pitch = Mth.lerp(partialTick, state.previousPitch, state.pitch);
		pitch += state.hovering ? WingMotion.hoverSway(age) : Mth.sin(age * 0.12F) * 0.018F;
		float spread = Mth.lerp(partialTick, state.previousSpread, state.spread);
		float sway = state.hovering ? 0F : step * (living.isSprinting() ? 0.045F : 0.025F);
		float opening = Mth.lerp(partialTick, state.previousOpening, state.opening);
		float jump = state.blocked ? -1F : age - state.jumpTick;
		float lift = Fingers.pulse(jump, 0, 2.5F, 5F);
		float thrust = Fingers.pulse(jump, 2.5F, 5F, 9F);
		opening = Math.max(opening, Fingers.pulse(jump, 0, 4F, 9F));
		boolean dash = state.beat != null && state.beat.kind().dash();
		float sweep = dash ? Fingers.pulse(jump, 0, 4F, 10F) : 0F;
		if (dash) {
			float drive = WingMotion.smooth(jump / 2.5F) * (1F - WingMotion.smooth((jump - 5F) / 7F));
			pitch = Mth.lerp(drive, pitch, 1.57F - WingMotion.dashTilt(jump));
			spread += drive * 0.12F;
			opening = Math.max(opening, drive);
		} else {
			float stroke = WingMotion.lift(jump, 0F, false);
			pitch += 0.62F * lift + 0.35F * thrust + 0.37F * stroke;
			spread += 0.14F * thrust;
		}
		opening *= 1F - 0.65F * WingMotion.fold(jump);
		if (state.clearance < 1F && !state.blocked) {
			pitch = Math.min(pitch, state.clearance * 1.35F);
		}
		float turn = dash ? Mth.wrapDegrees(state.beat.yaw() - living.yBodyRot) * Mth.DEG_TO_RAD : 0F;
		float backward = dash ? WingMotion.dashSweep(jump) * sweep : 0F;
		leftWing.yRot = -turn * sweep - backward;
		rightWing.yRot = -turn * sweep + backward;
		leftWing.zScale = rightWing.zScale = state.blocked ? 1F : state.clearance;
		float crouchTilt = living.isCrouching() ? (state.hovering ? 0.15F : 0.5F) * opening : 0;
		leftWing.xRot = pitch + sway - crouchTilt;
		rightWing.xRot = pitch - sway - crouchTilt;
		leftWing.zRot = -spread;
		rightWing.zRot = spread;
		leftFingers.spread(opening, age, jump, state.hovering, dash);
		rightFingers.spread(opening, age, jump, state.hovering, dash);
		float drape = Mth.lerp(partialTick, state.previousDrape, state.drape);
		float swing = Mth.lerp(partialTick, state.previousSwing, state.swing);
		if (living instanceof AbstractClientPlayer player) {
			double dx = Mth.lerp(partialTick, player.xCloakO - player.xo, player.xCloak - player.getX());
			double dy = Mth.lerp(partialTick, player.yCloakO - player.yo, player.yCloak - player.getY());
			double dz = Mth.lerp(partialTick, player.zCloakO - player.zo, player.zCloak - player.getZ());
			float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
			float sin = Mth.sin(yaw);
			float cos = Mth.cos(yaw);
			float trail = Mth.clamp((float) (dx * sin - dz * cos), 0F, 0.6F);
			float bob = Mth.lerp(partialTick, player.oBob, player.bob);
			float walk = Mth.lerp(partialTick, player.walkDistO, player.walkDist);
			drape += trail * 0.38F + Mth.clamp((float) dy * 0.15F, -0.035F, 0.08F)
					+ Mth.sin(walk * 6F) * bob * 0.16F;
			swing += Mth.clamp((float) (-dx * cos - dz * sin) * 0.45F, -0.1F, 0.1F);
		}
		float flutter = 0.012F + 0.028F * stride;
		leftTail.xRot = drape + flutter * Mth.sin(age * 0.28F);
		rightTail.xRot = drape + flutter * Mth.sin(age * 0.28F - 1.15F);
		leftTail.zRot = -0.035F + swing + 0.018F * Mth.sin(age * 0.17F);
		rightTail.zRot = 0.035F + swing + 0.018F * Mth.sin(age * 0.17F - 0.8F);
		leftFringe.xRot = -0.05F - 0.35F * flutter * Mth.sin(age * 0.28F);
		rightFringe.xRot = -0.05F - 0.35F * flutter * Mth.sin(age * 0.28F - 1.15F);
	}

	private enum Pose {
		IDLE(0.16F, 0, 0.30F), WALK(0.18F, 0.015F, 0.32F), RUN(0.22F, 0.035F, 0.38F),
		CROUCH(0.25F, 0.10F, 0.46F), RISE(0.09F, 0.035F, 0.28F),
		SLOW_FALL(1.47F, 0.18F, 0.55F), HOVER(1.02F, 0.24F, 0.62F),
		FAST_FALL(0.09F, 0, 0.42F), BLOCKED(0.04F, -0.10F, 0.28F),
		SWIM(0.08F, 0.02F, 0.25F), GLIDE(0.06F, 0.04F, 0.22F);

		final float pitch;
		final float spread;
		final float drape;

		Pose(float pitch, float spread, float drape) {
			this.pitch = pitch;
			this.spread = spread;
			this.drape = drape;
		}

		static Pose select(LivingEntity living) {
			if (living.isFallFlying()) return GLIDE;
			if (living.isSwimming()) return SWIM;
			if (!living.onGround()) {
				if (living.getY() > living.yo) return RISE;
				if (living.isShiftKeyDown()) return HOVER;
				if (living instanceof LocalPlayer player && CursedJumpEvents.sprintHeld(player)) return FAST_FALL;
				return living.hasEffect(MobEffects.SLOW_FALLING) ? SLOW_FALL : FAST_FALL;
			}
			if (living.isCrouching()) return CROUCH;
			if (living.walkAnimation.speed() < 0.05F) return IDLE;
			return living.isSprinting() ? RUN : WALK;
		}
	}

	private static final class Motion {
		private int tick = -1;
		private int jumpTick = -20;
		private CursedJumpEvents.Beat beat;
		private boolean rising;
		private boolean blocked;
		private boolean hovering;
		private float clearance;
		private float previousPitch;
		private float previousSpread;
		private float pitch;
		private float spread;
		private float previousOpening;
		private float opening;
		private float previousDrape;
		private float drape;
		private float previousSwing;
		private float swing;

		void update(LivingEntity living) {
			if (tick == living.tickCount) return;
			clearance = living instanceof Player player ? WingFlight.clearance(player, false) : 1F;
			blocked = clearance <= 0F;
			Pose target = blocked ? Pose.BLOCKED : Pose.select(living);
			boolean fresh = tick < 0 || living.tickCount - tick > 5;
			CursedJumpEvents.Beat confirmed = CursedJumpEvents.beat(living);
			if (confirmed != null && confirmed != beat) {
				beat = confirmed;
				jumpTick = confirmed.tick();
			} else if (!fresh && !rising && target == Pose.RISE && living.tickCount - jumpTick > 3) {
				beat = null;
				jumpTick = living.tickCount;
			}
			rising = target == Pose.RISE;
			hovering = target == Pose.HOVER;
			tick = living.tickCount;
			previousPitch = fresh ? target.pitch : pitch;
			previousSpread = fresh ? target.spread : spread;
			pitch = Mth.lerp(0.36F, previousPitch, target.pitch);
			spread = Mth.lerp(0.36F, previousSpread, target.spread);
			float targetOpening = target == Pose.SLOW_FALL || target == Pose.HOVER ? 1F : 0F;
			previousOpening = fresh ? targetOpening : opening;
			opening = blocked ? 0F : Mth.clamp(previousOpening + (targetOpening > 0 ? 0.14F : -0.2F), 0F, 1F);
			if (blocked) {
				previousOpening = 0F;
				jumpTick = -20;
				pitch = previousPitch = target.pitch;
				spread = previousSpread = target.spread;
			}
			previousDrape = fresh ? target.drape : drape;
			drape = Mth.lerp(0.24F, previousDrape, target.drape);
			previousSwing = fresh ? 0 : swing;
			float turn = Mth.wrapDegrees(living.yBodyRot - living.yBodyRotO);
			swing = Mth.lerp(0.28F, previousSwing, Mth.clamp(turn * 0.009F, -0.14F, 0.14F));
		}
	}

	private static void addBone(PartDefinition wing, String name, int side, float x0, float y0,
			float x1, float y1, int length, float thickness) {
		float angle = (float) Math.atan2(side * (x0 - x1), y1 - y0);
		wing.addOrReplaceChild(name, CubeListBuilder.create().texOffs(36, 0)
				.addBox(-0.5F, -length / 2F, -0.5F, 1, length, 1, new CubeDeformation(thickness)),
				PartPose.offsetAndRotation(side * ((x0 + x1) / 2 - ROOT_X), (y0 + y1) / 2 - ROOT_Y,
						0.35F, 0, 0, angle));
	}
}
