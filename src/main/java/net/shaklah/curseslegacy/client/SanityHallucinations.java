package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.shaklah.curseslegacy.init.ModSounds;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.network.ShadowSeenMessage;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class SanityHallucinations {
	private static final RenderType SHADOW_RENDER = RenderType.entityTranslucentCull(
			new ResourceLocation(CurseslegacyMod.MODID, "textures/entity/sanity_shadow.png"));
	private static final RandomSource RANDOM = RandomSource.create();
	private static final double CENTRAL_CONE = Math.cos(Math.toRadians(17.0D));
	private static final double BODY_HEIGHT = 1.8D;
	private static final float ACTION_DURATION_SCALE = 1.5F;
	private static ClientLevel level;
	private static Shadow shadow;
	private static Action previousAction;
	private static int noticedAt = -1;
	private static boolean completed;
	private static int age;
	private static int spawnDelay;
	private static boolean wasInsane;
	private static double fov = 70.0D;

	private SanityHallucinations() {
	}

	static void setFov(double verticalFov) {
		fov = verticalFov;
	}

	static void reset() {
		level = null;
		shadow = null;
		previousAction = null;
		age = 0;
		spawnDelay = 0;
		wasInsane = false;
	}

	static boolean hasActiveShadow() {
		return shadow != null;
	}

	static void tick(Minecraft minecraft, float low, float insanity) {
		boolean insane = insanity >= 0.5F;
		if (minecraft.level == null || minecraft.options.hideGui || Math.max(low, insanity) <= 0.001F) {
			reset();
			return;
		}
		if (level != minecraft.level) {
			reset();
			level = minecraft.level;
		}
		if (minecraft.isPaused()) {
			return;
		}

		if (spawnDelay == 0) {
			spawnDelay = interval(low, insane);
		} else if (insane && !wasInsane) {
			spawnDelay = Math.min(spawnDelay, 160 + RANDOM.nextInt(81));
		}
		wasInsane = insane;
		if (shadow != null) {
			age++;
			int actionTick = Mth.floor(age / ACTION_DURATION_SCALE);
			if (actionTick >= shadow.lifetime() || noticedAt >= 0 && age - noticedAt >= 8) {
				dissolve(shadow.position(actionTick), noticedAt >= 0);
			} else if (actionTick != Mth.floor((age - 1) / ACTION_DURATION_SCALE)) {
				tickActions(shadow, actionTick);
			}
			return;
		}
		if (Math.max(low, insanity) < 0.06F || --spawnDelay > 0) {
			return;
		}

		shadow = findShadow(minecraft, minecraft.gameRenderer.getMainCamera(), insane, low);
		age = 0;
		noticedAt = -1;
		completed = false;
		spawnDelay = shadow == null ? 28 + RANDOM.nextInt(34) : interval(low, insane);
		if (shadow != null) {
			previousAction = shadow.action();
		}
	}

	private static int interval(float low, boolean insane) {
		return insane ? 200 + RANDOM.nextInt(121) : Math.round(Mth.lerp(low, 600.0F, 360.0F)) + RANDOM.nextInt(141);
	}

	private static void dissolve(Vec3 feet, boolean lookedAt) {
		shadow = null;
		Minecraft.getInstance().particleEngine.add(new ShadowSmokeParticle(level, feet));
		if (lookedAt) {
			Vec3 origin = feet.add(0.0D, 1.2D, 0.0D);
			ClientSanitySounds.playShadowAction(origin, ModSounds.SHADOW_WHISPER.get(), 0.78F, 0.94F);
			ClientSanitySounds.playShadowAction(origin, ModSounds.INSANITY_SURGE_INTENSE.get(), 0.13F, 1.18F, 20);
		}
	}

	private static Shadow findShadow(Minecraft minecraft, Camera camera, boolean insane, float low) {
		if (camera.getEntity() == null) {
			return null;
		}
		Vec3 eye = camera.getPosition();
		Vec3 forward = new Vec3(camera.getLookVector());
		Vec3 side = new Vec3(camera.getLeftVector());
		double aspect = minecraft.getWindow().getWidth() / (double) Math.max(1, minecraft.getWindow().getHeight());
		double horizontalSlope = Math.tan(Math.toRadians(Mth.clamp(fov, 25.0D, 125.0D) * 0.5D)) * aspect;
		int sign = RANDOM.nextBoolean() ? 1 : -1;
		for (int attempt = 0; attempt < 6; attempt++) {
			double depth = 4.7D + RANDOM.nextDouble() * 2.8D;
			double edge = 0.79D + RANDOM.nextDouble() * 0.10D;
			int direction = attempt % 2 == 0 ? sign : -sign;
			Vec3 candidate = eye.add(forward.scale(depth)).add(side.scale(direction * depth * horizontalSlope * edge));
			Vec3 feet = findGround(candidate.subtract(0.0D, 1.45D, 0.0D));
			if (feet == null || level.clip(new ClipContext(eye, feet.add(0.0D, 1.17D, 0.0D),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, camera.getEntity())).getType() != HitResult.Type.MISS) {
				continue;
			}

			Vec3 inward = new Vec3(side.x * -direction, 0.0D, side.z * -direction).normalize();
			Vec3 towardPlayer = new Vec3(eye.x - feet.x, 0.0D, eye.z - feet.z).normalize();
			Action action = chooseAction();
			Vec3 heading = switch (action) {
				case RUSH -> towardPlayer;
				case WATCH -> inward;
				case RETREAT -> towardPlayer.scale(-1.0D);
				case BREAK, KNOCK -> inward;
			};
			double distance = switch (action) {
				case WATCH -> 0.35D + RANDOM.nextDouble() * 0.65D;
				case RUSH -> Math.min(eye.distanceTo(feet) - 2.3D, 3.2D + RANDOM.nextDouble() * 1.5D);
				case RETREAT -> 1.4D + RANDOM.nextDouble();
				case BREAK, KNOCK -> (insane ? 1.55D : 0.72D) + RANDOM.nextDouble() * 0.55D;
			};
			Vec3 walk = walkVector(feet, heading.scale(distance));
			if (walk.lengthSqr() < 0.36D && (action == Action.RUSH || action == Action.RETREAT)) {
				continue;
			}
			int walkTicks = walk.lengthSqr() == 0.0D ? 0 : switch (action) {
				case RUSH -> 10 + RANDOM.nextInt(5);
				case RETREAT -> 9 + RANDOM.nextInt(6);
				default -> (insane ? 13 : 17) + RANDOM.nextInt(5);
			};
			Vec3 end = feet.add(walk);
			BlockPos work = BlockPos.containing(end.add(heading.scale(0.83D)).add(0.0D, 1.0D, 0.0D));
			if (!level.hasChunkAt(work) || level.getBlockState(work).getCollisionShape(level, work).isEmpty()) {
				if (action == Action.KNOCK) {
					continue;
				}
				work = BlockPos.containing(end).below();
			}
			float yaw = (float) Math.toDegrees(Mth.atan2(-heading.x, heading.z));
			int actionEvery = (insane ? 5 : 7) + RANDOM.nextInt(4);
			int swings = 2 + RANDOM.nextInt(insane ? 4 : 3);
			int duration = switch (action) {
				case WATCH -> 24 + RANDOM.nextInt(25);
				case RUSH, RETREAT -> 12 + RANDOM.nextInt(5);
				case KNOCK -> 22;
				case BREAK -> actionEvery * swings + 8;
			};
			float playerYaw = (float) Math.toDegrees(Mth.atan2(end.x - eye.x, eye.z - end.z));
			boolean sneak = action == Action.WATCH || action == Action.BREAK && RANDOM.nextBoolean();
			return new Shadow(action, feet, walk, work, yaw, playerYaw, walkTicks, actionEvery, swings, insane, duration, sneak);
		}
		return null;
	}

	private static Action chooseAction() {
		Action action;
		do {
			int roll = RANDOM.nextInt(100);
			action = roll < 32 ? Action.BREAK : roll < 55 ? Action.WATCH : roll < 76 ? Action.RUSH
					: roll < 90 ? Action.RETREAT : Action.KNOCK;
		} while (action == previousAction);
		return action;
	}

	private static Vec3 findGround(Vec3 candidate) {
		BlockPos start = BlockPos.containing(candidate);
		for (int depth = 2; depth >= -2; depth--) {
			Vec3 slot = new Vec3(candidate.x, start.getY() + depth, candidate.z);
			if (canStand(slot)) {
				return slot;
			}
		}
		return null;
	}

	private static Vec3 walkVector(Vec3 feet, Vec3 walk) {
		int steps = Math.max(1, Mth.ceil(walk.length() * 4.0D));
		for (int step = 1; step <= steps; step++) {
			if (!canStand(feet.add(walk.scale(step / (double) steps)))) {
				return walk.scale((step - 1) / (double) steps);
			}
		}
		return walk;
	}

	private static boolean canStand(Vec3 feet) {
		BlockPos ground = BlockPos.containing(feet).below();
		return level.hasChunkAt(ground) && level.getWorldBorder().isWithinBounds(ground)
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
				&& level.getFluidState(ground.above()).isEmpty()
				&& level.noCollision(new AABB(feet.x - 0.31D, feet.y, feet.z - 0.31D,
						feet.x + 0.31D, feet.y + BODY_HEIGHT, feet.z + 0.31D));
	}

	private static void tickActions(Shadow active, int tick) {
		if (tick <= active.walkTicks()) {
			if ((tick - 2) % active.stepEvery() == 0) {
				Vec3 foot = active.position(tick);
				BlockState surface = level.getBlockState(BlockPos.containing(foot).below());
				SoundType sound = surface.getSoundType();
				ClientSanitySounds.playShadowAction(foot.add(0.0D, 0.06D, 0.0D), sound.getStepSound(),
						(active.insane() ? 0.46F : 0.33F) * Math.min(1.0F, sound.getVolume()), sound.getPitch());
			}
			return;
		}

		int impactDelay = active.impactDelay();
		int actionTick = tick - active.walkTicks() - impactDelay;
		if (active.action() == Action.KNOCK) {
			if (actionTick == 0 || actionTick == 9) {
				BlockState wall = level.getBlockState(active.work());
				if (wall.isAir()) {
					dissolve(active.position(tick), false);
				} else {
					ClientSanitySounds.playShadowAction(Vec3.atCenterOf(active.work()), wall.getSoundType().getHitSound(),
							0.65F, actionTick == 0 ? 0.65F : 0.52F);
				}
			}
			return;
		}
		if (active.action() != Action.BREAK) {
			return;
		}
		if (actionTick < 0 || actionTick % active.actionEvery() != 0 || actionTick / active.actionEvery() >= active.swings()) {
			return;
		}
		BlockState surface = level.getBlockState(active.work());
		if (surface.isAir()) {
			dissolve(active.position(tick), false);
			return;
		}
		boolean finish = actionTick / active.actionEvery() == active.swings() - 1;
		Vec3 impact = Vec3.atCenterOf(active.work()).lerp(active.feet().add(active.walk()).add(0.0D, 0.9D, 0.0D), 0.38D);
		SoundType sound = surface.getSoundType();
		ClientSanitySounds.playShadowAction(impact, finish ? sound.getBreakSound() : sound.getHitSound(),
				(finish ? 0.45F : 0.26F) * Math.min(1.0F, sound.getVolume()), sound.getPitch() * 0.94F);
		int fragments = finish ? (active.insane() ? 7 : 4) : (active.insane() ? 3 : 1);
		BlockParticleOption fragment = new BlockParticleOption(ParticleTypes.BLOCK, surface);
		fragment.setPos(active.work());
		for (int i = 0; i < fragments; i++) {
			double vx = (RANDOM.nextDouble() - 0.5D) * 0.12D;
			double vz = (RANDOM.nextDouble() - 0.5D) * 0.12D;
			level.addParticle(fragment, impact.x + vx, impact.y, impact.z + vz, vx, 0.10D, vz);
		}
		
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		Shadow visible = shadow;
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || visible == null
				|| !InsanityClientEffects.activePlayer()
				|| Minecraft.getInstance().level != level || Minecraft.getInstance().options.hideGui) {
			return;
		}
		float realTick = age + event.getPartialTick();
		float tick = realTick / ACTION_DURATION_SCALE;
		Camera camera = event.getCamera();
		Vec3 position = visible.position(tick);
		Vec3 offset = position.subtract(camera.getPosition());
		Vec3 towardsBody = offset.add(0.0D, 1.19D, 0.0D);
		boolean lookedAt = towardsBody.normalize().dot(new Vec3(camera.getLookVector())) > CENTRAL_CONE;
		if (lookedAt && noticedAt < 0 && !canSee(event, position.add(0.0D, 1.19D, 0.0D))) {
			lookedAt = false;
		}
		if (offset.lengthSqr() < 4.0D || lookedAt && visible.action() != Action.WATCH) {
			dissolve(position, lookedAt || noticedAt >= 0);
			return;
		}
		if (lookedAt && noticedAt < 0) {
			noticedAt = age;
		}

		float fade = Mth.clamp(Math.min(tick / 4.0F, (visible.lifetime() - tick) / 6.0F), 0.0F, 1.0F);
		if (noticedAt >= 0) {
			fade *= Mth.clamp((noticedAt + 8 - realTick) / 4.0F, 0.0F, 1.0F);
		}
		float insanity = InsanityClientEffects.intensity();
		float visibility = Mth.clamp(Math.max(InsanityClientEffects.lowSeverity(), insanity) / 0.18F, 0.0F, 1.0F);
		float alpha = fade * visibility * Mth.lerp(insanity, 0.76F, 0.88F);
		float walking = tick < visible.walkTicks() ? Mth.cos(tick * Mth.PI / visible.stepEvery()) * 0.63F : 0.0F;
		if (visible.walkTicks() > 0) {
			walking *= Mth.clamp(Math.min(tick, visible.walkTicks() - tick) / 3.0F, 0.0F, 1.0F);
		}
		float actionTick = tick - visible.walkTicks();
		float swing = 0.0F;
		if (visible.action() == Action.BREAK && actionTick >= 0.0F && actionTick < visible.actionEvery() * visible.swings()) {
			swing = Mth.sin((actionTick % visible.actionEvery()) * Mth.PI / visible.actionEvery());
		} else if (visible.action() == Action.KNOCK && actionTick >= 0.0F && actionTick < 18.0F) {
			swing = Mth.sin((actionTick % 9.0F) * Mth.PI / 9.0F);
		}
		HumanoidModel<LivingEntity> model = ShadowModel.MODEL;
		float turn = Mth.clamp((actionTick + 4.0F) / 8.0F, 0.0F, 1.0F);
		float facing = visible.yaw();
		float headTurn = Mth.wrapDegrees(visible.playerYaw() - facing);
		if (visible.action() == Action.WATCH) {
			facing += headTurn * turn;
			headTurn *= 1.0F - turn;
		}
		float crouch = visible.sneak() ? Mth.clamp(actionTick / 4.0F, 0.0F, 1.0F) : 0.0F;
		float lookingDown = visible.action() == Action.BREAK && visible.work().getY() < position.y ? 0.85F : 0.24F;
		boolean working = visible.action() == Action.BREAK || visible.action() == Action.KNOCK;
		model.head.xRot = working ? lookingDown * turn : 0.04F;
		model.head.yRot = Mth.clamp(headTurn * Mth.DEG_TO_RAD, -1.05F, 1.05F) * (working ? 1.0F - turn : 1.0F);
		model.head.zRot = visible.action() == Action.WATCH ? 0.16F * turn : 0.0F;
		model.body.xRot = 0.45F * crouch + (visible.action() == Action.RUSH ? 0.21F * (1.0F - turn) : 0.0F);
		model.head.y = crouch * 3.2F;
		model.body.y = crouch * 3.2F;
		model.rightArm.y = model.leftArm.y = 2.0F + crouch * 3.2F;
		model.rightLeg.z = model.leftLeg.z = 0.1F + crouch * 3.9F;
		model.rightLeg.xRot = walking;
		model.leftLeg.xRot = -walking;
		model.rightArm.xRot = -walking - swing * 1.78F;
		model.leftArm.xRot = walking - swing * 0.22F;

		PoseStack pose = event.getPoseStack();
		pose.pushPose();
		try {
			pose.translate(offset.x, offset.y, offset.z);
			pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing));
			pose.scale(-1.0F, -1.0F, 1.0F);
			pose.translate(0.0D, -1.501D, 0.0D);
			MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
			model.renderToBuffer(pose, buffers.getBuffer(SHADOW_RENDER), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
					1.0F, 1.0F, 1.0F, alpha);
			buffers.endBatch(SHADOW_RENDER);
			if (!completed && age == Mth.ceil(visible.finishTick() * ACTION_DURATION_SCALE) && noticedAt < 0 && alpha > 0.1F) {
				completed = true;
				Vec3 body = position.add(0.0D, 1.19D, 0.0D);
				if (canSee(event, body)) {
					CurseslegacyMod.PACKET_HANDLER.sendToServer(new ShadowSeenMessage(body));
				}
			}
		} finally {
			pose.popPose();
		}
	}

	private static boolean canSee(RenderLevelStageEvent event, Vec3 body) {
		Camera camera = event.getCamera();
		Vec3 offset = body.subtract(camera.getPosition());
		double depth = offset.dot(new Vec3(camera.getLookVector()));
		double height = depth * Math.tan(Math.toRadians(fov * 0.5D));
		var window = Minecraft.getInstance().getWindow();
		double width = height * window.getWidth() / Math.max(1, window.getHeight());
		if (depth <= 0.0D || Math.abs(offset.dot(new Vec3(camera.getLeftVector()))) > width
				|| Math.abs(offset.dot(new Vec3(camera.getUpVector()))) > height) {
			return false;
		}
		if (!event.getFrustum().isVisible(new AABB(body, body).inflate(0.05D))) {
			return false;
		}
		ClipContext sight = new ClipContext(camera.getPosition(), body, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, camera.getEntity());
		return level.clip(sight).getType() == HitResult.Type.MISS;
	}

	private static final class ShadowModel {
		private static final HumanoidModel<LivingEntity> MODEL = makeModel();

		private static HumanoidModel<LivingEntity> makeModel() {
			HumanoidModel<LivingEntity> model = new HumanoidModel<>(
					LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot());
			model.young = false;
			model.hat.visible = false;
			return model;
		}
	}

	private enum Action {
		BREAK, WATCH, RUSH, RETREAT, KNOCK
	}

	private record Shadow(Action action, Vec3 feet, Vec3 walk, BlockPos work, float yaw, float playerYaw, int walkTicks,
			int actionEvery, int swings, boolean insane, int duration, boolean sneak) {
		int impactDelay() {
			return action == Action.KNOCK ? 4 : actionEvery / 2;
		}

		int finishTick() {
			return walkTicks + switch (action) {
				case BREAK -> impactDelay() + (swings - 1) * actionEvery;
				case KNOCK -> impactDelay() + 9;
				case WATCH, RUSH, RETREAT -> duration - 7;
			};
		}

		int lifetime() {
			return walkTicks + duration;
		}

		int stepEvery() {
			return action == Action.RUSH || action == Action.RETREAT ? 3 : insane ? 4 : 7;
		}

		Vec3 position(float tick) {
			float progress = Mth.clamp(tick / Math.max(1, walkTicks), 0.0F, 1.0F);
			if (action == Action.RUSH) {
				progress *= progress;
			}
			return feet.add(walk.scale(progress));
		}
	}
}
