package net.shaklah.curseslegacy.sanity;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.init.CurseslegacyModMobEffects;
import net.shaklah.curseslegacy.item.CursedEquipment;
import net.shaklah.curseslegacy.item.CursedItem;
import net.shaklah.curseslegacy.init.ModTags;
import net.shaklah.curseslegacy.network.SanitySyncMessage;
import net.shaklah.curseslegacy.network.SanitySyncMessage.Trend;
import net.shaklah.curseslegacy.potion.InsanityMobEffect;
import net.shaklah.curseslegacy.util.CursePlayerData;

import net.minecraftforge.network.PacketDistributor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class SanityManager {
	private static final float SANITY_LOSS_PER_DAMAGE = 0.5F;
	private static final float MAX_DAMAGE_SANITY_LOSS = 5.0F;

	public static void onDamage(ServerPlayer player, float amount) {
		float loss = Math.min(amount * SANITY_LOSS_PER_DAMAGE, MAX_DAMAGE_SANITY_LOSS);
		addSanity(player, -loss);
	}

	private static final float PASSIVE_GAIN_PER_SECOND = 0.05F;
	private static final float SMALL_RATE = 0.1F;
	private static final float MEDIUM_RATE = 0.5F;
	private static final float LARGE_RATE = 1.0F;
	private static final float DARKNESS_LOSS_PER_SECOND = 0.15F;
	private static final int DARKNESS_MAX_LIGHT = 3;
	private static final float SCARY_RECORD_LOSS_PER_SECOND = 0.5F;
	private static final float NORMAL_RECORD_GAIN_PER_SECOND = 0.5F;
	private static final double RECORD_RADIUS = 16.0D;
	private static final float CAMPFIRE_GAIN_PER_SECOND = 0.1F;
	private static final double CAMPFIRE_RADIUS = 5.0D;
	private static final float PET_NEARBY_GAIN_PER_SECOND = 0.1F;
	private static final double PET_NEARBY_RADIUS = 5.0D;
	private static final float PET_WATCH_GAIN_PER_SECOND = 0.1F;
	private static final double PET_WATCH_RANGE = 20.0D;
	public static final float ZERO_SANITY_EPSILON = 1.0E-4F;
	public static final float HELMET_LIMIT = 30.0F;

	private SanityManager() {
	}

	public static boolean affected(ServerPlayer player) {
		return player != null && !player.isRemoved() && player.isAlive() && !player.isCreative() && !player.isSpectator();
	}

	public static boolean helmetActive(Player player) {
		return player.isAlive() && !player.isRemoved() && !player.isCreative() && !player.isSpectator()
				&& player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof CursedItem.Helmet
				&& CursedEquipment.hasRing(player);
	}

	private static float sanityLimit(ServerPlayer player) {
		return helmetActive(player) ? Math.min(HELMET_LIMIT, CursePlayerData.maxSanity()) : CursePlayerData.maxSanity();
	}

	public static void enforceHelmetLimit(ServerPlayer player) {
		if (affected(player) && CursePlayerData.getSanity(player) > HELMET_LIMIT) {
			setSanity(player, HELMET_LIMIT);
		}
	}

	public static void addSanity(ServerPlayer player, float delta) {
		if (!affected(player) || delta == 0.0F) {
			return;
		}
		if (CursePlayerData.addSanity(player, delta, sanityLimit(player))) {
			sync(player);
		}
	}

	public static void setSanity(ServerPlayer player, float value) {
		CursePlayerData.setSanity(player, Math.min(value, sanityLimit(player)));
		sync(player);
	}

	public static void resetSanity(ServerPlayer player) {
		CursePlayerData.resetSanity(player);
		sync(player);
	}

	public static void sync(ServerPlayer player) {
		sync(player, Trend.INSTANT);
	}

	private static void sync(ServerPlayer player, Trend trend) {
		if (player == null || player.connection == null) {
			return;
		}
		if (CursePlayerData.getSanity(player) > HELMET_LIMIT && helmetActive(player)) {
			CursePlayerData.setSanity(player, HELMET_LIMIT);
		}
		CurseslegacyMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player),
				new SanitySyncMessage(CursePlayerData.getSanity(player), CursePlayerData.maxSanity(), trend));
		syncInsanity(player);
	}

	private static void syncInsanity(ServerPlayer player) {
		if (player == null) {
			return;
		}
		MobEffect effect = CurseslegacyModMobEffects.INSANITY.get();
		boolean insane = CurseConfig.ENABLE_INSANITY.get()
				&& affected(player)
				&& CursePlayerData.getSanity(player) <= ZERO_SANITY_EPSILON;
		MobEffectInstance current = player.getEffect(effect);
		if (insane) {
			if (current == null || !current.isInfiniteDuration() || current.getAmplifier() != 0) {
				player.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
			}
		} else {
			if (current != null) {
				player.removeEffect(effect);
			}
			InsanityMobEffect.clearTimers(player);
		}
	}

	public static void tickPlayer(ServerPlayer player) {
		if (!affected(player)) {
			syncInsanity(player);
			InsanityMobEffect.clearTransientEffects(player);
			return;
		}

		float delta = 0.0F;
		// Only comfort sources can pull a player out of complete insanity.
		if (CursePlayerData.getSanity(player) > ZERO_SANITY_EPSILON) {
			delta += PASSIVE_GAIN_PER_SECOND;
		}

		if (isInDarkness(player)) {
			delta -= DARKNESS_LOSS_PER_SECOND;
		}

		RecordKind record = playingRecordKind(player);
		if (record == RecordKind.SCARY) {
			delta -= SCARY_RECORD_LOSS_PER_SECOND;
		} else if (record == RecordKind.NORMAL) {
			delta += NORMAL_RECORD_GAIN_PER_SECOND;
		}

		if (isNearLitCampfire(player)) {
			delta += CAMPFIRE_GAIN_PER_SECOND;
		}

		PetSight pets = findPets(player);
		if (pets.nearby()) {
			delta += PET_NEARBY_GAIN_PER_SECOND;
		}
		if (pets.watched()) {
			delta += PET_WATCH_GAIN_PER_SECOND;
		}

		if (delta != 0.0F && CursePlayerData.addSanity(player, delta, sanityLimit(player))) {
			sync(player, passiveTrend(delta));
		} else {
			syncInsanity(player);
		}

		NightmareManager.tickPlayer(player);
	}

	private static Trend passiveTrend(float rate) {
		float magnitude = Math.abs(rate) + Math.ulp(LARGE_RATE);
		if (magnitude < SMALL_RATE) {
			return Trend.HIDDEN;
		}
		if (magnitude >= LARGE_RATE) {
			return Trend.LARGE;
		}
		return magnitude >= MEDIUM_RATE ? Trend.MEDIUM : Trend.SMALL;
	}

	private static boolean isInDarkness(ServerPlayer player) {
		BlockPos eye = BlockPos.containing(player.getEyePosition());
		return player.serverLevel().getMaxLocalRawBrightness(eye) <= DARKNESS_MAX_LIGHT;
	}

	private static RecordKind playingRecordKind(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		double radius = RECORD_RADIUS;
		double radiusSqr = radius * radius;
		Vec3 center = player.position();
		int chunkRadius = Mth.ceil(radius) >> 4;

		boolean scary = false;
		boolean normal = false;

		int centerChunkX = player.chunkPosition().x;
		int centerChunkZ = player.chunkPosition().z;
		for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
			for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					if (!(blockEntity instanceof JukeboxBlockEntity jukebox) || !jukebox.isRecordPlaying()) {
						continue;
					}
					if (Vec3.atCenterOf(blockEntity.getBlockPos()).distanceToSqr(center) > radiusSqr) {
						continue;
					}
					ItemStack disc = jukebox.getItem(0);
					if (!(disc.getItem() instanceof RecordItem)) {
						continue;
					}
					if (disc.is(ModTags.SCARY_RECORDS)) {
						scary = true;
					} else {
						normal = true;
					}
				}
			}
		}

		// Scary records take precedence when both types are playing.
		if (scary) {
			return RecordKind.SCARY;
		}
		return normal ? RecordKind.NORMAL : RecordKind.NONE;
	}

	private static boolean isNearLitCampfire(ServerPlayer player) {
		int radius = Mth.ceil(CAMPFIRE_RADIUS);
		double radiusSqr = CAMPFIRE_RADIUS * CAMPFIRE_RADIUS;
		BlockPos center = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
			if (Vec3.atCenterOf(pos).distanceToSqr(player.position()) > radiusSqr) {
				continue;
			}
			BlockState state = player.serverLevel().getBlockState(pos);
			if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
				return true;
			}
		}
		return false;
	}

	private static PetSight findPets(ServerPlayer player) {
		double watchRange = PET_WATCH_RANGE;
		double nearbyRange = PET_NEARBY_RADIUS;
		double searchRange = Math.max(watchRange, nearbyRange);

		AABB area = player.getBoundingBox().inflate(searchRange);
		List<Entity> pets = player.level().getEntities(player, area, entity -> isOwnedPet(entity, player));

		boolean nearby = false;
		boolean watched = false;
		double nearbySqr = nearbyRange * nearbyRange;
		for (Entity pet : pets) {
			double distanceSqr = pet.distanceToSqr(player);
			if (distanceSqr <= nearbySqr) {
				nearby = true;
			}
			if (!watched && SanityVision.canSee(player, pet, watchRange)) {
				watched = true;
			}
		}
		return new PetSight(nearby, watched);
	}

	private static boolean isOwnedPet(Entity entity, ServerPlayer player) {
		if (!entity.isAlive()) {
			return false;
		}
		if (entity instanceof TamableAnimal tame) {
			return tame.isTame() && player.getUUID().equals(tame.getOwnerUUID());
		}
		if (entity instanceof AbstractHorse horse) {
			return horse.isTamed() && player.getUUID().equals(horse.getOwnerUUID());
		}
		return false;
	}

	private enum RecordKind {
		NONE,
		NORMAL,
		SCARY
	}

	private record PetSight(boolean nearby, boolean watched) {
	}
}
