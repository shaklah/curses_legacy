package net.shaklah.curseslegacy;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.potion.SoulPotionItem;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.shaklah.curseslegacy.init.CurseslegacyModMobEffects;
import net.shaklah.curseslegacy.init.ModParticles;
import net.shaklah.curseslegacy.network.JumpingMessage;
import net.shaklah.curseslegacy.network.WingBeatMessage;
import net.shaklah.curseslegacy.network.FastFallMessage;
import net.shaklah.curseslegacy.network.SanitySyncMessage;
import net.shaklah.curseslegacy.network.ShadowSeenMessage;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.simple.SimpleChannel;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

@Mod("curseslegacy")
public class CurseslegacyMod {
	public static final Logger LOGGER = LogManager.getLogger(CurseslegacyMod.class);
	public static final String MODID = "curseslegacy";
	public static final String IRONS_SPELLBOOKS_MOD_ID = "irons_spellbooks";

	public CurseslegacyMod() {
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CurseConfig.SPEC);

		// The load guard prevents resolving Iron's API classes when the mod is absent.
		if (ModList.get().isLoaded(IRONS_SPELLBOOKS_MOD_ID)) {
			net.shaklah.curseslegacy.compat.IronsSpellsCompat.register();
		}

		var bus = FMLJavaModLoadingContext.get().getModEventBus();
		bus.addListener(SoulPotionItem::registerBrewing);
		CurseslegacyModItems.REGISTRY.register(bus);
		CurseslegacyModItems.CREATIVE_TABS.register(bus);
		CurseslegacyModMobEffects.REGISTRY.register(bus);
		ModParticles.REGISTRY.register(bus);
		net.shaklah.curseslegacy.init.CurseslegacyModEntities.REGISTRY.register(bus);
		net.shaklah.curseslegacy.init.ModSounds.REGISTRY.register(bus);

		addNetworkMessage(JumpingMessage.class, JumpingMessage::encode, JumpingMessage::decode, JumpingMessage::handle);
		addNetworkMessage(WingBeatMessage.class, WingBeatMessage::encode, WingBeatMessage::decode, WingBeatMessage::handle);
		addNetworkMessage(FastFallMessage.class, FastFallMessage::encode, FastFallMessage::decode, FastFallMessage::handle);
		addNetworkMessage(SanitySyncMessage.class, SanitySyncMessage::encode, SanitySyncMessage::decode, SanitySyncMessage::handle);
		addNetworkMessage(ShadowSeenMessage.class, ShadowSeenMessage::encode, ShadowSeenMessage::decode, ShadowSeenMessage::handle);
		addNetworkMessage(net.shaklah.curseslegacy.network.HeartsSyncMessage.class,
				net.shaklah.curseslegacy.network.HeartsSyncMessage::encode,
				net.shaklah.curseslegacy.network.HeartsSyncMessage::decode,
				net.shaklah.curseslegacy.network.HeartsSyncMessage::handle);
		addNetworkMessage(net.shaklah.curseslegacy.network.HelmetFlashMessage.class,
				net.shaklah.curseslegacy.network.HelmetFlashMessage::encode,
				net.shaklah.curseslegacy.network.HelmetFlashMessage::decode,
				net.shaklah.curseslegacy.network.HelmetFlashMessage::handle);
		addNetworkMessage(net.shaklah.curseslegacy.network.HelmetPulseMessage.class,
				net.shaklah.curseslegacy.network.HelmetPulseMessage::encode,
				net.shaklah.curseslegacy.network.HelmetPulseMessage::decode,
				net.shaklah.curseslegacy.network.HelmetPulseMessage::handle);
	}

	private static final String PROTOCOL_VERSION = "17";
	public static final SimpleChannel PACKET_HANDLER = NetworkRegistry.newSimpleChannel(new ResourceLocation(MODID, MODID), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);
	private static int messageID = 0;

	public static <T> void addNetworkMessage(Class<T> messageType, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, BiConsumer<T, Supplier<NetworkEvent.Context>> messageConsumer) {
		PACKET_HANDLER.registerMessage(messageID, messageType, encoder, decoder, messageConsumer);
		messageID++;
	}
}
