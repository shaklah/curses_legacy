package net.shaklah.curseslegacy.init;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.item.CursedItem;
import net.shaklah.curseslegacy.item.CursedShieldItem;
import net.shaklah.curseslegacy.item.CursedswordItem;
import net.shaklah.curseslegacy.item.EarringOfForgivenessItem;
import net.shaklah.curseslegacy.item.HeartofhateItem;
import net.shaklah.curseslegacy.item.ShardOfHateItem;
import net.shaklah.curseslegacy.potion.SoulPotionItem;
import net.shaklah.curseslegacy.hearts.HeartItem;
import net.shaklah.curseslegacy.hearts.HeartKind;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class CurseslegacyModItems {
	public static final DeferredRegister<Item> REGISTRY = DeferredRegister.create(ForgeRegistries.ITEMS, CurseslegacyMod.MODID);
	public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CurseslegacyMod.MODID);

	public static final RegistryObject<Item> SOUL_HEART = REGISTRY.register("soul_heart",
			() -> new HeartItem(HeartKind.SOUL, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
	public static final RegistryObject<Item> SOUL_POTION = REGISTRY.register("soul_potion",
			() -> new SoulPotionItem(1));
	public static final RegistryObject<Item> STRONG_SOUL_POTION = REGISTRY.register("strong_soul_potion",
			() -> new SoulPotionItem(2));
	public static final RegistryObject<Item> CURSED_HEART = REGISTRY.register("cursed_heart",
			() -> new HeartItem(HeartKind.CURSED, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

	public static final RegistryObject<Item> CURSED_SWORD = REGISTRY.register("cursed_sword", () -> new CursedswordItem());
	public static final RegistryObject<Item> HEART_OF_HATE = REGISTRY.register("heart_of_hate", () -> new HeartofhateItem());
	public static final RegistryObject<Item> CURSED_HELMET = REGISTRY.register("cursed_helmet", () -> new CursedItem.Helmet());
	public static final RegistryObject<Item> CURSED_CHESTPLATE = REGISTRY.register("cursed_chestplate", () -> new CursedItem.Chestplate());
	public static final RegistryObject<Item> CURSED_LEGGINGS = REGISTRY.register("cursed_leggings", () -> new CursedItem.Leggings());
	public static final RegistryObject<Item> CURSED_BOOTS = REGISTRY.register("cursed_boots", () -> new CursedItem.Boots());
	public static final RegistryObject<Item> CURSED_SHIELD = REGISTRY.register("cursed_shield", () -> new CursedShieldItem());
	public static final RegistryObject<Item> SHARD_OF_HATE = REGISTRY.register("shard_of_hate", () -> new ShardOfHateItem());
	public static final RegistryObject<Item> EARRING_OF_FORGIVENESS = REGISTRY.register("earring_of_forgiveness", () -> new EarringOfForgivenessItem());

	public static final RegistryObject<CreativeModeTab> TAB = CREATIVE_TABS.register("curseslegacy",
			() -> CreativeModeTab.builder()
					.title(Component.translatable("item_group.curseslegacy.curseslegacy"))
					.icon(() -> new ItemStack(SOUL_HEART.get()))
					.displayItems((params, output) -> {
						output.accept(SOUL_HEART.get());
						output.accept(SOUL_POTION.get());
						output.accept(STRONG_SOUL_POTION.get());
						output.accept(CURSED_HEART.get());
						output.accept(CURSED_SWORD.get());
						output.accept(HEART_OF_HATE.get());
						output.accept(CURSED_HELMET.get());
						output.accept(CURSED_CHESTPLATE.get());
						output.accept(CURSED_LEGGINGS.get());
						output.accept(CURSED_BOOTS.get());
						output.accept(CURSED_SHIELD.get());
						output.accept(SHARD_OF_HATE.get());
						output.accept(EARRING_OF_FORGIVENESS.get());
					})
					.build());
}
