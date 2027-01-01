package net.shaklah.curseslegacy.client;

import java.util.Arrays;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class HeartLayout {
	static final HeartLayout CURRENT = new HeartLayout();

	private final RandomSource random = RandomSource.create();
	private int[] slotY = new int[10];
	private int left;
	private int top;
	private int rowHeight;
	private int redHearts;
	private int health;
	private int vanillaSlots;
	private int remaining;
	private int regeneration;
	private boolean shaking;

	private HeartLayout() {}

	@SubscribeEvent
	public static void onRenderStart(RenderGuiEvent.Pre event) {
		CURRENT.vanillaSlots = 0;
	}

	public static void begin(int left, int top, int rowHeight, int regeneration,
			float maxHealth, int health, int absorption) {
		HeartLayout layout = CURRENT;
		layout.left = left;
		layout.top = top;
		layout.rowHeight = rowHeight;
		layout.health = health;
		layout.redHearts = Mth.ceil(maxHealth / 2.0F);
		layout.vanillaSlots = layout.redHearts + Mth.ceil(absorption / 2.0F);
		layout.remaining = layout.vanillaSlots;
		layout.regeneration = regeneration;
		layout.shaking = health + absorption <= 4;
		layout.ensureCapacity(layout.vanillaSlots);
	}

	public static boolean drawContainer() {
		int slot = CURRENT.remaining - 1;
		return !ClientHeartData.chestHearts() || slot >= CURRENT.redHearts || slot < CURRENT.occupied();
	}

	int occupied() {
		return Mth.ceil(health / 2F);
	}

	boolean halfHeart() {
		return (health & 1) != 0;
	}

	public static void recordY(int y) {
		if (CURRENT.remaining > 0) {
			CURRENT.slotY[--CURRENT.remaining] = y;
		}
	}

	private void ensureCapacity(int slots) {
		if (slots > slotY.length) {
			slotY = Arrays.copyOf(slotY, slots);
		}
	}

	boolean ready() {
		return vanillaSlots > 0 && remaining == 0;
	}

	int redHearts() {
		return redHearts;
	}

	int vanillaSlots() {
		return vanillaSlots;
	}

	int rowHeight() {
		return rowHeight;
	}

	void extend(int count, int tick) {
		if (count <= 0) {
			return;
		}
		int end = vanillaSlots + count;
		ensureCapacity(end);
		if (shaking) {
			random.setSeed(tick * 312871);
		}
		for (int slot = end - 1; slot >= vanillaSlots; slot--) {
			int y = top - slot / 10 * rowHeight;
			if (shaking) {
				y += random.nextInt(2);
			}
			slotY[slot] = slot == regeneration ? y - 2 : y;
		}
	}

	int x(int slot) {
		return left + slot % 10 * 8;
	}

	int y(int slot) {
		return slotY[slot];
	}
}
