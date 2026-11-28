package io.github.whosthatdeveloper.tinkertokens.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * One Pokémon, as the token logic sees it. Pixelmon and Cobblemon each wrap their own Pokémon class in this, so the
 * rules for every token (what is allowed, what is refused and why) live once, in the core.
 * <p>
 * Every method is called on the server thread. Setters change the real Pokémon; the platform syncs it to the client.
 */
public interface Mon {

    UUID uuid();

    @Nullable
    UUID owner();

    /** Lower-case species name without a namespace, e.g. {@code pikachu}. */
    String species();

    Component name();

    ItemStack icon();

    boolean isEgg();

    boolean hasLabel(String label);

    /** Matches the platform's own spec syntax (a Pixelmon spec or Cobblemon properties). */
    boolean matchesSpec(String spec);

    boolean isInBattle();

    boolean isInRanch();

    // Shiny

    boolean isShiny();

    void setShiny(boolean shiny);

    // Nature

    List<Choice> natures();

    String nature();

    void setNature(String id);

    // Ability

    /** Every ability the species' current form can have, regular and hidden. */
    List<Choice> abilities();

    String ability();

    boolean hasHiddenAbility();

    void setAbility(Choice ability);

    // Stats

    int iv(Stat stat);

    void setIv(Stat stat, int value);

    int maxIv();

    int ev(Stat stat);

    void resetEvs();

    // Gender

    Gender gender();

    /** True if the species can be both male and female. */
    boolean canSwapGender();

    void setGender(Gender gender);

    // Size

    List<Choice> sizes();

    String size();

    void setSize(String id);

    // Poké Ball

    List<Choice> balls();

    String ball();

    void setBall(String id);

    // Level

    int level();

    int maxLevel();

    void setLevel(int level);

    // Form and palette

    /** Forms this species can be in permanently: no battle-only or temporary forms. Includes the current one. */
    List<Choice> forms();

    String form();

    void setForm(String id);

    /** Empty if the platform has no palettes. */
    List<Choice> palettes();

    String palette();

    void setPalette(String id);

    // Friendship

    int friendship();

    int maxFriendship();

    void setFriendship(int value);

    enum Stat {
        HP, ATTACK, DEFENCE, SPECIAL_ATTACK, SPECIAL_DEFENCE, SPEED
    }

    enum Gender {
        MALE, FEMALE, NONE
    }
}
