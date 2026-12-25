package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

import javax.annotation.Nullable;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

public final class IslandOil {
    public static final Block DEPOSIT = block("oil_deposit");
    private static final Block OIL = block("crude_oil");
    private static final Block FOSSIL = block("fossilstone");

    private static final boolean COMMUNITY = net.neoforged.fml.ModList.get().getModContainerById("tfmg")
            .map(mod -> mod.getModInfo().getVersion().toString().equals("1.3.3a-community")).orElse(false);

    private IslandOil() {}

    private static boolean placeBase(WorldGenLevel level, BlockPos base) {
        if (!level.setBlock(base, DEPOSIT.defaultBlockState(), 2)) return false;
        if (COMMUNITY) {
            var chunk = level.getChunk(base);
            // Use a separate seed for the shared chunk reserve. A LevelChunk was
            // already handled by the block-change hook (including /place).
            if (!(chunk instanceof net.minecraft.world.level.chunk.LevelChunk))
                CommunityOil.reconcile(chunk, RandomSource.create(level.getSeed() ^ chunk.getPos().toLong() ^ 0x31b7e165L));
        }
        return true;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("tfmg", id)).orElseThrow();
    }

    public static boolean active(ServerLevel level) {
        return ActiveSettings.get().enabled(FrontierParams.ISLAND_OIL) && level.dimension() == Level.OVERWORLD
                && FrontierWorlds.terrainOf(level.getChunkSource().randomState()) != null;
    }

    public static boolean allow(boolean well, RandomSource random) {
        var settings = ActiveSettings.get();
        int chance = (int) settings.get(well ? OIL_WELL : OIL_DEPOSIT);
        return settings.enabled(OIL_ENABLED) && (chance == 100 || (chance > 0 && random.nextInt(100) < chance));
    }

    public static boolean writable(WorldGenLevel level, BlockPos pos) {
        if (level instanceof WorldGenRegion region) {
            var center = region.getCenter();
            if (Math.abs((pos.getX() >> 4) - center.x) > 1 || Math.abs((pos.getZ() >> 4) - center.z) > 1) return false;
        }
        return level.ensureCanWrite(pos);
    }

    // Biome modifiers can miss floating terrain. Use a private random stream so
    // the fallback never changes other ore placement or writes to another chunk.
    public static void fillMissing(WorldGenLevel level, ChunkAccess chunk, ChunkGenerator generator) {
        FrontierSettings settings = ActiveSettings.get();
        if (!settings.enabled(OIL_ENABLED) || settings.get(OIL_EXTRA) == 0) return;
        var pos = chunk.getPos();
        BlockPos target = BedrockSearch.target(level.getSeed(), pos.x, pos.z, (int) settings.get(OIL_EXTRA));
        if (target == null) return;
        boolean bedrock = false;
        for (var section : chunk.getSections()) {
            if (section.hasOnlyAir()) continue;
            if (section.maybeHas(state -> state.is(DEPOSIT))) {
                for (int i = 0; i < 4096; i++)
                    if (section.getBlockState(i & 15, i >> 8, (i >> 4) & 15).is(DEPOSIT)) return;
            }
            if (section.maybeHas(state -> state.is(Blocks.BEDROCK))) bedrock = true;
        }
        if (!bedrock) return;
        BlockPos base = anchor(level, target);
        if (base == null || !level.getBlockState(base).is(Blocks.BEDROCK)) return;

        var random = RandomSource.create(level.getSeed() ^ pos.toLong() ^ 0x7f45aab312L);
        boolean well = random.nextInt(100) < settings.get(OIL_WELL_SHARE);
        var feature = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOptional(ResourceLocation.fromNamespaceAndPath("tfmg", well ? "oil_well" : "oil_deposit"));
        if (feature.isEmpty()) return;
        var context = new PlacementContext(level, generator, feature);
        for (var modifier : feature.get().placement()) {
            var id = BuiltInRegistries.PLACEMENT_MODIFIER_TYPE.getKey(modifier.type());
            if ((ResourceLocation.fromNamespaceAndPath("create", "config_filter").equals(id)
                    || ResourceLocation.fromNamespaceAndPath("tfmg", "config_boolean").equals(id))
                    && modifier.getPositions(context, RandomSource.create(level.getSeed()), base).findAny().isEmpty()) return;
        }
        if (well) {
            placeWell(level, base, random);
        } else {
            placeBase(level, base);
        }
    }

    // TFMG supplies -64 as Y. Only X and Z select a column.
    @Nullable
    public static BlockPos anchor(WorldGenLevel level, BlockPos target) {
        if (!writable(level, target.atY(level.getMinBuildHeight()))) return null;
        ChunkAccess chunk = level.getChunk(target);
        var settings = ActiveSettings.get();
        int a = (int) settings.get(OIL_MIN), b = (int) settings.get(OIL_MAX);
        int low = Math.min(a,b), high = Math.max(a,b);
        double radius = settings.get(OIL_RADIUS);
        BedrockSearch search = new BedrockSearch(target);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            var section = chunk.getSection(i);
            if (!section.maybeHas(state -> state.is(Blocks.BEDROCK))) continue;
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            int x0 = chunk.getPos().getMinBlockX();
            int z0 = chunk.getPos().getMinBlockZ();
            for (int y = 0; y < 16; y++) {
                if (bottom + y < low || bottom + y > high) continue;
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        if (section.getBlockState(x, y, z).is(Blocks.BEDROCK)) {
                            pos.set(x0 + x, bottom + y, z0 + z);
                            if (BedrockSearch.outsideRadius(pos, radius)) search.consider(pos);
                        }
                    }
                }
            }
        }
        return search.best();
    }

    // Stop at the first exposed cell. A well must never bridge two stacked islands.
    public static boolean enclosed(WorldGenLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) return false;
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (!level.hasChunkAt(neighbor)) return false;
            var state = level.getBlockState(neighbor);
            if (!state.is(OIL) && !state.isSolidRender(level, neighbor)) return false;
        }
        return true;
    }

    public static boolean deposit(FeaturePlaceContext<?> context) {
        var level = context.level();
        if (!allow(false, context.random())) return false;
        var base = anchor(level, context.origin());
        return base != null && level.getBlockState(base).is(Blocks.BEDROCK)
                && placeBase(level, base);
    }

    public static boolean well(FeaturePlaceContext<?> context) {
        WorldGenLevel level = context.level();
        if (!allow(true, context.random())) return false;
        return placeWell(level, anchor(level, context.origin()), context.random());
    }

    private static boolean placeWell(WorldGenLevel level, @Nullable BlockPos base, RandomSource random) {
        if (base == null || !level.getBlockState(base).is(Blocks.BEDROCK)
                || !placeBase(level, base)) return false;
        // TFMG's desert well normally extends past the surface. Keep it inside this island.
        int limit = base.getY() + (int) ActiveSettings.get().get(OIL_COLUMN);
        for (BlockPos pos = base.above(); pos.getY() <= limit && enclosed(level, pos); pos = pos.above()) {
            if (!level.setBlock(pos, OIL.defaultBlockState(), 2)) break;
            Direction side = Direction.getRandom(random);
            if (side.getAxis().isHorizontal()) {
                BlockPos rim = pos.relative(side);
                if (writable(level, rim) && enclosed(level, rim)) {
                    level.setBlock(rim, FOSSIL.defaultBlockState(), 2);
                }
            }
        }
        return true;
    }
}
