package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.systems.RenderSystem;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.item.CursedItem;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.minecraft.world.entity.EquipmentSlot;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SanityHudOverlay implements IGuiOverlay {
	private static final ResourceLocation TEXTURE = new ResourceLocation(CurseslegacyMod.MODID, "textures/gui/sanity_indicator.png");
	private static final int ICON_WIDTH = 20;
	private static final int ICON_HEIGHT = 16;
	private static final int SHEET_WIDTH = 60;
	private static final int SHEET_HEIGHT = 93;
	private static final int ARROW_V = 80;
	private static final int ARROW_TEXTURE_SIZE = 6;
	private static final int METER_WIDTH = 12;
	private static final int IRIS_V = 88;
	private static final int IRIS_SIZE = 5;
	private static final int[] METER_COLORS = { 0xFFE37772, 0xFFEEB765, 0xFF91CE9B, 0xFF8FDAD9, 0xFFFF635C };
	private static final int[] LOOK_X = { -3, 3, 0, 0, -1, 1, -1, 1 };
	private static final int[] LOOK_Y = { 0, 0, -1, 1, -1, -1, 1, 1 };
	private static final int HOTBAR_HALF_WIDTH = 91;
	private static final int BAR_TOP_OFFSET = 39;
	private final RandomSource random = RandomSource.create();
	private long nextLookAt;
	private int lookDirection = -1;

	@SubscribeEvent
	public static void registerOverlay(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "sanity", new SanityHudOverlay());
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!CurseConfig.ENABLE_HUD.get() || minecraft.player == null || minecraft.options.hideGui
				|| minecraft.player.isCreative() || minecraft.player.isSpectator()
				|| !ClientSanityData.hasValue()) {
			return;
		}

		int x = width / 2 + HOTBAR_HALF_WIDTH + 4;
		int y = height - BAR_TOP_OFFSET - 1;
		if (width / 2 - HOTBAR_HALF_WIDTH < ICON_WIDTH) {
			x = (width - ICON_WIDTH) / 2;
			y -= 20;
		}
		x = Mth.clamp(x, 0, Math.max(0, width - ICON_WIDTH));
		y = Mth.clamp(y, 0, Math.max(0, height - ICON_HEIGHT));

		long now = Util.getMillis();
		long clock = now + minecraft.player.getId() * 733L;
		boolean insane = InsanityClientEffects.isZeroSanity();
		float fraction = ClientSanityData.displayedFraction(now);
		float restlessness = CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()
				? Mth.clamp((0.65F - fraction) / 0.65F, 0.0F, 1.0F) : 0.0F;
		updateLook(now, restlessness);
		int frame = blinkFrame(clock, restlessness);
		float insanity = CurseConfig.ENABLE_LOW_SANITY_EFFECTS.get()
				? InsanityClientEffects.intensity() : insane ? 1.0F : 0.0F;
		int state = Math.min(3, (int) (fraction * 4.0F));
		int nextState = Math.min(3, state + 1);
		float blend = Mth.clamp((fraction * 4.0F - state - 0.8F) / 0.2F, 0.0F, 1.0F);
		int accent = FastColor.ARGB32.lerp(blend, METER_COLORS[state], METER_COLORS[nextState]);
		accent = FastColor.ARGB32.lerp(insanity, accent, METER_COLORS[4]);

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		try {
			int lookX = lookDirection < 0 ? 0 : LOOK_X[lookDirection];
			int lookY = lookDirection < 0 ? 0 : LOOK_Y[lookDirection];
			int range = 1 + Math.round(restlessness * 2.0F);
			lookX = Mth.clamp(lookX, -range, range);
			if (insanity < 1.0F) {
				drawEye(graphics, x, y, frame, state, lookX, lookY, 1.0F);
				if (state != nextState && blend > 0.0F) {
					drawEye(graphics, x, y, frame, nextState, lookX, lookY, blend);
				}
			}
			if (insanity > 0.0F) {
				drawEye(graphics, x, y, frame, 4, lookX, lookY, insanity);
			}
			graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
			graphics.fill(x + 4, y + 13, x + 16, y + 15, 0xE623202C);
			int filled = Math.round(fraction * METER_WIDTH);
			if (fraction > 0.0F && filled == 0) {
				filled = 1;
			}
			if (filled > 0) {
				graphics.fill(x + 4, y + 13, x + 4 + filled, y + 14, accent);
			} else if (insanity > 0.0F && restlessness > 0.0F) {
				int alpha = Math.round(insanity * (90.0F + 90.0F * InsanityClientEffects.heartbeatPulse(now)));
				graphics.fill(x + 9, y + 13, x + 11, y + 14, (alpha << 24) | (accent & 0xFFFFFF));
			}

			int trend = ClientSanityData.trend(now);
			int arrowX = x + ICON_WIDTH + 1;
			boolean foodPreview = trend == 0 && ClientSanityData.sanity() < ClientSanityData.maxSanity()
					&& (ClientSanityData.sanity() < SanityManager.HELMET_LIMIT
						|| !(minecraft.player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof CursedItem.Helmet))
					&& ModList.get().isLoaded("appleskin")
					&& (AppleSkinCompat.restoresSanity(minecraft.player.getMainHandItem())
						|| AppleSkinCompat.restoresSanity(minecraft.player.getOffhandItem()));
			int arrowSize = foodPreview ? ARROW_TEXTURE_SIZE : 2 + 2 * Math.abs(trend);
			if ((trend != 0 || foodPreview) && arrowX + arrowSize <= width) {
				int arrowY = y + 7 - arrowSize / 2;
				if (foodPreview) {
					arrowY += Math.round(2.0F * Mth.sin(now % 1200L * Mth.TWO_PI / 1200.0F));
				}
				graphics.setColor(1.0F, 1.0F, 1.0F, foodPreview ? 1.0F : ClientSanityData.trendOpacity(now));
				graphics.blit(TEXTURE, arrowX, arrowY, arrowSize, arrowSize,
						trend < 0 ? ARROW_TEXTURE_SIZE : 0, ARROW_V,
						ARROW_TEXTURE_SIZE, ARROW_TEXTURE_SIZE, SHEET_WIDTH, SHEET_HEIGHT);
			}
		} finally {
			graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
			RenderSystem.disableBlend();
		}

		if (CurseConfig.SHOW_SANITY_NUMBER.get()) {
			String text = Integer.toString(insane ? 0 : Math.max(1, Math.round(ClientSanityData.sanity())));
			int textWidth = minecraft.font.width(text);
			int textX = Mth.clamp(x + (ICON_WIDTH - textWidth) / 2, 0, Math.max(0, width - textWidth));
			int textY = y - minecraft.font.lineHeight - 1;
			if (textY < 0) {
				textY = Mth.clamp(y + ICON_HEIGHT + 1, 0, Math.max(0, height - minecraft.font.lineHeight));
			}
			graphics.drawString(minecraft.font, text, textX, textY, accent & 0xFFFFFF, true);
		}
	}

	private static void drawEye(GuiGraphics graphics, int x, int y, int frame, int state,
			int lookX, int lookY, float alpha) {
		graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(TEXTURE, x, y, frame * ICON_WIDTH, state * ICON_HEIGHT,
				ICON_WIDTH, ICON_HEIGHT, SHEET_WIDTH, SHEET_HEIGHT);
		if (frame == 0) {
			graphics.blit(TEXTURE, x + 7 + lookX, y + 4 + lookY, state * IRIS_SIZE, IRIS_V,
					IRIS_SIZE, IRIS_SIZE, SHEET_WIDTH, SHEET_HEIGHT);
		}
	}

	private void updateLook(long now, float restlessness) {
		if (restlessness <= 0.0F) {
			lookDirection = -1;
			nextLookAt = 0L;
		} else if (now >= nextLookAt) {
			int direction = random.nextInt(LOOK_X.length);
			lookDirection = direction == lookDirection ? (direction + 1) % LOOK_X.length : direction;
			long interval = (long) Mth.lerp(restlessness, 2200.0F, 220.0F);
			nextLookAt = now + interval + random.nextInt((int) interval);
		}
	}

	private static int blinkFrame(long clock, float restlessness) {
		long phase = Math.floorMod(clock, restlessness > 0.85F ? 2400L : 4500L);
		if (phase >= 190L) {
			return 0;
		}
		return phase >= 48L && phase < 117L ? 2 : 1;
	}
}
