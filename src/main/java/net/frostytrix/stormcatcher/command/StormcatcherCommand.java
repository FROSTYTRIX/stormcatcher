package net.frostytrix.stormcatcher.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import java.util.Arrays;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.frostytrix.stormcatcher.weather.Wind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /stormcatcher storm} reports the current storm tier; {@code /stormcatcher storm <tier>} starts a storm of that
 * tier ({@code none} clears the sky). {@code /stormcatcher marks <player> [count]} reads or sets a player's Lichtenberg
 * Marks. {@code /stormcatcher wind} reports the wind; {@code /stormcatcher wind <from> <strength>} sets it, blowing from
 * a compass bearing in degrees (0 north, 90 east) at a strength in percent. Requires permission level 2.
 */
public final class StormcatcherCommand {
    private static final int STORM_DURATION = 6000;
    private static final DynamicCommandExceptionType UNKNOWN_TIER =
            new DynamicCommandExceptionType(name -> Component.translatable("commands.stormcatcher.storm.unknown", name));

    private StormcatcherCommand() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("stormcatcher")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("storm")
                        .executes(StormcatcherCommand::query)
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(StormTier.values()).map(StormTier::getSerializedName), builder))
                                .executes(StormcatcherCommand::set)))
                .then(Commands.literal("wind")
                        .executes(StormcatcherCommand::queryWind)
                        .then(Commands.argument("from", FloatArgumentType.floatArg(0.0F, 360.0F))
                                .then(Commands.argument("strength", IntegerArgumentType.integer(0, 100))
                                        .executes(StormcatcherCommand::setWind))))
                .then(Commands.literal("marks")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(StormcatcherCommand::queryMarks)
                                .then(Commands.argument("count", IntegerArgumentType.integer(0, LichtenbergMarks.MAX_MARKS))
                                        .executes(StormcatcherCommand::setMarks)))));
    }

    private static int queryWind(CommandContext<CommandSourceStack> context) {
        Wind.State wind = Wind.current(context.getSource().getServer().overworld());
        int percent = Math.round(wind.strength() * 100.0F);
        context.getSource().sendSuccess(() -> Component.translatable("commands.stormcatcher.wind.query", wind.directionName(), percent,
                Math.round(wind.angle())), false);
        return percent;
    }

    private static int setWind(CommandContext<CommandSourceStack> context) {
        float from = FloatArgumentType.getFloat(context, "from");
        int percent = IntegerArgumentType.getInteger(context, "strength");
        ServerLevel overworld = context.getSource().getServer().overworld();
        Wind.get(context.getSource().getServer()).set(overworld, from, percent / 100.0F);
        Wind.State wind = Wind.current(overworld);
        context.getSource().sendSuccess(() -> Component.translatable("commands.stormcatcher.wind.set", wind.directionName(), percent), true);
        return percent;
    }

    private static int queryMarks(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        int marks = LichtenbergMarks.count(player);
        context.getSource().sendSuccess(() -> Component.translatable("commands.stormcatcher.marks.query", player.getDisplayName(), marks), false);
        return marks;
    }

    private static int setMarks(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        int marks = IntegerArgumentType.getInteger(context, "count");
        LichtenbergMarks.set(player, marks);
        context.getSource().sendSuccess(() -> Component.translatable("commands.stormcatcher.marks.set", player.getDisplayName(), marks), true);
        return marks;
    }

    private static int query(CommandContext<CommandSourceStack> context) {
        StormTier tier = StormFront.get(context.getSource().getServer()).getTier();
        context.getSource().sendSuccess(() -> Component.translatable("commands.stormcatcher.storm.query", tier.displayName()), false);
        return tier.ordinal();
    }

    private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "tier");
        StormTier tier = StormTier.byName(name).orElseThrow(() -> UNKNOWN_TIER.create(name));
        ServerLevel overworld = context.getSource().getServer().overworld();
        if (tier == StormTier.NONE) {
            overworld.setWeatherParameters(STORM_DURATION, 0, false, false);
        } else {
            overworld.setWeatherParameters(0, STORM_DURATION, true, true);
        }
        StormFront.get(context.getSource().getServer()).setTier(tier);
        context.getSource().sendSuccess(() -> Component.translatable("commands.stormcatcher.storm.set", tier.displayName()), true);
        return tier.ordinal();
    }
}
