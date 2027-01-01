package net.shaklah.curseslegacy.network;

import net.shaklah.curseslegacy.client.ClientHelmetData;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public record HelmetPulseMessage(int entityId) {
	public static void encode(HelmetPulseMessage message, FriendlyByteBuf buffer) {
		buffer.writeVarInt(message.entityId);
	}

	public static HelmetPulseMessage decode(FriendlyByteBuf buffer) {
		return new HelmetPulseMessage(buffer.readVarInt());
	}

	public static void handle(HelmetPulseMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
				() -> () -> ClientHelmetData.acceptPulse(message.entityId)));
		context.setPacketHandled(true);
	}
}
