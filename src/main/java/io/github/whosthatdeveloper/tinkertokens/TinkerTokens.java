package io.github.whosthatdeveloper.tinkertokens;

import io.github.whosthatdeveloper.tinkertokens.command.ModTokenCommand;
import io.github.whosthatdeveloper.tinkertokens.config.TokenConfig;
import io.github.whosthatdeveloper.tinkertokens.platform.Platforms;
import io.github.whosthatdeveloper.tinkertokens.token.TokenItem;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import io.github.whosthatdeveloper.tinkertokens.token.TokenType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;

@Mod(TinkerTokens.MOD_ID)
public class TinkerTokens {

    public static final String MOD_ID = "tinkertokens";
    public static final Logger LOGGER = LoggerFactory.getLogger("Tinker Tokens");

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final Map<TokenType, DeferredItem<TokenItem>> TOKENS = new EnumMap<>(TokenType.class);

    static {
        for (TokenType type : TokenType.values()) {
            TOKENS.put(type, ITEMS.register(type.id(), () -> new TokenItem(type)));
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("tokens", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.tinkertokens"))
            .icon(() -> new ItemStack(TOKENS.get(TokenType.SHINY).get()))
            .displayItems((params, output) -> TOKENS.values().forEach(item -> output.accept(item.get())))
            .build());

    public TinkerTokens(IEventBus modBus, ModContainer container) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, TokenConfig.SPEC);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(Platforms::detect));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> ModTokenCommand.register(event.getDispatcher()));
    }

    public static ItemStack token(TokenType type, int count) {
        return new ItemStack(TOKENS.get(type).get(), count);
    }
}
