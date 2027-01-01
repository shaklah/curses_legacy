package net.shaklah.curseslegacy.procedures;

import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundSource;
import net.shaklah.curseslegacy.init.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.network.WingBeatMessage;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.shaklah.curseslegacy.item.CursedEquipment;

public final class WingFlight {
	public static final int AIR_JUMP_COOLDOWN = 100;
	private static final double HOVER_SPEED = 0.75D;
	private static final double HOVER_DRAG = 0.988D;
	private static final double HOVER_ACCELERATION = 0.0035D;
	private WingFlight() {}

	public static boolean canUse(Player player) {
		return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying
				&& !player.isFallFlying() && !player.isPassenger() && !player.isInWaterOrBubble()
				&& !player.onClimbable() && player.getItemBySlot(EquipmentSlot.CHEST)
				.is(CurseslegacyModItems.CURSED_CHESTPLATE.get()) && CursedEquipment.hasRing(player);
	}

	public static boolean hasSpace(Player player) {
		return hasSpace(player, player.isShiftKeyDown());
	}

	public static boolean hasSpace(Player player, boolean phantom) {
		return clearance(player, phantom) > 0F;
	}

	public static float clearance(Player player, boolean phantom) {
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		double y = player.getY() + (player.isCrouching() ? 1.05 : 1.28);
		double x = player.getX();
		double z = player.getZ();
		double width = phantom ? 1.55 : 1.16;
		double depth = phantom ? 1.5 : 1.04;
		double radius = Math.hypot(width, depth);
		double rear = depth;
		AABB area = new AABB(x - radius, y - 0.6, z - radius, x + radius,
				y + (phantom ? 1.05 : 0.72), z + radius);
		for (var shape : player.level().getBlockCollisions(player, area)) {
			for (AABB box : shape.toAabbs()) {
				double dx = (box.minX + box.maxX) * 0.5 - x;
				double dz = (box.minZ + box.maxZ) * 0.5 - z;
				double halfX = box.getXsize() * 0.5;
				double halfZ = box.getZsize() * 0.5;
				double lateral = Math.abs(dx * cos + dz * sin);
				double back = dx * sin - dz * cos;
				double sideRadius = halfX * Math.abs(cos) + halfZ * Math.abs(sin);
				double backRadius = halfX * Math.abs(sin) + halfZ * Math.abs(cos);
				if (lateral >= width + sideRadius || back + backRadius <= -0.12) continue;
				double near = back - backRadius;
				if (near < 0.32) return 0F;
				rear = Math.min(rear, near);
			}
		}
		return (float) (rear / depth);
	}

	public static void jump(Player player, boolean air, boolean sprint) {
		Vec3 velocity = player.getDeltaMovement();
		WingBeatMessage.Kind kind = air ? WingBeatMessage.Kind.AIR : WingBeatMessage.Kind.NORMAL;
		float yaw = player.getYRot();
		boolean glideBoost = air && sprint && player.isShiftKeyDown();
		if (player.isShiftKeyDown() && !glideBoost) {
			kind = air ? WingBeatMessage.Kind.AIR_UP : WingBeatMessage.Kind.UP;
			player.setDeltaMovement(velocity.x * 0.4, 1.05, velocity.z * 0.4);
		} else if (sprint) {
			kind = air ? WingBeatMessage.Kind.AIR_DASH : WingBeatMessage.Kind.DASH;
			Vec3 direction = new Vec3(velocity.x, 0, velocity.z);
			if (direction.horizontalDistanceSqr() < 0.0025) {
				direction = new Vec3(player.getX() - player.xo, 0, player.getZ() - player.zo);
			}
			if (direction.horizontalDistanceSqr() < 0.0025) {
				direction = Vec3.directionFromRotation(0, player.getYRot());
			}
			direction = direction.normalize().scale(glideBoost ? HOVER_SPEED : 0.95D);
			yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
			player.setDeltaMovement(direction.x, glideBoost ? 0.08D : 0.48D, direction.z);
		} else if (air) {
			player.setDeltaMovement(velocity.x, 0.65, velocity.z);
		}
		if (player instanceof ServerPlayer serverPlayer) {
			if (kind != WingBeatMessage.Kind.NORMAL) {
				playWingSound(serverPlayer, kind.boostedAir() ? 0.95F : 0.75F, kind.boostedAir() ? 0.88F : 1F);
			}
			CurseslegacyMod.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> serverPlayer),
					new WingBeatMessage(player.getId(), kind, yaw));
		}
	}

	static void playWingSound(ServerPlayer player, float volume, float pitch) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.PHANTOM_WING.get(), SoundSource.PLAYERS, volume, pitch);
	}

	public static void hover(Player player) {
		Vec3 movement = player.getDeltaMovement();
		if (movement.y > 0) return;
		Vec3 horizontal = new Vec3(movement.x, 0D, movement.z);
		if (player.level().isClientSide) {
			Vec3 input = new Vec3(player.xxa, 0D, player.zza).yRot(-player.getYRot() * Mth.DEG_TO_RAD);
			// Replace vanilla air acceleration and drag with the glide values.
			horizontal = horizontal.scale(1D / 0.91D).subtract(input.scale(0.02D)).scale(HOVER_DRAG)
					.add(input.normalize().scale(HOVER_ACCELERATION));
		}
		if (horizontal.horizontalDistanceSqr() > HOVER_SPEED * HOVER_SPEED) {
			horizontal = horizontal.normalize().scale(HOVER_SPEED);
		}
		player.setDeltaMovement(horizontal.x, Math.max(movement.y, -0.015D), horizontal.z);
		player.resetFallDistance();
	}
}
