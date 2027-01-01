package net.shaklah.curseslegacy.network;

import net.shaklah.curseslegacy.client.ClientHeartData;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

// Send the server's HP-per-heart values so the HUD can handle differing configs.
public record HeartsSyncMessage(float soulHp, float soulHeartHp, float cursedHp, float cursedHeartHp,
		float silver, float silverMax, float recoilDebt, boolean chestHearts) {
	public static void encode(HeartsSyncMessage message, FriendlyByteBuf buffer) {
		buffer.writeFloat(message.soulHp);
		buffer.writeFloat(message.soulHeartHp);
		buffer.writeFloat(message.cursedHp);
		buffer.writeFloat(message.cursedHeartHp);
		buffer.writeFloat(message.silver);
		buffer.writeFloat(message.silverMax);
		buffer.writeFloat(message.recoilDebt);
		buffer.writeBoolean(message.chestHearts);
	}

	public static HeartsSyncMessage decode(FriendlyByteBuf buffer) {
		return new HeartsSyncMessage(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
				buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean());
	}

	public static void handle(HeartsSyncMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
				() -> () -> ClientHeartData.accept(message.soulHp, message.soulHeartHp, message.cursedHp,
						message.cursedHeartHp, message.silver, message.silverMax, message.recoilDebt, message.chestHearts)));
		context.setPacketHandled(true);
	}
}
