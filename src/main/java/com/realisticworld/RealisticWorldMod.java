package com.realisticworld;

import net.minecraft.block.BlockSand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

@Mod(modid = RealisticWorldMod.MODID, name = RealisticWorldMod.NAME, version = RealisticWorldMod.VERSION)
public class RealisticWorldMod {
    public static final String MODID = "realisticworld";
    public static final String NAME = "Realistic Terrain Generator";
    public static final String VERSION = "2.0";

    public static WorldType REALISTIC_WORLD_TYPE;

    @EventHandler
    public void init(FMLInitializationEvent event) {
        REALISTIC_WORLD_TYPE = new RealisticWorldType("realistic");
    }

    public static class RealisticWorldType extends WorldType {
        public RealisticWorldType(String name) {
            super(name);
        }

        @Override
        public IChunkGenerator getChunkGenerator(World world, String generatorOptions) {
            return new RealisticChunkGenerator(world, world.getSeed());
        }

        @Override
        public boolean isCustomizable() {
            return false;
        }
    }

    public enum CustomBiomeType {
        DEEP_OCEAN(Biomes.DEEP_OCEAN),
        OCEAN(Biomes.OCEAN),
        COASTAL_BEACH(Biomes.BEACH),
        RIVER_VALLEY(Biomes.RIVER),
        MEADOW_PLAINS(Biomes.PLAINS),
        ANCIENT_OAK_FOREST(Biomes.FOREST),
        REDWOOD_TAIGA(Biomes.REDWOOD_TAIGA),
        HIGHLAND_PLATEAU(Biomes.EXTREME_HILLS),
        ALPINE_PEAKS(Biomes.ICE_MOUNTAINS),
        DESERT_DUNES(Biomes.DESERT),
        SAVANNA_STEPPE(Biomes.SAVANNA),
        VOLCANIC_BADLANDS(Biomes.MESA);

        public final Biome vanillaBiome;

        CustomBiomeType(Biome vanillaBiome) {
            this.vanillaBiome = vanillaBiome;
        }
    }

    public static class RealisticChunkGenerator implements IChunkGenerator {
        private final World world;
        private final Random rand;

        private final SimplexNoise continentNoise;
        private final SimplexNoise mountainNoise;
        private final SimplexNoise plateauNoise;
        private final SimplexNoise detailNoise;
        private final SimplexNoise riverNoise;
        private final SimplexNoise warpNoise;
        private final SimplexNoise tempNoise;
        private final SimplexNoise humidityNoise;

        private static final int SEA_LEVEL = 63;

        public RealisticChunkGenerator(World world, long seed) {
            this.world = world;
            this.rand = new Random(seed);
            this.continentNoise = new SimplexNoise(seed);
            this.mountainNoise = new SimplexNoise(seed + 101);
            this.plateauNoise = new SimplexNoise(seed + 155);
            this.detailNoise = new SimplexNoise(seed + 202);
            this.riverNoise = new SimplexNoise(seed + 303);
            this.warpNoise = new SimplexNoise(seed + 404);
            this.tempNoise = new SimplexNoise(seed + 505);
            this.humidityNoise = new SimplexNoise(seed + 606);
        }

        private double smoothstep(double edge0, double edge1, double x) {
            double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
            return t * t * (3.0 - 2.0 * t);
        }

        @Override
        public Chunk generateChunk(int chunkX, int chunkZ) {
            ChunkPrimer primer = new ChunkPrimer();
            int[][] heightMap = new int[16][16];
            boolean[][] isRiverMap = new boolean[16][16];
            CustomBiomeType[][] biomeMap = new CustomBiomeType[16][16];

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int worldX = chunkX * 16 + x;
                    int worldZ = chunkZ * 16 + z;

                    double continent = continentNoise.fbm(worldX, worldZ, 4, 0.0006, 0.5);
                    double temp = tempNoise.fbm(worldX, worldZ, 3, 0.0005, 0.5);
                    double humidity = humidityNoise.fbm(worldX, worldZ, 3, 0.0005, 0.5);

                    double baseHeight;
                    if (continent < -0.15) {
                        baseHeight = SEA_LEVEL + (continent + 0.15) * 38.0;
                    } else if (continent < 0.05) {
                        double t = smoothstep(-0.15, 0.05, continent);
                        baseHeight = (SEA_LEVEL - 2.0) + t * 5.0;
                    } else {
                        baseHeight = (SEA_LEVEL + 3.0) + Math.pow(continent - 0.05, 1.15) * 42.0;
                    }

                    double mountainMask = smoothstep(0.08, 0.45, continent);
                    double rawRidge = mountainNoise.ridged(worldX, worldZ, 4, 0.0018);
                    double plateauSelect = smoothstep(-0.1, 0.25, plateauNoise.fbm(worldX, worldZ, 2, 0.001, 0.5));

                    double cappedRidge = Math.min(rawRidge, 0.72 + (1.0 - plateauSelect) * 0.25);
                    double mountainHeight = Math.pow(cappedRidge, 1.6) * 78.0 * mountainMask;

                    if (plateauSelect > 0.5 && mountainHeight > 18.0) {
                        double step = 7.0;
                        double terraced = Math.floor(mountainHeight / step) * step + (mountainHeight % step) * 0.35;
                        mountainHeight = mountainHeight * (1.0 - plateauSelect * 0.6) + terraced * (plateauSelect * 0.6);
                    }

                    double detail = detailNoise.fbm(worldX, worldZ, 2, 0.008, 0.45) * 1.6;
                    double finalHeight = baseHeight + mountainHeight + detail;

                    double warpX = warpNoise.fbm(worldX, worldZ, 3, 0.0022, 0.5) * 95.0;
                    double warpZ = warpNoise.fbm(worldX + 5000, worldZ + 5000, 3, 0.0022, 0.5) * 95.0;
                    double riverVal = Math.abs(riverNoise.fbm(worldX + warpX, worldZ + warpZ, 3, 0.00085, 0.5));

                    boolean isRiver = false;
                    double lowlandAllowance = 1.0 - smoothstep(SEA_LEVEL + 6.0, SEA_LEVEL + 18.0, finalHeight);
                    double riverThreshold = 0.036 * lowlandAllowance;

                    if (finalHeight > SEA_LEVEL - 2 && riverThreshold > 0.008 && riverVal < riverThreshold) {
                        double bankFactor = riverVal / riverThreshold;
                        double smoothBank = smoothstep(0.0, 1.0, bankFactor);
                        double riverBed = SEA_LEVEL - 3.5;
                        finalHeight = riverBed + (finalHeight - riverBed) * smoothBank;
                        if (finalHeight <= SEA_LEVEL) {
                            isRiver = true;
                        }
                    }

                    int h = Math.max(5, Math.min(240, (int) Math.round(finalHeight)));
                    heightMap[x][z] = h;
                    isRiverMap[x][z] = isRiver;
                    biomeMap[x][z] = determineBiome(h, isRiver, temp, humidity, plateauSelect);
                }
            }

            fillBlocks(primer, heightMap, isRiverMap, biomeMap);

            Chunk chunk = new Chunk(this.world, primer, chunkX, chunkZ);
            byte[] biomeArray = chunk.getBiomeArray();
            for (int i = 0; i < biomeArray.length; i++) {
                int bx = i & 15;
                int bz = (i >> 4) & 15;
                biomeArray[i] = (byte) Biome.getIdForBiome(biomeMap[bx][bz].vanillaBiome);
            }

            chunk.generateSkylightMap();
            return chunk;
        }

        private CustomBiomeType determineBiome(int h, boolean isRiver, double temp, double humidity, double plateau) {
            if (isRiver) return CustomBiomeType.RIVER_VALLEY;
            if (h < SEA_LEVEL - 10) return CustomBiomeType.DEEP_OCEAN;
            if (h < SEA_LEVEL) return CustomBiomeType.OCEAN;
            if (h <= SEA_LEVEL + 2) return CustomBiomeType.COASTAL_BEACH;

            if (h > 118) return CustomBiomeType.ALPINE_PEAKS;
            if (h > 92 && plateau > 0.45) return CustomBiomeType.HIGHLAND_PLATEAU;

            if (temp > 0.25) {
                if (humidity < -0.15) return CustomBiomeType.DESERT_DUNES;
                if (humidity < 0.15) return CustomBiomeType.SAVANNA_STEPPE;
                return CustomBiomeType.VOLCANIC_BADLANDS;
            } else if (temp < -0.15) {
                return CustomBiomeType.REDWOOD_TAIGA;
            } else {
                if (humidity > 0.05) return CustomBiomeType.ANCIENT_OAK_FOREST;
                return CustomBiomeType.MEADOW_PLAINS;
            }
        }

        private void fillBlocks(ChunkPrimer primer, int[][] heightMap, boolean[][] isRiverMap, CustomBiomeType[][] biomeMap) {
            IBlockState stone = Blocks.STONE.getDefaultState();
            IBlockState water = Blocks.WATER.getDefaultState();
            IBlockState grass = Blocks.GRASS.getDefaultState();
            IBlockState dirt = Blocks.DIRT.getDefaultState();
            IBlockState sand = Blocks.SAND.getDefaultState();
            IBlockState redSand = Blocks.SAND.getDefaultState().withProperty(BlockSand.VARIANT, BlockSand.EnumType.RED_SAND);
            IBlockState hardenedClay = Blocks.HARDENED_CLAY.getDefaultState();
            IBlockState gravel = Blocks.GRAVEL.getDefaultState();
            IBlockState snow = Blocks.SNOW.getDefaultState();
            IBlockState bedrock = Blocks.BEDROCK.getDefaultState();

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
