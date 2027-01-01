package net.shaklah.curseslegacy.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Style;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.hearts.HeartItem;
import net.shaklah.curseslegacy.hearts.HeartKind;
import net.shaklah.curseslegacy.item.CursedEquipment;
import net.shaklah.curseslegacy.item.CursedItem;
import net.shaklah.curseslegacy.item.CursedswordItem;
import net.shaklah.curseslegacy.potion.SoulPotionItem;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.item.EarringOfForgivenessItem;
import net.shaklah.curseslegacy.item.HeartofhateItem;
import net.shaklah.curseslegacy.item.ShardOfHateItem;

import java.util.List;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class CursedItemTooltips {
	private static final int CURSED_BACKGROUND = 0xF7101010;
	private static final int CURSED_BORDER = 0x50FF0B15;

	private CursedItemTooltips() {}

	private static boolean isCursedMaterial(Item item) {
		return item instanceof HeartofhateItem || item instanceof ShardOfHateItem;
	}

	@SubscribeEvent
	public static void onTooltipColor(RenderTooltipEvent.Color event) {
		Item item = event.getItemStack().getItem();
		if (item instanceof CursedEquipment || isCursedMaterial(item)
				|| item instanceof HeartItem heart && heart.kind() == HeartKind.CURSED) {
			event.setBackground(CURSED_BACKGROUND);
			event.setBorderStart(CURSED_BORDER);
			event.setBorderEnd(CURSED_BORDER);
		}
	}

	@SubscribeEvent
	public static void onTooltip(ItemTooltipEvent event) {
		Item item = event.getItemStack().getItem();
		if (item instanceof SoulPotionItem potion) {
			int hp = potion.hearts(event.getEntity()) * (int) HeartManager.soulHeartHp();
			event.getToolTip().add(Component.translatable("tooltip.curseslegacy.soul_potion", hp)
					.withStyle(ChatFormatting.AQUA));
			return;
		}
		if (item instanceof HeartItem heart) {
			List<Component> lines = event.getToolTip();
			if (Screen.hasShiftDown()) {
				heart.appendDetails(lines);
			} else {
				boolean soul = heart.kind() == HeartKind.SOUL;
				lines.add(Component.translatable(item.getDescriptionId() + ".hint")
						.withStyle(soul ? ChatFormatting.AQUA : ChatFormatting.RED));
				lines.add(Component.translatable("tip.foreach"));
			}
			return;
		}
		boolean material = isCursedMaterial(item);
		if (!material && !(item instanceof CursedEquipment)) {
			return;
		}
		List<Component> lines = event.getToolTip();
		boolean details = Screen.hasShiftDown();
		String key = switch (item.getDescriptionId()) {
			case "item.curseslegacy.cursed_chestplate" -> "tip.cursed_chest";
			case "item.curseslegacy.cursed_leggings" -> "tip.cursed_leggs";
			default -> item.getDescriptionId().replace("item.curseslegacy.", "tip.");
		};
		if (details) {
			lines.add(Component.translatable(key + ".shift"));
			lines.add(Component.translatable(key + ".shift1"));
			lines.add(Component.translatable(key + ".shift2"));
			if (item instanceof CursedItem.Chestplate) {
				lines.add(Component.translatable(key + ".hunger"));
				lines.add(Component.translatable(key + ".jump"));
				lines.add(Component.translatable(key + ".fall"));
			}
			if (item instanceof CursedswordItem || item instanceof CursedItem.Helmet) {
				lines.add(Component.translatable(key + ".shift3"));
			}
			if (item instanceof CursedswordItem) {
				lines.add(Component.translatable(key + ".debt"));
			}
			if (item instanceof CursedItem.Helmet) {
				lines.add(Component.translatable(key + ".shift4"));
				lines.add(Component.translatable(key + ".shift5"));
				lines.add(Component.translatable(key + ".potions"));
				lines.add(Component.translatable(key + ".splash"));
			}
		} else {
			var splitter = Minecraft.getInstance().font.getSplitter();
			for (var part : splitter.splitLines(Component.translatable(key), 280, Style.EMPTY)) {
				var line = Component.empty();
				part.visit((style, text) -> {
					line.append(Component.literal(text).withStyle(style));
					return Optional.empty();
				}, Style.EMPTY);
				lines.add(line);
			}
			lines.add(Component.translatable("tip.foreach"));
		}
		if (material) {
			return;
		}
		if (!ModList.get().isLoaded(CursedEquipment.RING.getNamespace())) {
			lines.add(Component.translatable("tooltip.curseslegacy.missing_enigmatic")
					.withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
			return;
		}
		if (details) {
			boolean bound = item instanceof CursedItem || item instanceof EarringOfForgivenessItem;
			lines.add(Component.translatable(bound ? "tooltip.curseslegacy.bound" : "tooltip.curseslegacy.no_drop")
					.withStyle(ChatFormatting.DARK_RED));
		}
		ChatFormatting color = CursedEquipment.hasRing(event.getEntity()) ? ChatFormatting.GOLD : ChatFormatting.DARK_RED;
		lines.add(Component.translatable("tooltip.enigmaticlegacy.cursedOnesOnly1").withStyle(color));
		lines.add(Component.translatable("tooltip.enigmaticlegacy.cursedOnesOnly2").withStyle(color));
	}
}
