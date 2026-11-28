package io.github.whosthatdeveloper.tinkertokens.neoforge;

import io.github.whosthatdeveloper.tinkertokens.TinkerTokens;
import io.github.whosthatdeveloper.tinkertokens.command.ModTokenCommand;
import io.github.whosthatdeveloper.tinkertokens.config.TokenConfig;
import io.github.whosthatdeveloper.tinkertokens.platform.Platform;
import io.github.whosthatdeveloper.tinkertokens.platform.Platforms;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The NeoForge side: works with Pixelmon or Cobblemon, and prefers Pixelmon if both are installed. */
@Mod(TinkerTokens.MOD_ID)
public class TinkerTokensNeoForge {

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkerTokens.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TinkerTokens.MOD_ID);

    static {
        for (TokenType type : TokenType.values()) {
            TinkerTokens.TOKENS.put(type, ITEMS.register(type.id(), () -> TinkerTokens.createItem(type)));
        }
        TABS.register("tokens", () -> TinkerTokens.buildTab(CreativeModeTab.builder()));
    }

    public TinkerTokensNeoForge(IEventBus modBus, ModContainer container) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, TokenConfig.SPEC);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(TinkerTokensNeoForge::detect));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> ModTokenCommand.register(event.getDispatcher()));
    }

    /** The platform classes are loaded by name, only once their mod is known to be there. */
    private static void detect() {
        Platform platform = null;
        try {
            if (ModList.get().isLoaded("pixelmon")) {
                platform = create("io.github.whosthatdeveloper.tinkertokens.pixelmon.PixelmonPlatform");
            } else if (ModList.get().isLoaded("cobblemon")) {
                platform = create("io.github.whosthatdeveloper.tinkertokens.cobblemon.CobblemonPlatform");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            TinkerTokens.LOGGER.error("Could not start the Pokémon platform; tokens will do nothing", e);
        }
        Platforms.set(platform);
    }

    private static Platform create(String className) throws ReflectiveOperationException {
        return (Platform) Class.forName(className).getDeclaredConstructor().newInstance();
    }
}
