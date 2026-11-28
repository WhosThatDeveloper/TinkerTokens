package io.github.whosthatdeveloper.tinkertokens.platform;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** A Pokémon mod: Pixelmon or Cobblemon. Only one is active, picked at startup from what is installed. */
public interface Platform {

    String name();

    /** The six party slots, in order; an empty slot is null. */
    List<@Nullable Mon> party(ServerPlayer player);

    /** True while the party can't be changed, such as Pixelmon's temporary battle parties. */
    boolean partyLocked(ServerPlayer player);

    boolean inBattle(ServerPlayer player);

    int pcBoxes(ServerPlayer player);

    /** One PC box's slots, in order; an empty slot is null. */
    List<@Nullable Mon> pcBox(ServerPlayer player, int box);

    /**
     * Finds the player's own Pokémon by UUID, freshly, in their party (and their PC if {@code includePc}). Returns
     * null if the player doesn't have it there any more. Everything that changes a Pokémon goes through this first.
     */
    @Nullable
    Mon find(ServerPlayer player, UUID uuid, boolean includePc);
}
