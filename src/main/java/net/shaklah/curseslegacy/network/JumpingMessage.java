package net.shaklah.curseslegacy.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.shaklah.curseslegacy.procedures.JumpingOnKeyPressedProcedure;

import java.util.function.Supplier;

public record JumpingMessage() {
	public static void encode(JumpingMessage message, FriendlyByteBuf buffer) {}

	public static JumpingMessage decode(FriendlyByteBuf buffer) {
		return new JumpingMessage();
	}

	public static void handle(JumpingMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		ServerPlayer player = context.getSender();
		if (context.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
			context.enqueueWork(() -> JumpingOnKeyPressedProcedure.execute(player));
		}
		context.setPacketHandled(true);
	}
}
