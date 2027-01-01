package net.shaklah.curseslegacy.network;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.client.ClientSanityData;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public record SanitySyncMessage(float sanity, float maxSanity, Trend trend) {
	public enum Trend {
		INSTANT, HIDDEN, SMALL, MEDIUM, LARGE
	}

	public static void encode(SanitySyncMessage message, FriendlyByteBuf buffer) {
		buffer.writeFloat(message.sanity);
		buffer.writeFloat(message.maxSanity);
		buffer.writeEnum(message.trend);
	}

	public static SanitySyncMessage decode(FriendlyByteBuf buffer) {
		return new SanitySyncMessage(buffer.readFloat(), buffer.readFloat(), buffer.readEnum(Trend.class));
	}

	public static void handle(SanitySyncMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
				() -> () -> ClientSanityData.accept(message.sanity, message.maxSanity, message.trend)));
		context.setPacketHandled(true);
	}
}
