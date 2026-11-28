package io.github.whosthatdeveloper.tinkertokens;

import io.github.whosthatdeveloper.tinkertokens.token.TokenItem;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/** What both loaders share: the mod id, the log, and the token items once a loader has registered them. */
public final class TinkerTokens {

    public static final String MOD_ID = "tinkertokens";
    public static final Logger LOGGER = LoggerFactory.getLogger("Tinker Tokens");

    /** Filled in by the loader as it registers each token item. */
    public static final Map<TokenType, Supplier<? extends Item>> TOKENS = new EnumMap<>(TokenType.class);

    private TinkerTokens() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static Item createItem(TokenType type) {
        return new TokenItem(type);
    }

    public static ItemStack token(TokenType type, int count) {
        return new ItemStack(TOKENS.get(type).get(), count);
    }

    /** Fills in the creative tab: the loader supplies the builder, as Fabric and NeoForge make them differently. */
    public static CreativeModeTab buildTab(CreativeModeTab.Builder builder) {
        return builder
                .title(Component.translatable("itemGroup.tinkertokens"))
                .icon(() -> new ItemStack(TOKENS.get(TokenType.SHINY).get()))
                .displayItems((params, output) -> TOKENS.values().forEach(item -> output.accept(item.get())))
                .build();
    }
}
