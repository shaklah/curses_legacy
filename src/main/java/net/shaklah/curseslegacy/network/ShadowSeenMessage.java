package net.shaklah.curseslegacy.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.shaklah.curseslegacy.potion.InsanityMobEffect;
import net.shaklah.curseslegacy.util.CursePlayerData;

import java.util.function.Supplier;

public record ShadowSeenMessage(Vec3 position) {
	private static final String NEXT_ALLOWED = "cl_shadow_next_penalty";
	private static final int MIN_INTERVAL = 160;

	public static void encode(ShadowSeenMessage message, FriendlyByteBuf buffer) {
		buffer.writeDouble(message.position.x);
		buffer.writeDouble(message.position.y);
		buffer.writeDouble(message.position.z);
	}

	public static ShadowSeenMessage decode(FriendlyByteBuf buffer) {
		return new ShadowSeenMessage(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
	}

	public static void handle(ShadowSeenMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		ServerPlayer player = context.getSender();
		if (context.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
			context.enqueueWork(() -> message.apply(player));
		}
		context.setPacketHandled(true);
	}

	private void apply(ServerPlayer player) {
		if (!player.isAlive() || player.isCreative() || player.isSpectator()
				|| !CurseConfig.ENABLE_HUD.get() || !CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()) {
			return;
		}
		float sanity = CursePlayerData.getSanity(player);
		long now = player.serverLevel().getGameTime();
		if (sanity >= CurseConfig.LOW_SANITY_THRESHOLD.get() || now < player.getPersistentData().getLong(NEXT_ALLOWED)) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		double distance = position.distanceToSqr(eye);
		if (!(distance >= 1.0D && distance <= 32.0D * 32.0D)
				|| !player.serverLevel().hasChunkAt(BlockPos.containing(position))) {
			return;
		}
		ClipContext sight = new ClipContext(eye, position, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
		if (player.serverLevel().clip(sight).getType() != HitResult.Type.MISS) {
			return;
		}
		player.getPersistentData().putLong(NEXT_ALLOWED, now + MIN_INTERVAL);
		if (sanity > SanityManager.ZERO_SANITY_EPSILON) {
			SanityManager.addSanity(player, -1.0F);
		} else if (CurseConfig.ENABLE_INSANITY.get()) {
			InsanityMobEffect.applyTransientEffect(player, new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, false));
		}
	}
}
