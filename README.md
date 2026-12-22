<img src="src/main/resources/stormcatcher_logo.png" align="right" width="128" alt="">

# Stormcatcher

*Harness the thunderstorm.* A NeoForge mod for Minecraft 1.21.1, in English and French.

![A Storm Array in a thunderstorm](docs/images/storm_array.jpg)

Lightning in vanilla is something you hide from. Here you go looking for it: it fuses sand into fulgurite, fills your
machines and charges your hammer. Storms come more often, in four strengths, and the worst ones bring company.

## Installing

You need Minecraft 1.21.1 and [NeoForge](https://neoforged.net) 21.1.172 or newer. Put the jar in the `mods` folder, on
the server and in every player's game. JEI, Jade and Patchouli are optional and well worth adding.

## Getting started

1. Look for fulgurite in deserts and on beaches. A few shards and some copper make a **Storm Collector**.
2. Put it under open sky and wait. A new world's first storm comes within 45 minutes.
3. Use a glass bottle on the charged collector for **Bottled Lightning**.
4. Fight the **Storm Wisps** that come with the thunder for Static Essence.
5. Craft the **Stormcaller Hammer**: 4 polished fulgurite, Bottled Lightning, Static Essence and a lightning rod.

From there the advancements show the way. With Patchouli, a book and a fulgurite shard make an in-game guide.

## What's in it

### Power from the sky

![Machines joined by copper cable](docs/images/machines.jpg)

Collectors catch lightning, and copper cable carries the charge to lamps, Tesla Coils and an Arc Furnace that smelts
twenty times faster than a furnace. Capacitors keep some for clear days. If the sky won't help, there's a hand crank, a
wind turbine and a treadmill you can put a cow on. The Storm Transformer turns charge into FE for other mods.

### Weapons and armour

![Conductor armour, the Stormcaller Hammer and the Tempest Maul](docs/images/gear.jpg)

The hammer chains arcs between monsters and calls lightning where you point. There's also a gauntlet that fires a
steady arc, a lance that bends lightning towards itself, a shield that parries, boots that walk up iron walls, and copper
armour that soaks up strikes.

### Things that live in storms

![The Tempest Elemental and two Arc Wraiths](docs/images/tempest_elemental.jpg)

Wisps and Sparks drift in with the thunder, Thunderheads rain on you, and Arc Wraiths wait for a Supercell. Put too many
collectors together in a Tempest and the Tempest Elemental comes to see why.

<table>
<tr>
<td width="50%"><img src="docs/images/storm_creatures.jpg" alt="Storm Wisps, a Thunderhead, a Spark and Ball Lightning"></td>
<td width="50%"><img src="docs/images/cloud_whale.jpg" alt="A Cloud Whale above the clouds"></td>
</tr>
</table>

### The end of the road

![A Tempest Engine between two Ionized Capacitors](docs/images/tempest_engine.jpg)

Build a Tempest Engine, fill it with charge, and you choose the weather.

**[The full list, with all the numbers](docs/FEATURES.md)**

## Settings and commands

Every balance number is in `serverconfig/stormcatcher-server.toml`, or in the game from the Mods screen. Operators also
have:

| Command | What it does |
|---|---|
| `/stormcatcher storm [none\|squall\|thunderstorm\|supercell\|tempest]` | Reads or sets the storm |
| `/stormcatcher wind [from strength]` | Reads or sets the wind |
| `/stormcatcher marks <player> [0-7]` | Reads or sets a player's Lichtenberg Marks |
| `/gamerule doStormFronts false` | Makes every storm a plain Thunderstorm |

## Works with

- **JEI**: pages for lightning transmutation and arc smelting, and where to find what can't be crafted.
- **Jade**: charge, cable losses, wind and what each machine is doing.
- **Patchouli**: the Storm Chaser's Almanac.
- **Tech mods**: any FE cable or machine can use the Storm Transformer.

## Building

```bash
./gradlew build              # jar in build/libs/
./gradlew runClient          # dev client (-PquickPlay=<world folder> opens a world straight away)
./gradlew runGameTestServer  # headless server that runs the GameTest suite, then exits
```

Found a bug? [Open an issue](https://github.com/FROSTYTRIX/stormcatcher/issues) with your log and what you were doing.

## License

[MIT](LICENSE)
