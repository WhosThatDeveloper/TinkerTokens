package io.github.whosthatdeveloper.tinkertokens.pixelmon;

import com.pixelmonmod.api.pokemon.PokemonSpecificationProxy;
import com.pixelmonmod.api.parsing.ParseAttempt;
import com.pixelmonmod.api.pokemon.PokemonSpecification;
import com.pixelmonmod.pixelmon.api.config.PixelmonConfigProxy;
import com.pixelmonmod.pixelmon.api.pokemon.Nature;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.PokemonFactory;
import com.pixelmonmod.pixelmon.api.pokemon.ability.Ability;
import com.pixelmonmod.pixelmon.api.pokemon.growth.Growth;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBall;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBallRegistry;
import com.pixelmonmod.pixelmon.api.pokemon.species.Stats;
import com.pixelmonmod.pixelmon.api.pokemon.species.abilities.Abilities;
import com.pixelmonmod.pixelmon.api.pokemon.species.palette.PaletteProperties;
import com.pixelmonmod.pixelmon.api.pokemon.stats.BattleStatsType;
import com.pixelmonmod.pixelmon.api.registries.PixelmonGrowths;
import com.pixelmonmod.pixelmon.api.storage.PCBox;
import com.pixelmonmod.pixelmon.api.storage.PlayerPartyStorage;
import com.pixelmonmod.pixelmon.api.util.helpers.RegistryHelper;
import com.pixelmonmod.pixelmon.api.util.helpers.SpriteItemHelper;
import com.pixelmonmod.pixelmon.battles.BattleRegistry;
import com.pixelmonmod.pixelmon.comm.EnumUpdateType;
import com.pixelmonmod.pixelmon.init.registry.PixelmonRegistry;
import io.github.whosthatdeveloper.tinkertokens.platform.Choice;
import io.github.whosthatdeveloper.tinkertokens.platform.Mon;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A Pixelmon {@link Pokemon} as a {@link Mon}. */
final class PixelmonMon implements Mon {

    private static final Map<String, PokemonSpecification> SPECS = new ConcurrentHashMap<>();

    private final Pokemon pokemon;

    PixelmonMon(Pokemon pokemon) {
        this.pokemon = pokemon;
    }

    @Override
    public UUID uuid() {
        return pokemon.getUUID();
    }

    @Override
    @Nullable
    public UUID owner() {
        return pokemon.getOwnerPlayerUUID();
    }

    @Override
    public String species() {
        return pokemon.getSpecies().getName().toLowerCase(Locale.ROOT);
    }

    @Override
    public Component name() {
        return pokemon.getDisplayName();
    }

    @Override
    public ItemStack icon() {
        return SpriteItemHelper.getPhoto(pokemon);
    }

    @Override
    public boolean isEgg() {
        return pokemon.isEgg();
    }

    @Override
    public boolean hasLabel(String label) {
        return switch (label) {
            case "legendary" -> pokemon.isLegendary(true);
            case "mythical" -> pokemon.isMythical();
            case "ultra_beast", "ultrabeast" -> pokemon.isUltraBeast();
            case "paradox" -> pokemon.isParadox();
            default -> pokemon.getForm().getTags().hasTag(label);
        };
    }

    @Override
    public boolean matchesSpec(String spec) {
        PokemonSpecification parsed = SPECS.computeIfAbsent(spec, s -> {
            ParseAttempt<PokemonSpecification> attempt = PokemonSpecificationProxy.create(s);
            return attempt.wasSuccess() ? attempt.get() : null;
        });
        return parsed != null && parsed.matches(pokemon);
    }

    @Override
    public boolean isInBattle() {
        if (pokemon.getPixelmonWrapper().isPresent()) {
            return true;
        }
        ServerPlayer owner = pokemon.getOwnerPlayer();
        return !(pokemon.getStorage() instanceof PCBox) && owner != null && BattleRegistry.getBattle(owner) != null;
    }

    @Override
    public boolean isInRanch() {
        // Pixelmon takes a Pokémon out of the party and PC when it goes into a ranch, so none we can reach is in one.
        return pokemon.getStorage() != null && !(pokemon.getStorage() instanceof PlayerPartyStorage) && !(pokemon.getStorage() instanceof PCBox);
    }

    // Shiny

    @Override
    public boolean isShiny() {
        return pokemon.isShiny();
    }

    @Override
    public void setShiny(boolean shiny) {
        pokemon.setShiny(shiny);
        pokemon.markDirty(EnumUpdateType.Form);
    }

    // Nature

    @Override
    public List<Choice> natures() {
        List<Choice> out = new ArrayList<>();
        for (Nature nature : Nature.values()) {
            out.add(new Choice(nature.name(), nature.getTranslatedName(), icon("pixelmon:" + nature.name().toLowerCase(Locale.ROOT) + "_mint", Items.PAPER)));
        }
        return out;
    }

    @Override
    public String nature() {
        return pokemon.getNature().name();
    }

    @Override
    public void setNature(String id) {
        pokemon.setNature(Nature.valueOf(id));
        pokemon.setMintNature(null);
        pokemon.getStats().recalculateStats();
        pokemon.markDirty(EnumUpdateType.Stats, EnumUpdateType.HP);
    }

    // Ability: a choice id is "R<slot>" for a regular ability and "H<slot>" for a hidden one.

    @Override
    public List<Choice> abilities() {
        Abilities abilities = pokemon.getForm().getAbilities();
        Map<String, Choice> out = new LinkedHashMap<>();
        Ability[] regular = abilities.getAbilities();
        for (int i = 0; i < regular.length; i++) {
            out.putIfAbsent("R" + regular[i].getName(), new Choice("R" + i, regular[i].getTranslatedName(), new ItemStack(Items.BOOK)));
        }
        Ability[] hidden = abilities.getHiddenAbilities();
        for (int i = 0; i < hidden.length; i++) {
            out.putIfAbsent("H" + hidden[i].getName(), new Choice("H" + i, hidden[i].getTranslatedName(), new ItemStack(Items.ENCHANTED_BOOK), true));
        }
        return new ArrayList<>(out.values());
    }

    @Override
    public String ability() {
        Abilities abilities = pokemon.getForm().getAbilities();
        Ability current = pokemon.getAbility();
        Ability[] list = pokemon.hasHiddenAbility() ? abilities.getHiddenAbilities() : abilities.getAbilities();
        for (int i = 0; i < list.length; i++) {
            if (list[i].getName().equals(current.getName())) {
                return (pokemon.hasHiddenAbility() ? "H" : "R") + i;
            }
        }
        return (pokemon.hasHiddenAbility() ? "H" : "R") + pokemon.getAbilitySlot();
    }

    @Override
    public boolean hasHiddenAbility() {
        return pokemon.hasHiddenAbility();
    }

    @Override
    public void setAbility(Choice ability) {
        pokemon.setAbilitySlot(Integer.parseInt(ability.id().substring(1)));
        pokemon.setHA(ability.id().charAt(0) == 'H');
        pokemon.resetAbility();
        pokemon.markDirty(EnumUpdateType.Ability);
    }

    // Stats

    private static BattleStatsType stat(Stat stat) {
        return switch (stat) {
            case HP -> BattleStatsType.HP;
            case ATTACK -> BattleStatsType.ATTACK;
            case DEFENCE -> BattleStatsType.DEFENSE;
            case SPECIAL_ATTACK -> BattleStatsType.SPECIAL_ATTACK;
            case SPECIAL_DEFENCE -> BattleStatsType.SPECIAL_DEFENSE;
            case SPEED -> BattleStatsType.SPEED;
        };
    }

    @Override
    public int iv(Stat stat) {
        return pokemon.getIVs().getStat(stat(stat));
    }

    @Override
    public void setIv(Stat stat, int value) {
        pokemon.getIVs().setStat(stat(stat), value);
    }

    @Override
    public int maxIv() {
        return 31;
    }

    @Override
    public int ev(Stat stat) {
        return pokemon.getEVs().getStat(stat(stat));
    }

    @Override
    public void resetEvs() {
        for (Stat stat : Stat.values()) {
            pokemon.getEVs().setStat(stat(stat), 0);
        }
        pokemon.getStats().recalculateStats();
        pokemon.markDirty(EnumUpdateType.EVs, EnumUpdateType.Stats, EnumUpdateType.HP);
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
        Stats form = pokemon.getForm();
        return !form.isGenderless() && !form.isMaleOnly() && !form.isFemaleOnly();
    }

    @Override
    public void setGender(Mon.Gender gender) {
        pokemon.setGender(gender == Mon.Gender.MALE ? com.pixelmonmod.pixelmon.api.pokemon.species.gender.Gender.MALE : com.pixelmonmod.pixelmon.api.pokemon.species.gender.Gender.FEMALE);
    }

    // Size: one of Pixelmon's growths, by its index in the growth registry.

    private static final List<String> GROWTH_ORDER = List.of("microscopic", "pygmy", "runt", "small", "ordinary", "large", "huge", "giant", "enormous", "ginormous");

    /** Every growth, smallest first. */
    private static List<Growth> growths() {
        List<Growth> out = new ArrayList<>(RegistryHelper.getAll(PixelmonRegistry.GROWTH_REGISTRY));
        out.sort(java.util.Comparator.comparingInt((Growth g) -> {
            int rank = GROWTH_ORDER.indexOf(growthKey(g).getPath());
            return rank < 0 ? GROWTH_ORDER.size() : rank;
        }).thenComparing(g -> growthKey(g).toString()));
        return out;
    }

    private static ResourceLocation growthKey(Growth growth) {
        return RegistryHelper.getKey(PixelmonRegistry.GROWTH_REGISTRY, growth);
    }

    @Override
    public List<Choice> sizes() {
        List<Choice> out = new ArrayList<>();
        List<Growth> growths = growths();
        for (int i = 0; i < growths.size(); i++) {
            out.add(new Choice(growthKey(growths.get(i)).getPath(), growths.get(i).getName(), new ItemStack(Items.SLIME_BALL, Math.min(64, i + 1))));
        }
        return out;
    }

    @Override
    public String size() {
        Holder<Growth> current = pokemon.getGrowth();
        return current == null ? "" : growthKey(current.value()).getPath();
    }

    @Override
    public void setSize(String id) {
        Growth growth = growths().stream().filter(g -> growthKey(g).getPath().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown growth " + id));
        pokemon.setGrowth(Holder.direct(growth));
        pokemon.markDirty(EnumUpdateType.Form);
    }

    // Ball

    @Override
    public List<Choice> balls() {
        List<Choice> out = new ArrayList<>();
        for (PokeBall ball : PokeBallRegistry.getAll()) {
            out.add(new Choice(ball.getName(), ball.getTranslatedName(), ball.getBallItem()));
        }
        out.sort(java.util.Comparator.comparing(choice -> choice.label().getString()));
        return out;
    }

    @Override
    public String ball() {
        return pokemon.getBall().getName();
    }

    @Override
    public void setBall(String id) {
        for (PokeBall ball : PokeBallRegistry.getAll()) {
            if (ball.getName().equals(id)) {
                pokemon.setBall(ball);
                return;
            }
        }
    }

    // Level

    @Override
    public int level() {
        return pokemon.getPokemonLevel();
    }

    @Override
    public int maxLevel() {
        return PixelmonConfigProxy.getGeneral().getMaxLevel();
    }

    @Override
    public void setLevel(int level) {
        pokemon.setLevel(level);
        pokemon.markDirty(EnumUpdateType.Experience, EnumUpdateType.Stats, EnumUpdateType.HP);
    }

    // Form

    @Override
    public List<Choice> forms() {
        List<Choice> out = new ArrayList<>();
        for (Stats form : pokemon.getSpecies().getForms(false)) {
            if (form.isTemporary() || form.isMegaForm() || form.isGigantamaxForm()) {
                continue;
            }
            Pokemon preview = PokemonFactory.create(pokemon.getSpecies());
            preview.setForm(form);
            out.add(new Choice(form.getName(), formName(form), SpriteItemHelper.getPhoto(preview)));
        }
        return out;
    }

    private static Component formName(Stats form) {
        return form.getName().isEmpty() ? Component.translatable("tinkertokens.form.base") : form.getTranslatedName();
    }

    @Override
    public String form() {
        return pokemon.getForm().getName();
    }

    @Override
    public void setForm(String id) {
        if (pokemon.isMegaOutsideOfBattle()) {
            return;
        }
        pokemon.setForm(id);
        pokemon.getStats().recalculateStats();
        pokemon.markDirty(EnumUpdateType.Form, EnumUpdateType.Stats, EnumUpdateType.HP, EnumUpdateType.Ability);
    }

    // Palette: only palettes as shiny as the current one, so this token never makes a Pokémon shiny (or un-shiny).

    @Override
    public List<Choice> palettes() {
        List<Choice> out = new ArrayList<>();
        boolean shiny = pokemon.getPalette().isShiny();
        for (PaletteProperties palette : pokemon.getGenderProperties().getPalettes()) {
            if (palette.isShiny() != shiny) {
                continue;
            }
            Pokemon preview = PokemonFactory.create(pokemon.getSpecies());
            preview.setForm(pokemon.getForm());
            preview.setGender(pokemon.getGender());
            preview.setPalette(palette);
            Component label = "none".equals(palette.getName()) ? Component.translatable("tinkertokens.palette.default")
                    : Component.translatable(palette.getTranslationKey());
            out.add(new Choice(palette.getName(), label, SpriteItemHelper.getPhoto(preview)));
        }
        return out;
    }

    @Override
    public String palette() {
        return pokemon.getPalette().getName();
    }

    @Override
    public void setPalette(String id) {
        pokemon.setPalette(id);
        pokemon.markDirty(EnumUpdateType.Form);
    }

    // Friendship

    @Override
    public int friendship() {
        return pokemon.getFriendship();
    }

    @Override
    public int maxFriendship() {
        return 255;
    }

    @Override
    public void setFriendship(int value) {
        pokemon.setFriendship(value);
    }

    private static ItemStack icon(String id, Item fallback) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        Item item = key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
        return new ItemStack(item == null ? fallback : item);
    }

    Pokemon pokemon() {
        return pokemon;
    }

    @SuppressWarnings("unused")
    private static Holder<Growth> ordinary() {
        return PixelmonGrowths.getOrdinary();
    }
}
