package net.shaklah.curseslegacy.client;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.shaklah.curseslegacy.procedures.WingFlight;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HeartHudOverlay implements IGuiOverlay {
	private static final ResourceLocation AIR_JUMP = texture("air_jump");
	private static final ResourceLocation SILVER = texture("silver");
	private static final ResourceLocation SOUL = texture("soul");
	private static final ResourceLocation CURSED = texture("cursed");
	private static final ResourceLocation FLASH = texture("flash");

	private static final int HEART = 9;
	private static final int FILL_STEPS = 8;
	private static final int SHEET_WIDTH = (FILL_STEPS + 1) * HEART;
	private static final int FLASH_SHEET_WIDTH = 36;
	private static final float EPSILON = 1.0E-4F;

	public static float displayedHealth(float health) {
		return HeartManager.ordinaryHealth(health);
	}

	public static int previousHealth(int previous, Player player) {
		float health = displayedHealth(player.getHealth());
		if (ClientHeartData.chestHearts()) return Mth.ceil(health);
		return health == 0.0F ? 0 : previous;
	}

	@SubscribeEvent
	public static void registerOverlay(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "hearts", new HeartHudOverlay());
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.options.hideGui
				|| !gui.shouldDrawSurvivalElements() || !ClientHeartData.hasValue()) {
			return;
		}

		HeartLayout layout = HeartLayout.CURRENT;
		if (!layout.ready()) {
			return;
		}
		if (WingFlight.canUse(minecraft.player)) {
			drawAirJump(graphics, minecraft.player, layout.x(0) - 13, layout.y(0), partialTick);
		}
		int redHearts = layout.redHearts();
		int cursedStart = layout.vanillaSlots();
		int rows = Mth.ceil(cursedStart / 10.0F);
		long now = Util.getMillis();

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		int cursedVisible;
		try {
			float cursedHp = ClientHeartData.cursedHp();
			float cursedUnit = ClientHeartData.cursedHeartHp();
			float cursedEffect = ClientHeartData.effect(ClientHeartData.LAYER_CURSED, now);
			float cursedBefore = cursedEffect > 0.0F ? ClientHeartData.previousHp(ClientHeartData.LAYER_CURSED) : cursedHp;
			boolean chest = ClientHeartData.chestHearts();
			int base = chest ? redHearts - layout.occupied() : 0;
			boolean mixed = chest && layout.halfHeart();
			float offset = base * cursedUnit + (mixed ? 1F : 0F);
			cursedVisible = hearts(Math.max(cursedHp, cursedBefore) - offset, cursedUnit);
			layout.extend(cursedVisible, gui.getGuiTicks());
			int baseVisible = Math.min(base, hearts(Math.max(cursedHp, cursedBefore), cursedUnit));
			if (baseVisible > 0) {
				drawLayer(graphics, CURSED, ClientHeartData.LAYER_CURSED, layout, layout.occupied(),
						baseVisible, cursedHp, cursedBefore, cursedUnit, cursedEffect);
			}
			if (mixed && cursedHp > base * cursedUnit) {
				int slot = layout.occupied() - 1;
				graphics.setColor(1F, 1F, 1F, 1F);
				graphics.blit(CURSED, layout.x(slot) + 5, layout.y(slot), FILL_STEPS * HEART + 5, 0,
						4, HEART, SHEET_WIDTH, HEART);
			}
			drawLayer(graphics, CURSED, ClientHeartData.LAYER_CURSED, layout, cursedStart,
					cursedVisible, cursedHp - offset, cursedBefore - offset, cursedUnit, cursedEffect);

			float soulHp = ClientHeartData.soulHp();
			float soulUnit = ClientHeartData.soulHeartHp();
			float soulEffect = ClientHeartData.effect(ClientHeartData.LAYER_SOUL, now);
			float soulBefore = soulEffect > 0.0F ? ClientHeartData.previousHp(ClientHeartData.LAYER_SOUL) : soulHp;
			float predictedSoul = AppleSkinCompat.soulPreview(minecraft.player, now);
			if (predictedSoul > soulHp && soulBefore > soulHp) {
				soulBefore = soulHp;
				soulEffect = 0F;
			}
			int soulVisible = Math.min(redHearts, hearts(Math.max(predictedSoul, Math.max(soulHp, soulBefore)), soulUnit));
			int occupied = chest ? layout.occupied() + Math.min(base, hearts(cursedHp, cursedUnit)) : redHearts;
			int soulStart = Math.max(0, occupied - soulVisible);
			if (chest && soulVisible > occupied) {
				for (int slot = occupied; slot < soulVisible; slot++) {
					drawFrame(graphics, CURSED, layout.x(slot), layout.y(slot), 0F, 0.65F);
				}
			}
			if (predictedSoul > soulHp) {
				for (int i = 0; i < soulVisible; i++) {
					float predicted = fill(i, predictedSoul, soulUnit);
					if (predicted <= fill(i, soulHp, soulUnit)) continue;
					int slot = soulStart + soulVisible - 1 - i;
					drawFrame(graphics, SOUL, layout.x(slot), layout.y(slot), predicted, AppleSkinCompat.soulAlpha());
				}
			}

			int silverSlots = Math.min(redHearts, hearts(ClientHeartData.silverMax(), 2.0F));
			drawLayer(graphics, SOUL, ClientHeartData.LAYER_SOUL, layout, soulStart,
					soulVisible, soulHp, soulBefore, soulUnit, soulEffect);

			float silver = ClientHeartData.silver();
			float silverEffect = ClientHeartData.effect(ClientHeartData.LAYER_SILVER, now);
			float silverBefore = silverEffect > 0.0F ? ClientHeartData.previousHp(ClientHeartData.LAYER_SILVER) : silver;
			drawLayer(graphics, SILVER, ClientHeartData.LAYER_SILVER, layout, 0, silverSlots,
					silver, silverBefore, 2.0F, silverEffect);

			if (!chest) AppleSkinCompat.drawPreview(graphics, layout, redHearts, soulStart, silverSlots);

			if (ClientHeartData.recoilDebt() > 0.0F && soulHp > 0.0F) {
				drawRecoilDebt(graphics, layout, soulStart + soulVisible - 1);
			}
		} finally {
			graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
			RenderSystem.disableBlend();
		}

		int totalRows = Math.max(rows, Mth.ceil((cursedStart + cursedVisible) / 10.0F));
		if (totalRows > rows) {
			gui.leftHeight += (totalRows - rows) * layout.rowHeight();
		}

	}

	private static void drawAirJump(GuiGraphics graphics, Player player, int x, int y, float partialTick) {
		float cooldown = player.getCooldowns().getCooldownPercent(CurseslegacyModItems.CURSED_CHESTPLATE.get(), partialTick);
		if (cooldown == 0F) {
			int u = CursedJumpEvents.airJumpBlocked() ? 22 : 11;
			graphics.blit(AIR_JUMP, x, y, u, 0, 11, 9, 33, 9);
			return;
		}
		graphics.blit(AIR_JUMP, x, y, 0, 0, 11, 9, 33, 9);
		int empty = Mth.ceil(cooldown * 8F);
		graphics.blit(AIR_JUMP, x, y + empty, 11, empty, 11, 9 - empty, 33, 9);
	}

	private static void drawRecoilDebt(GuiGraphics graphics, HeartLayout layout, int slot) {
		int x = layout.x(slot) + HEART + 1;
		int y = layout.y(slot);
		int height = HeartManager.DEBT_PER_SOUL_HP;
		int filled = Mth.clamp(Mth.ceil(ClientHeartData.recoilDebt()), 1, height);
		graphics.fill(x, y, x + 3, y + height + 1, 0xFF1C1E20);
		graphics.fill(x + 1, y + height - filled, x + 2, y + height, 0xFFFF5166);
	}

	private static void drawLayer(GuiGraphics graphics, ResourceLocation texture, int layer, HeartLayout layout,
			int startSlot, int count, float hp, float previousHp, float heartHp, float effect) {
		for (int i = 0; i < count; i++) {
			int slot = startSlot + i;
			int layerSlot = layer == ClientHeartData.LAYER_SOUL ? count - 1 - i : i;
			float fill = fill(layerSlot, hp, heartHp);
			float before = fill(layerSlot, previousHp, heartHp);
			int x = layout.x(slot);
			int y = layout.y(slot);

			if (fill > 0.0F || layer == ClientHeartData.LAYER_SILVER) {
				drawFrame(graphics, texture, x, y, fill, fill > 0.0F ? 1.0F : 0.47F);
			}
			if (before > fill + EPSILON) {
				if (fill <= 0.0F) {
					drawFrame(graphics, texture, x, y - (effect < 0.55F ? 1 : 0), before, effect * 0.64F);
				}
				drawEffect(graphics, FLASH_SHEET_WIDTH - HEART, x, y, effect * 0.75F);
			} else if (fill > before + EPSILON) {
				drawEffect(graphics, layer * HEART, x, y, effect * 0.82F);
			}
		}
	}

	private static void drawFrame(GuiGraphics graphics, ResourceLocation texture, int x, int y, float fill, float alpha) {
		int step = 0;
		if (fill >= 1.0F - EPSILON) {
			step = FILL_STEPS;
		} else if (fill > 0.0F) {
			step = Mth.clamp(Math.round(fill * FILL_STEPS), 1, FILL_STEPS - 1);
		}
		graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(texture, x, y, step * HEART, 0, HEART, HEART, SHEET_WIDTH, HEART);
	}

	private static void drawEffect(GuiGraphics graphics, int frame, int x, int y, float alpha) {
		graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(FLASH, x, y, frame, 0, HEART, HEART, FLASH_SHEET_WIDTH, HEART);
	}

	private static int hearts(float hp, float heartHp) {
		if (hp <= 0.0F || heartHp <= EPSILON) {
			return 0;
		}
		return Mth.ceil(hp / heartHp);
	}

	private static float fill(int index, float hp, float heartHp) {
		if (heartHp <= EPSILON) {
			return 0.0F;
		}
		return Mth.clamp((hp - index * heartHp) / heartHp, 0.0F, 1.0F);
	}

	private static ResourceLocation texture(String name) {
		return new ResourceLocation(CurseslegacyMod.MODID, "textures/gui/hearts/" + name + ".png");
	}
}
