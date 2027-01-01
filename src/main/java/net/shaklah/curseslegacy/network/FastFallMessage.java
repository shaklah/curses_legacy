package net.shaklah.curseslegacy.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.shaklah.curseslegacy.procedures.ArmorPenaltyProcedure;

import java.util.function.Supplier;

public record FastFallMessage(boolean held) {
	public static void encode(FastFallMessage message, FriendlyByteBuf buffer) {
		buffer.writeBoolean(message.held);
	}

	public static FastFallMessage decode(FriendlyByteBuf buffer) {
		return new FastFallMessage(buffer.readBoolean());
	}

	public static void handle(FastFallMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		ServerPlayer player = context.getSender();
		if (context.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
			context.enqueueWork(() -> ArmorPenaltyProcedure.setSprintHeld(player, message.held));
		}
		context.setPacketHandled(true);
	}
}
