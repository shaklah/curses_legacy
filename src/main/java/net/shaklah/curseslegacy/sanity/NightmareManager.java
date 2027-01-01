package net.shaklah.curseslegacy.sanity;

import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.entity.NightmareHound;
import net.shaklah.curseslegacy.init.CurseslegacyModEntities;
import net.shaklah.curseslegacy.init.ModParticles;
import net.shaklah.curseslegacy.init.ModSounds;
import net.shaklah.curseslegacy.util.CursePlayerData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

public final class NightmareManager {
	private static final float NIGHTMARE_SANITY_THRESHOLD = 30.0F;
	private static final double MIN_INTERVAL_SCALE = 0.25D;
	private static final double NIGHTMARE_SPAWN_INTERVAL_MIN_SECONDS = 120.0D;
	private static final double NIGHTMARE_SPAWN_INTERVAL_MAX_SECONDS = 300.0D;
	private static final double NIGHTMARE_SPAWN_DISTANCE_MIN = 12.0D;
	private static final double NIGHTMARE_SPAWN_DISTANCE_MAX = 20.0D;
	private static final long RETRY_WITH_EXISTING_TICKS = 400L;
	private static final long RETRY_NO_SPOT_TICKS = 300L;
	private static final int SPAWN_ATTEMPTS = 24;

	private NightmareManager() {
	}

	public static boolean isHuntable(ServerPlayer player) {
		if (player == null || !player.isAlive() || player.isSpectator() || player.isCreative()) {
			return false;
		}
		if (!CurseConfig.ENABLE_NIGHTMARE_CREATURES.get()) {
			return false;
		}
		if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		return CursePlayerData.getSanity(player) <= NIGHTMARE_SANITY_THRESHOLD;
	}

	public static void tickPlayer(ServerPlayer player) {
		if (player.isSpectator() || player.isDeadOrDying()) {
			return;
		}
		CompoundTag data = CursePlayerData.data(player);
		if (!isHuntable(player)) {
			data.remove(CursePlayerData.NIGHTMARE_NEXT);
			data.remove(CursePlayerData.NIGHTMARE_INTERVAL_SCALE);
			return;
		}

		long now = player.serverLevel().getGameTime();
		double scale = intervalScale(CursePlayerData.getSanity(player));
		if (waiting(data, now, scale, player.getRandom())) {
			return;
		}

		if (hasActiveHound(player) || trySpawn(player)) {
			scheduleRetry(data, now + RETRY_WITH_EXISTING_TICKS);
		} else {
			scheduleRetry(data, now + RETRY_NO_SPOT_TICKS);
		}
	}

	private static double intervalScale(float sanity) {
		double fraction = Mth.clamp(sanity / (double) NIGHTMARE_SANITY_THRESHOLD, 0.0D, 1.0D);
		return Mth.lerp(fraction, MIN_INTERVAL_SCALE, 1.0D);
	}

	private static boolean waiting(CompoundTag data, long now, double scale, RandomSource random) {
		if (!data.contains(CursePlayerData.NIGHTMARE_NEXT)) {
			scheduleSpawn(data, now, scale, random);
			return true;
		}

		long remaining = data.getLong(CursePlayerData.NIGHTMARE_NEXT) - now;
		if (remaining <= 0L) {
			return false;
		}

		// Old saves have a deadline but no scale. Preserve their remaining wait.
		if (!data.contains(CursePlayerData.NIGHTMARE_INTERVAL_SCALE)) {
			data.putDouble(CursePlayerData.NIGHTMARE_INTERVAL_SCALE, scale);
			return true;
		}
		double previous = data.getDouble(CursePlayerData.NIGHTMARE_INTERVAL_SCALE);
		if (previous > 0.0D && previous != scale) {
			long adjusted = Math.max(1L, Math.round(remaining * scale / previous));
			data.putLong(CursePlayerData.NIGHTMARE_NEXT, now + adjusted);
			data.putDouble(CursePlayerData.NIGHTMARE_INTERVAL_SCALE, scale);
		}
		return true;
	}

	private static void scheduleSpawn(CompoundTag data, long now, double scale, RandomSource random) {
		double seconds = Mth.lerp(random.nextDouble(), NIGHTMARE_SPAWN_INTERVAL_MIN_SECONDS,
				NIGHTMARE_SPAWN_INTERVAL_MAX_SECONDS);
		data.putLong(CursePlayerData.NIGHTMARE_NEXT, now + Math.round(seconds * scale * 20.0D));
		data.putDouble(CursePlayerData.NIGHTMARE_INTERVAL_SCALE, scale);
	}

	private static void scheduleRetry(CompoundTag data, long deadline) {
		data.putLong(CursePlayerData.NIGHTMARE_NEXT, deadline);
		data.putDouble(CursePlayerData.NIGHTMARE_INTERVAL_SCALE, 0.0D);
	}

	private static boolean hasActiveHound(ServerPlayer player) {
		return !player.serverLevel().getEntitiesOfClass(NightmareHound.class,
				player.getBoundingBox().inflate(NightmareHound.MAX_HUNT_DISTANCE),
				hound -> hound.isAlive() && hound.isHunting(player)).isEmpty();
	}

	private static boolean trySpawn(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		RandomSource random = player.getRandom();
		double min = NIGHTMARE_SPAWN_DISTANCE_MIN;
		double max = Math.max(min, NIGHTMARE_SPAWN_DISTANCE_MAX);
		NightmareHound hound = CurseslegacyModEntities.NIGHTMARE_HOUND.get().create(level);
		if (hound == null) {
			return false;
		}

		for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0D;
			double distance = min + random.nextDouble() * (max - min);
			int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
			int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
			BlockPos pos = findSpawnPos(level, x, Mth.floor(player.getY()), z);
			if (pos == null) {
				continue;
			}

			hound.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
			if (!level.noCollision(hound) || !level.isUnobstructed(hound)
					|| level.containsAnyLiquid(hound.getBoundingBox())) {
				continue;
			}
			hound.setOnGround(true);
			hound.bindTo(player);
			if (!level.addFreshEntity(hound)) {
				hound.discard();
				return false;
			}

			spawnAsh(level, hound);
			level.playSound(null, hound.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 1.0F, 0.5F);
			level.playSound(null, hound.blockPosition(), ModSounds.WHOOSH.get(), SoundSource.HOSTILE, 1.0F, 0.8F);
			return true;
		}
		hound.discard();
		return false;
	}

	private static BlockPos findSpawnPos(ServerLevel level, int x, int y, int z) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dy = 4; dy >= -4; dy--) {
			cursor.set(x, y + dy, z);
			if (!level.hasChunkAt(cursor) || !level.getWorldBorder().isWithinBounds(cursor)) {
				continue;
			}
			BlockPos ground = cursor.below();
			BlockState below = level.getBlockState(ground);
			if (!below.isFaceSturdy(level, ground, Direction.UP)) {
				continue;
			}
			if (!level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()
					|| !level.getFluidState(cursor).isEmpty()) {
				continue;
			}
			return cursor.immutable();
		}
		return null;
	}

	public static ServerPlayer findHuntablePlayer(Entity source, double range) {
		if (!(source.level() instanceof ServerLevel level)) {
			return null;
		}
		ServerPlayer best = null;
		double bestSqr = range * range;
		for (ServerPlayer player : level.players()) {
			if (!isHuntable(player)) {
				continue;
			}
			double distanceSqr = player.distanceToSqr(source);
			if (distanceSqr <= bestSqr) {
				bestSqr = distanceSqr;
				best = player;
			}
		}
		return best;
	}

	private static void spawnAsh(ServerLevel level, NightmareHound hound) {
		level.sendParticles(ModParticles.HOUND_ASH.get(), hound.getX(), hound.getY(), hound.getZ(),
				1, 0.0D, 0.0D, 0.0D, 0.0D);
	}

	public static void vanish(NightmareHound hound, boolean struck) {
		if (hound.level() instanceof ServerLevel level) {
			ServerPlayer prey = hound.getPrey(level);
			if (isHuntable(prey)) {
				double scale = intervalScale(CursePlayerData.getSanity(prey));
				scheduleSpawn(CursePlayerData.data(prey), level.getGameTime(), scale, prey.getRandom());
			}
			spawnAsh(level, hound);
			level.playSound(null, hound.blockPosition(),
					struck ? SoundEvents.WOLF_DEATH : SoundEvents.ENDERMAN_TELEPORT,
					SoundSource.HOSTILE, 0.8F, 0.55F);
			level.playSound(null, hound.blockPosition(), ModSounds.WHOOSH.get(), SoundSource.HOSTILE, 0.9F, 1.15F);
		}
		hound.discard();
	}
}
