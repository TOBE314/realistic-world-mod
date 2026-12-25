package com.realisticworld;

import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.Random;

public class RealisticDecorators {

    public static void decorateChunk(World world, Random rand, int worldX, int worldZ, Biome biome) {
        int rx = worldX + 8 + rand.nextInt(8);
        int rz = worldZ + 8 + rand.nextInt(8);
        BlockPos top = world.getTopSolidOrLiquidBlock(new BlockPos(rx, 0, rz));

        if (top.getY() <= 63) return;

        if (biome == Biomes.REDWOOD_TAIGA) {
            if (rand.nextInt(3) == 0) {
                buildGiantRedwood(world, rand, top);
            }
            if (rand.nextInt(2) == 0) {
                buildMossyBoulder(world, rand, top.add(rand.nextInt(6) - 3, 0, rand.nextInt(6) - 3));
            }
        } else if (biome == Biomes.FOREST) {
            if (rand.nextInt(3) == 0) {
                buildFallenLog(world, rand, top);
            }
        } else if (biome == Biomes.EXTREME_HILLS) {
            if (rand.nextInt(4) == 0) {
                buildStoneCairn(world, rand, top);
            }
        } else if (biome == Biomes.DESERT) {
            if (rand.nextInt(14) == 0) {
                buildDesertOasis(world, rand, top);
            }
        } else if (biome == Biomes.MESA) {
            if (rand.nextInt(6) == 0) {
                buildVolcanicSpire(world, rand, top);
            }
        } else if (biome == Biomes.SAVANNA) {
            if (rand.nextInt(7) == 0) {
                buildTermiteMound(world, rand, top);
            }
        }
    }

    private static void buildGiantRedwood(World world, Random rand, BlockPos base) {
        if (world.getBlockState(base.down()).getBlock() != Blocks.GRASS) return;
        int height = 14 + rand.nextInt(8);
        IBlockState log = Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.SPRUCE);
        IBlockState leaves = Blocks.LEAVES.getDefaultState()
                .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.SPRUCE)
                .withProperty(BlockLeaves.CHECK_DECAY, false);

        for (int y = 0; y < height; y++) {
            world.setBlockState(base.add(0, y, 0), log, 2);
            world.setBlockState(base.add(1, y, 0), log, 2);
            world.setBlockState(base.add(0, y, 1), log, 2);
            world.setBlockState(base.add(1, y, 1), log, 2);

            if (y > height / 2 && y % 2 == 0) {
                int r = Math.max(1, (height - y) / 3 + 1);
                for (int dx = -r; dx <= r + 1; dx++) {
                    for (int dz = -r; dz <= r + 1; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) <= r + 2) {
                            BlockPos lp = base.add(dx, y, dz);
                            if (world.isAirBlock(lp)) world.setBlockState(lp, leaves, 2);
                        }
                    }
                }
            }
        }
        world.setBlockState(base.add(0, height, 0), leaves, 2);
        world.setBlockState(base.add(1, height, 1), leaves, 2);
    }

    private static void buildMossyBoulder(World world, Random rand, BlockPos center) {
        center = world.getTopSolidOrLiquidBlock(center);
        if (center.getY() <= 63) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (rand.nextInt(3) != 0) {
                        BlockPos p = center.add(dx, dy, dz);
                        IBlockState rock = rand.nextBoolean()
                                ? Blocks.MOSSY_COBBLESTONE.getDefaultState()
                                : Blocks.COBBLESTONE.getDefaultState();
                        world.setBlockState(p, rock, 2);
                    }
                }
            }
        }
    }

    private static void buildFallenLog(World world, Random rand, BlockPos start) {
        if (world.getBlockState(start.down()).getBlock() != Blocks.GRASS) return;
        int len = 3 + rand.nextInt(3);
        boolean alongX = rand.nextBoolean();
        IBlockState log = Blocks.LOG.getDefaultState()
                .withProperty(BlockLog.LOG_AXIS, alongX ? BlockLog.EnumAxis.X : BlockLog.EnumAxis.Z);
        for (int i = 0; i < len; i++) {
            BlockPos p = alongX ? start.add(i, 0, 0) : start.add(0, 0, i);
            if (world.isAirBlock(p) && world.getBlockState(p.down()).isFullCube()) {
                world.setBlockState(p, log, 2);
                if (rand.nextBoolean() && world.isAirBlock(p.up())) {
                    world.setBlockState(p.up(), Blocks.BROWN_MUSHROOM.getDefaultState(), 2);
                }
            }
        }
    }

    private static void buildStoneCairn(World world, Random rand, BlockPos base) {
        if (!world.getBlockState(base.down()).isFullCube()) return;
        world.setBlockState(base, Blocks.COBBLESTONE.getDefaultState(), 2);
        world.setBlockState(base.up(), Blocks.STONE.getDefaultState(), 2);
        if (rand.nextBoolean()) {
            world.setBlockState(base.up(2), Blocks.COBBLESTONE_WALL.getDefaultState(), 2);
        }
    }

    private static void buildDesertOasis(World world, Random rand, BlockPos center) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                BlockPos p = world.getTopSolidOrLiquidBlock(center.add(dx, 0, dz)).down();
                if (dist <= 2.3) {
                    world.setBlockState(p, Blocks.WATER.getDefaultState(), 2);
                    world.setBlockState(p.down(), Blocks.SAND.getDefaultState(), 2);
                } else if (dist <= 3.5) {
                    world.setBlockState(p, Blocks.GRASS.getDefaultState(), 2);
                    if (rand.nextInt(3) == 0 && world.isAirBlock(p.up())) {
                        world.setBlockState(p.up(), Blocks.REEDS.getDefaultState(), 2);
                    }
                }
            }
        }
    }

    private static void buildVolcanicSpire(World world, Random rand, BlockPos base) {
        int h = 4 + rand.nextInt(5);
        for (int y = 0; y < h; y++) {
            IBlockState block = (y == h - 1) ? Blocks.MAGMA.getDefaultState() : Blocks.OBSIDIAN.getDefaultState();
            world.setBlockState(base.up(y), block, 2);
        }
    }

    private static void buildTermiteMound(World world, Random rand, BlockPos base) {
        int h = 3 + rand.nextInt(3);
        for (int y = 0; y < h; y++) {
            world.setBlockState(base.up(y), Blocks.HARDENED_CLAY.getDefaultState(), 2);
            if (y == 0) {
                world.setBlockState(base.add(1, 0, 0), Blocks.HARDENED_CLAY.getDefaultState(), 2);
                world.setBlockState(base.add(0, 0, 1), Blocks.HARDENED_CLAY.getDefaultState(), 2);
            }
        }
    }
}
