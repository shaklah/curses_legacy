package net.shaklah.curseslegacy.entity;

import net.shaklah.curseslegacy.sanity.NightmareManager;

import net.shaklah.curseslegacy.init.ModParticles;
import net.minecraft.util.Mth;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.UUID;

public class NightmareHound extends Wolf {
	public static final int ARRIVAL_TICKS = 16;
	public static final double MAX_HUNT_DISTANCE = 64.0D;
	private static final int DEPARTURE_TICKS = 15 * 20;

	private UUID preyId;
	private long departureAt;
	private float leap;
	private float previousLeap;
	private float facing;

	public NightmareHound(EntityType<? extends Wolf> type, Level level) {
		super(type, level);
		this.xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Wolf.createAttributes()
				.add(Attributes.MAX_HEALTH, 20.0D)
				.add(Attributes.MOVEMENT_SPEED, 0.34D)
				.add(Attributes.ATTACK_DAMAGE, 5.0D)
				.add(Attributes.FOLLOW_RANGE, 48.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15D, true));
	}

	public void bindTo(ServerPlayer player) {
		this.preyId = player.getUUID();
	}

	public boolean isHunting(ServerPlayer player) {
		return player.getUUID().equals(preyId);
	}

	public ServerPlayer getPrey(ServerLevel level) {
		return preyId == null ? null : level.getServer().getPlayerList().getPlayer(preyId);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		if (preyId != null) {
			tag.putUUID("NightmarePrey", preyId);
		}
		if (departureAt != 0L) {
			tag.putLong("NightmareDepartureAt", departureAt);
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		preyId = tag.hasUUID("NightmarePrey") ? tag.getUUID("NightmarePrey") : null;
		departureAt = tag.getLong("NightmareDepartureAt");
	}

	@Override
	public void tick() {
		if (this.level() instanceof ServerLevel level && isAlive()) {
			boolean due = departureAt != 0L && level.getGameTime() >= departureAt;
			if (due || tickCount % 10 == 0 || tickCount == ARRIVAL_TICKS) {
				updateHunt(level);
			}
			if (due && departureAt != 0L) {
				NightmareManager.vanish(this, false);
				return;
			}
		}
		super.tick();
		if (level().isClientSide && isAlive()) {
			updateFacing();
			previousLeap = leap;
			leap = Mth.clamp(leap + (onGround() ? -0.2F : 0.25F), 0.0F, 1.0F);
		}
		if (level().isClientSide && isAlive() && tickCount % 3 == 0) {
			level().addParticle(ModParticles.HOUND_SMOKE.get(), getRandomX(0.55D), getY(0.35D), getRandomZ(0.55D),
					-getDeltaMovement().x * 0.2D, 0.02D, -getDeltaMovement().z * 0.2D);
		}
	}

	private void updateHunt(ServerLevel level) {
		if (preyId == null) {
			// Command summons and saves from before the binding can acquire one target.
			ServerPlayer nearby = NightmareManager.findHuntablePlayer(this, MAX_HUNT_DISTANCE);
			if (nearby != null) {
				bindTo(nearby);
			}
		}
		ServerPlayer prey = getPrey(level);
		if (!canHunt(prey)) {
			beginDeparture();
			return;
		}
		departureAt = 0L;
		if (tickCount >= ARRIVAL_TICKS && getTarget() != prey) {
			setTarget(prey);
		}
	}

	private void beginDeparture() {
		if (departureAt == 0L) {
			departureAt = level().getGameTime() + DEPARTURE_TICKS;
			setTarget(null);
			getNavigation().stop();
		}
	}

	private void updateFacing() {
		double dx = getX() - xo;
		double dz = getZ() - zo;
		float direction = getYHeadRot();
		if (dx * dx + dz * dz > 0.0004D) {
			direction = (float) Math.toDegrees(Mth.atan2(-dx, dz));
		} else if (!onGround()) {
			direction = facing;
		}
		if (tickCount <= 1) {
			facing = direction;
		}
		yBodyRotO = facing;
		facing += Mth.wrapDegrees(direction - facing) * 0.55F;
		yBodyRot = facing;
	}

	public float leapProgress(float partialTick) {
		float progress = Mth.lerp(Mth.clamp(partialTick, 0.0F, 1.0F), previousLeap, leap);
		return progress * progress * (3.0F - 2.0F * progress);
	}

	private boolean canHunt(ServerPlayer player) {
		return player != null && player.level() == level() && NightmareManager.isHuntable(player)
				&& distanceToSqr(player) <= MAX_HUNT_DISTANCE * MAX_HUNT_DISTANCE;
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		if (departureAt != 0L || !(target instanceof ServerPlayer player) || !isHunting(player) || !canHunt(player)
				|| tickCount < ARRIVAL_TICKS) {
			return false;
		}
		boolean hit = super.doHurtTarget(target);
		if (hit) {
			NightmareManager.vanish(this, true);
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.WOLF_GROWL;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}

	@Override
	protected float getSoundVolume() {
		return 0.9F;
	}

	@Override
	public float getVoicePitch() {
		return 0.55F;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		return InteractionResult.PASS;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public boolean canBeLeashed(Player player) {
		return false;
	}

	@Override
	public Wolf getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
		return null;
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	protected boolean shouldDespawnInPeaceful() {
		return false;
	}
}
