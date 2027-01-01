package net.shaklah.curseslegacy.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.shaklah.curseslegacy.client.CursedJumpEvents;

import java.util.function.Supplier;

public record WingBeatMessage(int entityId, Kind kind, float yaw) {
	public enum Kind {
		NORMAL, AIR, DASH, UP, AIR_DASH, AIR_UP;

		public boolean dash() {
			return this == DASH || this == AIR_DASH;
		}

		public boolean boostedAir() {
			return this == AIR_DASH || this == AIR_UP;
		}
	}

	public static void encode(WingBeatMessage message, FriendlyByteBuf buffer) {
		buffer.writeVarInt(message.entityId);
		buffer.writeEnum(message.kind);
		buffer.writeFloat(message.yaw);
	}

	public static WingBeatMessage decode(FriendlyByteBuf buffer) {
		return new WingBeatMessage(buffer.readVarInt(), buffer.readEnum(Kind.class), buffer.readFloat());
	}

	public static void handle(WingBeatMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		if (context.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
			context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
					() -> () -> CursedJumpEvents.onJumpConfirmed(message)));
		}
		context.setPacketHandled(true);
	}
}
