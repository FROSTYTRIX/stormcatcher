<img src="src/main/resources/stormcatcher_logo.png" align="right" width="128" alt="">

# Stormcatcher

*Harness the thunderstorm.* A NeoForge mod for Minecraft **1.21.1**, in English and French.

In vanilla, a thunderstorm is a good reason to go to bed. With Stormcatcher it's what you wait for: lightning fuses sand
into glass, fills your batteries and forges your weapons, as long as it doesn't find you first.

- **Storms to read and chase.** Thunderstorms come about three times as often, in four strengths from Squall to
  Tempest. See them coming on a barometer, call them in with a kite, and mind the metal you're wearing.
- **Power from the sky.** Storm Collectors catch lightning and Copper Cable carries the charge to lamps, coils, an Arc
  Furnace and, through a transformer, other mods' machines.
- **Lightning in your hands.** The Stormcaller Hammer chains arcs between foes and calls bolts down from the sky.
  There's also a gauntlet, a throwable lance, a shield that parries with an arc and armour that feeds on strikes.
- **Creatures in the clouds.** Storm Wisps, Sparks and Thunderheads ride in with the thunder, Arc Wraiths with the
  worst of it. High above them all, a singing Cloud Whale sometimes passes by.
- **A guide in the game.** An advancement tree leads the way, and Patchouli adds an illustrated almanac.

## Installing

Stormcatcher needs Minecraft 1.21.1 and [NeoForge](https://neoforged.net) 21.1.172 or newer. Put the jar in the `mods`
folder, on the server and in every player's game. JEI, Jade and Patchouli are optional and well worth adding.

## Getting started

1. Mine fulgurite veins in a desert or beach → **Storm Collector**, **Storm Barometer**.
2. Wait for rain or, better, a thunderstorm. Bottle the charge → **Bottled Lightning**.
3. Thunderstorms bring **Storm Wisps** → **Static Essence** (unlocks the hammer recipe).
4. Polished Fulgurite ×4 + Bottled Lightning + Static Essence + Lightning Rod → **Stormcaller Hammer**.

## Content

| Thing | What it does |
|---|---|
| **Fulgurite** (block) | Forms where lightning hits sand or red sand, in a downward cone. Also generates in veins under deserts, beaches and badlands. Drops 1-3 shards (Fortune, Silk Touch). |
| **Fulgurite geodes** | Generate underground in deserts, badlands and beaches, in shells of polished fulgurite, tuff and smooth basalt. Their **Budding Fulgurite** never grows on its own: every strike within 32 blocks (or grounded by a Grounding Rod nearby) grows buds into clusters, which drop 4 shards. |
| **Polished Fulgurite** | 4 shards. Faintly glowing building block (light 4), reversible into 4 shards. |
| **Fulgurite building set** | Polished fulgurite stairs, slab and wall; Fulgurite Bricks with stairs, slab and wall; Chiseled Fulgurite (glows); smoky, translucent Fulgurite Glass (smelt raw fulgurite) and panes. Crafting and stonecutter recipes. |
| **Storm Collector** | Under open, rainy sky it slowly gains charge. In a thunderstorm it calls (harmless) lightning onto itself for +4. Nearby natural lightning also charges it. Glass bottle → Bottled Lightning; hammer → recharge; Static Essence → +2. Comparator output, light grows with charge, keeps its charge when mined. |
| **Storm Array** | A Storm Collector with a **Fulgurite Lens** on top and a lightning rod on each diagonal corner: double capacity, and it calls lightning and gathers rain twice as often. |
| **Storm Barometer** | Redstone 0 / 7 / 15 for clear / rain / thunder; comparators read air **pressure** (15 settled, falling as rain nears, 1 under a Tempest). Right-click for a forecast that names the storm's tier. Sneak-use reports how far away and how long ago the last nearby strike fell. |
| **Bottled Lightning** | Throwable (and dispensable) real lightning strike. Combine with sand to farm fulgurite. |
| **Stormcaller Hammer** | 8 damage, 1024 durability, stores up to 5 charge. Charged hits arc to up to 4 nearby hostiles and apply Static Charge. Hitting a Static-Charged target **overloads** it. Use spends 2 charge to call lightning (48 blocks). The wielder is immune to lightning, and natural lightning fully recharges the hammer. Sneak-use: **Stormstep**, a spinning dash (1 charge). A charged hit while falling 2.5+ blocks: **Thunderclap**, a shockwave that arcs into every hostile around the target (1 more charge, harder the further you fell) and cancels your fall. |
| **Storm Wisp** (mob) | Floats in during thunderstorms, fires Static Bolts, is healed and empowered by lightning, fades when the storm passes. Drops Static Essence. |
| **Spark** (mob) | Small, fast swarms (3-5) in Thunderstorms and worse. Each touch zaps and stacks Static Charge. |
| **Ball Lightning** (mob) | Sometimes left behind by Supercell and Tempest strikes. Drifts toward anyone wearing metal and detonates on contact or when hit in melee. Shoot it. |
| **Meteorologist** (villager) | Works at a Storm Barometer. Buys copper, fulgurite and Static Essence; sells barometers, kites, Bottled Lightning, detectors, Leyden Jars, Grounding Rods and, at Master, storm enchantment books. Wandering traders may carry kites and Bottled Lightning. |
| **Potions** | Awkward + Fulgurite Shard: *Grounding* (redstone: longer). Awkward + Static Essence: *Static Charge* (glowstone: stronger), best splashed or tipped on arrows. The **Grounded** effect blocks Static Charge, stops lightning seeking your metal and halves static damage. Awkward + Charged Copper Ingot: *Conductivity* (redstone: longer, glowstone: stronger): faster movement and mining, but each level counts as two pieces of metal gear for lightning and Ball Lightning. |
| **Static Charge** (effect) | Stacks I → II → III; one more stack **overloads** (burst damage). Slows, shorts out while wet, electrifies everything else in the same water, and jumps to neighbours (twice as far in rain). |
| **Grounding Rod** | Natural lightning within 24 blocks is drawn harmlessly onto the rod: no fires, no damage. A Storm Collector touching it banks every intercepted strike. Drains Static Charge from creatures within 4 blocks. |
| **Arc Lamp** | Burns storm charge for light 15; while lit, no monster spawns naturally within 24 blocks. Holds 8 charge, burns one every two minutes, refuels from a touching charge source (Storm Collector, Capacitor Bank, Van de Graaff Generator), through Copper Cable, or from a Leyden Jar. |
| **Capacitor Bank** | Stores 64 charge. Draws 2 charge every half second from touching collectors and generators; stacked banks let charge settle downward, so towers fill from the bottom, and lamps and coils draw from any bank. Redstone locks a bank. Comparator output; keeps its charge when mined. |
| **Van de Graaff Generator** | Charge without a storm: use it to turn the crank (at most 5 turns a second). Every 20 turns rub up 1 charge (4 max on the dome), and each turn costs a little hunger: about 1.5 food points per charge. A starving player can't crank. |
| **Electromagnet** | Use to switch on. Carried, it pulls loose items and experience within 8 blocks to your feet (never the items you threw away yourself). Holds 16 charge, one charge per 30 seconds of pulling. |
| **Galvanic Pickaxe** | Iron-tier pickaxe that stores 16 charge. Mining an ore (`#c:ores`) breaks the whole connected vein, up to 32 blocks, for 1 charge (each block still wears the pickaxe). Sneak to mine one block. |
| **Ball Lightning in a Jar** | Catch a wild Ball Lightning with a glass bottle. Uncork it and the tame orb hunts monsters for 10 seconds, then bursts, sparing players and animals. |
| **Strike Compass** | Compass + 4 fulgurite shards. Points at the most recent lightning strike within 256 blocks (last 10 minutes); spins when there is none. |
| **Cloud in a Bottle** | Use a glass bottle at cloud height (y 192+) or under a Supercell/Tempest sky. Carried, it gives one extra jump in mid-air per flight (let go of jump, then press it again). The jump resets your fall, so using it near the ground means a safe landing. |
| **Nimbus** | 4 Clouds in a Bottle → 4 blocks of solid cloud (the bottles come back). Landing on it never hurts, from any height. |
| **Tesla Coil** | Spends storm charge zapping the nearest visible monster within 8 blocks (4 damage + Static Charge; four zaps per charge). Refuels from a touching charge source or a Leyden Jar; redstone switches it off; under a thundering sky it fires twice as fast, forks to two targets and costs nothing. Comparator output. |
| **Electrified Cauldron** | Natural lightning within 2 blocks electrifies water cauldrons. Each level charges one dip: +2 charge into a Leyden Jar or hammer, or a copper ingot into a Charged Copper Ingot. Climbing in stacks Static Charge; the charge leaks away after a few minutes. |
| **Storm-Tilled Soil** | Strikes turn nearby farmland nitrogen-rich: each of its random ticks grows the crop on top one stage, eight times, then it is plain farmland again. |
| **Hail** | Supercells and Tempests hail around players: each stone deals half a heart (a quarter on Easy, more on Hard, nothing on Peaceful), unless a helmet (which chips), a roof or a tree is in the way. Some leave a **Hailstone**: throw it, or pack four into ice. Dropped hailstones melt within a minute. |
| **Thunder Charge** | Wind charge + Bottled Lightning. Bursts exactly like a wind charge, then calls (artificial) lightning onto the burst. Dispensable. |
| **Conductor Armor** | Charged-copper armour. Helmet: storm lightning seeking you gives a 2-second warning and falls where you stood. Chestplate: stores 8 charge and feeds a held hammer. Leggings: +15% speed while the chestplate holds charge. Boots: every 40 blocks walked on copper charge the chestplate. Full set (**Faraday Suit**): lightning-proof, natural strikes add 4 charge, melee attackers get Static Charged. It is copper, so lightning seeks it out. |
| **Tesla Gauntlet** | Hold use to fire a 12-block arc that zaps (3 damage + Static Charge, forking to one more hostile) whatever it touches, every half second. 1 charge per second of firing. |
| **Storm Rocket** | Firework Rocket + Static Essence (flight and stars kept): calls an artificial bolt where it bursts. Fire it from a crossbow for lightning artillery. |
| **Electro-Fishing Snare** | Placed underwater, it spends 1 charge every 30 seconds to stun fish (one roll of the fishing fish table floats up). Anything else swimming within 3 blocks gets Static Charged. Draws from touching charge sources or a Leyden Jar. |
| **Storm Transformer** | NeoForge Energy bridge: turns charge from touching collectors, banks and generators into 10,000 FE each (configurable), pushes up to 1,000 FE/t into touching machines and can be pulled from on every side. |
| **Plasma Globe** | Decorative, light 8. Violet filaments wander and reach for the nearest player; touching it arcs to your hand. |
| **Thunderstruck wood** | Lightning chars the trunk of any tree it hits into glowing Thunderstruck Logs. Only real trees burn (natural leaves near the strike), so log cabins are spared (`charTrees` turns charring off). Full set: log, wood, stripped log and wood, planks, stairs, slab, fence, fence gate, door, trapdoor, button, pressure plate. Charred dead trunks also stand in plains, forests, savannas and meadows. |
| **Static Mite** (mob) | Silverfish-like pest that a strike sometimes wakes in a fulgurite geode. It drains Storm Collectors, banks and generators, and its bite drains the charge you carry. Grounding Rods within 8 blocks shock it. |
| **Glasscrab** (mob) | Beach crab with a fulgurite-glass shell. Tempt and breed it with fulgurite shards; after every thunderstorm it molts 1-2 shards. |
| **Thunderhead** (mob) | A small storm cloud (Thunderstorms and worse) that hovers 6 blocks above its target and rains on it. Every 5-8 seconds it marks the spot where you stand with sparks; 2 seconds later lightning falls there, so keep moving. Its bolts pay nothing out. Drops 1-2 Nimbus and sometimes Static Essence. |
| **Arc Wraith** (mob) | Elite Wisp of Supercells and Tempests: 40 health, and an instant arc (5 damage + Static Charge) that forks to two more creatures nearby. Drops 2-4 Static Essence. |
| **Copper Cable** (Storm Grid) | 3 copper ingots → 6. Joins charge sources (collectors, banks, generators) to the machines that burn charge (lamps, coils, snares, transformers, the Arc Furnace) over up to 128 cables. Bare cable oxidizes over time and oxidized cable leaks charge on the way (up to 75% when fully weathered): wax it with honeycomb, scrape it with an axe, or let lightning within 8 blocks clean it back to new. |
| **Arc Furnace** | Smelts with charge instead of fuel: one charge is 8 sparks, plain smelting costs 1 spark per item (half a second each). Its own `stormcatcher:arc_smelting` recipes fuse what a furnace can't: sand → Fulgurite Glass, sandstone → Glassed Sandstone, scorched sand → fulgurite, copper ingot → Charged Copper Ingot. Holds 16 charge, refuels from touching sources, cables or charge items. Hoppers feed it from above and the sides and empty it from below. |
| **Conductive Arrow** | 8 arrows + a Charged Copper Ingot → 8. Two of your arrows stuck within 8 blocks of each other snap an arc between them: a tripwire that zaps whatever crosses it (3 damage + Static Charge) every half second. You can step through your own wires. |
| **Arc Eel** (mob) | Surfaces in oceans during thunderstorms. Every 2 seconds it electrifies the water around it (4 blocks), Static-Charging every swimmer; hitting it by hand while in the water shocks you. Immune to shocks, arcs and Static Charge (only real lightning hurts it). Bucketable; sometimes drops Static Essence. |
| **Tempest Maul** | Smithing: Stormcaller Hammer + **Tempest Core** (dropped by Arc Wraiths a player kills during a Tempest) + netherite ingot. Everything the hammer does, 12 charge. Hold use to fly along your look, spinning through foes (1 charge per second). Sneak-use: **Sky Barrage**, five bolts on and around the spot you aim at (4 charge). |
| **Shock Fence** | Copper and redstone fence. While powered by redstone it zaps monsters touching it every half second (2 damage, knockback, Static Charge) and leaves animals alone. |
| **Scorched Sand / Glassed Sandstone** | Sand that a strike grazed without fusing may turn into blackened Scorched Sand (it falls; smelt it back to glass). Arc-smelted sandstone becomes Glassed Sandstone, with stairs, slab and wall. |
| **Raincloud Crown** | A little storm cloud worn on the head. It rains on you, gains a charge every 30 seconds of real rain (8 max). Hit a creature and the cloud marks it for 10 seconds, arcing into it every 2 seconds (4 damage + Static Charge, 1 charge each). |
| **Storm Anvil** | Lay a weapon, tool or armour piece on it. Natural lightning within 16 blocks makes it glow for 2 seconds: strike it with a Stormcaller Hammer (or Tempest Maul) in that window and the gear is **Thunderforged** with a random trait. Weapons: *Charged* (+2 damage) or *Swift* (+0.4 attack speed); armour: *Insulated* (+1 toughness) or *Fleet* (+5% speed); tools: *Galvanic* (+25% mining speed) or *Long Arc* (+1 reach). One trait per item. |
| **Wind** | One wind for the whole world, shifting every few minutes and whenever the weather turns: a breeze in fair weather, strong in rain, a gale in a Supercell or Tempest. Arrows, tridents and thrown items drift downwind under open sky, and elytra flyers ride tailwinds and fight headwinds. `/stormcatcher wind [from strength]` reads or sets it. |
| **Weather Vane** | Points into the wind under open sky. Gives a redstone signal as strong as the wind; a comparator reads its heading (1 north, 3 north-east, 5 east... 15 north-west). |
| **Aeolian Turbine** | Wool sails on a charged-copper spindle: slow charge with no storm. One charge per 4 minutes in full wind at y 128+ (`turbineSecondsPerCharge`), less lower down and in light wind, halved for every other turbine within 4 blocks, nothing under a roof. Holds 8; cables, banks and machines draw from it. |
| **Fulgur Lance** | A throwable fulgurite spear (8 damage thrown, 7 in melee). Stuck under open sky, it is a temporary lightning rod: natural lightning within 32 blocks bends onto it (not off a real lightning rod). Steer strikes onto sand, onto a creeper, or away from yourself; each strike wears it. |
| **Storm Shield** | Raise it just in time and the block is a parry: 1 charge (up to 4) and an arc back into the attacker. Sneak-hit with it in your off hand for a Discharge Bash: +2 damage per charge and a hard shove. Its charge is its own. |
| **Magnetite / Magnet Boots** | Lightning magnetizes dropped iron ingots into Magnetite (50%). Iron boots + 4 Magnetite: walk straight up walls of iron blocks, bars, doors, anvils and cauldrons (`#stormcatcher:magnetic`), sneak to cling; touching one cancels your fall. |
| **Grounding Boots** | Phantom membrane and wool: barely armour, but grounded (no Static Charge, never sought by lightning) and insulating. |
| **Stormglass Spyglass** | Storm spirits in view glow through the rain, and the creature under the crosshair is painted for 20 seconds: your hammer's (or maul's) call-lightning then strikes it at any range. |
| **Static Gloves** | Held, they soak up your dry static as charge (4 max) and let you touch iron doors safely; use to pour it into your Leyden Jars. Bare-handed, a charged player touching an iron or copper door gets a little zap. |
| **Leyden Jar block** | Sneak-use a jar on the ground to set it down, up to four to a block. They act as one charge buffer for cables and machines; use a jar on them to fill it, an empty hand picks one back up. |
| **Electrified Copper Door** | Opens by hand; redstone electrifies it instead of opening it, and it shocks monsters pressing against it. |
| **Rain Condenser** | A copper basin that gathers water: a bucket per 20 seconds of rain, slowly from dew on clear nights (deserts too). Buckets, bottles and pipes take from it. |
| **Fulgurite Tiles and Pillar** | Tiles with stairs, slab and wall, and a glowing pillar. Fulgurite glass and panes now flicker with light when lightning strikes nearby. |
| **Scorched Stone** | Strikes burn Lichtenberg figures into bare stone as well as grass; they weather away (hand-placed ones stay). |
| **Fulgurite trim / Storm Armor Trim** | Fulgurite shards are an armour trim material (glassy cyan). The Storm Armor Trim template sometimes drops from Arc Wraiths killed by a player. |
| **Static Bees** | Bees struck by lightning become Static Bees: their sting Static-Charges, and during thunderstorms their hive grows a nearby crop per static bee every 5 seconds. |
| **Storm-wary animals** | In thunderstorms tamed wolves whine and stay close to their owner, cats and farm animals head for cover, and parrots fret even before the storm breaks (`stormWaryAnimals`). |
| **Charge leakage** | Charged gear left away from you (in a chest, a frame, on the ground) leaks 1 charge per in-game day. Leyden Jars are insulated (`chargeLeakage`). |
| **Tempest Engine** | Late-game weather control around a Tempest Core. Pick a mode, feed it charge, pulse it with redstone: clear skies 16, rain 8, thunderstorm 32, supercell 64, Tempest 128. Needs open sky in the overworld, and every engine then rests for a day (`tempestEngineCooldown`). |
| **Storm Tome** | Book + Static Essence = Static Tome; natural lightning turns it into a Storm Tome, which reads (use) into an enchanted book with a random storm enchantment (`#stormcatcher:storm_tome`). |
| **Galvanized Iron** | Arc-smelted iron (4 sparks). One galvanized ingot + one piece of metal gear in a crafting grid coats it: galvanized gear no longer draws lightning. |
| **Electrified Copper Trapdoor** | Opens by hand; redstone electrifies it, and it shocks monsters standing on or against it. |
| **Channeling drowned** | A drowned that rises with a trident after a lightning strike now carries Channeling. |
| **Strike risk display** | The Conductor Helmet shows your current chance of being struck (none / low / moderate / high / extreme) in the top-left corner. Clients now learn the storm's tier. |
| **Storm warnings** | Villagers caught outdoors in a thunderstorm, or in the minutes before one, walk home to their beds (`stormWaryAnimals`). |
| **Storm chaser's caches** | Rarely, a lightning-split trunk with a chest of storm gear and notes stands on scorched ground where struck trees grow. |
| **Buried relics** | Fulgurite stubs in desert and beach sand mark suspicious sand with storm relics (shards, essence, lenses, the Storm trim template...). |
| **Cloud Layer** | Banks of solid Nimbus drift between y 192 and 224 over the whole overworld. |
| **Thunderpeaks** | Jagged, frozen and stony peaks draw extra lightning in every thunderstorm. |
| **Tuned Strike Compass** | Strike Compass + fulgurite shard: it points at the nearest fulgurite within 48 blocks instead of the latest strike. |
| **Recall** (enchantment) | Hammer and maul: a held press throws the weapon; it strikes, calls a bolt for one charge and flies back. A tap still calls lightning (or, sneaking with the maul, the barrage). |
| **Bolt Beacons** | Ring a Tuning Fork on two beacons to link them; use one to ride a bolt to the other. One charge per 64 blocks, free under a thundering open sky. |
| **Treadmill** | Its belt matches the pace of whoever walks forward on it, player or creature, and holds them mid-belt; anything that stops slowly rides off the back. A player walking it (or a creature kept on it) makes one charge every 3 minutes (`treadmillSecondsPerCharge`), a sprinting player twice as fast; use it (or look at it with Jade) to see the progress. |
| **Spark Gap** | On a redstone pulse, dumps charge from touching sources (or cables) into the nearest monsters: one 6-damage arc per charge. |
| **Void storms** | Every so often violet void storms bring lightning to the End's outer islands (`voidStorms`); all lightning in the End is drawn violet. |
| **Storm Chaser's Almanac** | With Patchouli installed, a book + a fulgurite shard make an in-game guide to all of the above (English and French). |
| **Insulated gear** | Any charged gear (not jars) + a Fulgurite Glass Pane in a crafting grid: lined with fulgurite glass, it never leaks charge. |
| **Magnetic pulse** | Sneak-use the Electromagnet: for one charge, every creature wearing or holding metal within 10 blocks is yanked toward you. |
| **Static Sheep / Static Wool** | Struck sheep become Static Sheep (they crackle); shearing one gives 1-3 Static Wool, a glowing wool that builds dry static twice as fast underfoot. |
| **Plasma Core / Ionized Capacitor** | The Ionized tier: natural lightning striking a Ball Lightning Jar on the ground during a Supercell or Tempest fuses a Plasma Core. Built into a Capacitor Bank, it makes an Ionized Capacitor (256 charge, stacks with banks). Transmutation recipes can now require a storm tier (`min_tier`). |
| **Tempest Elemental** | The Storm's Wrath in a Tempest is led by this giant wraith (120 health): it lashes like a wraith and calls bolts onto the spot where its target stands. Always drops a Tempest Core. |
| **Tesla Tower / Receiver** | Wireless charge: a tower beams up to 4 charge a second to its linked receiver within 256 blocks, losing a quarter in the air. Link them with a Tuning Fork. |
| **Strike maps** | A filled map held in the hand marks the lightning that fell on it in the last ten minutes. |
| **Storm Society journals** | Four lore journals (written books, translated) in storm chaser's caches and buried relics. |
| **Storm Chart** | Map + barometer: use it to read the forecast, the wind and the last strike nearby. Meteorologists sell it. |
| **Glassed Dunes** | Patches of desert glassed by countless strikes: scorched sand, fulgurite, glassed sandstone and fulgurite tubes. |
| **Stormscars** | Old strike craters in meadows and plains: fulgurite and coarse dirt, charred stumps and Lichtenberg scars that never heal. |
| **Struck tree roots** | Lightning-struck trees now have fulgurite fused into the dirt beneath them. |
| **Static seeks metal** | Spreading Static Charge jumps first to a creature wearing or holding metal, from twice as far. |
| **Gathering gloom** | In the last minutes before a thunderstorm the overworld's fog and horizon darken step by step. |
| **Cloud Whale** | A peaceful sky leviathan that crosses the Cloud Layer (y 190-230), trailing rain. Listen for its song: one passes over now and then, high enough to miss if you don't look up. In a thunderstorm its wake sometimes sends lightning down, to a lightning rod if one is near. Shear its back for Nimbus. |
| **Advancements** | A tree that doubles as a guide: four paths from the first fulgurite (the Storm Grid, from collector to Ionized Capacitor; storms, from the kite to the Tempest Core and Maul; conductor gear and galvanizing; the sky), each description hinting at how to get there. Challenges: *Lightning in a Jar*, *Human Lightning Rod* (struck 100 times, tracked by the new *Times Struck by Lightning* statistic), *Eye of the Tempest*, *Fern-Scarred* (7 Lichtenberg Marks), *Electrocuted a Whole Pond*, *Supercell Survivor* and *Weather Maker*, plus *Lightning Express* for a first Bolt Beacon ride and *Calling the Thunder* for a storm called in with a kite. |
| **Lichtenberg Marks** | Survive a natural strike while protected (hammer, Conductivity, Thunderous or marks) and a fern-shaped scar blooms on your skin, at most one every 5 minutes, up to 7. Marks survive death and unlock: **1** Storm Sight (night vision while it thunders), **3** lightning can't hurt you, **5** Static Aura (melee attackers are Static Charged), **7** Arcing Fists (+4 bare-handed damage, arcs to two monsters). Other players see your scars, which glow during storms. |
| **Thunderbolt Banner Pattern** | Paper + fulgurite shard. A loom pattern for banners and shields. |
| **Lightning Detector** | Redstone pulse for every strike within 64 blocks: 15 right beside it, fading to 1 at the edge of range. |
| **Lightning Transmutation** | Dropped items struck by lightning transform, driven by the `stormcatcher:lightning_transmutation` recipe type (`ingredient`, `result`, optional `chance` and `natural_only`). Built in: copper ingot → Charged Copper Ingot, glass bottle → Bottled Lightning (natural lightning only), sand → fulgurite, raw ores flash-smelted, clay → brick. |
| **Leyden Jar** | Portable battery (16 charge). Fill at a collector, sneak-use to pour back. Carried, it refills a held hammer and catches kite strikes. Use to discharge into nearby hostiles. Like every item that holds charge, it shows a cyan charge bar in inventories, always visible (gear that also wears out shows it a row above its durability bar). |
| **Storm Kite** | Fly it in plain rain and it calls the thunder in: after a minute aloft (`kiteSeedSeconds`) the rain turns into a thunderstorm, with distant thunder and a darkening sky on the way, unless every kite comes down first (once per rain). Fly it in a thunderstorm and it draws real lightning. The charge runs down the string into your Leyden Jars, then a held hammer, and otherwise into you. |
| **Enchantments** (data-driven) | **Arcing** (weapons: chance to Static Charge), **Conductivity** (chestplate: lightning-proof, strikes bank charge; iron, chainmail or golden boots: dry static), **Grounded** (boots: immune to Static Charge), **Capacitance** (hammer +1 / jar +8 capacity), **Thunderous** (mace, treasure: rainy smashes call lightning), **Stormborn** (trident, treasure: Channeling in plain rain). |

**Storm fronts.** Thunderstorms come about three times as often as in vanilla, where they need the rain and thunder
timers to line up (one storm every 17 in-game days on average): here one rain in two brings thunder
(`thunderstormChance`), and `clearWeatherScale` can shorten the clear spells between rains. Every thunderstorm rolls a
tier: *Squall* (30%), *Thunderstorm* (45%), *Supercell* (20%) or
*Tempest* (5%). The tier scales collector, kite and conductive strikes and hammer charging (x0.5 / x1 / x2 / x3), storm
spirit spawns, and adds extra lightning around players in Supercells and Tempests. During a storm, players in the open
wearing or holding `#stormcatcher:conductive_gear` (iron, chainmail and gold armor and tools, tridents, maces...), or
other mods' armour and tools mended with an ingot (unless tagged `#stormcatcher:non_conductive_gear`), draw lightning.
The metal crackles first: get under cover within a second and the bolt fizzles. It never happens on Peaceful, half as
often on Easy and half again as often on Hard; Grounded boots make you safe. Lightning near `#stormcatcher:storm_fertilized` crops acts like bone meal, and strikes burn branching Lichtenberg
figures into grass that heal over a few minutes (hand-placed Scorched Grass stays). Struck iron golems become
overcharged, struck sheep grow light-blue static fleece, a horse struck by natural lightning becomes a faster,
lightning-proof **Stormsteed**, and a drowned struck by natural lightning has a 30% chance to rise with a trident (rolled
once per bolt). Other horses near a strike may rear and throw their rider, and phantoms never spawn while it thunders. In the last
three minutes before a thunderstorm, distant thunder rolls in, closer and more often as it nears. Riptide in a
thunderstorm becomes a bolt-dash that arcs through every monster you spin past.
Fishing in a thunderstorm brings up storm loot one catch in twenty. Sprinting across wool or carpet in dry weather, in
metal boots enchanted with Conductivity, builds static that your next melee hit discharges. Fulgurite tubes stand on
desert and beach sand. Thunder reaches you at the speed of sound (client option `thunderDelay`).
Leather armour insulates: each piece cancels one piece of metal for lightning targeting and gives a 25% chance to
shrug off Static Charge. A roof of copper grates is a Faraday cage: nothing under it can be struck or Static Charged.
Struck breezes become Storm Breezes (their wind charges carry static), struck allays become faster Charged Allays,
and overloading a creeper charges it. Ominous vaults may hold storm loot, and a breeze rod + Bottled Lightning make 4
Thunder Charges. Elytra flights through storm rain ride updrafts. Greed has a cost: during a Supercell or Tempest, a
player near 12 or more Storm Collectors (a Storm Array counts double; `wrathThreshold`) may suffer the **Storm's Wrath**,
two or three Arc Wraiths descending on the collectors (at most once every 10 minutes; `stormsWrath` turns it off). In the Nether, ash storms bring dry lightning to the
basalt deltas every so often. Polished fulgurite works as a beacon base.
Operators can use `/stormcatcher storm [none|squall|thunderstorm|supercell|tempest]`,
`/stormcatcher marks <player> [0-7]`, `/stormcatcher wind [from strength]` and `/gamerule doStormFronts false` (every storm a plain
Thunderstorm).

Only *natural* lightning pays out charge: bolts made from stored charge (Bottled Lightning, the hammer) or called by
players (Channeling, Thunderous) still fuse fulgurite and transmute items, but never charge collectors, jars or hammers.

Every balance number lives in `serverconfig/stormcatcher-server.toml` and is editable in-game from the Mods screen.

## Optional integrations

- **Tech mods**: the Storm Transformer exposes NeoForge Energy, so any FE cable or machine can use storm charge.
- **Patchouli**: the *Storm Chaser's Almanac* (book + fulgurite shard), 30 entries in six chapters, with recipes, creature
  pages and a Storm Array you can project into the world.
- **JEI**: a *Lightning Transmutation* category lists every transmutation recipe with its chance and conditions, and an
  *Arc Smelting* category shows the Arc Furnace's recipes and their spark cost. Galvanizing, insulating and Storm Rockets
  show as ordinary crafting recipes, and info pages say where to find what no recipe makes.
- **Jade**: Storm Collector, Tesla Coil, Capacitor Bank, Van de Graaff Generator, Electro-Fishing Snare, Arc Furnace,
  Aeolian Turbine, Leyden Jar block, Tempest Engine, Treadmill, Bolt Beacon, Tesla Tower and Receiver and Ionized
  Capacitor charge, barometer reading and Lightning Detector signal; also crank progress, complete Storm Arrays, each
  cable's oxidation and its line's losses, the Weather Vane's wind, the gear on a Storm Anvil, an Electrified Cauldron's
  dips, Storm-Tilled Soil's nitrogen and a Tempest Engine's mode and rest. The Rain Condenser's water shows through
  Jade's own fluid display.

## Building

```bash
./gradlew build              # jar in build/libs/
./gradlew runClient          # dev client (-PquickPlay=<world folder> opens a world straight away)
./gradlew runGameTestServer  # headless server that runs the GameTest suite, then exits
```

On GitHub, `.github/workflows/build.yml` builds the mod and runs the GameTests on every push to `main` and every pull
request; the jar can be downloaded from the run's page.

The 161 GameTests (`gametest/`) cover fulgurite fusion, collector charging/bottling/loot, the barometer and its pressure,
hammer arcs and overloads, lightning immunity, every storm spirit, transmutation, the Leyden Jar, the Storm Kite, every
enchantment, Static Charge stacking and water conduction, the Grounding Rod, the Lightning Detector, storm tiers,
conductive targeting, geode growth and generation, crop fertilizing, the Meteorologist, storm potions, the Grounded
effect, scorch marks, the building set, thunder timing, the Strike Compass, Cloud in a Bottle (including its jump-key
handling), the Arc Lamp, lightning transformations, fulgurite tubes, the banner pattern, storm fishing, dry static,
once-per-bolt lightning rolls, Stormsteeds and spooked horses, grounded phantoms, the Tesla Coil, the
Electrified Cauldron, Storm-Tilled Soil, Nimbus, hail, the Thunder Charge, the Arc Wraith, Lichtenberg Marks, Capacitor
Banks, the Van de Graaff Generator, the Electromagnet, the Galvanic Pickaxe, the Thunderhead, Ball Lightning in a Jar,
the Potion of Conductivity, storm foreshadowing, the riptide bolt-dash, the storm advancements, insulation, Faraday
cages, Stormstep and Thunderclap, Storm Arrays, the barometer's strike report, the Faraday Suit, the Tesla Gauntlet,
Storm Rockets, the Electro-Fishing Snare, the Storm Transformer, Thunderstruck wood and struck trees, Static Mites,
Glasscrabs, Storm Breezes, Charged Allays and charged creepers, ominous vault loot, updrafts, ash storms, the
doStormFronts gamerule, the decorative blocks, Copper Cable and its oxidation, the Arc Furnace, Conductive Arrows, the Arc
Eel, the Tempest Maul, the Shock Fence, Scorched Sand and Glassed Sandstone, the Raincloud Crown, the Storm Anvil and
the Storm's Wrath, the wind and projectile drift, the Weather Vane, the Aeolian Turbine, the Fulgur Lance, the Rain
Condenser, flickering glass, scorched stone, Static Bees, storm-wary animals, the Tempest Engine, the Storm Shield,
Magnet and Grounding Boots, the Stormglass Spyglass, Static Gloves, Leyden Jar blocks, the Electrified Copper Door, the
fulgurite tiles and pillar, the trims, Magnetite, charge leakage, the Storm Tome, galvanizing, the Electrified Trapdoor,
Channeling drowned, strike risk, Recall throws, Bolt Beacons, the tuned compass, the Treadmill, the Spark Gap, storm
warnings, storm chaser's caches, buried relics, the Cloud Layer, void storms,
thunderpeaks, the new challenges, the almanac recipe, insulated gear, the magnetic pulse, Static Sheep, the Ionized
Capacitor, the Tempest Elemental, Tesla Towers, strike maps, the journals and the Storm Chart, the Glassed Dunes,
Stormscars, struck-tree roots, static seeking metal, the gathering gloom and the Cloud Whale.
In a dev client, run `/test runall`.

Textures, the logo and the GameTest platform are generated: edit `tools/generate_assets.py` and run
`python3 tools/generate_assets.py` (standard library only), or paint over the PNGs in
`src/main/resources/assets/stormcatcher/textures/`. The generator only writes textures that don't exist yet, so painted
ones are safe; `--force` regenerates everything.

`TEXTURE_GUIDE.md` describes every block, item and creature texture: what it is, its size and which pixels each model
shows. `python3 tools/uv_templates.py` (needs Pillow) draws UV templates of the shaped models into `texture_templates/`.

The sounds are synthesized too: `python3 tools/generate_sounds.py` (needs numpy and `oggenc`) writes
`src/main/resources/assets/stormcatcher/sounds/`. Name the ones to redo, for example `generate_sounds.py arc crank`.

## License

[MIT](LICENSE)
