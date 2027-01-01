package net.shaklah.curseslegacy.hearts;


import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.shaklah.curseslegacy.init.ModParticles;

import java.util.List;
import java.util.Locale;

public class HeartItem extends Item {
	private final HeartKind kind;

	public HeartItem(HeartKind kind, Properties properties) {
		super(properties);
		if (kind == HeartKind.SILVER) {
			throw new IllegalArgumentException("Silver hearts have no item");
		}
		this.kind = kind;
	}

	public HeartKind kind() {
		return kind;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResultHolder.success(stack);
		}

		int added = HeartManager.addHearts(serverPlayer, kind, 1);
		if (added <= 0) {
			serverPlayer.displayClientMessage(Component.translatable("message.curseslegacy.heart.full",
					Component.translatable(kind.translationKey())), true);
			return InteractionResultHolder.fail(stack);
		}

		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}

		if (level instanceof ServerLevel serverLevel) {
			boolean soul = kind == HeartKind.SOUL;
			serverLevel.playSound(null, player.blockPosition(),
					soul ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.WITHER_HURT,
					SoundSource.PLAYERS, 1.0F, soul ? 1.35F : 0.65F);
			serverLevel.sendParticles(soul ? net.minecraft.core.particles.ParticleTypes.HEART
							: ModParticles.HEART_SHARD.get(),
					player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.35D, 0.4D, 0.35D, 0.02D);
		}

		serverPlayer.displayClientMessage(Component.translatable("message.curseslegacy.heart.added",
				Component.translatable(kind.translationKey())), true);
		return InteractionResultHolder.success(stack);
	}

	public void appendDetails(List<Component> tooltip) {
		boolean soul = kind == HeartKind.SOUL;
		if (soul) {
			tooltip.add(Component.translatable("tooltip.curseslegacy.soul_heart",
					number(HeartManager.soulHeartHp()))
					.withStyle(ChatFormatting.LIGHT_PURPLE));
			tooltip.add(Component.translatable("tooltip.curseslegacy.soul_heart.poison")
					.withStyle(ChatFormatting.DARK_PURPLE));
		} else {
			tooltip.add(Component.translatable("tooltip.curseslegacy.cursed_heart",
					number(HeartManager.cursedHeartHp())).withStyle(ChatFormatting.RED));
			tooltip.add(Component.translatable("tooltip.curseslegacy.cursed_heart.burst",
					number(HeartManager.CURSED_HEART_BURST_DAMAGE),
					number(HeartManager.CURSED_HEART_BURST_RADIUS))
					.withStyle(ChatFormatting.RED));
			tooltip.add(Component.translatable("tooltip.curseslegacy.cursed_heart.warning")
					.withStyle(ChatFormatting.RED));
			tooltip.add(Component.translatable("tooltip.curseslegacy.cursed_heart.poison")
					.withStyle(ChatFormatting.DARK_RED));
		}
		String capKey = soul ? "tooltip.curseslegacy.soul_heart.cap" : "tooltip.curseslegacy.heart.cap";
		double ratio = soul ? HeartManager.SOUL_CAPACITY_RATIO : HeartManager.CURSED_CAPACITY_RATIO;
		tooltip.add(Component.translatable(capKey, (int) (ratio * 100)).withStyle(ChatFormatting.DARK_GRAY));
	}

	private static String number(double value) {
		if (Math.abs(value - Math.rint(value)) < 1.0E-4D) {
			return String.format(Locale.ROOT, "%.0f", value);
		}
		return String.format(Locale.ROOT, "%.1f", value);
	}
}
