package net.shaklah.curseslegacy.sanity;


import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

// Glass, cobwebs and water intentionally do not obstruct the visibility ray.
public final class SanityVision {
	private static final double VISION_CONE_DEGREES = 60.0D;
	private static final double STEP = 0.2D;

	private SanityVision() {
	}

	public static boolean canSee(Player viewer, Entity target, double range) {
		Vec3 from = viewer.getEyePosition();
		Vec3 to = target.getEyePosition();
		Vec3 direction = to.subtract(from);
		double distance = direction.length();
		if (distance < 1.0E-4D || distance > range) {
			return false;
		}

		double halfAngle = Math.toRadians(VISION_CONE_DEGREES * 0.5D);
		double dot = viewer.getLookAngle().dot(direction.scale(1.0D / distance));
		if (dot < Math.cos(halfAngle)) {
			return false;
		}

		return hasLineOfSight(viewer.level(), from, to, distance);
	}

	private static boolean hasLineOfSight(Level level, Vec3 from, Vec3 to, double distance) {
		int steps = Math.max(1, (int) Math.ceil(distance / STEP));
		for (int i = 1; i < steps; i++) {
			Vec3 point = from.lerp(to, (double) i / (double) steps);
			BlockPos pos = BlockPos.containing(point);
			if (!level.hasChunkAt(pos)) {
				return false;
			}
			BlockState state = level.getBlockState(pos);
			if (!isSeeThrough(level, pos, state)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isSeeThrough(Level level, BlockPos pos, BlockState state) {
		if (state.isAir()) {
			return true;
		}
		if (state.is(Blocks.WATER)) {
			return true;
		}
		if (state.is(Blocks.COBWEB)) {
			return true;
		}
		if (state.is(BlockTags.IMPERMEABLE) || state.is(Blocks.GLASS_PANE) || state.getBlock() instanceof StainedGlassPaneBlock) {
			return true;
		}
		return state.getCollisionShape(level, pos).isEmpty();
	}
}
