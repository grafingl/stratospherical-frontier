# Changelog

## 2.1.2 — Нефтяные сферы

- С TFMG Community Edition 1.3.3a нефть теперь залегает в камне Верхнего мира сферами диаметром от 5 до 21 блока. Бедрок для них не нужен.
- Сфера состоит из оболочки, жидкой нефти внутри и ядра с запасом для насоса. Чем больше сфера, тем больше запас.
- Новый блок «Сжатая нефть» образует оболочку. Для добычи нужна алмазная кирка или лучше.
- На вкладке «Руда» 17 настроек сфер: шанс, расстояние, глубина, размеры, заполнение, запас и толщина оболочки. Общие значения для всех миров хранятся в `config/strato-oil.toml`.
- Обычные залежи и скважины TFMG CE в Верхнем мире заменены сферами. Для TFMG 1.2.2 всё остаётся по-прежнему.

Сферы появляются только в новых чанках, старые залежи и их запас сохраняются. Перед обновлением сделай копию мира. Замени прежний JAR на клиенте и сервере.

## 2.1.1 Oil 1 — Нефть TFMG Community Edition

- Поддержка нефти TFMG Community Edition 1.3.3a на островах. TFMG 1.2.2 по-прежнему поддерживается.
- У каждого чанка один общий запас нефти, от 1 до 100. Максимум задаёт `depositMaxReserves` в `tfmg-common.toml`.
- Запас пропадает, когда в чанке удалён последний блок залежи.
- Молоток показывает запас нефти в чанке, сканер ищет залежи в загруженных чанках 7 × 7.

Проверка в игре с TFMG CE ещё не проводилась. Перед установкой сделай копию мира. Замени прежний JAR на клиенте и сервере.

## Что изменилось в 2.1.1 Hotfix 1

- Водопады продолжают падать после появления брызг. Потокам над бездной больше не требуется обновление соседнего блока.
- В меню «Эффекты островов» можно выбрать низкое, среднее или высокое качество. Настройка меняет детализацию тумана, дальность частиц и нагрузку при поиске водопадов.
- «Просвет» плавно рассеивает туман только перед твоей камерой от первого лица. Радиус можно выбрать в меню с предпросмотром — 6, 12 или 20 блоков. По умолчанию выбрано 12. Эффект можно отключить. Вокруг других игроков просвет не появляется.
- Генератор повторно использует расчёты для островов и водоёмов в пределах чанка и пропускает пустые секции при расчистке водосбросов.

Версия внутри мода осталась 2.1.1. Замени старый JAR на клиенте и сервере. Настройки эффектов сохраняются локально. Новый мир создавать не нужно.


## 2.1.1 — Oil wells and ore heights

- Added separate TFMG 1.2.2 deposit, desert well and extra oil controls to the Ores tab, including bedrock height, exclusion radius and well column height.
- Added per-ore height overrides from Y −64 to 319, including supported mod ores. Choose uniform or centre-weighted starts.
- New Overworld defaults keep original vein size and attempt counts. Distance scaling and extra abyss clusters are opt-in. Existing saved values are respected.
- Updated Russian and English help, comparisons and server settings tests.

## 2.1 — Skybound Waters

- Added Beta-style terrain, a rare panorama island and experimental support for YUNG’s structures.
- Updated Russian labels, hover and keyboard help, and the illustrated setup guide.

- Added seven special island forms, cliff mines, suspension bridges, abandoned cableways, stilt settlements, dams, waterfall caves and frozen ruins. The Forms tab offers 44 settings with previews.
- Resume suspended water and lava at open edges in new and saved island chunks. Loading an island now schedules normal fluid updates without requiring a block to be broken.
- Added 13 weighted aquatic island types, local water levels, waterfalls into lower basins, spillways, trenches and ocean drains.
- Added coral patches, sea islets, frozen fissures, custom sunken ships and prismarine shrines with loot.
- Added a Water tab with 33 settings, comparisons, map and section previews and English and Russian labels.
- New terrain appears in new chunks. Back up existing worlds before upgrading. Turn off both special islands and water islands to keep the 2.0 terrain layout.

## 2.0

- Added material-specific menu sounds, spring feedback for hover, focus, selection, release and editing, and local Sounds and Springs switches.

- Added a local pixel font for Cyrillic and Latin lettering and brought the world setup controls to Esc → Island effects.

- World controls now use carved stone, wood and grass accents. Slider caps recoil separately from their markers, changed digits bounce and labels respond to input.

- Added spring-loaded controls, smooth wheel scrolling, a layered sky and inertial 3D rotation in world setup. Setting Minecraft screen effects to zero disables the extra motion.
- Render splashes and spray locally on loaded waterfalls from three falling blocks high, including existing worlds and spectator cameras.

- Esc → Island effects: preview and toggle fog, splashes, waterfall mist, cooling lava smoke and the bright void sky locally. Preferences are stored in config/stratospherical/effects.properties. Works with the previous 2.0 server.

- Fixed a startup failure on GLSL compilers that reject redeclaring noise3. If the fog shader fails to load, only volumetric fog is disabled until the next resource reload.

- Added fractured, ring and hollow islands, cave lakes, moss gardens, detached rock fragments and natural stone arches.
- Some villages have an outlying house on an island separated by a fissure.
- Underground structures get irregular, soil-covered islands with trees. Similar islands also form without structures.
- Drifting volumetric fog is visible from above. Adjust its density, elevation, motion and sampling quality in Extra.
- Hover a setting to compare two examples. Hold Shift over its control for the full explanation. Enable advanced options to see every control.
- Added 24 settings for terrain, atmosphere, structures, vegetation, the low sky and TFMG support. New chunks check plants for missing support after decoration.
- Some long waterfalls dissolve into mist and exposed lava streams cool into basalt and pointed dripstone. Streams assigned to pools retain their previous behaviour.
- Includes the sky, foliage and void pool changes from 1.1.7. Use the same build on client and server. Explore fresh chunks for terrain changes.

## 1.1.7

- Added a void pool slider under Extra. At 0% streams drain, at 100% liquids spread across the lowest layer. The default 50% mixes both outcomes in seeded 4×4 patches. Below-world tails are visual only. Use this same build on client and server.

- Lowered the black sky horizon and void fog beneath the lowest islands in the Frontier Overworld.
- Dense cave growth is now limited to roughly one in ten elevation regions outside the central spawn region. Ordinary surface trees remain. Existing chunks keep their vegetation.

## 1.1.6

- Island elevation now changes across gaps. The default neighbour difference is 60 blocks and mountain strength is 22%. Flat worlds keep a narrow height range.
- Low islands can form below high ones independently of structures. Dungeon cover and previews account for both layers.
- TFMG 1.2.2 gets a seeded fallback for chunks with bedrock and no oil deposit. It respects the Create configuration filter.
- Existing chunks are unchanged. Terrain boundaries may be visible where new chunks meet old ones.

## 1.1.5

- Exposed underground complexes on floating islands now generate a single rocky island before surface and ore generation. The rim and underside vary with the world seed. Existing chunks are unchanged.

## 1.1.4

- Coin ore now drops one Spur. Added ten reversible crafting recipes for adjacent Numismatics denominations.
- Island oil deposits no longer require a second rarity roll after the TFMG placement filter.
- Added rock around underground structure pieces on islands and checked spawner room clearance.

## 1.1.3

- Optional [Create: Numismatics coin ore](docs/numismatics.md) in stone and deepslate on islands. One weighted coin per mined block, unaffected by Fortune. Silk Touch returns the ore.

## 1.1.2

- Optional compatibility with the original Create: The Factory Must Grow 1.2.2 on NeoForge 1.21.1. In newly generated island Overworld chunks, oil deposits and desert wells replace actual bedrock at any height. Attempts without bedrock are skipped.
- Surface scanners check the full chunk height for oil. Pumpjacks follow industrial pipes down to the world's build limit.
- Existing chunks are unchanged. See [the setup and verification guide](docs/tfmg.md).

## 1.1.1

- "Bedrock underneath" option: the same single bedrock blocks also appear in the lowest layer of low islands, so bedrock shows from below and on cave ceilings.
- No ash and spore particles floating in the air of forests, taigas, jungles, plains and swamps.
- Settings in plain words: every setting says what lower and higher values (or off and on) do, its range, the value of the chosen world variant and which switch it needs. Long names wrap onto two lines.
- The first island settings are on the Islands tab; file errors say what is wrong and how to fix it.
- Pressing "Use this seed" puts the seed into exported files too; Reset all brings back the variant's name.
- The bedrock ceiling and floor of the floating Nether have no holes.

## 1.1.0

- Biomes from data pack biome mods such as Terralith now appear on the islands: the mod keeps the overworld biome list of the data packs and only replaces the terrain.
- Islands get surface biomes only, with any biome list.
- One island_generation.json file carries settings from the creation screen to a server, optionally with the seed; the server checks it before creating the world. Settings live in config/stratospherical.
- Import, export and settings folder buttons work with that file.
- Floating Nether: islands over the void with a start island at the Nether origin, getting smaller and sparser with distance; Nether biomes, fortresses, bastions and ores stay. Optional lava ocean, bedrock ceiling and floor; ores grow with distance, ancient debris slower.
- Nether tab with its own presets: Floating Nether, Vanilla Nether, Lava Archipelago, Abyss, Huge Nether Continents, Extreme Nether.
- Worlds created before keep their vanilla Nether.
- The spawn is placed on the generated ground, never over a cave opening or a ravine.

## 1.0.0 (Stratospherical Frontier)

- New island generation: a huge continent at spawn, islands getting smaller and further apart with distance, calmer heights.
- Rare bedrock inside the deepslate of very low islands.
- Ore amount growing with distance, with per-ore frequency, vein size and height range; ores from other mods follow the distance too.
- Island generation settings on the world creation screen: presets, pictures, live preview, Russian and English.
- Per-world settings file and a config file for new worlds on servers.
- Block tags moved to the 1.21 folder names, so the mod's stone and moss tags apply again.

## 0.4.1

- Ported the mod to Minecraft 1.21.1 on NeoForge.
- Updated mod metadata for the NeoForge `neoforge.mods.toml` format.
- Updated TerraBlender dependency metadata for the 1.21.1 NeoForge release line.
- Set the visible mod author metadata to Kamilchik.
