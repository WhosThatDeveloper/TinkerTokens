# Modrinth project description

Live at https://modrinth.com/mod/tinkertokens.

**Summary:** Single-use tokens that change one thing about one of your Pokémon: shiny, nature, IVs, ball, form and more. For Pixelmon or Cobblemon, on NeoForge or Fabric.

**Categories:** game-mechanics, utility · additional: economy

---

![Ball Token menu](../images/ball-token.png)

**Tinker Tokens** adds single-use tokens that change one thing about one of your Pokémon: make it shiny, pick its nature, max an IV, swap its Poké Ball, and so on. Server owners hand them out as vote rewards, crate prizes, shop items or quest rewards.

**Works with:** Pixelmon · Cobblemon · NeoForge · Fabric. One jar for Minecraft 1.21.1:

| Loader | Works with | Also needs |
|---|---|---|
| **NeoForge** 21.1 | **Pixelmon 9.4.2+** or **Cobblemon 1.8+** | nothing extra (Cobblemon itself needs Kotlin for Forge) |
| **Fabric** (loader 0.16+) | **Cobblemon 1.8+** | **Fabric API** (Fabric only) |

The mod uses whichever of Pixelmon or Cobblemon is installed. On Fabric, Forge Config API Port is bundled inside the jar. Install it on the server and on each player's game, the same as Pixelmon or Cobblemon. With Sinytra Connector, install only one copy.

## How a token works

1. Hold a token and right-click.
2. A menu shows your party. Each Pokémon is marked with whether the token can be used on it, and if not, why not. A **PC** button lets you pick from your PC boxes instead.
3. Click a Pokémon. Tokens with a choice (a nature, a ball, a form…) open a second menu.
4. The change is made and **one** token is used up.

If the token can't be used (an egg, a blacklisted legendary, IVs already maxed, a genderless Pokémon…), you're told why and **the token is not used up**. Every click is checked again on the server: the Pokémon must still be yours, still in your party or PC, and still allowed.

![Shiny Token party picker](../images/shiny-token-party.png)

## The 14 tokens

| Token | What it does |
|---|---|
| Shiny | Makes the Pokémon shiny. Legendaries, mythicals and Ultra Beasts are blacklisted by default. |
| Nature | Sets the nature you pick. |
| Ability | Switches to another of the species' regular abilities. |
| Hidden Ability | Gives the Pokémon its hidden ability. |
| IV | Maxes one IV, which you pick. |
| Perfect IV | Maxes all six IVs. |
| EV Reset | Sets every EV to 0. |
| Gender Swap | Swaps male and female. |
| Size | Sets the size you pick. |
| Ball | Moves the Pokémon into the Poké Ball you pick. The Master Ball is blocked by default. |
| Level | Adds levels (5 by default), never past the level cap. |
| Form | Changes to another permanent form. Battle-only forms are never offered. |
| Palette | Changes to another palette (shiny Pokémon only get shiny ones). |
| Friendship | Maxes friendship. |

![Nature Token menu on Cobblemon](../images/nature-token-cobblemon.png)

## AI disclosure

This mod was made with generative AI. Its code, the script that draws its token textures and logo, and its documentation were written by an AI coding assistant (Anthropic's Claude), directed by the author. Before release, version 1.1.0 was built and tested in game on NeoForge + Pixelmon and on Fabric + Cobblemon. The NeoForge + Cobblemon side, unchanged since 1.0.0, was tested in game for 1.0.0. The screenshots are real in-game captures. Please report bugs on [GitHub issues](https://github.com/WhosThatDeveloper/TinkerTokens/issues).

> **Unofficial addon.** Tinker Tokens is fan-made. It is not made by, affiliated with, or endorsed by the Pixelmon team, the Cobblemon team, Nintendo, Game Freak or The Pokémon Company.

## For server owners

- **`/modtoken give <players> <type> [amount]`** (permission level 2) gives tokens, so any vote, crate, shop, quest or kit plugin that can run a console command can hand them out: `modtoken give %player% shiny 1`.
- `/modtoken list` lists the token types. `/modtoken inspect <player> <slot>` shows what the tokens see of a party Pokémon.
- Item ids are `tinkertokens:<type>_token` for loot tables. The item tag `#tinkertokens:tokens` holds every token.
- **No recipes** ship with the mod. Add your own with a datapack if you want tokens craftable.

## Config

`config/tinkertokens-server.toml` is created on first start and reloads live:

- turn each token on or off;
- a global blacklist and one per token: species names, labels like `#legendary`, or `spec:` strings;
- block individual choices (a nature, ball, size, form or palette);
- allow or block tokens in battle, in Cobblemon pastures and on PC Pokémon;
- levels per Level Token.

Full docs, the config reference and the source are on [GitHub](https://github.com/WhosThatDeveloper/TinkerTokens). Licensed MPL-2.0.
