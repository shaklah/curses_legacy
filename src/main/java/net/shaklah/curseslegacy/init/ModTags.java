package net.shaklah.curseslegacy.init;

import net.shaklah.curseslegacy.CurseslegacyMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
	public static final TagKey<Item> SWEET_FOODS = TagKey.create(Registries.ITEM, new ResourceLocation(CurseslegacyMod.MODID, "sweet_foods"));
	public static final TagKey<Item> SCARY_RECORDS = TagKey.create(Registries.ITEM, new ResourceLocation(CurseslegacyMod.MODID, "scary_records"));

	private ModTags() {
	}
}
