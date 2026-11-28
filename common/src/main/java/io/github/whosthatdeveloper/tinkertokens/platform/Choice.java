package io.github.whosthatdeveloper.tinkertokens.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * One option a token can set: a nature, an ability, a ball, a form and so on.
 *
 * @param id     the platform's own id for it, used to set it
 * @param label  what the player sees
 * @param icon   the item shown for it in the picker
 * @param hidden for abilities: whether it is the hidden ability
 */
public record Choice(String id, Component label, ItemStack icon, boolean hidden) {

    public Choice(String id, Component label, ItemStack icon) {
        this(id, label, icon, false);
    }
}
