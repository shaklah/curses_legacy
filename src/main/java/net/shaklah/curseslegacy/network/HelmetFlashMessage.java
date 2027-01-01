package net.shaklah.curseslegacy.network;

import net.shaklah.curseslegacy.client.ClientHelmetData;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public record HelmetFlashMessage(int entityId, float strength) {
	public static void encode(HelmetFlashMessage message, FriendlyByteBuf buffer) {
		buffer.writeVarInt(message.entityId);
		buffer.writeFloat(message.strength);
	}

	public static HelmetFlashMessage decode(FriendlyByteBuf buffer) {
		return new HelmetFlashMessage(buffer.readVarInt(), buffer.readFloat());
	}

	public static void handle(HelmetFlashMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
				() -> () -> ClientHelmetData.acceptFlash(message.entityId, message.strength)));
		context.setPacketHandled(true);
	}
}
