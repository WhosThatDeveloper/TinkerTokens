package io.github.whosthatdeveloper.tinkertokens.flow;

import io.github.whosthatdeveloper.tinkertokens.TinkerTokens;
import io.github.whosthatdeveloper.tinkertokens.config.TokenConfig;
import io.github.whosthatdeveloper.tinkertokens.platform.Choice;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import io.github.whosthatdeveloper.tinkertokens.platform.Platform;
import io.github.whosthatdeveloper.tinkertokens.platform.Platforms;
import io.github.whosthatdeveloper.tinkertokens.token.TokenSettings;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The chest menus: the party, a PC box, and the options for a choice token. */
final class Pickers {

    private static final int BOX_SIZE = 30;
    private static final int CHOICES_PER_PAGE = 45;

    private Pickers() {
    }

    // The party: one row of six in the middle of a three-row chest.

    static void openParty(ServerPlayer player, TokenType type) {
        Platform platform = Platforms.get();
        if (platform == null) {
            return;
        }
        TokenSettings settings = TokenConfig.settings(type);
        PickerMenu.Builder menu = new PickerMenu.Builder(3);
        menu.item(4, named(TinkerTokens.token(type, 1), Component.translatable(type.translationKey()),
                Component.translatable(type.translationKey() + ".desc").withStyle(ChatFormatting.GRAY)));
        List<Mon> party = platform.party(player);
        for (int i = 0; i < 6; i++) {
            int slot = 10 + i + (i >= 3 ? 1 : 0);
            Mon mon = i < party.size() ? party.get(i) : null;
            if (mon == null) {
                menu.item(slot, named(new ItemStack(Items.LIGHT_GRAY_STAINED_GLASS_PANE), Component.translatable("tinkertokens.gui.empty")));
            } else {
                monButton(menu, slot, mon, type, settings);
            }
        }
        if (TokenConfig.allowPc() && platform.pcBoxes(player) > 0) {
            menu.button(26, named(new ItemStack(Items.ENDER_CHEST), Component.translatable("tinkertokens.gui.pc")),
                    p -> openPc(p, type, 0));
        }
        menu.button(22, named(new ItemStack(Items.BARRIER), Component.translatable("tinkertokens.gui.close")), ServerPlayer::closeContainer);
        open(player, menu, Component.translatable("tinkertokens.gui.party", Component.translatable(type.translationKey())));
    }

    // A PC box: five rows of six, with paging along the bottom.

    static void openPc(ServerPlayer player, TokenType type, int box) {
        Platform platform = Platforms.get();
        if (platform == null || !TokenConfig.allowPc()) {
            return;
        }
        int boxes = platform.pcBoxes(player);
        if (boxes <= 0) {
            return;
        }
        int current = Math.floorMod(box, boxes);
        TokenSettings settings = TokenConfig.settings(type);
        PickerMenu.Builder menu = new PickerMenu.Builder(6);
        List<Mon> contents = platform.pcBox(player, current);
        for (int i = 0; i < BOX_SIZE; i++) {
            int slot = (i / 6) * 9 + (i % 6) + 1;
            Mon mon = i < contents.size() ? contents.get(i) : null;
            if (mon != null) {
                monButton(menu, slot, mon, type, settings);
            }
        }
        menu.button(45, named(new ItemStack(Items.ARROW), Component.translatable("tinkertokens.gui.previous")), p -> openPc(p, type, current - 1));
        menu.button(48, named(new ItemStack(Items.OAK_DOOR), Component.translatable("tinkertokens.gui.back")), p -> openParty(p, type));
        menu.item(49, named(new ItemStack(Items.CHEST), Component.translatable("tinkertokens.gui.box", current + 1, boxes)));
        menu.button(50, named(new ItemStack(Items.BARRIER), Component.translatable("tinkertokens.gui.close")), ServerPlayer::closeContainer);
        menu.button(53, named(new ItemStack(Items.ARROW), Component.translatable("tinkertokens.gui.next")), p -> openPc(p, type, current + 1));
        open(player, menu, Component.translatable("tinkertokens.gui.box_title", Component.translatable(type.translationKey()), current + 1));
    }

    private static void monButton(PickerMenu.Builder menu, int slot, Mon mon, TokenType type, TokenSettings settings) {
        Component refusal = type.refusal(mon, settings);
        List<Component> lore = new ArrayList<>();
        if (refusal == null) {
            lore.add(Component.translatable(type.hasChoice() ? "tinkertokens.gui.can_choose" : "tinkertokens.gui.can_use").withStyle(ChatFormatting.GREEN));
        } else {
            lore.add(Component.translatable("tinkertokens.gui.cant_use", refusal).withStyle(ChatFormatting.RED));
        }
        UUID uuid = mon.uuid();
        ItemStack icon = named(mon.icon(), mon.name(), lore.toArray(Component[]::new));
        if (refusal == null) {
            menu.button(slot, icon, p -> TokenFlow.picked(p, type, uuid));
        } else {
            // Clicking a Pokémon the token can't be used on just says why, and leaves the menu open.
            menu.button(slot, icon, p -> p.sendSystemMessage(refusal.copy().withStyle(ChatFormatting.RED)));
        }
    }

    // The options for a choice token: five rows of options, with paging along the bottom.

    static void openChoices(ServerPlayer player, TokenType type, Mon mon) {
        openChoices(player, type, mon.uuid(), 0);
    }

    private static void openChoices(ServerPlayer player, TokenType type, UUID uuid, int page) {
        Platform platform = Platforms.get();
        if (platform == null) {
            return;
        }
        Mon mon = platform.find(player, uuid, TokenConfig.allowPc());
        if (mon == null) {
            TokenFlow.refuse(player, Component.translatable("tinkertokens.refuse.gone"));
            return;
        }
        List<Choice> choices = type.choices(mon, TokenConfig.settings(type));
        int pages = Math.max(1, (choices.size() + CHOICES_PER_PAGE - 1) / CHOICES_PER_PAGE);
        int current = Math.floorMod(page, pages);
        PickerMenu.Builder menu = new PickerMenu.Builder(6);
        for (int i = 0; i < CHOICES_PER_PAGE; i++) {
            int index = current * CHOICES_PER_PAGE + i;
            if (index >= choices.size()) {
                break;
            }
            Choice choice = choices.get(index);
            List<Component> lore = new ArrayList<>();
            if (choice.hidden()) {
                lore.add(Component.translatable("tinkertokens.gui.hidden").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            lore.add(Component.translatable("tinkertokens.gui.apply").withStyle(ChatFormatting.GREEN));
            String id = choice.id();
            menu.button(i, named(choice.icon().copy(), choice.label(), lore.toArray(Component[]::new)), p -> TokenFlow.chosen(p, type, uuid, id));
        }
        if (pages > 1) {
            menu.button(45, named(new ItemStack(Items.ARROW), Component.translatable("tinkertokens.gui.previous")), p -> openChoices(p, type, uuid, current - 1));
            menu.button(53, named(new ItemStack(Items.ARROW), Component.translatable("tinkertokens.gui.next")), p -> openChoices(p, type, uuid, current + 1));
        }
        menu.button(48, named(new ItemStack(Items.OAK_DOOR), Component.translatable("tinkertokens.gui.back")), p -> openParty(p, type));
        menu.item(49, named(mon.icon(), mon.name(), Component.translatable("tinkertokens.gui.current", current(type, mon)).withStyle(ChatFormatting.GRAY)));
        menu.button(50, named(new ItemStack(Items.BARRIER), Component.translatable("tinkertokens.gui.close")), ServerPlayer::closeContainer);
        open(player, menu, Component.translatable("tinkertokens.gui.choose", Component.translatable(type.translationKey())));
    }

    /** What the Pokémon has now, for the choice menu's header. */
    private static Component current(TokenType type, Mon mon) {
        String id = switch (type) {
            case NATURE -> mon.nature();
            case ABILITY -> mon.ability();
            case SIZE -> mon.size();
            case BALL -> mon.ball();
            case FORM -> mon.form();
            case PALETTE -> mon.palette();
            default -> "";
        };
        List<Choice> all = switch (type) {
            case NATURE -> mon.natures();
            case ABILITY -> mon.abilities();
            case SIZE -> mon.sizes();
            case BALL -> mon.balls();
            case FORM -> mon.forms();
            case PALETTE -> mon.palettes();
            case IV -> {
                List<Choice> ivs = new ArrayList<>();
                for (Mon.Stat stat : Mon.Stat.values()) {
                    ivs.add(new Choice(stat.name(), Component.literal(Integer.toString(mon.iv(stat))), ItemStack.EMPTY));
                }
                yield ivs;
            }
            default -> List.of();
        };
        if (type == TokenType.IV) {
            MutableComponent out = Component.empty();
            for (int i = 0; i < all.size(); i++) {
                out.append(i == 0 ? Component.empty() : Component.literal(" / ")).append(all.get(i).label());
            }
            return out;
        }
        for (Choice choice : all) {
            if (choice.id().equalsIgnoreCase(id)) {
                return choice.label();
            }
        }
        return Component.literal(id.isEmpty() ? "-" : id);
    }

    private static ItemStack named(ItemStack stack, Component name, Component... lore) {
        stack.set(DataComponents.CUSTOM_NAME, name.copy().withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.WHITE)));
        List<Component> lines = new ArrayList<>();
        for (Component line : lore) {
            lines.add(line.copy().withStyle(style -> style.withItalic(false)));
        }
        stack.set(DataComponents.LORE, new ItemLore(lines));
        return stack;
    }

    private static void open(ServerPlayer player, PickerMenu.Builder menu, Component title) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> PickerMenu.create(id, inventory, menu), title));
    }
}
