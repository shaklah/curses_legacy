package net.shaklah.curseslegacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.shaklah.curseslegacy.client.model.Modelcursedarmor;

import java.util.List;
import java.util.Map;

public final class CursedArmorClientExtensions implements IClientItemExtensions {
	private HumanoidModel<LivingEntity> bodyModel;
	private CursedHelmetModel helmetModel;
	private CursedChestplateModel chestplate;

	@Override
	public HumanoidModel<?> getHumanoidArmorModel(LivingEntity living, ItemStack stack, EquipmentSlot slot,
			HumanoidModel<?> defaultModel) {
		if (slot == EquipmentSlot.HEAD) {
			return helmetModel();
		}
		if (slot == EquipmentSlot.CHEST) {
			if (chestplate == null) {
				chestplate = new CursedChestplateModel();
			}
			chestplate.animate(living, Minecraft.getInstance().getFrameTime());
			return chestplate;
		}
		return bodyModel();
	}

	private HumanoidModel<LivingEntity> bodyModel() {
		if (bodyModel == null) {
			ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(Modelcursedarmor.LAYER_LOCATION);
			bodyModel = new HumanoidModel<>(new ModelPart(List.of(), Map.of(
					"head", root.getChild("Head"), "hat", new ModelPart(List.of(), Map.of()),
					"body", root.getChild("Body"), "left_arm", root.getChild("LeftArm"),
					"right_arm", root.getChild("RightArm"), "left_leg", root.getChild("LeftLeg"),
					"right_leg", root.getChild("RightLeg"))));
		}
		return bodyModel;
	}

	private CursedHelmetModel helmetModel() {
		if (helmetModel == null) {
			helmetModel = new CursedHelmetModel();
		}
		return helmetModel;
	}
}
