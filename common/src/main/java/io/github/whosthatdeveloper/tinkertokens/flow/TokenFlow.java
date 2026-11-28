package io.github.whosthatdeveloper.tinkertokens.flow;

import io.github.whosthatdeveloper.tinkertokens.TinkerTokens;
import io.github.whosthatdeveloper.tinkertokens.config.TokenConfig;
import io.github.whosthatdeveloper.tinkertokens.platform.Choice;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import io.github.whosthatdeveloper.tinkertokens.platform.Platform;
import io.github.whosthatdeveloper.tinkertokens.platform.Platforms;
import io.github.whosthatdeveloper.tinkertokens.token.TokenItem;
import io.github.whosthatdeveloper.tinkertokens.token.TokenSettings;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Everything a token does, on the server. The client only ever says "I clicked slot N" in a chest menu; which
 * Pokémon and which option that means is looked up here, from the player's own storage, and every rule is checked
 * again at each step: when the picker opens, when a Pokémon is picked, and right before the change. A token is taken
 * only when a change is actually made.
 */
public final class TokenFlow {

    private TokenFlow() {
    }

    /** The player used a token: open the party picker. */
    public static void start(ServerPlayer player, TokenType type) {
        Platform platform = Platforms.get();
        if (platform == null) {
            refuse(player, Component.translatable("tinkertokens.refuse.no_platform"));
            return;
        }
        TokenSettings settings = TokenConfig.settings(type);
        if (!settings.enabled()) {
            refuse(player, Component.translatable("tinkertokens.refuse.disabled"));
            return;
        }
        if (!settings.allowInBattle() && platform.inBattle(player)) {
            refuse(player, Component.translatable("tinkertokens.refuse.player_in_battle"));
            return;
        }
        if (platform.partyLocked(player)) {
            refuse(player, Component.translatable("tinkertokens.refuse.gone"));
            return;
        }
        Pickers.openParty(player, type);
    }

    /** The player picked a Pokémon in the picker. */
    public static void picked(ServerPlayer player, TokenType type, UUID uuid) {
        Mon mon = check(player, type, uuid);
        if (mon == null) {
            return;
        }
        if (type.hasChoice()) {
            Pickers.openChoices(player, type, mon);
        } else {
            apply(player, type, mon, null);
        }
    }

    /** The player picked what to change it to. */
    public static void chosen(ServerPlayer player, TokenType type, UUID uuid, String choiceId) {
        Mon mon = check(player, type, uuid);
        if (mon == null) {
            return;
        }
        Choice choice = type.validChoice(mon, choiceId, TokenConfig.settings(type));
        if (choice == null) {
            refuse(player, Component.translatable("tinkertokens.refuse.changed", mon.name()));
            return;
        }
        apply(player, type, mon, choice);
    }

    /**
     * Finds the Pokémon again, freshly, in the player's own storage, and checks every rule. Returns null (and tells
     * the player why, and closes the picker) if anything is wrong.
     */
    @Nullable
    private static Mon check(ServerPlayer player, TokenType type, UUID uuid) {
        Platform platform = Platforms.get();
        if (platform == null) {
            refuse(player, Component.translatable("tinkertokens.refuse.no_platform"));
            return null;
        }
        TokenSettings settings = TokenConfig.settings(type);
        if (!settings.allowInBattle() && platform.inBattle(player)) {
            refuse(player, Component.translatable("tinkertokens.refuse.player_in_battle"));
            return null;
        }
        Mon mon = platform.find(player, uuid, TokenConfig.allowPc());
        if (mon == null || !player.getUUID().equals(mon.owner())) {
            refuse(player, Component.translatable("tinkertokens.refuse.gone"));
            return null;
        }
        Component refusal = type.refusal(mon, settings);
        if (refusal != null) {
            refuse(player, refusal);
            return null;
        }
        if (findToken(player, type) == null) {
            refuse(player, Component.translatable("tinkertokens.refuse.no_token"));
            return null;
        }
        return mon;
    }

    private static void apply(ServerPlayer player, TokenType type, Mon mon, @Nullable Choice choice) {
        ItemStack token = findToken(player, type);
        if (token == null) {
            refuse(player, Component.translatable("tinkertokens.refuse.no_token"));
            return;
        }
        boolean free = player.getAbilities().instabuild;
        ItemStack taken = free ? ItemStack.EMPTY : token.split(1);
        try {
            type.apply(mon, choice, TokenConfig.settings(type));
        } catch (RuntimeException e) {
            TinkerTokens.LOGGER.error("Could not apply {} to {} for {}", type.id(), mon.uuid(), player.getGameProfile().getName(), e);
            if (!taken.isEmpty() && !player.getInventory().add(taken)) {
                player.drop(taken, false);
            }
            refuse(player, Component.translatable("tinkertokens.refuse.failed", mon.name()));
            return;
        }
        player.closeContainer();
        player.sendSystemMessage(type.success(mon, choice).copy().withStyle(ChatFormatting.GREEN));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        TinkerTokens.LOGGER.info("{} used a {} on {} ({}){}", player.getGameProfile().getName(), type.id(), mon.species(), mon.uuid(),
                choice == null ? "" : ": " + choice.id());
    }

    /** A stack of this token in the player's hands or inventory, hands first; null if they have none. */
    @Nullable
    private static ItemStack findToken(ServerPlayer player, TokenType type) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (isToken(stack, type)) {
                return stack;
            }
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (isToken(stack, type)) {
                return stack;
            }
        }
        return null;
    }

    private static boolean isToken(ItemStack stack, TokenType type) {
        return !stack.isEmpty() && stack.getItem() instanceof TokenItem item && item.type() == type;
    }

    static void refuse(ServerPlayer player, Component reason) {
        player.closeContainer();
        player.sendSystemMessage(reason.copy().withStyle(ChatFormatting.RED));
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1.0F);
    }
}
