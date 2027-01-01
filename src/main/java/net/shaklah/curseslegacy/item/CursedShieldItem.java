
package net.shaklah.curseslegacy.item;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class CursedShieldItem extends ShieldItem implements CursedEquipment {
	public CursedShieldItem() {
		super(new Item.Properties().durability(672).fireResistant());
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		return CursedEquipment.hasRing(player) ? super.use(level, player, hand)
				: InteractionResultHolder.fail(player.getItemInHand(hand));
	}
}
