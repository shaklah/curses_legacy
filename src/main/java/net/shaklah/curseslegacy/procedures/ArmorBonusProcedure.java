package net.shaklah.curseslegacy.procedures;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.minecraftforge.common.ForgeMod;
import com.google.common.collect.ImmutableMultimap;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class ArmorBonusProcedure {
	private ArmorBonusProcedure() {
	}

	public static void add(ImmutableMultimap.Builder<Attribute, AttributeModifier> modifiers, Item item) {

		if (item == CurseslegacyModItems.CURSED_HELMET.get()) {
			add(modifiers, "irons_spellbooks:max_mana", "cl_helmet_max_mana", 1.0);
			add(modifiers, "irons_spellbooks:spell_resist", "cl_helmet_spell_resist", 0.5);
			add(modifiers, "irons_spellbooks:spell_power", "cl_helmet_spell_power", 1.0);
			add(modifiers, "irons_spellbooks:cooldown_reduction", "cl_helmet_cooldown_reduction", 0.5);
			add(modifiers, "irons_spellbooks:mana_regen", "cl_helmet_mana_regen", 1.0);
			add(modifiers, "irons_spellbooks:cast_time_reduction", "cl_helmet_cast_time_reduction", 0.5);
		}

		if (item == CurseslegacyModItems.CURSED_LEGGINGS.get()) {
			modifiers.put(Attributes.MOVEMENT_SPEED, modifier("cl_legs_movement_speed", 0.1, AttributeModifier.Operation.MULTIPLY_TOTAL));
		}

		if (item == CurseslegacyModItems.CURSED_BOOTS.get()) {
			modifiers.put(ForgeMod.STEP_HEIGHT_ADDITION.get(), modifier("cl_boots_step_height", 0.6, AttributeModifier.Operation.ADDITION));
		}
	}

	private static void add(ImmutableMultimap.Builder<Attribute, AttributeModifier> modifiers, String attributeId, String name, double amount) {
		Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(attributeId));
		if (attribute != null) {
			modifiers.put(attribute, modifier(name, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	private static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) {
		UUID id = UUID.nameUUIDFromBytes(("curseslegacy:" + name).getBytes(StandardCharsets.UTF_8));
		return new AttributeModifier(id, name, amount, operation);
	}
}
