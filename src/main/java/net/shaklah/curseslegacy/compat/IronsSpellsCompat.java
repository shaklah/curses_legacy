package net.shaklah.curseslegacy.compat;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.config.CurseConfig;
import net.shaklah.curseslegacy.network.HelmetFlashMessage;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.shaklah.curseslegacy.util.CursePlayerData;

import io.redspace.ironsspellbooks.api.events.ChangeManaEvent;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

public final class IronsSpellsCompat {
	private static final double INSANITY_MANA_BLOCK_SECONDS = 5.0D;
	private static final String SYNC_NETWORK = "io.redspace.ironsspellbooks.network.";
	private static final String SYNC_SETUP = "io.redspace.ironsspellbooks.setup.";
	private static final float MANA_EPSILON = 1.0E-4F;
	private static final float MANA_PER_SANITY = 20.0F;
	private static final float MAX_SPELL_SANITY_LOSS = 5.0F;
	private static final float HELMET_EXHAUSTION_MULTIPLIER = 2.0F;
	private static final float HELMET_FLASH_FULL_MANA = 100.0F;
	private static final float HELMET_FLASH_MIN_STRENGTH = 0.2F;
	// Continuous-cast events arrive 10 ticks apart. Allow a small gap for timing variance.
	private static final long CONTINUOUS_SESSION_GAP_TICKS = 15L;

	private static boolean registered;

	// If reflective sync is unavailable, Iron's periodic mana sync still updates the client.
	private static boolean syncResolved;
	private static Constructor<?> syncPacketConstructor;
	private static Method syncSender;
	private static boolean syncSenderTakesPlayerFirst;

	public IronsSpellsCompat() {
	}

	public static void register() {
		if (registered) {
			return;
		}
		registered = true;
		MinecraftForge.EVENT_BUS.register(new IronsSpellsCompat());
	}

	public static void onInsanityPulse(ServerPlayer player, double percent) {
		if (player == null) {
			return;
		}
		MagicData magic = MagicData.getPlayerMagicData(player);
		if (magic != null && percent > 0.0D) {
			if (SanityManager.helmetActive(player)) {
				percent *= HELMET_EXHAUSTION_MULTIPLIER;
			}
			float mana = magic.getMana();
			if (mana > MANA_EPSILON) {
				float amount = (float) Math.max(1.0D, mana * percent);
				amount = Math.min(amount, mana);
				magic.setMana(Math.max(0.0F, mana - amount));
				CurseslegacyMod.LOGGER.debug("Insanity pulse drained Iron's Spells mana {} -> {}", mana, magic.getMana());
				requestManaSync(player, magic);
			}
		}

		double blockSeconds = INSANITY_MANA_BLOCK_SECONDS;
		if (blockSeconds > 0.0D) {
			long duration = Math.max(1L, Math.round(blockSeconds * 20.0D));
			long now = player.serverLevel().getGameTime();
			long until = now + duration;
			CursePlayerData.data(player).putLong(CursePlayerData.INSANITY_MANA_BLOCK_UNTIL, until);
			CurseslegacyMod.LOGGER.debug("Insanity blocked Iron's Spells mana regeneration from tick {} to {}", now, until);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onChangeMana(ChangeManaEvent event) {
		if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || !SanityManager.affected(player)) {
			return;
		}
		// ChangeManaEvent covers both gains and spending. Only gains should be blocked.
		if (event.getNewMana() <= event.getOldMana() + MANA_EPSILON) {
			return;
		}
		CompoundTag data = CursePlayerData.data(player);
		if (!data.contains(CursePlayerData.INSANITY_MANA_BLOCK_UNTIL)) {
			return;
		}
		long until = data.getLong(CursePlayerData.INSANITY_MANA_BLOCK_UNTIL);
		if (player.serverLevel().getGameTime() < until) {
			event.setCanceled(true);
			CurseslegacyMod.LOGGER.debug("Insanity suppressed Iron's Spells mana gain {} -> {} until tick {}",
					event.getOldMana(), event.getNewMana(), until);
		} else {
			data.remove(CursePlayerData.INSANITY_MANA_BLOCK_UNTIL);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onSpellCast(SpellOnCastEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !SanityManager.affected(player)) {
			return;
		}
		double multiplier = CurseConfig.SPELL_CAST_SANITY_COST.get();
		if (event.getManaCost() <= 0) {
			return;
		}
		CastSource source = event.getCastSource();
		if (source == null || !source.consumesMana()) {
			return;
		}
		String spellId = event.getSpellId();
		if (spellId == null) {
			return;
		}
		AbstractSpell spell = SpellRegistry.getSpell(spellId);
		MagicData magic = MagicData.getPlayerMagicData(player);
		if (spell == null || magic == null || magic.getPlayerRecasts().hasRecastForSpell(spellId)) {
			return;
		}
		float mana = Math.min(magic.getMana(), event.getManaCost());
		if (mana <= MANA_EPSILON) {
			return;
		}
		if (SanityManager.helmetActive(player)) {
			float strength = Mth.clamp(mana / HELMET_FLASH_FULL_MANA, HELMET_FLASH_MIN_STRENGTH, 1.0F);
			CurseslegacyMod.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
					new HelmetFlashMessage(player.getId(), strength));
		}
		if (multiplier <= 0.0D) {
			return;
		}

		CompoundTag data = CursePlayerData.data(player);
		boolean charge = true;
		if (spell.getCastType() == CastType.CONTINUOUS) {
			int remaining = magic.getCastDurationRemaining();
			long now = player.serverLevel().getGameTime();
			boolean sessionActive = data.contains(CursePlayerData.CONTINUOUS_CAST_SPELL)
					&& spellId.equals(data.getString(CursePlayerData.CONTINUOUS_CAST_SPELL))
					&& now - data.getLong(CursePlayerData.CONTINUOUS_CAST_TICK) <= CONTINUOUS_SESSION_GAP_TICKS;
			int lastRemaining = data.getInt(CursePlayerData.CONTINUOUS_CAST_REMAINING);

			if (remaining <= 0) {
				// The closing event is part of the channel that already paid the sanity cost.
				charge = !sessionActive;
				clearContinuousSession(data);
			} else if (sessionActive && remaining < lastRemaining) {
				// A decreasing duration identifies an ongoing channel.
				charge = false;
				data.putLong(CursePlayerData.CONTINUOUS_CAST_TICK, now);
				data.putInt(CursePlayerData.CONTINUOUS_CAST_REMAINING, remaining);
			} else {
				data.putString(CursePlayerData.CONTINUOUS_CAST_SPELL, spellId);
				data.putLong(CursePlayerData.CONTINUOUS_CAST_TICK, now);
				data.putInt(CursePlayerData.CONTINUOUS_CAST_REMAINING, remaining);
			}
		}

		if (charge) {
			float cost = Math.min(MAX_SPELL_SANITY_LOSS, (float) (mana / MANA_PER_SANITY * multiplier));
			if (SanityManager.helmetActive(player)) {
				cost *= HELMET_EXHAUSTION_MULTIPLIER;
			}
			float before = CursePlayerData.getSanity(player);
			SanityManager.addSanity(player, -cost);
			CurseslegacyMod.LOGGER.debug("Spell cast {} ({}) cost {} sanity: {} -> {}", spellId, source,
					String.format("%.2f", cost), before, CursePlayerData.getSanity(player));
		}
	}

	private static void clearContinuousSession(CompoundTag data) {
		data.remove(CursePlayerData.CONTINUOUS_CAST_SPELL);
		data.remove(CursePlayerData.CONTINUOUS_CAST_TICK);
		data.remove(CursePlayerData.CONTINUOUS_CAST_REMAINING);
	}

	private static void requestManaSync(ServerPlayer player, MagicData magic) {
		resolveSync();
		if (syncPacketConstructor == null || syncSender == null) {
			return;
		}
		try {
			Object packet = syncPacketConstructor.newInstance(magic);
			if (syncSenderTakesPlayerFirst) {
				syncSender.invoke(null, player, packet);
			} else {
				syncSender.invoke(null, packet, player);
			}
		} catch (Throwable failure) {
			syncPacketConstructor = null;
			syncSender = null;
			CurseslegacyMod.LOGGER.debug("Iron's Spells mana sync packet could not be sent; using periodic sync instead", failure);
		}
	}

	// The mana packet and sender changed between Iron's 3.4.x and 3.16.x.
	private static void resolveSync() {
		if (syncResolved) {
			return;
		}
		syncResolved = true;

		try {
			Class<?> packet = Class.forName(SYNC_NETWORK + "ClientboundSyncMana");
			Constructor<?> constructor = packet.getConstructor(MagicData.class);
			Class<?> messages = Class.forName(SYNC_SETUP + "Messages");
			Method sender = messages.getMethod("sendToPlayer", Object.class, ServerPlayer.class);
			syncPacketConstructor = constructor;
			syncSender = sender;
			syncSenderTakesPlayerFirst = false;
			CurseslegacyMod.LOGGER.debug("Iron's Spells mana sync: ClientboundSyncMana");
			return;
		} catch (Throwable ignored) {
		}

		try {
			Class<?> packet = Class.forName(SYNC_NETWORK + "SyncManaPacket");
			Constructor<?> constructor = packet.getConstructor(MagicData.class);
			Class<?> distributor = Class.forName(SYNC_SETUP + "PacketDistributor");
			Method sender = distributor.getMethod("sendToPlayer", ServerPlayer.class, Object.class);
			syncPacketConstructor = constructor;
			syncSender = sender;
			syncSenderTakesPlayerFirst = true;
			CurseslegacyMod.LOGGER.debug("Iron's Spells mana sync: SyncManaPacket");
		} catch (Throwable ignored) {
			syncPacketConstructor = null;
			syncSender = null;
		}
	}
}
