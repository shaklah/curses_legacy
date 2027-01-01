package net.shaklah.curseslegacy.command;

import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.sanity.SanityManager;
import net.shaklah.curseslegacy.util.CursePlayerData;

import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID)
public final class CursesLegacyCommand {
	private CursesLegacyCommand() {
	}

	@SubscribeEvent
	public static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("curseslegacy")
				.then(Commands.literal("sanity")
						.then(Commands.literal("get")
								.executes(context -> get(context, context.getSource().getPlayerOrException()))
								.then(Commands.argument("target", EntityArgument.player())
										.requires(source -> source.hasPermission(2))
										.executes(context -> get(context, EntityArgument.getPlayer(context, "target")))))
						.then(Commands.literal("set")
								.requires(source -> source.hasPermission(2))
								.then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0D, 10000.0D))
										.executes(context -> set(context, context.getSource().getPlayerOrException(),
												DoubleArgumentType.getDouble(context, "value")))
										.then(Commands.argument("target", EntityArgument.player())
												.executes(context -> set(context, EntityArgument.getPlayer(context, "target"),
														DoubleArgumentType.getDouble(context, "value"))))))
						.then(Commands.literal("reset")
								.requires(source -> source.hasPermission(2))
								.executes(context -> reset(context, context.getSource().getPlayerOrException()))
								.then(Commands.argument("target", EntityArgument.player())
										.executes(context -> reset(context, EntityArgument.getPlayer(context, "target"))))))
				.then(Commands.literal("hearts")
						.then(Commands.literal("get")
								.executes(context -> getHearts(context, context.getSource().getPlayerOrException()))
								.then(Commands.argument("target", EntityArgument.player())
										.requires(source -> source.hasPermission(2))
										.executes(context -> getHearts(context, EntityArgument.getPlayer(context, "target")))))
						.then(Commands.literal("set")
								.requires(source -> source.hasPermission(2))
								.then(Commands.argument("soul", IntegerArgumentType.integer(0))
										.then(Commands.argument("cursed", IntegerArgumentType.integer(0))
												.executes(context -> setHearts(context, context.getSource().getPlayerOrException(),
														IntegerArgumentType.getInteger(context, "soul"),
														IntegerArgumentType.getInteger(context, "cursed")))
												.then(Commands.argument("target", EntityArgument.player())
														.executes(context -> setHearts(context, EntityArgument.getPlayer(context, "target"),
																IntegerArgumentType.getInteger(context, "soul"),
																IntegerArgumentType.getInteger(context, "cursed")))))))
						.then(Commands.literal("reset")
								.requires(source -> source.hasPermission(2))
								.executes(context -> resetHearts(context, context.getSource().getPlayerOrException()))
								.then(Commands.argument("target", EntityArgument.player())
										.executes(context -> resetHearts(context, EntityArgument.getPlayer(context, "target")))))));
	}

	private static int get(CommandContext<CommandSourceStack> context, ServerPlayer player) {
		context.getSource().sendSuccess(() -> Component.translatable("commands.curseslegacy.sanity.get",
				player.getDisplayName(), format(CursePlayerData.getSanity(player))), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> context, ServerPlayer player, double value) {
		SanityManager.setSanity(player, (float) value);
		context.getSource().sendSuccess(() -> Component.translatable("commands.curseslegacy.sanity.set",
				player.getDisplayName(), format(CursePlayerData.getSanity(player))), false);
		return 1;
	}

	private static int reset(CommandContext<CommandSourceStack> context, ServerPlayer player) {
		SanityManager.resetSanity(player);
		context.getSource().sendSuccess(() -> Component.translatable("commands.curseslegacy.sanity.reset",
				player.getDisplayName(), format(CursePlayerData.getSanity(player))), false);
		return 1;
	}

	private static int getHearts(CommandContext<CommandSourceStack> context, ServerPlayer player) {
		context.getSource().sendSuccess(() -> Component.translatable("commands.curseslegacy.hearts.get",
				player.getDisplayName(),
				heartCount(HeartManager.getSoulHp(player), HeartManager.soulHeartHp()), heartCount(HeartManager.maxSoulHp(player), HeartManager.soulHeartHp()),
				format(HeartManager.getSoulHp(player)), format(HeartManager.maxSoulHp(player)),
				heartCount(HeartManager.getCursedHp(player), HeartManager.cursedHeartHp()), heartCount(HeartManager.maxCursedHp(player), HeartManager.cursedHeartHp()),
				format(HeartManager.getCursedHp(player)), format(HeartManager.maxCursedHp(player)),
				format(HeartManager.getSilverHp(player)), format(HeartManager.silverMax(player))), false);
		return 1;
	}

	private static int setHearts(CommandContext<CommandSourceStack> context, ServerPlayer player, int soul, int cursed) {
		HeartManager.setHearts(player, soul, cursed);
		context.getSource().sendSuccess(() -> Component.translatable("commands.curseslegacy.hearts.set",
				player.getDisplayName(), heartCount(HeartManager.getSoulHp(player), HeartManager.soulHeartHp()), heartCount(HeartManager.getCursedHp(player), HeartManager.cursedHeartHp())), false);
		return 1;
	}

	private static int resetHearts(CommandContext<CommandSourceStack> context, ServerPlayer player) {
		HeartManager.resetHearts(player);
		context.getSource().sendSuccess(() -> Component.translatable("commands.curseslegacy.hearts.reset",
				player.getDisplayName()), false);
		return 1;
	}

	private static String heartCount(double hp, double unit) {
		double count = hp / unit;
		return count == Math.rint(count) ? Integer.toString((int) count) : String.format(Locale.ROOT, "%.2f", count);
	}

	private static String format(double value) {
		return String.format(Locale.ROOT, "%.1f", value);
	}
}
