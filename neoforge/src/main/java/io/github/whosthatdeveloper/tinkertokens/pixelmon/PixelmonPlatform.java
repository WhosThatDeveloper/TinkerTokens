package io.github.whosthatdeveloper.tinkertokens.pixelmon;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.storage.PCBox;
import com.pixelmonmod.pixelmon.api.storage.PCStorage;
import com.pixelmonmod.pixelmon.api.storage.PlayerPartyStorage;
import com.pixelmonmod.pixelmon.api.storage.StorageProxy;
import com.pixelmonmod.pixelmon.battles.BattleRegistry;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import io.github.whosthatdeveloper.tinkertokens.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Pixelmon. Loaded by name from {@code Platforms} only when Pixelmon is installed. */
public final class PixelmonPlatform implements Platform {

    private static final int BOX_SIZE = 30;

    @Override
    public String name() {
        return "Pixelmon";
    }

    private static Mon wrap(@Nullable Pokemon pokemon) {
        return pokemon == null ? null : new PixelmonMon(pokemon);
    }

    @Override
    public List<@Nullable Mon> party(ServerPlayer player) {
        List<Mon> out = new ArrayList<>(6);
        PlayerPartyStorage party = StorageProxy.getPartyNow(player);
        for (int slot = 0; slot < 6; slot++) {
            out.add(party == null ? null : wrap(party.get(slot)));
        }
        return out;
    }

    @Override
    public boolean partyLocked(ServerPlayer player) {
        PlayerPartyStorage party = StorageProxy.getPartyNow(player);
        return party == null || party.inTemporaryMode();
    }

    @Override
    public boolean inBattle(ServerPlayer player) {
        return BattleRegistry.getBattle(player) != null;
    }

    @Override
    public int pcBoxes(ServerPlayer player) {
        PCStorage pc = StorageProxy.getPCForPlayerNow(player);
        return pc == null ? 0 : pc.getBoxCount();
    }

    @Override
    public List<@Nullable Mon> pcBox(ServerPlayer player, int box) {
        List<Mon> out = new ArrayList<>(BOX_SIZE);
        PCStorage pc = StorageProxy.getPCForPlayerNow(player);
        if (pc == null || box < 0 || box >= pc.getBoxCount()) {
            return out;
        }
        PCBox pcBox = pc.getBox(box);
        for (int slot = 0; slot < BOX_SIZE; slot++) {
            out.add(wrap(pcBox.get(slot)));
        }
        return out;
    }

    @Override
    @Nullable
    public Mon find(ServerPlayer player, UUID uuid, boolean includePc) {
        // Look the Pokémon up in the player's own storage and check it is really there: a Pokémon that has left the
        // party can still point at it, so its owner field alone is not proof.
        PlayerPartyStorage party = StorageProxy.getPartyNow(player);
        if (party != null && !party.inTemporaryMode()) {
            Pokemon pokemon = party.get(uuid);
            if (pokemon != null && party.getSlot(uuid) >= 0 && party.get(party.getSlot(uuid)) == pokemon) {
                return wrap(pokemon);
            }
        }
        if (includePc) {
            PCStorage pc = StorageProxy.getPCForPlayerNow(player);
            if (pc != null && player.getUUID().equals(pc.getPlayerUUID())) {
                Pokemon pokemon = pc.find(uuid);
                if (pokemon != null && pokemon.getStorage() instanceof PCBox) {
                    return wrap(pokemon);
                }
            }
        }
        return null;
    }
}
