package net.shaklah.curseslegacy.init;

import net.shaklah.curseslegacy.potion.InsanityMobEffect;
import net.shaklah.curseslegacy.CurseslegacyMod;

import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;

import net.minecraft.world.effect.MobEffect;

public class CurseslegacyModMobEffects {
	public static final DeferredRegister<MobEffect> REGISTRY = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, CurseslegacyMod.MODID);
	public static final RegistryObject<MobEffect> INSANITY = REGISTRY.register("insanity", () -> new InsanityMobEffect());
}
