package io.github.whosthatdeveloper.tinkertokens.platform;

import io.github.whosthatdeveloper.tinkertokens.TinkerTokens;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Picks the platform from the mods that are loaded. The platform classes are only loaded by name once their mod is
 * known to be present, so the mod runs with either one installed and never touches the other's classes.
 */
public final class Platforms {

    @Nullable
    private static Platform active;

    private Platforms() {
    }

    public static void detect() {
        active = null;
        try {
            if (ModList.get().isLoaded("pixelmon")) {
                active = create("io.github.whosthatdeveloper.tinkertokens.pixelmon.PixelmonPlatform");
            } else if (ModList.get().isLoaded("cobblemon")) {
                active = create("io.github.whosthatdeveloper.tinkertokens.cobblemon.CobblemonPlatform");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            TinkerTokens.LOGGER.error("Could not start the Pokémon platform; tokens will do nothing", e);
            active = null;
        }
        if (active == null) {
            TinkerTokens.LOGGER.warn("Neither Pixelmon nor Cobblemon is installed; tokens will do nothing");
        } else {
            TinkerTokens.LOGGER.info("Tinker Tokens is using {}", active.name());
        }
    }

    private static Platform create(String className) throws ReflectiveOperationException {
        return (Platform) Class.forName(className).getDeclaredConstructor().newInstance();
    }

    @Nullable
    public static Platform get() {
        return active;
    }
}
