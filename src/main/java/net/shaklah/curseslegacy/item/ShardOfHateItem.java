
package net.shaklah.curseslegacy.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class ShardOfHateItem extends Item {
	public ShardOfHateItem() {
		super(new Item.Properties().stacksTo(64).fireResistant().rarity(Rarity.EPIC));
	}
}
