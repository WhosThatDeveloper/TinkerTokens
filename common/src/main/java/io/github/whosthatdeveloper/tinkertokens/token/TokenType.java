package io.github.whosthatdeveloper.tinkertokens.token;

import io.github.whosthatdeveloper.tinkertokens.platform.Choice;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Every token, and the rules for it. A token either applies straight away to the Pokémon it is used on, or (if
 * {@link #hasChoice()}) asks the player to pick what to change it to first.
 * <p>
 * {@link #refusal} is checked when the party picker is drawn, when a Pokémon is picked, and again just before the
 * change is made, so nothing that changed in between (a battle starting, a trade) slips through.
 */
public enum TokenType {

    SHINY(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return mon.isShiny() ? refuse("already_shiny", mon) : null;
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.setShiny(true);
        }
    },

    NATURE(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            return except(mon.natures(), mon.nature());
        }
    },

    ABILITY(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            List<Choice> out = new ArrayList<>();
            for (Choice ability : mon.abilities()) {
                if (!ability.hidden() && !ability.id().equalsIgnoreCase(mon.ability())) {
                    out.add(ability);
                }
            }
            return out;
        }

        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return choices(mon).isEmpty() ? refuse("one_ability", mon) : null;
        }
    },

    HIDDEN_ABILITY(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            if (hidden(mon) == null) {
                return refuse("no_hidden_ability", mon);
            }
            return mon.hasHiddenAbility() ? refuse("has_hidden_ability", mon) : null;
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.setAbility(hidden(mon));
        }

        /** The hidden ability, unless it is the same ability as one the Pokémon already has (Rotom's is Levitate). */
        @Nullable
        private Choice hidden(Mon mon) {
            List<Choice> abilities = mon.abilities();
            String current = abilities.stream().filter(a -> a.id().equals(mon.ability())).map(a -> a.label().getString())
                    .findFirst().orElse(mon.ability());
            for (Choice ability : abilities) {
                if (ability.hidden()) {
                    return ability.label().getString().equalsIgnoreCase(current) && !mon.hasHiddenAbility() ? null : ability;
                }
            }
            return null;
        }
    },

    IV(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            List<Choice> out = new ArrayList<>();
            for (Mon.Stat stat : Mon.Stat.values()) {
                if (mon.iv(stat) < mon.maxIv()) {
                    out.add(new Choice(stat.name(), Component.translatable("tinkertokens.stat." + stat.name().toLowerCase(Locale.ROOT))
                            .append(Component.literal(" (" + mon.iv(stat) + ")")), statIcon(stat)));
                }
            }
            return out;
        }

        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return choices(mon).isEmpty() ? refuse("ivs_maxed", mon) : null;
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.setIv(Mon.Stat.valueOf(choice.id()), mon.maxIv());
        }
    },

    PERFECT_IV(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            for (Mon.Stat stat : Mon.Stat.values()) {
                if (mon.iv(stat) < mon.maxIv()) {
                    return null;
                }
            }
            return refuse("ivs_maxed", mon);
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            for (Mon.Stat stat : Mon.Stat.values()) {
                mon.setIv(stat, mon.maxIv());
            }
        }
    },

    EV_RESET(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            for (Mon.Stat stat : Mon.Stat.values()) {
                if (mon.ev(stat) > 0) {
                    return null;
                }
            }
            return refuse("no_evs", mon);
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.resetEvs();
        }
    },

    GENDER(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            if (mon.gender() == Mon.Gender.NONE) {
                return refuse("genderless", mon);
            }
            return mon.canSwapGender() ? null : refuse("one_gender", mon);
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.setGender(mon.gender() == Mon.Gender.MALE ? Mon.Gender.FEMALE : Mon.Gender.MALE);
        }
    },

    SIZE(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            return except(mon.sizes(), mon.size());
        }
    },

    BALL(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            return except(mon.balls(), mon.ball());
        }
    },

    LEVEL(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return mon.level() >= mon.maxLevel() ? refuse("max_level", mon) : null;
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.setLevel(Math.min(mon.maxLevel(), mon.level() + Math.max(1, settings.levels())));
        }
    },

    FORM(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            return except(mon.forms(), mon.form());
        }

        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return choices(mon).isEmpty() ? refuse("no_forms", mon) : null;
        }
    },

    PALETTE(true) {
        @Override
        public List<Choice> choices(Mon mon) {
            return except(mon.palettes(), mon.palette());
        }

        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return choices(mon).isEmpty() ? refuse("no_palettes", mon) : null;
        }
    },

    FRIENDSHIP(false) {
        @Override
        protected Component check(Mon mon, TokenSettings settings) {
            return mon.friendship() >= mon.maxFriendship() ? refuse("max_friendship", mon) : null;
        }

        @Override
        protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
            mon.setFriendship(mon.maxFriendship());
        }
    };

    private final boolean choice;

    TokenType(boolean choice) {
        this.choice = choice;
    }

    /** The item id and config key: {@code shiny_token}, {@code nature_token} and so on. */
    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_token";
    }

    public String translationKey() {
        return "item.tinkertokens." + id();
    }

    public boolean hasChoice() {
        return choice;
    }

    /** What the player can pick from, without what the Pokémon already has. Empty for tokens with no choice. */
    public List<Choice> choices(Mon mon) {
        return List.of();
    }

    /** The choices the server allows: {@link #choices(Mon)} without any the config blocks. */
    public final List<Choice> choices(Mon mon, TokenSettings settings) {
        List<Choice> out = new ArrayList<>();
        for (Choice option : choices(mon)) {
            if (!settings.blockedChoice(option.id()) && !settings.blockedChoice(stripNamespace(option.id()))) {
                out.add(option);
            }
        }
        return out;
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    /**
     * Why this token can't be used on this Pokémon, or null if it can. Checks the rules every token shares, the
     * server's config, then the token's own rules.
     */
    @Nullable
    public final Component refusal(Mon mon, TokenSettings settings) {
        if (!settings.enabled()) {
            return Component.translatable("tinkertokens.refuse.disabled");
        }
        if (mon.isEgg()) {
            return refuse("egg", mon);
        }
        if (!settings.allowInBattle() && mon.isInBattle()) {
            return refuse("in_battle", mon);
        }
        if (!settings.allowInRanch() && mon.isInRanch()) {
            return refuse("in_ranch", mon);
        }
        if (settings.blacklisted(mon)) {
            return refuse("blacklisted", mon);
        }
        Component own = check(mon, settings);
        if (own != null) {
            return own;
        }
        if (choice && choices(mon, settings).isEmpty()) {
            return refuse("nothing_to_change", mon);
        }
        return null;
    }

    /** Whether {@code picked} is still one of the choices for this Pokémon. */
    @Nullable
    public final Choice validChoice(Mon mon, @Nullable String picked, TokenSettings settings) {
        if (!choice) {
            return null;
        }
        for (Choice option : choices(mon, settings)) {
            if (option.id().equals(picked)) {
                return option;
            }
        }
        return null;
    }

    /** Makes the change. The caller has checked {@link #refusal} and {@link #validChoice} on the server just before. */
    public final void apply(Mon mon, @Nullable Choice picked, TokenSettings settings) {
        change(mon, picked, settings);
    }

    /** The token's own rule, past the shared ones. */
    @Nullable
    protected Component check(Mon mon, TokenSettings settings) {
        return null;
    }

    /** By default a choice token sets what was picked; each token knows which setter that is. */
    protected void change(Mon mon, @Nullable Choice choice, TokenSettings settings) {
        switch (this) {
            case NATURE -> mon.setNature(choice.id());
            case ABILITY -> mon.setAbility(choice);
            case SIZE -> mon.setSize(choice.id());
            case BALL -> mon.setBall(choice.id());
            case FORM -> mon.setForm(choice.id());
            case PALETTE -> mon.setPalette(choice.id());
            default -> throw new IllegalStateException(this + " has no change");
        }
    }

    public Component success(Mon mon, @Nullable Choice picked) {
        if (picked != null && this == IV) {
            return Component.translatable("tinkertokens.used." + id(), mon.name(),
                    Component.translatable("tinkertokens.stat." + picked.id().toLowerCase(Locale.ROOT)));
        }
        if (picked != null) {
            return Component.translatable("tinkertokens.used." + id(), mon.name(), picked.label());
        }
        return Component.translatable("tinkertokens.used." + id(), mon.name());
    }

    protected static Component refuse(String reason, Mon mon) {
        return Component.translatable("tinkertokens.refuse." + reason, mon.name());
    }

    protected static List<Choice> except(List<Choice> all, String current) {
        List<Choice> out = new ArrayList<>(all.size());
        for (Choice option : all) {
            if (!option.id().equalsIgnoreCase(current)) {
                out.add(option);
            }
        }
        return out;
    }

    private static ItemStack statIcon(Mon.Stat stat) {
        return new ItemStack(switch (stat) {
            case HP -> Items.RED_DYE;
            case ATTACK -> Items.ORANGE_DYE;
            case DEFENCE -> Items.YELLOW_DYE;
            case SPECIAL_ATTACK -> Items.LIGHT_BLUE_DYE;
            case SPECIAL_DEFENCE -> Items.LIME_DYE;
            case SPEED -> Items.PINK_DYE;
        });
    }

    @Nullable
    public static TokenType byId(String id) {
        for (TokenType type : values()) {
            if (type.id().equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
