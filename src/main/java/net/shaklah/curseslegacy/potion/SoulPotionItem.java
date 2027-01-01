package net.shaklah.curseslegacy.potion;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.shaklah.curseslegacy.hearts.HeartKind;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.init.CurseslegacyModItems;
import net.shaklah.curseslegacy.sanity.SanityManager;

public final class SoulPotionItem extends Item {
	private final int hearts;

	public SoulPotionItem(int hearts) {
		super(new Properties().stacksTo(1).rarity(Rarity.RARE));
		this.hearts = hearts;
	}

	public int hearts(Player player) {
		return player != null && SanityManager.helmetActive(player) ? hearts * 2 : hearts;
	}

	public static void registerBrewing(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> BrewingRecipeRegistry.addRecipe(new IBrewingRecipe() {
			@Override
			public boolean isInput(ItemStack input) {
				return input.is(CurseslegacyModItems.SOUL_POTION.get())
						|| input.is(Items.POTION) && PotionUtils.getPotion(input) == Potions.STRONG_HEALING;
			}

			@Override
			public boolean isIngredient(ItemStack ingredient) {
				return ingredient.is(Items.SOUL_SAND) || ingredient.is(Items.GLOWSTONE_DUST);
			}

			@Override
			public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
				if (ingredient.is(Items.SOUL_SAND) && input.is(Items.POTION) && isInput(input)) {
					return new ItemStack(CurseslegacyModItems.SOUL_POTION.get());
				}
				if (ingredient.is(Items.GLOWSTONE_DUST) && input.is(CurseslegacyModItems.SOUL_POTION.get())) {
					return new ItemStack(CurseslegacyModItems.STRONG_SOUL_POTION.get());
				}
				return ItemStack.EMPTY;
			}
		}));
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.DRINK;
	}

	@Override
	public int getUseDuration(ItemStack stack) {
		return 32;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer server && HeartManager.getSoulHp(server) >= HeartManager.maxSoulHp(server)) {
			showFull(server);
			return InteractionResultHolder.fail(player.getItemInHand(hand));
		}
		return ItemUtils.startUsingInstantly(level, player, hand);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) return stack;
		if (HeartManager.addHearts(player, HeartKind.SOUL, hearts(player)) == 0) {
			showFull(player);
			return stack;
		}
		CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
		player.awardStat(Stats.ITEM_USED.get(this));
		return player.getAbilities().instabuild ? stack : new ItemStack(Items.GLASS_BOTTLE);
	}

	private static void showFull(ServerPlayer player) {
		player.displayClientMessage(Component.translatable("message.curseslegacy.heart.full",
				Component.translatable(HeartKind.SOUL.translationKey())), true);
	}
}
