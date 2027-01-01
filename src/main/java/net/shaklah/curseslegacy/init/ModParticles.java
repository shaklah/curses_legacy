package net.shaklah.curseslegacy.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.shaklah.curseslegacy.CurseslegacyMod;

public final class ModParticles {
	public static final DeferredRegister<ParticleType<?>> REGISTRY = DeferredRegister.create(
			ForgeRegistries.PARTICLE_TYPES, CurseslegacyMod.MODID);
	public static final RegistryObject<SimpleParticleType> HOUND_ASH = REGISTRY.register("hound_ash",
			() -> new SimpleParticleType(false));
	public static final RegistryObject<SimpleParticleType> HEART_BURST = REGISTRY.register("heart_burst",
			() -> new SimpleParticleType(true));
	public static final RegistryObject<SimpleParticleType> HEART_SHARD = REGISTRY.register("heart_shard",
			() -> new SimpleParticleType(false));

	public static final RegistryObject<SimpleParticleType> HOUND_SMOKE = REGISTRY.register("hound_smoke",
			() -> new SimpleParticleType(false));

	public static final RegistryObject<SimpleParticleType> CURSEABSORB = REGISTRY.register("curseabsorb",
			() -> new SimpleParticleType(false));
	public static final RegistryObject<SimpleParticleType> CURSEABSORBLIT = REGISTRY.register("curseabsorblit",
			() -> new SimpleParticleType(false));
	public static final RegistryObject<SimpleParticleType> CURSEDBLAST = REGISTRY.register("cursedblast",
			() -> new SimpleParticleType(false));
	public static final RegistryObject<SimpleParticleType> CURSEDBLASTLIT = REGISTRY.register("cursedblastlit",
			() -> new SimpleParticleType(false));

	private ModParticles() {
	}
}
