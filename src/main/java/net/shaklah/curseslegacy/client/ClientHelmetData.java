package net.shaklah.curseslegacy.client;

import net.minecraft.Util;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

public final class ClientHelmetData {
	private static final long FLASH_DURATION_MS = 750L;
	private static final long PULSE_DURATION_MS = 620L;
	private static final int MAX_ENTRIES = 64;
	private static final Map<Integer, FlashState> FLASHES = new HashMap<>();
	private static final Map<Integer, Long> PULSES = new HashMap<>();

	private ClientHelmetData() {
	}

	public static void acceptFlash(int entityId, float strength) {
		long now = Util.getMillis();
		if (FLASHES.size() > MAX_ENTRIES) {
			FLASHES.values().removeIf(state -> now - state.startedAt >= FLASH_DURATION_MS);
		}
		float current = flash(entityId, now);
		float clamped = Mth.clamp(strength, 0.0F, 1.0F);
		FLASHES.put(entityId, new FlashState(Math.max(current, clamped), now));
	}

	public static void acceptPulse(int entityId) {
		long now = Util.getMillis();
		if (PULSES.size() > MAX_ENTRIES) {
			PULSES.values().removeIf(startedAt -> now - startedAt >= PULSE_DURATION_MS);
		}
		PULSES.put(entityId, now);
	}

	public static float flash(int entityId, long now) {
		FlashState state = FLASHES.get(entityId);
		if (state == null) {
			return 0.0F;
		}
		long elapsed = now - state.startedAt;
		if (elapsed < 0L || elapsed >= FLASH_DURATION_MS) {
			return 0.0F;
		}
		float remaining = 1.0F - elapsed / (float) FLASH_DURATION_MS;
		return state.strength * remaining * remaining;
	}

	static float flashProgress(int entityId, long now) {
		FlashState state = FLASHES.get(entityId);
		if (state == null || now - state.startedAt >= FLASH_DURATION_MS) {
			return -1.0F;
		}
		return (now - state.startedAt) / (float) FLASH_DURATION_MS;
	}

	public static float pulseProgress(int entityId, long now) {
		Long startedAt = PULSES.get(entityId);
		if (startedAt == null) {
			return -1.0F;
		}
		long elapsed = now - startedAt;
		if (elapsed < 0L || elapsed >= PULSE_DURATION_MS) {
			return -1.0F;
		}
		return elapsed / (float) PULSE_DURATION_MS;
	}

	public static void clear() {
		FLASHES.clear();
		PULSES.clear();
	}

	private static final class FlashState {
		private final float strength;
		private final long startedAt;

		private FlashState(float strength, long startedAt) {
			this.strength = strength;
			this.startedAt = startedAt;
		}
	}
}
