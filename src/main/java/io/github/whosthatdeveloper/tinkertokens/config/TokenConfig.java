package io.github.whosthatdeveloper.tinkertokens.config;

import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import io.github.whosthatdeveloper.tinkertokens.token.TokenSettings;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The server config, {@code serverconfig/tinkertokens-server.toml} in each world (copy it to {@code defaultconfigs/}
 * to use it for new worlds). NeoForge reloads it when the file changes.
 */
public final class TokenConfig {

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue ALLOW_IN_BATTLE;
    private static final ModConfigSpec.BooleanValue ALLOW_IN_RANCH;
    private static final ModConfigSpec.BooleanValue ALLOW_PC;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;
    private static ModConfigSpec.IntValue LEVELS;
    private static final Map<TokenType, PerToken> TOKENS = new EnumMap<>(TokenType.class);

    private record PerToken(ModConfigSpec.BooleanValue enabled, ModConfigSpec.ConfigValue<List<? extends String>> blacklist,
                            ModConfigSpec.ConfigValue<List<? extends String>> blockedChoices) {
    }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("general");
        ALLOW_IN_BATTLE = builder
                .comment("Whether tokens can be used while the player is in a battle.")
                .define("allow_in_battle", false);
        ALLOW_IN_RANCH = builder
                .comment("Whether tokens can be used on Pokémon in ranch storage: Cobblemon's pastures. (Pixelmon takes",
                        "ranch Pokémon out of the party and PC, so the picker never shows them.)")
                .define("allow_in_ranch", false);
        ALLOW_PC = builder
                .comment("Whether the picker has a PC button, so tokens can be used on Pokémon in the PC as well as the party.")
                .define("allow_pc", true);
        BLACKLIST = builder
                .comment("Pokémon no token can be used on. See the per-token blacklist for the format.")
                .defineListAllowEmpty("blacklist", List.of(), () -> "", TokenConfig::isString);
        builder.pop();

        for (TokenType type : TokenType.values()) {
            builder.push(type.id());
            ModConfigSpec.BooleanValue enabled = builder
                    .comment("Whether the " + type.id() + " works.")
                    .define("enabled", true);
            ModConfigSpec.ConfigValue<List<? extends String>> blacklist = builder
                    .comment("Pokémon this token can't be used on. Each entry is one of:",
                            "  a species name, like \"mewtwo\";",
                            "  a label, with #, like \"#legendary\", \"#mythical\", \"#ultra_beast\", \"#paradox\";",
                            "  \"spec:\" and a Pixelmon spec or Cobblemon properties string, like \"spec:shiny\".")
                    .defineListAllowEmpty("blacklist", defaultBlacklist(type), () -> "", TokenConfig::isString);
            ModConfigSpec.ConfigValue<List<? extends String>> blocked = null;
            if (type.hasChoice() && type != TokenType.IV) {
                blocked = builder
                        .comment("Options this token never offers, by id: a nature (\"hardy\"), a ball (\"master_ball\" on",
                                "Pixelmon, \"cobblemon:master_ball\" on Cobblemon), a form or palette name, and so on.")
                        .defineListAllowEmpty("blocked_choices", defaultBlocked(type), () -> "", TokenConfig::isString);
            }
            TOKENS.put(type, new PerToken(enabled, blacklist, blocked));
            if (type == TokenType.LEVEL) {
                LEVELS = builder
                        .comment("How many levels one level token gives (never past the server's max level).")
                        .defineInRange("levels", 5, 1, 1000);
            }
            builder.pop();
        }
        SPEC = builder.build();
    }

    private TokenConfig() {
    }

    private static boolean isString(Object value) {
        return value instanceof String;
    }

    private static List<String> defaultBlacklist(TokenType type) {
        return type == TokenType.SHINY ? List.of("#legendary", "#mythical", "#ultra_beast") : List.of();
    }

    private static List<String> defaultBlocked(TokenType type) {
        return type == TokenType.BALL ? List.of("master_ball", "cobblemon:master_ball") : List.of();
    }

    public static boolean allowPc() {
        return ALLOW_PC.get();
    }

    public static TokenSettings settings(TokenType type) {
        PerToken token = TOKENS.get(type);
        return new TokenSettings() {
            @Override
            public boolean enabled() {
                return token.enabled().get();
            }

            @Override
            public boolean allowInBattle() {
                return ALLOW_IN_BATTLE.get();
            }

            @Override
            public boolean allowInRanch() {
                return ALLOW_IN_RANCH.get();
            }

            @Override
            public boolean blacklisted(Mon mon) {
                return matchesAny(BLACKLIST.get(), mon) || matchesAny(token.blacklist().get(), mon);
            }

            @Override
            public boolean blockedChoice(String id) {
                if (token.blockedChoices() == null) {
                    return false;
                }
                for (String blocked : token.blockedChoices().get()) {
                    if (blocked.equalsIgnoreCase(id)) {
                        return true;
                    }
                }
                return false;
            }

            @Override
            public int levels() {
                return LEVELS.get();
            }
        };
    }

    private static boolean matchesAny(List<? extends String> entries, Mon mon) {
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.isEmpty()) {
                continue;
            }
            String lower = entry.toLowerCase(Locale.ROOT);
            if (lower.startsWith("spec:")) {
                if (mon.matchesSpec(entry.substring(5).trim())) {
                    return true;
                }
            } else if (lower.startsWith("#")) {
                if (mon.hasLabel(lower.substring(1))) {
                    return true;
                }
            } else if (lower.replace(" ", "").equals(mon.species().replace(" ", ""))) {
                return true;
            }
        }
        return false;
    }

}
