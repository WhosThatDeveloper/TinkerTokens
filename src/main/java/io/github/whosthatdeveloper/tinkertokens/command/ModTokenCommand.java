package io.github.whosthatdeveloper.tinkertokens.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.whosthatdeveloper.tinkertokens.TinkerTokens;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import io.github.whosthatdeveloper.tinkertokens.platform.Platform;
import io.github.whosthatdeveloper.tinkertokens.platform.Platforms;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** {@code /modtoken give <players> <type> [amount]} and {@code /modtoken list}, and
 * {@code /modtoken inspect <player> <slot>}. Operators only (permission level 2). */
public final class ModTokenCommand {

    private ModTokenCommand() {
    }

    /** The short names the command takes: {@code shiny}, {@code nature}, {@code perfect_iv} and so on. */
    private static List<String> names() {
        return Arrays.stream(TokenType.values()).map(type -> type.name().toLowerCase(Locale.ROOT)).toList();
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("modtoken")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("give")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                                        .executes(context -> give(context, 1))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 2304))
                                                .executes(context -> give(context, IntegerArgumentType.getInteger(context, "amount")))))))
                .then(Commands.literal("inspect")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("slot", IntegerArgumentType.integer(1, 6))
                                        .executes(ModTokenCommand::inspect))))
                .then(Commands.literal("list")
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.translatable("tinkertokens.command.list", String.join(", ", names())), false);
                            return TokenType.values().length;
                        })));
    }

    private static int give(CommandContext<CommandSourceStack> context, int amount) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        String name = StringArgumentType.getString(context, "type");
        TokenType type = TokenType.byId(name);
        if (type == null) {
            context.getSource().sendFailure(Component.translatable("tinkertokens.command.unknown_type", name, String.join(", ", names())));
            return 0;
        }
        for (ServerPlayer player : players) {
            int left = amount;
            while (left > 0) {
                int count = Math.min(left, 64);
                left -= count;
                ItemStack stack = TinkerTokens.token(type, count);
                player.getInventory().add(stack);
                if (!stack.isEmpty()) {
                    player.drop(stack, false);
                }
            }
            player.containerMenu.broadcastChanges();
            context.getSource().sendSuccess(() -> Component.translatable("tinkertokens.command.gave", player.getDisplayName(),
                    Component.translatable(type.translationKey()), amount), true);
        }
        return players.size();
    }

    /** Prints what the tokens see of one party Pokémon: for staff checking a token did what it should. */
    private static int inspect(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        int slot = IntegerArgumentType.getInteger(context, "slot");
        Platform platform = Platforms.get();
        if (platform == null) {
            context.getSource().sendFailure(Component.translatable("tinkertokens.refuse.no_platform"));
            return 0;
        }
        Mon mon = platform.party(player).get(slot - 1);
        if (mon == null) {
            context.getSource().sendFailure(Component.translatable("tinkertokens.gui.empty"));
            return 0;
        }
        StringBuilder ivs = new StringBuilder();
        StringBuilder evs = new StringBuilder();
        for (Mon.Stat stat : Mon.Stat.values()) {
            ivs.append(ivs.isEmpty() ? "" : "/").append(mon.iv(stat));
            evs.append(evs.isEmpty() ? "" : "/").append(mon.ev(stat));
        }
        String text = String.join(" | ",
                mon.species(),
                "shiny=" + mon.isShiny(),
                "nature=" + mon.nature(),
                "ability=" + mon.abilities().stream().filter(a -> a.id().equals(mon.ability())).map(a -> a.label().getString()).findFirst().orElse(mon.ability())
                        + (mon.hasHiddenAbility() ? " (hidden)" : ""),
                "ivs=" + ivs,
                "evs=" + evs,
                "gender=" + mon.gender(),
                "size=" + mon.size(),
                "ball=" + mon.ball(),
                "level=" + mon.level(),
                "form=" + mon.form(),
                "palette=" + mon.palette(),
                "friendship=" + mon.friendship());
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        TinkerTokens.LOGGER.info("inspect {} slot {}: {}", player.getGameProfile().getName(), slot, text);
        return 1;
    }
}
