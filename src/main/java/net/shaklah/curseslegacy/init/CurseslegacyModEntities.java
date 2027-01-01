package net.shaklah.curseslegacy.init;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.entity.NightmareHound;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CurseslegacyModEntities {
	public static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,
			CurseslegacyMod.MODID);

	public static final RegistryObject<EntityType<NightmareHound>> NIGHTMARE_HOUND = REGISTRY.register("nightmare_hound",
			() -> EntityType.Builder.of(NightmareHound::new, MobCategory.MONSTER)
					.sized(0.6F, 0.85F)
					.fireImmune()
					.clientTrackingRange(8)
					.build(CurseslegacyMod.MODID + ":nightmare_hound"));

	private CurseslegacyModEntities() {
	}
}
