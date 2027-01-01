
package net.shaklah.curseslegacy.item;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.SlotContext;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;

public class EarringOfForgivenessItem extends Item implements ICurioItem, CursedEquipment {
	public EarringOfForgivenessItem() {
		super(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
	}

	@Override
	public boolean makesPiglinsNeutral(SlotContext slotContext, ItemStack stack) {
		return CursedEquipment.hasRing(slotContext.entity());
	}

	@Override
	public boolean isEnderMask(SlotContext slotContext, EnderMan enderMan, ItemStack stack) {
		return CursedEquipment.hasRing(slotContext.entity());
	}

	@Override
	public int getEnchantmentValue() {
		return 17;
	}

	@Override
	public boolean canEquip(SlotContext context, ItemStack stack) {
		return CursedEquipment.hasRing(context.entity());
	}

	@Override
	public boolean canUnequip(SlotContext context, ItemStack stack) {
		return context.entity() instanceof Player player && player.isCreative();
	}
}
