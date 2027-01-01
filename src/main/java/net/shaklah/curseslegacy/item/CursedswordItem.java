
package net.shaklah.curseslegacy.item;
import net.shaklah.curseslegacy.procedures.CursedSwordCombo;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.ForgeMod;
import java.util.UUID;

public class CursedswordItem extends SwordItem implements CursedEquipment {
	private static final AttributeModifier REACH = new AttributeModifier(
			UUID.fromString("169379ba-3cd1-4eb6-bdbe-c93c83973581"), "Cursed sword reach", 0.2D,
			AttributeModifier.Operation.ADDITION);

	public CursedswordItem() {
		super(new Tier() {
			public int getUses() {
				return 8192;
			}

			public float getSpeed() {
				return 4f;
			}

			public float getAttackDamageBonus() {
				return 4f;
			}

			public int getLevel() {
				return 1;
			}

			public int getEnchantmentValue() {
				return 17;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of();
			}
		}, 3, -2.6f, new Item.Properties().fireResistant());
	}

	@Override
	public boolean hurtEnemy(ItemStack itemstack, LivingEntity entity, LivingEntity sourceentity) {
		if (!(sourceentity instanceof Player player) || !CursedEquipment.hasRing(player)) {
			return false;
		}
		boolean damaged = super.hurtEnemy(itemstack, entity, sourceentity);
		if (player instanceof ServerPlayer serverPlayer) {
			CursedSwordCombo.hit(serverPlayer, entity);
		}
		return damaged;
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
		return ImmutableMultimap.of();
	}

	@Override
	public Multimap<Attribute, AttributeModifier> activeModifiers(EquipmentSlot slot) {
		if (slot != EquipmentSlot.MAINHAND) {
			return ImmutableMultimap.of();
		}
		return ImmutableMultimap.<Attribute, AttributeModifier>builder()
				.putAll(super.getDefaultAttributeModifiers(slot))
				.put(ForgeMod.ENTITY_REACH.get(), REACH)
				.build();
	}

	@Override
	public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
		return !CursedEquipment.hasRing(player);
	}

	@Override
	public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
		return CursedEquipment.hasRing(player) && super.canAttackBlock(state, level, pos, player);
	}
}
