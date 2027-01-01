package net.shaklah.curseslegacy.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.init.ModTags;
import net.shaklah.curseslegacy.sanity.SanityEvents;
import net.shaklah.curseslegacy.potion.SoulPotionItem;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class AppleSkinCompat {
	private static int firstHp;
	private static int endHp;
	private static int opacity;
	private static float soulAlpha;

	private AppleSkinCompat() {}

	@SubscribeEvent
	public static void onRenderStart(RenderGuiEvent.Pre event) {
		opacity = 0;
	}

	private static final class Settings {
		static final ForgeConfigSpec.BooleanValue HEALTH = option("SHOW_FOOD_HEALTH_HUD_OVERLAY");
		static final ForgeConfigSpec.BooleanValue OFFHAND = option("SHOW_FOOD_VALUES_OVERLAY_WHEN_OFFHAND");

		private static ForgeConfigSpec.BooleanValue option(String name) {
			try {
				return (ForgeConfigSpec.BooleanValue) Class.forName("squeek.appleskin.ModConfig").getField(name).get(null);
			} catch (ReflectiveOperationException | ClassCastException | LinkageError error) {
				CurseslegacyMod.LOGGER.warn("AppleSkin setting unavailable: {}", name);
				return null;
			}
		}
	}

	static float soulPreview(Player player, long now) {
		if (!ModList.get().isLoaded("appleskin")) return 0F;
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof SoulPotionItem)) {
			stack = player.getOffhandItem();
			if (!(stack.getItem() instanceof SoulPotionItem) || Settings.OFFHAND != null && !Settings.OFFHAND.get()) return 0F;
		}
		if (Settings.HEALTH != null && !Settings.HEALTH.get()) return 0F;
		SoulPotionItem potion = (SoulPotionItem) stack.getItem();
		soulAlpha = 0.6F + 0.25F * Mth.sin(now % 1200L * Mth.TWO_PI / 1200F);
		return Math.min((float) HeartManager.maxSoulHp(player),
				ClientHeartData.soulHp() + potion.hearts(player) * ClientHeartData.soulHeartHp());
	}

	public static float foodHealth(float health, float predicted) {
		return ClientHeartData.chestHearts() ? health : predicted;
	}

	static float soulAlpha() {
		return soulAlpha;
	}

	public static void onHealthPreview(float health, float predicted, float alpha) {
		firstHp = Mth.ceil(HeartManager.ordinaryHealth(health));
		endHp = Mth.ceil(predicted);
		opacity = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255);
	}

	static void drawPreview(GuiGraphics graphics, HeartLayout layout,
			int redHearts, int soulStart, int silverSlots) {
		if (opacity == 0 || firstHp >= endHp) {
			return;
		}
		int color = (opacity << 24) | 0xFFB3AF;
		for (int slot = firstHp / 2; slot < redHearts && slot * 2 < endHp; slot++) {
			if (slot >= silverSlots && slot < soulStart) {
				continue;
			}
			int x = layout.x(slot);
			int y = layout.y(slot);
			int start = firstHp > slot * 2 ? 5 : 3;
			int end = endHp > slot * 2 + 1 ? 6 : 5;
			graphics.fill(x + start, y + 3, x + end, y + 5, color);
		}
	}

	static boolean restoresSanity(ItemStack stack) {
		return stack.is(ModTags.SWEET_FOODS)
				&& (stack.isEdible() || stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CakeBlock);
	}

	@SubscribeEvent
	public static void onTooltip(ItemTooltipEvent event) {
		ItemStack stack = event.getItemStack();
		if (ModList.get().isLoaded("appleskin") && restoresSanity(stack)) {
			event.getToolTip().add(Component.translatable("tooltip.curseslegacy.sweet_food",
					(int) SanityEvents.SWEET_FOOD_GAIN).withStyle(ChatFormatting.GOLD));
		}
	}
}
