package io.github.whosthatdeveloper.tinkertokens.cobblemon;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.api.storage.pc.PCBox;
import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import io.github.whosthatdeveloper.tinkertokens.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Cobblemon. Loaded by name from {@code Platforms} only when Cobblemon is installed. */
public final class CobblemonPlatform implements Platform {

    private static final int BOX_SIZE = 30;

    @Override
    public String name() {
        return "Cobblemon";
    }

    private static Mon wrap(@Nullable Pokemon pokemon, ServerPlayer player) {
        return pokemon == null ? null : new CobblemonMon(pokemon, player.registryAccess());
    }

    @Override
    public List<@Nullable Mon> party(ServerPlayer player) {
        PlayerPartyStore party = Cobblemon.INSTANCE.getStorage().getParty(player);
        List<Mon> out = new ArrayList<>(6);
        for (int slot = 0; slot < 6; slot++) {
            out.add(wrap(party.get(slot), player));
        }
        return out;
    }

    @Override
    public boolean partyLocked(ServerPlayer player) {
        return false;
    }

    @Override
    public boolean inBattle(ServerPlayer player) {
        return BattleRegistry.getBattleByParticipatingPlayer(player) != null;
    }

    @Override
    public int pcBoxes(ServerPlayer player) {
        return Cobblemon.INSTANCE.getStorage().getPC(player).getBoxes().size();
    }

    @Override
    public List<@Nullable Mon> pcBox(ServerPlayer player, int box) {
        List<PCBox> boxes = Cobblemon.INSTANCE.getStorage().getPC(player).getBoxes();
        List<Mon> out = new ArrayList<>(BOX_SIZE);
        if (box < 0 || box >= boxes.size()) {
            return out;
        }
        PCBox pcBox = boxes.get(box);
        for (int slot = 0; slot < BOX_SIZE; slot++) {
            out.add(wrap(pcBox.get(slot), player));
        }
        return out;
    }

    @Override
    @Nullable
    public Mon find(ServerPlayer player, UUID uuid, boolean includePc) {
        Pokemon pokemon = Cobblemon.INSTANCE.getStorage().getParty(player).get(uuid);
        if (pokemon == null && includePc) {
            PCStore pc = Cobblemon.INSTANCE.getStorage().getPC(player);
            pokemon = pc.get(uuid);
        }
        if (pokemon == null || !pokemon.belongsTo(player)) {
            return null;
        }
        return wrap(pokemon, player);
    }
}
