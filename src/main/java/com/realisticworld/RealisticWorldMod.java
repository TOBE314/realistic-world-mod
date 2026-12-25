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
                    int h = heightMap[x][z];
                    int slope = getLocalSlope(heightMap, x, z);
                    CustomBiomeType bType = biomeMap[x][z];

                    primer.setBlockState(x, 0, z, bedrock);

                    for (int y = 1; y <= h; y++) {
                        if (y == h) {
                            if (isRiverMap[x][z]) {
                                primer.setBlockState(x, y, z, h < SEA_LEVEL - 1 ? gravel : sand);
                            } else if (bType == CustomBiomeType.COASTAL_BEACH || h < SEA_LEVEL) {
                                primer.setBlockState(x, y, z, sand);
                            } else if (bType == CustomBiomeType.DESERT_DUNES) {
                                primer.setBlockState(x, y, z, sand);
                            } else if (bType == CustomBiomeType.VOLCANIC_BADLANDS) {
                                primer.setBlockState(x, y, z, slope >= 3 ? hardenedClay : redSand);
                            } else if (slope >= 4 || bType == CustomBiomeType.ALPINE_PEAKS) {
                                if (h > 125 && slope <= 3) {
                                    primer.setBlockState(x, y, z, snow);
                                } else {
                                    primer.setBlockState(x, y, z, stone);
                                }
                            } else {
                                primer.setBlockState(x, y, z, grass);
                            }
                        } else if (y >= h - 3) {
                            if (bType == CustomBiomeType.DESERT_DUNES || bType == CustomBiomeType.COASTAL_BEACH) {
                                primer.setBlockState(x, y, z, sand);
                            } else if (bType == CustomBiomeType.VOLCANIC_BADLANDS) {
                                primer.setBlockState(x, y, z, hardenedClay);
                            } else if (slope < 4 && bType != CustomBiomeType.ALPINE_PEAKS) {
                                primer.setBlockState(x, y, z, dirt);
                            } else {
                                primer.setBlockState(x, y, z, stone);
                            }
                        } else {
                            primer.setBlockState(x, y, z, stone);
                        }
                    }

                    if (h < SEA_LEVEL) {
                        for (int y = h + 1; y <= SEA_LEVEL; y++) {
                            primer.setBlockState(x, y, z, water);
                        }
                    }
                }
            }
        }

        private int getLocalSlope(int[][] map, int x, int z) {
            int h = map[x][z];
            int hLeft = x > 0 ? map[x - 1][z] : h;
            int hRight = x < 15 ? map[x + 1][z] : h;
            int hUp = z > 0 ? map[x][z - 1] : h;
            int hDown = z < 15 ? map[x][z + 1] : h;
            return Math.max(Math.abs(hLeft - hRight), Math.abs(hUp - hDown));
        }

        @Override
        public void populate(int chunkX, int chunkZ) {
            int worldX = chunkX * 16;
            int worldZ = chunkZ * 16;
            BlockPos pos = new BlockPos(worldX, 0, worldZ);
            Biome biome = this.world.getBiome(pos.add(16, 0, 16));

            this.rand.setSeed(this.world.getSeed());
            long k = this.rand.nextLong() / 2L * 2L + 1L;
            long l = this.rand.nextLong() / 2L * 2L + 1L;
            this.rand.setSeed((long) chunkX * k + (long) chunkZ * l ^ this.world.getSeed());

            biome.decorate(this.world, this.rand, pos);

            RealisticDecorators.decorateChunk(this.world, this.rand, worldX, worldZ, biome);
            RealisticStructures.tryGenerateStructures(this.world, this.rand, chunkX, chunkZ, biome);
        }

        @Override
        public boolean generateStructures(Chunk chunkIn, int x, int z) {
            return false;
        }

        @Override
        public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
            return this.world.getBiome(pos).getSpawnableList(creatureType);
        }

        @Nullable
        @Override
        public BlockPos getNearestStructurePos(World worldIn, String structureName, BlockPos position, boolean findUnexplored) {
            return null;
        }

        @Override
        public void recreateStructures(Chunk chunkIn, int x, int z) {
        }

        @Override
        public boolean isInsideStructure(World worldIn, String structureName, BlockPos pos) {
            return false;
        }
    }

    public static class SimplexNoise {
        private final short[] perm = new short[512];
        private static final int[][] GRAD3 = {
            {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
            {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
        };

        public SimplexNoise(long seed) {
            short[] p = new short[256];
            for (short i = 0; i < 256; i++) p[i] = i;
            Random r = new Random(seed);
            for (int i = 255; i > 0; i--) {
                int j = r.nextInt(i + 1);
                short tmp = p[i];
                p[i] = p[j];
                p[j] = tmp;
            }
            for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
        }

        public double noise(double xin, double yin) {
            double F2 = 0.5 * (Math.sqrt(3.0) - 1.0);
            double s = (xin + yin) * F2;
            int i = (int) Math.floor(xin + s);
            int j = (int) Math.floor(yin + s);
            double G2 = (3.0 - Math.sqrt(3.0)) / 6.0;
            double t = (i + j) * G2;
            double x0 = xin - (i - t);
            double y0 = yin - (j - t);
            int i1 = x0 > y0 ? 1 : 0;
            int j1 = x0 > y0 ? 0 : 1;
            double x1 = x0 - i1 + G2;
            double y1 = y0 - j1 + G2;
            double x2 = x0 - 1.0 + 2.0 * G2;
            double y2 = y0 - 1.0 + 2.0 * G2;
            int ii = i & 255;
            int jj = j & 255;
            int gi0 = perm[ii + perm[jj]] % 12;
            int gi1 = perm[ii + i1 + perm[jj + j1]] % 12;
            int gi2 = perm[ii + 1 + perm[jj + 1]] % 12;

            double n0 = 0.0, n1 = 0.0, n2 = 0.0;
            double t0 = 0.5 - x0 * x0 - y0 * y0;
            if (t0 >= 0) {
                t0 *= t0;
                n0 = t0 * t0 * (GRAD3[gi0][0] * x0 + GRAD3[gi0][1] * y0);
            }
            double t1 = 0.5 - x1 * x1 - y1 * y1;
            if (t1 >= 0) {
                t1 *= t1;
                n1 = t1 * t1 * (GRAD3[gi1][0] * x1 + GRAD3[gi1][1] * y1);
            }
            double t2 = 0.5 - x2 * x2 - y2 * y2;
            if (t2 >= 0) {
                t2 *= t2;
                n2 = t2 * t2 * (GRAD3[gi2][0] * x2 + GRAD3[gi2][1] * y2);
            }
            return 70.0 * (n0 + n1 + n2);
        }

        public double fbm(double x, double y, int octaves, double frequency, double persistence) {
            double total = 0.0, amplitude = 1.0, maxValue = 0.0;
            for (int i = 0; i < octaves; i++) {
                total += noise(x * frequency, y * frequency) * amplitude;
                maxValue += amplitude;
                amplitude *= persistence;
                frequency *= 2.0;
            }
            return total / maxValue;
        }

        public double ridged(double x, double y, int octaves, double frequency) {
            double total = 0.0, amplitude = 1.0, maxValue = 0.0;
            for (int i = 0; i < octaves; i++) {
                double n = 1.0 - Math.abs(noise(x * frequency, y * frequency));
                total += n * n * amplitude;
                maxValue += amplitude;
                amplitude *= 0.5;
                frequency *= 2.0;
            }
            return total / maxValue;
        }
    }
}
