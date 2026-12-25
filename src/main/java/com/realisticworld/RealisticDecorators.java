package com.realisticworld;

import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.loot.LootTableList;

import java.util.Random;

public class RealisticStructures {

    public static void tryGenerateStructures(World world, Random rand, int chunkX, int chunkZ, Biome biome) {
        if (Math.floorMod(chunkX, 14) != 4 || Math.floorMod(chunkZ, 14) != 4) return;

        int centerX = chunkX * 16 + 8;
        int centerZ = chunkZ * 16 + 8;
        BlockPos center = world.getTopSolidOrLiquidBlock(new BlockPos(centerX, 0, centerZ));

        if (center.getY() < 65 || center.getY() > 105) return;
        if (biome == Biomes.OCEAN || biome == Biomes.DEEP_OCEAN || biome == Biomes.RIVER) return;

        int roll = rand.nextInt(10);
        if (roll < 4) {
            generateModernVillage(world, rand, center);
        } else if (roll < 6) {
            generateAbandonedTown(world, rand, center);
        }
    }

    private static void generateModernVillage(World world, Random rand, BlockPos center) {
        buildVillageWell(world, center);

        int[][] offsets = {{-11, -9}, {9, -10}, {-10, 10}, {10, 9}, {0, -14}, {0, 14}};
        int houseCount = 4 + rand.nextInt(3);

        for (int i = 0; i < houseCount; i++) {
            BlockPos target = world.getTopSolidOrLiquidBlock(center.add(offsets[i][0], 0, offsets[i][1]));
            if (target.getY() >= 65 && Math.abs(target.getY() - center.getY()) <= 8) {
                connectPath(world, center, target, Blocks.GRASS_PATH.getDefaultState());
                buildCottage114(world, rand, target, false);
            }
        }

        BlockPos farmPos = world.getTopSolidOrLiquidBlock(center.add(-14, 0, 1));
        if (farmPos.getY() >= 65) {
            buildVillageFarm(world, farmPos);
        }
    }

    private static void generateAbandonedTown(World world, Random rand, BlockPos center) {
        int[][] offsets = {{-10, -8}, {9, -9}, {-9, 10}, {10, 9}, {1, -13}};
        int houseCount = 2 + rand.nextInt(4);

        for (int i = 0; i < houseCount; i++) {
            BlockPos target = world.getTopSolidOrLiquidBlock(center.add(offsets[i][0], 0, offsets[i][1]));
            if (target.getY() >= 65 && Math.abs(target.getY() - center.getY()) <= 9) {
                connectPath(world, center, target, Blocks.GRAVEL.getDefaultState());
                buildCottage114(world, rand, target, true);
            }
        }
    }

    private static void buildVillageWell(World world, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                world.setBlockState(pos.add(dx, -1, dz), border ? Blocks.STONEBRICK.getDefaultState() : Blocks.WATER.getDefaultState(), 2);
                world.setBlockState(pos.add(dx, -2, dz), Blocks.COBBLESTONE.getDefaultState(), 2);
                world.setBlockState(pos.add(dx, 0, dz), border ? Blocks.COBBLESTONE_WALL.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
            }
        }
        int[][] corners = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int[] c : corners) {
            world.setBlockState(pos.add(c[0], 1, c[1]), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(pos.add(c[0], 2, c[1]), Blocks.OAK_FENCE.getDefaultState(), 2);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlockState(pos.add(dx, 3, dz), Blocks.WOODEN_SLAB.getDefaultState(), 2);
            }
        }
        world.setBlockState(pos.add(0, 2, 0), Blocks.GLOWSTONE.getDefaultState(), 2);
    }

    private static void buildCottage114(World world, Random rand, BlockPos base, boolean ruined) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int y = -3; y < 0; y++) {
                    world.setBlockState(base.add(dx, y, dz), Blocks.COBBLESTONE.getDefaultState(), 2);
                }
                for (int y = 0; y <= 6; y++) {
                    world.setBlockState(base.add(dx, y, dz), Blocks.AIR.getDefaultState(), 2);
                }
                world.setBlockState(base.add(dx, 0, dz), ruined ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : Blocks.PLANKS.getDefaultState(), 2);
            }
        }

        IBlockState pillar = ruined ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : Blocks.LOG.getDefaultState();
        IBlockState wall = ruined
                ? Blocks.STONEBRICK.getDefaultState().withProperty(BlockStoneBrick.VARIANT, BlockStoneBrick.EnumType.CRACKED)
                : Blocks.WOOL.getDefaultState();

        for (int y = 1; y <= 3; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean isEdgeX = Math.abs(dx) == 2;
                    boolean isEdgeZ = Math.abs(dz) == 2;
                    if (!isEdgeX && !isEdgeZ) continue;
                    if (ruined && rand.nextInt(4) == 0) continue;

                    BlockPos p = base.add(dx, y, dz);
                    if (isEdgeX && isEdgeZ) {
                        world.setBlockState(p, pillar, 2);
                    } else if (y == 2 && !ruined && (dx == 0 || dz == 0) && dz != -2) {
                        world.setBlockState(p, Blocks.GLASS_PANE.getDefaultState(), 2);
                    } else {
                        world.setBlockState(p, wall, 2);
                    }
                }
            }
        }

        IBlockState stairWest = (ruined ? Blocks.STONE_BRICK_STAIRS : Blocks.SPRUCE_STAIRS).getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST);
        IBlockState stairEast = (ruined ? Blocks.STONE_BRICK_STAIRS : Blocks.SPRUCE_STAIRS).getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST);
        IBlockState roofPlanks = ruined ? Blocks.COBBLESTONE.getDefaultState() : Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.SPRUCE);

        for (int dz = -3; dz <= 3; dz++) {
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(-3, 3, dz), stairWest, 2);
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(3, 3, dz), stairEast, 2);
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(-2, 4, dz), stairWest, 2);
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(2, 4, dz), stairEast, 2);
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(-1, 5, dz), stairWest, 2);
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(1, 5, dz), stairEast, 2);
            if (!ruined || rand.nextInt(3) != 0) world.setBlockState(base.add(0, 5, dz), roofPlanks, 2);
        }

        for (int dx = -1; dx <= 1; dx++) {
            world.setBlockState(base.add(dx, 4, -2), wall, 2);
            world.setBlockState(base.add(dx, 4, 2), wall, 2);
        }

        world.setBlockState(base.add(0, 1, -2), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 2, -2), Blocks.AIR.getDefaultState(), 2);

        if (!ruined) {
            world.setBlockState(base.add(2, 1, -3), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(base.add(2, 2, -3), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(base.add(2, 3, -3), Blocks.TORCH.getDefaultState(), 2);

            world.setBlockState(base.add(-1, 1, 1), Blocks.CRAFTING_TABLE.getDefaultState(), 2);
            EntityVillager villager = new EntityVillager(world, rand.nextInt(6));
            villager.setPosition(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
            world.spawnEntity(villager);
        } else {
            world.setBlockState(base.add(-1, 3, 1), Blocks.WEB.getDefaultState(), 2);
            BlockPos chestPos = base.add(1, 1, 1);
            world.setBlockState(chestPos, Blocks.CHEST.getDefaultState(), 2);
            TileEntity te = world.getTileEntity(chestPos);
            if (te instanceof TileEntityChest) {
                ((TileEntityChest) te).setLootTable(LootTableList.CHESTS_SIMPLE_DUNGEON, rand.nextLong());
            }
        }
    }

    private static void buildVillageFarm(World world, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (border) {
                    world.setBlockState(pos.add(dx, -1, dz), Blocks.LOG.getDefaultState(), 2);
                } else if (dx == 0) {
                    world.setBlockState(pos.add(dx, -1, dz), Blocks.WATER.getDefaultState(), 2);
                } else {
                    world.setBlockState(pos.add(dx, -1, dz), Blocks.FARMLAND.getDefaultState(), 2);
                    world.setBlockState(pos.add(dx, 0, dz), Blocks.WHEAT.getDefaultState().withProperty(BlockCrops.AGE, 7), 2);
                }
            }
        }
    }

    private static void connectPath(World world, BlockPos from, BlockPos to, IBlockState pathBlock) {
        int steps = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ()));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            int px = (int) Math.round(from.getX() + (to.getX() - from.getX()) * t);
            int pz = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * t);
            BlockPos ground = world.getTopSolidOrLiquidBlock(new BlockPos(px, 0, pz)).down();
            if (ground.getY() >= 63 && world.getBlockState(ground).getBlock() == Blocks.GRASS) {
                world.setBlockState(ground, pathBlock, 2);
            }
        }
    }
}

