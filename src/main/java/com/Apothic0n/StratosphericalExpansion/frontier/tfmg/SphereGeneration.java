package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import com.Apothic0n.StratosphericalExpansion.core.objects.StratoBlocks;
import com.drmangotea.tfmg.content.world.placement_modifier.BooleanConfigPlacementModifier;
import com.drmangotea.tfmg.content.world.resevoir.FluidReservoir;
import com.drmangotea.tfmg.registry.TFMGDataAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.Random;
import static com.Apothic0n.StratosphericalExpansion.frontier.tfmg.SphereConfig.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

public final class SphereGeneration {
    private SphereGeneration() {}
    private static final ThreadLocal<Integer> SIZE = ThreadLocal.withInitial(() -> -1);
    public static int currentTier() { return SIZE.get(); }

    public static void generate(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (level.getLevel().dimension() != Level.OVERWORLD || !SphereConfig.enabled()) return;
        var toggle = BooleanConfigPlacementModifier.OPTIONS.get(ResourceLocation.parse("tfmg:oil_deposits"));
        if (toggle != null && !toggle.getAsBoolean()) return;
        var pos = chunk.getPos();
        long seed = SphereMath.seed(level.getSeed(), pos.x, pos.z);
        Random random = new Random(seed ^ 0x42ae5297L);
        if (random.nextInt(100) >= effective(SPHERE_CHANCE, CHANCE)) return;
        int a = effective(SPHERE_MIN_DIAMETER, MIN), b = effective(SPHERE_MAX_DIAMETER, MAX);
        if (!SphereMath.selected(level.getSeed(), pos.x, pos.z, Math.max(effective(SPHERE_SPACING, SphereConfig.SPACING), Math.max(a,b)+2))) return;
        int r = SphereMath.radius(random, a, b, new int[]{effective(SPHERE_SMALL_WEIGHT, WEIGHTS[0]), effective(SPHERE_MEDIUM_WEIGHT, WEIGHTS[1]), effective(SPHERE_LARGE_WEIGHT, WEIGHTS[2])});
        if (r == 0 || chunk.hasData(TFMGDataAttachments.FLUID_RESERVOIR)) return;
        int x = pos.getMinBlockX()+8, z = pos.getMinBlockZ()+8;
        int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z)-1;
        int d1 = effective(SPHERE_MIN_DEPTH, SHALLOW), d2 = effective(SPHERE_MAX_DEPTH, DEEP);
        int bottom = Math.max(level.getMinBuildHeight()+r+1, surface-Math.max(d1,d2));
        int top = Math.min(surface-Math.min(d1,d2), surface-r-1);
        if (top < bottom) return;
        // An older, fully generated neighbor may be read-only. Do not cut the sphere
        // at its border. Refuse neighboring structure references conservatively
        // without walking structure starts outside the worldgen region.
        for (int cx=(x-r)>>4; cx<=((x+r)>>4); cx++) for (int cz=(z-r)>>4; cz<=((z+r)>>4); cz++) {
            if (cx==pos.x && cz==pos.z) continue;
            var neighbor = level.getChunk(cx,cz);
            if (neighbor instanceof ImposterProtoChunk || neighbor instanceof LevelChunk
                    || neighbor.hasAnyStructureReferences()) return;
        }
        var starts = structures.startsForStructure(pos, ignored -> true);
        int n = top-bottom+1, trials = Math.min(20,n);
        int offset = random.nextInt(n);
        for (int i=0; i<trials; i++) {
            int y = bottom + (offset + i*n/trials)%n;
            var center = new BlockPos(x,y,z);
            int m = r+1;
            var box = new BoundingBox(x-m,y-m,z-m,x+m,y+m,z+m);
            if (starts.stream().anyMatch(s -> s.getBoundingBox().intersects(box))) continue;
            if (!fits(level,center,r)) continue;
            place(level,chunk,center,r,seed);
            return;
        }
    }

    private static boolean fits(WorldGenLevel level, BlockPos center, int r) {
        // The extra one-block rind must be natural solid rock on every side.
        int m = r+1;
        var p = new BlockPos.MutableBlockPos();
        for (int dy=-m; dy<=m; dy++) for (int dx=-m; dx<=m; dx++) for (int dz=-m; dz<=m; dz++) {
            if (dx*dx+dy*dy+dz*dz > SphereMath.limit(m)) continue;
            p.setWithOffset(center, dx, dy, dz);
            BlockState s = level.getBlockState(p);
            if (!s.is(BlockTags.BASE_STONE_OVERWORLD) || s.hasBlockEntity() || !s.getFluidState().isEmpty()
                    || !s.isSolidRender(level,p) || !level.ensureCanWrite(p)) return false;
        }
        return true;
    }

    private static void place(WorldGenLevel level, ChunkAccess chunk, BlockPos center, int r, long seed) {
        int tier = SphereMath.tier(r);
        int inner = SphereMath.inside(r, effective(switch (tier) {
            case 0 -> SPHERE_SMALL_LAYERS;
            case 1 -> SPHERE_MEDIUM_LAYERS;
            default -> SPHERE_LARGE_LAYERS;
        }, LAYERS[tier])), fill = effective(SPHERE_FILL, FILL);
        var shell = StratoBlocks.COMPRESSED_CRUDE.get().defaultBlockState();
        var oil = IslandOil.OIL.defaultBlockState();
        var p = new BlockPos.MutableBlockPos();
        for (int dy=-r; dy<=r; dy++) for (int dx=-r; dx<=r; dx++) for (int dz=-r; dz<=r; dz++) {
            int d = dx*dx+dy*dy+dz*dz;
            if (d == 0 || d > SphereMath.limit(r)) continue;
            p.setWithOffset(center,dx,dy,dz);
            level.setBlock(p.immutable(), SphereMath.liquid(inner,fill,d,dy) ? oil : shell, 2);
        }
        if (!level.setBlock(center, IslandOil.DEPOSIT.defaultBlockState(), 2)) return;
        SIZE.set(tier);
        try {
            FluidReservoir.createReservoir(chunk, center, RandomSource.create(seed ^ 0x7cf34b13L));
        } finally {
            SIZE.remove();
        }
    }
}
