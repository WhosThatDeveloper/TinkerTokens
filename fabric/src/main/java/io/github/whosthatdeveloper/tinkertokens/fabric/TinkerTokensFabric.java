package io.github.whosthatdeveloper.tinkertokens.fabric;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import io.github.whosthatdeveloper.tinkertokens.TinkerTokens;
import io.github.whosthatdeveloper.tinkertokens.cobblemon.CobblemonPlatform;
import io.github.whosthatdeveloper.tinkertokens.command.ModTokenCommand;
import io.github.whosthatdeveloper.tinkertokens.config.TokenConfig;
import io.github.whosthatdeveloper.tinkertokens.platform.Platforms;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.fml.config.ModConfig;

/** The Fabric side: Cobblemon only, as Pixelmon is a NeoForge mod. */
public class TinkerTokensFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        for (TokenType type : TokenType.values()) {
            Item item = Registry.register(BuiltInRegistries.ITEM, TinkerTokens.id(type.id()), TinkerTokens.createItem(type));
            TinkerTokens.TOKENS.put(type, () -> item);
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TinkerTokens.id("tokens"), TinkerTokens.buildTab(FabricItemGroup.builder()));
        // The same config file, format and live reload as on NeoForge, through Forge Config API Port (bundled).
        NeoForgeConfigRegistry.INSTANCE.register(TinkerTokens.MOD_ID, ModConfig.Type.SERVER, TokenConfig.SPEC);
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> ModTokenCommand.register(dispatcher));
        // fabric.mod.json requires Cobblemon, but check anyway so a missing one is a log line rather than a crash.
        Platforms.set(FabricLoader.getInstance().isModLoaded("cobblemon") ? new CobblemonPlatform() : null);
    }
}
