package io.github.whosthatdeveloper.tinkertokens.cobblemon;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.abilities.Ability;
import com.cobblemon.mod.common.api.abilities.PotentialAbility;
import com.cobblemon.mod.common.api.pokeball.PokeBalls;
import com.cobblemon.mod.common.api.pokemon.Natures;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.feature.ChoiceSpeciesFeatureProvider;
import com.cobblemon.mod.common.api.pokemon.feature.FlagSpeciesFeature;
import com.cobblemon.mod.common.api.pokemon.feature.FlagSpeciesFeatureProvider;
import com.cobblemon.mod.common.api.pokemon.feature.SpeciesFeatureProvider;
import com.cobblemon.mod.common.api.pokemon.feature.SpeciesFeatures;
import com.cobblemon.mod.common.api.pokemon.feature.StringSpeciesFeature;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.item.PokemonItem;
import com.cobblemon.mod.common.pokeball.PokeBall;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Nature;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.whosthatdeveloper.tinkertokens.platform.Choice;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** A Cobblemon {@link Pokemon} as a {@link Mon}. Cobblemon syncs every setter to the client itself. */
final class CobblemonMon implements Mon {

    /** Size presets for the size token: Cobblemon stores size as a scale multiplier. */
    private static final float[] SIZES = {0.5F, 0.75F, 1.0F, 1.25F, 1.5F};
    private static final String[] SIZE_NAMES = {"tiny", "small", "normal", "large", "huge"};

    /** Labels and aspects of forms that only exist in battle, or for a moment; the form token never offers them. */
    private static final Set<String> TEMPORARY = Set.of("mega", "mega_x", "mega_y", "gmax", "primal", "ultra_burst", "crowned",
            "eternamax", "blade-forme", "zen-mode", "school-form", "busted-form", "hero-form", "ash", "complete-percent",
            "ultra-fusion", "terastal-form", "stellar-form", "active-mode", "sunny-form", "rainy-form", "snowy-form",
            "sunshine-form", "gulping-form", "gorging-form", "noice_face", "hangry-mode");

    private final Pokemon pokemon;
    private final RegistryAccess registries;

    CobblemonMon(Pokemon pokemon, RegistryAccess registries) {
        this.pokemon = pokemon;
        this.registries = registries;
    }

    @Override
    public UUID uuid() {
        return pokemon.getUuid();
    }

    @Override
    @Nullable
    public UUID owner() {
        return pokemon.getOwnerUUID();
    }

    @Override
    public String species() {
        return pokemon.getSpecies().getResourceIdentifier().getPath().toLowerCase(Locale.ROOT);
    }

    @Override
    public Component name() {
        return pokemon.getDisplayName(false);
    }

    @Override
    public ItemStack icon() {
        return icon(pokemon);
    }

    private static ItemStack icon(Pokemon pokemon) {
        ItemStack stack = PokemonItem.from(pokemon);
        stack.set(DataComponents.CUSTOM_NAME, pokemon.getDisplayName(false));
        return stack;
    }

    @Override
    public boolean isEgg() {
        return false;
    }

    @Override
    public boolean hasLabel(String label) {
        return pokemon.hasLabels(label.equals("ultrabeast") ? "ultra_beast" : label);
    }

    @Override
    public boolean matchesSpec(String spec) {
        return PokemonProperties.Companion.parse(spec).matches(pokemon);
    }

    @Override
    public boolean isInBattle() {
        PokemonEntity entity = pokemon.getEntity();
        if (entity != null && entity.isBattling()) {
            return true;
        }
        ServerPlayer owner = pokemon.getOwnerPlayer();
        boolean inParty = owner != null && Cobblemon.INSTANCE.getStorage().getParty(owner).get(pokemon.getUuid()) != null;
        return inParty && BattleRegistry.getBattleByParticipatingPlayer(owner) != null;
    }

    @Override
    public boolean isInRanch() {
        return pokemon.getTetheringId() != null;
    }

    // Shiny

    @Override
    public boolean isShiny() {
        return pokemon.getShiny();
    }

    @Override
    public void setShiny(boolean shiny) {
        pokemon.setShiny(shiny);
    }

    // Nature

    @Override
    public List<Choice> natures() {
        List<Choice> out = new ArrayList<>();
        for (Nature nature : Natures.all()) {
            ResourceLocation id = nature.getName();
            out.add(new Choice(id.toString(), Component.translatable(nature.getDisplayName()),
                    item(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_mint"), Items.PAPER)));
        }
        return out;
    }

    @Override
    public String nature() {
        Nature nature = pokemon.getMintedNature() != null ? pokemon.getMintedNature() : pokemon.getNature();
        return nature.getName().toString();
    }

    @Override
    public void setNature(String id) {
        Nature nature = Natures.getNature(ResourceLocation.parse(id));
        if (nature != null) {
            pokemon.setNature(nature);
            pokemon.setMintedNature(null);
        }
    }

    // Ability: a choice id is "R<index>" or "H<index>", the index into the form's ability pool.

    private List<PotentialAbility> pool() {
        List<PotentialAbility> out = new ArrayList<>();
        for (PotentialAbility ability : pokemon.getForm().getAbilities()) {
            out.add(ability);
        }
        return out;
    }

    private static boolean hidden(PotentialAbility ability) {
        return ability.getClass().getSimpleName().equals("HiddenAbility");
    }

    @Override
    public List<Choice> abilities() {
        Map<String, Choice> out = new LinkedHashMap<>();
        List<PotentialAbility> pool = pool();
        for (int i = 0; i < pool.size(); i++) {
            PotentialAbility ability = pool.get(i);
            boolean hidden = hidden(ability);
            out.putIfAbsent((hidden ? "H" : "R") + ability.getTemplate().getName(), new Choice((hidden ? "H" : "R") + i,
                    Component.translatable(ability.getTemplate().getDisplayName()), new ItemStack(hidden ? Items.ENCHANTED_BOOK : Items.BOOK), hidden));
        }
        return new ArrayList<>(out.values());
    }

    @Override
    public String ability() {
        String current = pokemon.getAbility().getName();
        List<PotentialAbility> pool = pool();
        // Prefer a regular match, so a Pokémon whose hidden ability is also a regular one counts as regular.
        for (int i = 0; i < pool.size(); i++) {
            if (!hidden(pool.get(i)) && pool.get(i).getTemplate().getName().equals(current)) {
                return "R" + i;
            }
        }
        for (int i = 0; i < pool.size(); i++) {
            if (pool.get(i).getTemplate().getName().equals(current)) {
                return "H" + i;
            }
        }
        return "";
    }

    @Override
    public boolean hasHiddenAbility() {
        return ability().startsWith("H");
    }

    @Override
    public void setAbility(Choice choice) {
        PotentialAbility potential = pool().get(Integer.parseInt(choice.id().substring(1)));
        Ability ability = potential.getTemplate().create(false, potential.getPriority());
        pokemon.updateAbility(ability);
    }

    // Stats

    private static Stats stat(Stat stat) {
        return switch (stat) {
            case HP -> Stats.HP;
            case ATTACK -> Stats.ATTACK;
            case DEFENCE -> Stats.DEFENCE;
            case SPECIAL_ATTACK -> Stats.SPECIAL_ATTACK;
            case SPECIAL_DEFENCE -> Stats.SPECIAL_DEFENCE;
            case SPEED -> Stats.SPEED;
        };
    }

    @Override
    public int iv(Stat stat) {
        Integer value = pokemon.getIvs().get(stat(stat));
        return value == null ? 0 : value;
    }

    @Override
    public void setIv(Stat stat, int value) {
        pokemon.setIV(stat(stat), value);
    }

    @Override
    public int maxIv() {
        return 31;
    }

    @Override
    public int ev(Stat stat) {
        Integer value = pokemon.getEvs().get(stat(stat));
        return value == null ? 0 : value;
    }

    @Override
    public void resetEvs() {
        for (Stat stat : Stat.values()) {
            pokemon.setEV(stat(stat), 0);
        }
    }

    // Gender

    @Override
    public Mon.Gender gender() {
        return switch (pokemon.getGender()) {
            case MALE -> Mon.Gender.MALE;
            case FEMALE -> Mon.Gender.FEMALE;
            default -> Mon.Gender.NONE;
        };
    }

    @Override
    public boolean canSwapGender() {
        float ratio = pokemon.getForm().getMaleRatio();
        return ratio > 0 && ratio < 1;
    }

    @Override
    public void setGender(Mon.Gender gender) {
        pokemon.setGender(gender == Mon.Gender.MALE ? com.cobblemon.mod.common.pokemon.Gender.MALE : com.cobblemon.mod.common.pokemon.Gender.FEMALE);
    }

    // Size

    @Override
    public List<Choice> sizes() {
        List<Choice> out = new ArrayList<>();
        for (int i = 0; i < SIZES.length; i++) {
            out.add(new Choice(Integer.toString(i), Component.translatable("tinkertokens.size." + SIZE_NAMES[i]), new ItemStack(Items.SLIME_BALL, i + 1)));
        }
        return out;
    }

    @Override
    public String size() {
        for (int i = 0; i < SIZES.length; i++) {
            if (Math.abs(pokemon.getScaleModifier() - SIZES[i]) < 0.01F) {
                return Integer.toString(i);
            }
        }
        return "";
    }

    @Override
    public void setSize(String id) {
        pokemon.setScaleModifier(SIZES[Integer.parseInt(id)]);
    }

    // Ball

    @Override
    public List<Choice> balls() {
        List<Choice> out = new ArrayList<>();
        for (PokeBall ball : PokeBalls.all()) {
            ItemStack stack = ball.stack(1);
            out.add(new Choice(ball.getName().toString(), stack.getHoverName(), stack));
        }
        out.sort(java.util.Comparator.comparing(choice -> choice.label().getString()));
        return out;
    }

    @Override
    public String ball() {
        return pokemon.getCaughtBall().getName().toString();
    }

    @Override
    public void setBall(String id) {
        PokeBall ball = PokeBalls.getPokeBall(ResourceLocation.parse(id));
        if (ball != null) {
            pokemon.setCaughtBall(ball);
        }
    }

    // Level

    @Override
    public int level() {
        return pokemon.getLevel();
    }

    @Override
    public int maxLevel() {
        return Cobblemon.INSTANCE.getConfig().getMaxPokemonLevel();
    }

    @Override
    public void setLevel(int level) {
        pokemon.setLevel(level);
    }

    // Forms and palettes. Cobblemon picks a Pokémon's form from its aspects, which come from its species features, so
    // a form is changed by changing one feature. Each feature value is tried on a copy first to see what it gives:
    // values that change the form are forms, and values that only change how it looks are palettes.

    private record Variant(String key, String value, boolean flag, FormData form, Pokemon preview) {

        void apply(Pokemon pokemon) {
            if (flag) {
                new FlagSpeciesFeature(key, Boolean.parseBoolean(value)).apply(pokemon);
            } else {
                new StringSpeciesFeature(key, value).apply(pokemon);
            }
        }

        String id() {
            return key + "=" + value;
        }
    }

    private List<Variant> variants() {
        List<Variant> out = new ArrayList<>();
        Set<String> before = new HashSet<>(pokemon.getAspects());
        for (SpeciesFeatureProvider<?> provider : SpeciesFeatures.INSTANCE.getFeaturesFor(pokemon.getSpecies())) {
            if (provider instanceof ChoiceSpeciesFeatureProvider choice && !choice.getKeys().isEmpty()) {
                for (String value : choice.getChoices()) {
                    tryVariant(out, before, choice.getKeys().getFirst(), value, false);
                }
            } else if (provider instanceof FlagSpeciesFeatureProvider flag && !flag.getKeys().isEmpty()) {
                tryVariant(out, before, flag.getKeys().getFirst(), "true", true);
                tryVariant(out, before, flag.getKeys().getFirst(), "false", true);
            }
        }
        return out;
    }

    private void tryVariant(List<Variant> out, Set<String> before, String key, String value, boolean flag) {
        try {
            Pokemon copy = pokemon.clone(true, registries);
            Variant probe = new Variant(key, value, flag, copy.getForm(), copy);
            probe.apply(copy);
            if (!copy.getAspects().equals(before) && copy.getShiny() == pokemon.getShiny()) {
                out.add(new Variant(key, value, flag, copy.getForm(), copy));
            }
        } catch (RuntimeException ignored) {
            // A feature that can't be set on this Pokémon is not an option.
        }
    }

    private static boolean temporary(FormData form) {
        for (String label : form.getLabels()) {
            if (TEMPORARY.contains(label)) {
                return true;
            }
        }
        for (String aspect : form.getAspects()) {
            if (TEMPORARY.contains(aspect)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<Choice> forms() {
        Map<String, Choice> out = new LinkedHashMap<>();
        FormData current = pokemon.getForm();
        out.put(current.getName(), new Choice(current.getName(), Component.literal(current.getName()), icon(pokemon)));
        for (Variant variant : variants()) {
            FormData form = variant.form();
            if (form != current && !temporary(form)) {
                out.putIfAbsent(form.getName(), new Choice(form.getName(), Component.literal(form.getName()), icon(variant.preview())));
            }
        }
        return new ArrayList<>(out.values());
    }

    @Override
    public String form() {
        return pokemon.getForm().getName();
    }

    @Override
    public void setForm(String id) {
        for (Variant variant : variants()) {
            if (variant.form().getName().equals(id) && !temporary(variant.form())) {
                variant.apply(pokemon);
                return;
            }
        }
    }

    @Override
    public List<Choice> palettes() {
        List<Choice> out = new ArrayList<>();
        FormData current = pokemon.getForm();
        for (Variant variant : variants()) {
            if (variant.form() == current) {
                String label = variant.flag() ? variant.key() + (Boolean.parseBoolean(variant.value()) ? "" : " (off)") : variant.value();
                out.add(new Choice(variant.id(), Component.literal(pretty(label)), icon(variant.preview())));
            }
        }
        return out;
    }

    @Override
    public String palette() {
        // The palette token only lists changes, so no option is "current".
        return "";
    }

    @Override
    public void setPalette(String id) {
        FormData current = pokemon.getForm();
        for (Variant variant : variants()) {
            if (variant.id().equals(id) && variant.form() == current) {
                variant.apply(pokemon);
                return;
            }
        }
    }

    private static String pretty(String raw) {
        String spaced = raw.replace('_', ' ').replace('-', ' ');
        return spaced.isEmpty() ? spaced : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    // Friendship

    @Override
    public int friendship() {
        return pokemon.getFriendship();
    }

    @Override
    public int maxFriendship() {
        return Cobblemon.INSTANCE.getConfig().getMaxPokemonFriendship();
    }

    @Override
    public void setFriendship(int value) {
        pokemon.setFriendship(value, true);
    }

    private static ItemStack item(ResourceLocation id, Item fallback) {
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        return new ItemStack(Objects.requireNonNullElse(item, fallback));
    }

    Pokemon pokemon() {
        return pokemon;
    }
}
