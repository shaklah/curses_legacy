package net.shaklah.curseslegacy.init;

import net.shaklah.curseslegacy.CurseslegacyMod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
	public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,
			CurseslegacyMod.MODID);

	public static final RegistryObject<SoundEvent> INSANITY = register("insanity");
	public static final RegistryObject<SoundEvent> INSANITY_SURGE = register("insanity_surge");
	public static final RegistryObject<SoundEvent> INSANITY_SURGE_INTENSE = register("insanity_surge_intense");
	public static final RegistryObject<SoundEvent> HEARTBEAT = register("heartbeat");
	public static final RegistryObject<SoundEvent> HEART_BURST = register("heart_burst");
	public static final RegistryObject<SoundEvent> SWISH = register("swish");
	public static final RegistryObject<SoundEvent> SHADOW_WHISPER = register("shadow_whisper");
	public static final RegistryObject<SoundEvent> PHANTOM_WING = register("phantom_wing");
	public static final RegistryObject<SoundEvent> WHOOSH = register("whoosh");

	public static final RegistryObject<SoundEvent> CURSE_ABSORBE = register("curse_absorbe");
	public static final RegistryObject<SoundEvent> SUNDER_HOLD = register("sunder_hold");
	public static final RegistryObject<SoundEvent> CURSED_BLAST = REGISTRY.register("cursed_blast",
			() -> SoundEvent.createFixedRangeEvent(new ResourceLocation(CurseslegacyMod.MODID, "cursed_blast"), 24.0F));

	private ModSounds() {
	}

	private static RegistryObject<SoundEvent> register(String name) {
		return REGISTRY.register(name,
				() -> SoundEvent.createVariableRangeEvent(new ResourceLocation(CurseslegacyMod.MODID, name)));
	}
}
