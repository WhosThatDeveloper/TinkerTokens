package io.github.whosthatdeveloper.tinkertokens.token;

import io.github.whosthatdeveloper.tinkertokens.platform.Mon;

/** The server config, as one token sees it. */
public interface TokenSettings {

    boolean enabled();

    boolean allowInBattle();

    boolean allowInRanch();

    boolean blacklisted(Mon mon);

    /** Whether the server has turned this option off for this token. */
    boolean blockedChoice(String id);

    /** For the level token: how many levels it gives. */
    int levels();
}
