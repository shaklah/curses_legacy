package net.shaklah.curseslegacy.item;
import net.shaklah.curseslegacy.client.CursedArmorClientExtensions;
import net.shaklah.curseslegacy.procedures.ArmorBonusProcedure;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import java.util.function.Consumer;

public abstract class CursedItem extends ArmorItem implements CursedEquipment {
	public CursedItem(ArmorItem.Type type, Item.Properties properties) {
		super(new ArmorMaterial() {
			@Override
			public int getDurabilityForType(ArmorItem.Type type) {
				return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 128;
			}

			@Override
			public int getDefenseForType(ArmorItem.Type type) {
				return new int[]{6, 9, 13, 6}[type.getSlot().getIndex()];
			}

			@Override
			public int getEnchantmentValue() {
				return 17;
			}

			@Override
			public SoundEvent getEquipSound() {
				return SoundEvents.ARMOR_EQUIP_NETHERITE;
			}

			@Override
			public Ingredient getRepairIngredient() {
				return Ingredient.of();
			}

			@Override
			public String getName() {
				return "cursed";
			}

			@Override
			public float getToughness() {
				return 6f;
			}

			@Override
			public float getKnockbackResistance() {
				return 0.25f;
			}
		}, type, properties);
	}

	public static class Helmet extends CursedItem {
		public Helmet() {
			super(ArmorItem.Type.HELMET, new Item.Properties().fireResistant());
		}

		@Override
		public void initializeClient(Consumer<IClientItemExtensions> consumer) {
			consumer.accept(new CursedArmorClientExtensions());
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "curseslegacy:textures/entities/cursed_helmet.png";
		}
	}

	public static class Chestplate extends CursedItem {
		public Chestplate() {
			super(ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant());
		}

		@Override
		public void initializeClient(Consumer<IClientItemExtensions> consumer) {
			consumer.accept(new CursedArmorClientExtensions());
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "curseslegacy:textures/entities/cursed_chestplate.png";
		}
	}

	public static class Leggings extends CursedItem {
		public Leggings() {
			super(ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant());
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "curseslegacy:textures/models/armor/1_layer_2.png";
		}

		@Override
		public boolean makesPiglinsNeutral(ItemStack itemstack, LivingEntity entity) {
			return CursedEquipment.hasRing(entity);
		}
	}

	public static class Boots extends CursedItem {
		public Boots() {
			super(ArmorItem.Type.BOOTS, new Item.Properties().fireResistant());
		}

		@Override
		public void initializeClient(Consumer<IClientItemExtensions> consumer) {
			consumer.accept(new CursedArmorClientExtensions());
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "curseslegacy:textures/entities/armor_retexture.png";
		}
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
		return ImmutableMultimap.of();
	}

	@Override
	public Multimap<Attribute, AttributeModifier> activeModifiers(EquipmentSlot slot) {
		if (slot != getEquipmentSlot()) {
			return ImmutableMultimap.of();
		}
		var modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder();
		modifiers.putAll(super.getDefaultAttributeModifiers(slot));
		ArmorBonusProcedure.add(modifiers, this);
		return modifiers.build();
	}

	@Override
	public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
		return enchantment == Enchantments.BINDING_CURSE ? 1 : super.getEnchantmentLevel(stack, enchantment);
	}

	@Override
	public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
		Map<Enchantment, Integer> enchantments = new HashMap<>(super.getAllEnchantments(stack));
		enchantments.put(Enchantments.BINDING_CURSE, 1);
		return enchantments;
	}

	@Override
	public boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) {
		return slot == getEquipmentSlot() && entity instanceof LivingEntity living && CursedEquipment.hasRing(living);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		return CursedEquipment.hasRing(player) ? super.use(level, player, hand)
				: InteractionResultHolder.fail(player.getItemInHand(hand));
	}
}
