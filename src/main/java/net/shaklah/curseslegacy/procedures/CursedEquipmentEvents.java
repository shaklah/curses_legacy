package net.shaklah.curseslegacy.procedures;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.shaklah.curseslegacy.item.CursedEquipment;
import net.shaklah.curseslegacy.item.CursedItem;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.shaklah.curseslegacy.item.CursedShieldItem;
import net.shaklah.curseslegacy.util.CursePlayerData;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID)
public final class CursedEquipmentEvents {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
			EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Map<ServerPlayer, Map<EquipmentSlot, Applied>> ACTIVE = new WeakHashMap<>();
	private static final Set<ServerPlayer> CHECK_CURIOS = Collections.newSetFromMap(new WeakHashMap<>());

	private record Applied(CursedEquipment item, Multimap<Attribute, AttributeModifier> modifiers) {}

	private CursedEquipmentEvents() {}

	public static boolean blocksDrop(AbstractContainerMenu menu, int slot, ClickType click, Player player) {
		if (player.isCreative()) {
			return false;
		}
		if (click == ClickType.PICKUP && slot == -999) {
			return menu.getCarried().getItem() instanceof CursedEquipment;
		}
		return click == ClickType.THROW && slot >= 0 && slot < menu.slots.size()
				&& menu.getSlot(slot).getItem().getItem() instanceof CursedEquipment;
	}

	@SubscribeEvent
	public static void onJump(LivingEvent.LivingJumpEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && WingFlight.canUse(player)
				&& WingFlight.hasSpace(player, player.isShiftKeyDown() || ArmorPenaltyProcedure.sprintHeld(player))) {
			WingFlight.jump(player, false, ArmorPenaltyProcedure.sprintHeld(player));
		}
	}

	@SubscribeEvent
	public static void onTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
			return;
		}
		if (player.onGround()) {
			var chest = CurseslegacyModItems.CURSED_CHESTPLATE.get();
			if (player.getCooldowns().isOnCooldown(chest)) player.getCooldowns().removeCooldown(chest);
		}
		boolean wearing = false;
		for (EquipmentSlot slot : SLOTS) {
			if (player.getItemBySlot(slot).getItem() instanceof CursedEquipment) {
				wearing = true;
				break;
			}
		}
		boolean checkCurios = CHECK_CURIOS.remove(player);
		if (!checkCurios && !wearing && !ACTIVE.containsKey(player)
				&& !CursedSwordCombo.pending(player)
				&& !(player.getUseItem().getItem() instanceof CursedShieldItem)) {
			return;
		}
		boolean hasRing = CursedEquipment.wearsRing(player);
		boolean enabled = player.isAlive() && !player.isSpectator() && hasRing;
		if (player.isAlive() && !hasRing) {
			unequipArmor(player);
			if (checkCurios) {
				unequipCurios(player);
			}
		}
		if (!enabled && player.getUseItem().getItem() instanceof CursedShieldItem) {
			player.stopUsingItem();
		}
		refreshModifiers(player, enabled);
		if (enabled && player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof CursedItem.Helmet) {
			SanityManager.enforceHelmetLimit(player);
		}
		ArmorPenaltyProcedure.execute(player, enabled);
		CursedSwordCombo.tick(player, enabled);
	}

	@SubscribeEvent
	public static void onCurioChange(CurioChangeEvent event) {
		if (event.getEntity() instanceof ServerPlayer player
				&& (CursedEquipment.RING.equals(ForgeRegistries.ITEMS.getKey(event.getFrom().getItem()))
						|| event.getTo().getItem() instanceof CursedEquipment)) {
			// Curios is still iterating its slots when it fires this event.
			CHECK_CURIOS.add(player);
		}
	}

	private static void unequipArmor(ServerPlayer player) {
		for (EquipmentSlot slot : SLOTS) {
			if (slot.getType() != EquipmentSlot.Type.ARMOR) {
				continue;
			}
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.getItem() instanceof CursedEquipment) {
				player.setItemSlot(slot, ItemStack.EMPTY);
				player.getInventory().placeItemBackInInventory(stack);
			}
		}
	}

	private static void unequipCurios(ServerPlayer player) {
		CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
			for (var handler : inventory.getCurios().values()) {
				unequipCurios(player, handler.getStacks());
				unequipCurios(player, handler.getCosmeticStacks());
			}
		});
	}

	private static void unequipCurios(ServerPlayer player, IDynamicStackHandler slots) {
		for (int index = 0; index < slots.getSlots(); index++) {
			ItemStack stack = slots.getStackInSlot(index);
			if (stack.getItem() instanceof CursedEquipment) {
				slots.setStackInSlot(index, ItemStack.EMPTY);
				player.getInventory().placeItemBackInInventory(stack);
			}
		}
	}

	private static void refreshModifiers(ServerPlayer player, boolean enabled) {
		Map<EquipmentSlot, Applied> slots = ACTIVE.get(player);
		if (slots == null && !enabled) {
			return;
		}
		if (slots == null) {
			slots = new EnumMap<>(EquipmentSlot.class);
		}
		for (EquipmentSlot slot : SLOTS) {
			Applied previous = slots.get(slot);
			CursedEquipment item = enabled && player.getItemBySlot(slot).getItem() instanceof CursedEquipment gear
					? gear : null;
			if (previous != null && previous.item() == item) {
				continue;
			}
			if (previous != null) {
				player.getAttributes().removeAttributeModifiers(previous.modifiers());
				slots.remove(slot);
			}
			if (item != null) {
				var modifiers = modifiersFor(item, slot);
				player.getAttributes().addTransientAttributeModifiers(modifiers);
				slots.put(slot, new Applied(item, modifiers));
			}
		}
		if (slots.isEmpty()) {
			ACTIVE.remove(player);
		} else {
			ACTIVE.put(player, slots);
		}
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	// Vanilla equipment changes remove modifiers by UUID, even when a different item supplies them.
	private static Multimap<Attribute, AttributeModifier> modifiersFor(CursedEquipment item, EquipmentSlot slot) {
		var result = ImmutableMultimap.<Attribute, AttributeModifier>builder();
		item.activeModifiers(slot).forEach((attribute, modifier) -> {
			String key = "curseslegacy:" + slot.getName() + ":" + modifier.getId();
			UUID id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
			result.put(attribute, new AttributeModifier(id, modifier.getName(), modifier.getAmount(), modifier.getOperation()));
		});
		return result.build();
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		reset(event.getEntity());
		CursePlayerData.clearLegacySwordCombo(event.getEntity());
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			ArmorPenaltyProcedure.setSprintHeld(player, false);
			CursedSwordCombo.clear(player);
		}
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		reset(event.getEntity());
	}

	@SubscribeEvent
	public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
		reset(event.getEntity());
	}

	private static void reset(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			CHECK_CURIOS.add(serverPlayer);
			CursedSwordCombo.clear(serverPlayer);
		}
		ArmorPenaltyProcedure.execute(player, false);
	}
}
