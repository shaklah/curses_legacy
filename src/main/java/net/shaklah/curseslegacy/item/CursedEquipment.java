package net.shaklah.curseslegacy.item;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeItem;
import net.minecraftforge.registries.ForgeRegistries;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import top.theillusivec4.curios.api.CuriosApi;

public interface CursedEquipment extends IForgeItem {
	ResourceLocation RING = new ResourceLocation("enigmaticlegacy", "cursed_ring");

	@Override
	default boolean onDroppedByPlayer(ItemStack stack, Player player) {
		return player.isCreative();
	}

	static boolean hasRing(LivingEntity entity) {
		return entity instanceof Player player && !player.isSpectator() && wearsRing(player);
	}

	static boolean wearsRing(Player player) {
		return equipped(player, ForgeRegistries.ITEMS.getValue(RING));
	}

	static boolean wearsForgiveness(Player player) {
		return equipped(player, CurseslegacyModItems.EARRING_OF_FORGIVENESS.get());
	}

	private static boolean equipped(LivingEntity entity, Item item) {
		return item != null && item != net.minecraft.world.item.Items.AIR && CuriosApi.getCuriosInventory(entity)
				.map(handler -> handler.findFirstCurio(item).isPresent()).orElse(false);
	}

	default Multimap<Attribute, AttributeModifier> activeModifiers(EquipmentSlot slot) {
		return com.google.common.collect.ImmutableMultimap.of();
	}
}
