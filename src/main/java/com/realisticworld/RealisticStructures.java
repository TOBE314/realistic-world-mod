package com.realisticworld;

import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.loot.LootTableList;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RealisticStructures {

    public static void tryGenerateStructures(World world, Random rand, int chunkX, int chunkZ, Biome biome) {
        if (biome == Biomes.OCEAN || biome == Biomes.DEEP_OCEAN || biome == Biomes.RIVER) return;

        // 1. Крупные деревни по сетке регионов
        if (Math.floorMod(chunkX, 15) == 4 && Math.floorMod(chunkZ, 15) == 4) {
            int centerX = chunkX * 16 + 8;
            int centerZ = chunkZ * 16 + 8;
            BlockPos center = world.getTopSolidOrLiquidBlock(new BlockPos(centerX, 0, centerZ));

            if (center.getY() >= 65 && center.getY() <= 105 && rand.nextInt(10) < 5) {
                generateMillenaireVillage(world, rand, center);
                return;
            }
        }

        // 2. Редкие случайные палатки скитальцев по всему миру (шанс ~1 к 68 чанкам)
        if (rand.nextInt(68) == 0) {
            int campX = chunkX * 16 + 8;
            int campZ = chunkZ * 16 + 8;
            BlockPos campPos = world.getTopSolidOrLiquidBlock(new BlockPos(campX, 0, campZ));
            if (campPos.getY() >= 65 && campPos.getY() <= 115) {
                buildWandererCamp(world, rand, campPos);
            }
        }
    }

    private static void generateMillenaireVillage(World world, Random rand, BlockPos center) {
        List<BlockPos> placedBuildings = new ArrayList<BlockPos>();

        // Центральная площадь с колодцем и големом
        buildTownSquareWell(world, center);
        placedBuildings.add(center);

        EntityIronGolem golem = new EntityIronGolem(world);
        golem.setPosition(center.getX() + 3.5, center.getY() + 1.0, center.getZ() + 3.5);
        world.spawnEntity(golem);

        // Обязательный ОДИН Дом Главы Деревни у главной площади
        BlockPos chiefPos = findValidSpot(world, center, 15, -4, placedBuildings, 11);
        if (chiefPos != null) {
            placedBuildings.add(chiefPos);
            buildNaturalPath(world, rand, center, chiefPos);
            buildChiefManor(world, rand, chiefPos);
        }

        // Обязательные профильные здания + обычные дома (от 6 до 10 домов)
        int targetHouses = 6 + rand.nextInt(5);
        int[][] candidateOffsets = {
            {-16, -12}, {16, -18}, {-17, 15}, {17, 16},
            {0, -22},   {0, 22},   {-26, 2},  {27, 4},
            {-22, -23}, {23, 24},  {-24, 22}, {25, -22}
        };

        int builtCount = (chiefPos != null) ? 1 : 0;
        for (int i = 0; i < candidateOffsets.length && builtCount < targetHouses; i++) {
            int ox = candidateOffsets[i][0] + rand.nextInt(5) - 2;
            int oz = candidateOffsets[i][1] + rand.nextInt(5) - 2;
            BlockPos spot = findValidSpot(world, center, ox, oz, placedBuildings, 12);
            if (spot == null) continue;

            placedBuildings.add(spot);
            buildNaturalPath(world, rand, center, spot);

            if (builtCount == 1) {
                buildChurch(world, rand, spot);
            } else if (builtCount == 2) {
                buildBlacksmith(world, rand, spot);
            } else if (builtCount == 3) {
                buildButcherHouse(world, rand, spot);
            } else if (builtCount == 4) {
                buildArmoryHouse(world, rand, spot);
            } else {
                buildCitizenHouse(world, rand, spot);
            }
            builtCount++;
        }

        // Ветряная мельница + 3 фермы вокруг неё
        BlockPos millPos = findValidSpot(world, center, -18, 25, placedBuildings, 12);
        if (millPos == null) millPos = findValidSpot(world, center, 22, -24, placedBuildings, 11);
        if (millPos != null) {
            placedBuildings.add(millPos);
            buildNaturalPath(world, rand, center, millPos);
            buildWindmill(world, rand, millPos);

            int[][] farmOffsets = {{-9, 0}, {9, 0}, {0, 9}};
            for (int f = 0; f < 3; f++) {
                BlockPos fPos = world.getTopSolidOrLiquidBlock(millPos.add(farmOffsets[f][0], 0, farmOffsets[f][1]));
                if (fPos.getY() >= 65 && Math.abs(fPos.getY() - millPos.getY()) <= 5) {
                    buildCropField(world, rand, fPos, f);
                }
            }
        }
    }

    private static BlockPos findValidSpot(World world, BlockPos center, int dx, int dz, List<BlockPos> existing, int minDist) {
        BlockPos pos = world.getTopSolidOrLiquidBlock(center.add(dx, 0, dz));
        if (pos.getY() < 65 || Math.abs(pos.getY() - center.getY()) > 9) return null;
        for (BlockPos other : existing) {
            double dist = Math.sqrt(pos.distanceSq(other));
            if (dist < minDist) return null;
        }
        return pos;
    }
    private static void prepareFoundation(World world, BlockPos base, int rx, int rz, int clearH, IBlockState floor) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                for (int y = -5; y < 0; y++) {
                    world.setBlockState(base.add(dx, y, dz), Blocks.COBBLESTONE.getDefaultState(), 2);
                }
                for (int y = 0; y <= clearH; y++) {
                    world.setBlockState(base.add(dx, y, dz), Blocks.AIR.getDefaultState(), 2);
                }
                world.setBlockState(base.add(dx, 0, dz), floor, 2);
            }
        }
    }

    private static void buildTownSquareWell(World world, BlockPos pos) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    world.setBlockState(pos.add(dx, -1, dz), border ? Blocks.STONEBRICK.getDefaultState() : Blocks.WATER.getDefaultState(), 2);
                    world.setBlockState(pos.add(dx, -2, dz), Blocks.COBBLESTONE.getDefaultState(), 2);
                    world.setBlockState(pos.add(dx, 0, dz), border ? Blocks.COBBLESTONE_WALL.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
                } else {
                    BlockPos p = world.getTopSolidOrLiquidBlock(pos.add(dx, 0, dz)).down();
                    if (p.getY() >= 64) world.setBlockState(p, Blocks.GRAVEL.getDefaultState(), 2);
                }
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

    // Обязательный единственный Дом Главы Деревни
    private static void buildChiefManor(World world, Random rand, BlockPos base) {
        prepareFoundation(world, base, 5, 4, 11, Blocks.STONEBRICK.getDefaultState());
        IBlockState log = Blocks.LOG.getDefaultState();
        IBlockState darkPlanks = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.DARK_OAK);
        IBlockState whiteWall = Blocks.WOOL.getDefaultState();

        for (int y = 1; y <= 6; y++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean edgeX = Math.abs(dx) == 4;
                    boolean edgeZ = Math.abs(dz) == 3;
                    if (!edgeX && !edgeZ) continue;
                    BlockPos p = base.add(dx, y, dz);
                    if ((edgeX && edgeZ) || (edgeZ && dx == 0) || y == 4) {
                        world.setBlockState(p, log, 2);
                    } else if ((y == 2 || y == 5) && (Math.abs(dx) == 2 || dz == 0)) {
                        world.setBlockState(p, Blocks.GLASS_PANE.getDefaultState(), 2);
                    } else {
                        world.setBlockState(p, y < 4 ? Blocks.STONEBRICK.getDefaultState() : whiteWall, 2);
                    }
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlockState(base.add(dx, 4, dz), darkPlanks, 2);
            }
        }
        IBlockState sEast = Blocks.DARK_OAK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST);
        IBlockState sWest = Blocks.DARK_OAK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST);
        for (int dz = -4; dz <= 4; dz++) {
            for (int step = 0; step <= 4; step++) {
                if (step < 4) {
                    world.setBlockState(base.add(-5 + step, 6 + step, dz), sEast, 2);
                    world.setBlockState(base.add(5 - step, 6 + step, dz), sWest, 2);
                } else {
                    world.setBlockState(base.add(0, 10, dz), darkPlanks, 2);
                }
            }
        }
        world.setBlockState(base.add(0, 1, -3), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 2, -3), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(-1, 1, -4), Blocks.OAK_FENCE.getDefaultState(), 2);
        world.setBlockState(base.add(-1, 2, -4), Blocks.TORCH.getDefaultState(), 2);
        world.setBlockState(base.add(1, 1, -4), Blocks.OAK_FENCE.getDefaultState(), 2);
        world.setBlockState(base.add(1, 2, -4), Blocks.TORCH.getDefaultState(), 2);

        world.setBlockState(base.add(-3, 1, 2), Blocks.BOOKSHELF.getDefaultState(), 2);
        world.setBlockState(base.add(-2, 1, 2), Blocks.BOOKSHELF.getDefaultState(), 2);
        world.setBlockState(base.add(3, 1, 2), Blocks.CHEST.getDefaultState(), 2);
        world.setBlockState(base.add(0, 3, 0), Blocks.GLOWSTONE.getDefaultState(), 2);

        EntityVillager chief = new EntityVillager(world, 2);
        chief.setPosition(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        world.spawnEntity(chief);
    }

    // Церковь с колокольней
    private static void buildChurch(World world, Random rand, BlockPos base) {
        prepareFoundation(world, base, 4, 5, 13, Blocks.COBBLESTONE.getDefaultState());
        IBlockState stoneBrick = Blocks.STONEBRICK.getDefaultState();
        IBlockState stainedGlass = Blocks.STAINED_GLASS_PANE.getDefaultState().withProperty(BlockStainedGlassPane.COLOR, EnumDyeColor.YELLOW);

        for (int y = 1; y <= 5; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 4;
                    if (!edge) continue;
                    BlockPos p = base.add(dx, y, dz);
                    if ((y == 2 || y == 3) && (dz == -1 || dz == 2) && Math.abs(dx) == 3) {
                        world.setBlockState(p, stainedGlass, 2);
                    } else {
                        world.setBlockState(p, stoneBrick, 2);
                    }
                }
            }
        }
        for (int y = 6; y <= 10; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -4; dz <= -1; dz++) {
                    if (Math.abs(dx) == 2 || dz == -4 || dz == -1) {
                        if (y == 9 && (dx == 0 || dz == -2)) continue;
                        world.setBlockState(base.add(dx, y, dz), stoneBrick, 2);
                    }
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -4; dz <= -1; dz++) {
                world.setBlockState(base.add(dx, 11, dz), Blocks.COBBLESTONE_WALL.getDefaultState(), 2);
            }
        }
        world.setBlockState(base.add(0, 9, -2), Blocks.GOLD_BLOCK.getDefaultState(), 2);
        world.setBlockState(base.add(0, 1, -4), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 2, -4), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 1, 3), Blocks.GLOWSTONE.getDefaultState(), 2);

        EntityVillager priest = new EntityVillager(world, 2);
        priest.setPosition(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 1.5);
        world.spawnEntity(priest);
    }

    // Кузница с лавовым горном и наковальней
    private static void buildBlacksmith(World world, Random rand, BlockPos base) {
        prepareFoundation(world, base, 4, 3, 7, Blocks.COBBLESTONE.getDefaultState());
        IBlockState log = Blocks.LOG.getDefaultState();
        IBlockState brick = Blocks.STONEBRICK.getDefaultState();

        for (int y = 1; y <= 3; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx < 0 && dz < 1 && y < 3) continue;
                    if (Math.abs(dx) == 3 || Math.abs(dz) == 2) {
                        world.setBlockState(base.add(dx, y, dz), (Math.abs(dx) == 3 && Math.abs(dz) == 2) ? log : brick, 2);
                    }
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlockState(base.add(dx, 4, dz), Blocks.STONE_SLAB.getDefaultState(), 2);
            }
        }
        world.setBlockState(base.add(-2, 1, 1), Blocks.FURNACE.getDefaultState(), 2);
        world.setBlockState(base.add(-1, 1, 1), Blocks.LAVA.getDefaultState(), 2);
        world.setBlockState(base.add(-2, 1, -1), Blocks.ANVIL.getDefaultState(), 2);
        world.setBlockState(base.add(1, 1, -2), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(1, 2, -2), Blocks.AIR.getDefaultState(), 2);

        BlockPos chestPos = base.add(2, 1, 1);
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState(), 2);
        TileEntity te = world.getTileEntity(chestPos);
        if (te instanceof TileEntityChest) {
            ((TileEntityChest) te).setLootTable(LootTableList.CHESTS_VILLAGE_BLACKSMITH, rand.nextLong());
        }

        EntityVillager smith = new EntityVillager(world, 3);
        smith.setPosition(base.getX() + 1.5, base.getY() + 1.0, base.getZ() + 0.5);
        world.spawnEntity(smith);
    }

    // Дом мясника с загоном для скота
    private static void buildButcherHouse(World world, Random rand, BlockPos base) {
        buildCitizenHouse(world, rand, base);
        world.setBlockState(base.add(1, 1, 1), Blocks.FURNACE.getDefaultState(), 2);

        for (int dx = 4; dx <= 7; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean border = dx == 4 || dx == 7 || Math.abs(dz) == 2;
                BlockPos p = world.getTopSolidOrLiquidBlock(base.add(dx, 0, dz));
                if (border && p.getY() >= 65) {
                    world.setBlockState(p, Blocks.OAK_FENCE.getDefaultState(), 2);
                }
            }
        }
        BlockPos penCenter = world.getTopSolidOrLiquidBlock(base.add(5, 0, 0));
        EntityPig pig = new EntityPig(world);
        pig.setPosition(penCenter.getX() + 0.5, penCenter.getY() + 1.0, penCenter.getZ() + 0.5);
        world.spawnEntity(pig);

        EntityCow cow = new EntityCow(world);
        cow.setPosition(penCenter.getX() + 1.5, penCenter.getY() + 1.0, penCenter.getZ() + 0.5);
        world.spawnEntity(cow);
    }

    // Оружейный дом (Арсенал)
    private static void buildArmoryHouse(World world, Random rand, BlockPos base) {
        prepareFoundation(world, base, 4, 3, 7, Blocks.STONEBRICK.getDefaultState());
        IBlockState log = Blocks.LOG.getDefaultState();
        IBlockState planks = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.SPRUCE);

        for (int y = 1; y <= 3; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 2;
                    if (!edge) continue;
                    BlockPos p = base.add(dx, y, dz);
                    if (Math.abs(dx) == 3 && Math.abs(dz) == 2) {
                        world.setBlockState(p, log, 2);
                    } else if (y == 2 && dz == -2 && Math.abs(dx) == 2) {
                        world.setBlockState(p, Blocks.IRON_BARS.getDefaultState(), 2);
                    } else {
                        world.setBlockState(p, planks, 2);
                    }
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlockState(base.add(dx, 4, dz), Blocks.COBBLESTONE_WALL.getDefaultState(), 2);
            }
        }
        world.setBlockState(base.add(0, 1, -2), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 2, -2), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(-2, 1, 1), Blocks.ANVIL.getDefaultState(), 2);

        world.setBlockState(base.add(4, 1, -1), Blocks.OAK_FENCE.getDefaultState(), 2);
        world.setBlockState(base.add(4, 2, -1), Blocks.HAY_BLOCK.getDefaultState(), 2);

        BlockPos chestPos = base.add(2, 1, 1);
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState(), 2);
        TileEntity te = world.getTileEntity(chestPos);
        if (te instanceof TileEntityChest) {
            ((TileEntityChest) te).setLootTable(LootTableList.CHESTS_VILLAGE_BLACKSMITH, rand.nextLong());
        }
    }

    // Обычный фахверковый дом жителя
    private static void buildCitizenHouse(World world, Random rand, BlockPos base) {
        prepareFoundation(world, base, 3, 3, 7, Blocks.PLANKS.getDefaultState());
        IBlockState pillar = Blocks.LOG.getDefaultState();
        IBlockState wall = rand.nextBoolean() ? Blocks.WOOL.getDefaultState() : Blocks.PLANKS.getDefaultState();

        for (int y = 1; y <= 3; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean edgeX = Math.abs(dx) == 2;
                    boolean edgeZ = Math.abs(dz) == 2;
                    if (!edgeX && !edgeZ) continue;

                    BlockPos p = base.add(dx, y, dz);
                    if (edgeX && edgeZ) {
                        world.setBlockState(p, pillar, 2);
                    } else if (y == 2 && (dx == 0 || dz == 0) && dz != -2) {
                        world.setBlockState(p, Blocks.GLASS_PANE.getDefaultState(), 2);
                    } else {
                        world.setBlockState(p, wall, 2);
                    }
                }
            }
        }

        IBlockState sEast = Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST);
        IBlockState sWest = Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST);
        IBlockState roofTop = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.SPRUCE);

        for (int dz = -3; dz <= 3; dz++) {
            world.setBlockState(base.add(-3, 3, dz), sEast, 2);
            world.setBlockState(base.add(3, 3, dz), sWest, 2);
            world.setBlockState(base.add(-2, 4, dz), sEast, 2);
            world.setBlockState(base.add(2, 4, dz), sWest, 2);
            world.setBlockState(base.add(-1, 5, dz), sEast, 2);
            world.setBlockState(base.add(1, 5, dz), sWest, 2);
            world.setBlockState(base.add(0, 5, dz), roofTop, 2);
        }
        for (int dx = -1; dx <= 1; dx++) {
            world.setBlockState(base.add(dx, 4, -2), wall, 2);
            world.setBlockState(base.add(dx, 4, 2), wall, 2);
        }

        world.setBlockState(base.add(0, 1, -2), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 2, -2), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(2, 1, -3), Blocks.OAK_FENCE.getDefaultState(), 2);
        world.setBlockState(base.add(2, 2, -3), Blocks.TORCH.getDefaultState(), 2);
        world.setBlockState(base.add(-1, 1, 1), Blocks.CRAFTING_TABLE.getDefaultState(), 2);

        EntityVillager villager = new EntityVillager(world, rand.nextInt(6));
        villager.setPosition(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        world.spawnEntity(villager);
    }

    // Ветряная мельница с 4 лопастями
    private static void buildWindmill(World world, Random rand, BlockPos base) {
        prepareFoundation(world, base, 4, 4, 15, Blocks.COBBLESTONE.getDefaultState());
        IBlockState log = Blocks.LOG.getDefaultState();
        IBlockState wall = Blocks.WOOL.getDefaultState();
        IBlockState spruce = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.SPRUCE);

        for (int y = 1; y <= 9; y++) {
            int r = (y <= 4) ? 3 : 2;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) == r || Math.abs(dz) == r) {
                        boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                        world.setBlockState(base.add(dx, y, dz), corner ? log : (y <= 3 ? Blocks.STONEBRICK.getDefaultState() : wall), 2);
                    }
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlockState(base.add(dx, 10, dz), spruce, 2);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    world.setBlockState(base.add(dx, 11, dz), spruce, 2);
                }
            }
        }
        world.setBlockState(base.add(0, 12, 0), Blocks.OAK_FENCE.getDefaultState(), 2);

        world.setBlockState(base.add(0, 8, -3), log, 2);
        world.setBlockState(base.add(0, 8, -4), log, 2);
        for (int i = 1; i <= 4; i++) {
            world.setBlockState(base.add(0, 8 + i, -4), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(base.add(1, 8 + i, -4), wall, 2);
            world.setBlockState(base.add(0, 8 - i, -4), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(base.add(-1, 8 - i, -4), wall, 2);
            world.setBlockState(base.add(i, 8, -4), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(base.add(i, 7, -4), wall, 2);
            world.setBlockState(base.add(-i, 8, -4), Blocks.OAK_FENCE.getDefaultState(), 2);
            world.setBlockState(base.add(-i, 9, -4), wall, 2);
        }

        world.setBlockState(base.add(0, 1, -3), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 2, -3), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(base.add(0, 1, 0), Blocks.HAY_BLOCK.getDefaultState(), 2);

        EntityVillager miller = new EntityVillager(world, 0);
        miller.setPosition(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        world.spawnEntity(miller);
    }

    // Фермерское поле
    private static void buildCropField(World world, Random rand, BlockPos pos, int variant) {
        Block crop = (variant == 0) ? Blocks.WHEAT : (variant == 1 ? Blocks.CARROTS : Blocks.POTATOES);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean border = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (border) {
                    world.setBlockState(pos.add(dx, -1, dz), Blocks.LOG.getDefaultState(), 2);
                    if (!(dx == 0 && dz == -3)) {
                        world.setBlockState(pos.add(dx, 0, dz), Blocks.OAK_FENCE.getDefaultState(), 2);
                    }
                } else if (dx == 0) {
                    world.setBlockState(pos.add(dx, -1, dz), Blocks.WATER.getDefaultState(), 2);
                } else {
                    world.setBlockState(pos.add(dx, -1, dz), Blocks.FARMLAND.getDefaultState(), 2);
                    world.setBlockState(pos.add(dx, 0, dz), crop.getDefaultState().withProperty(BlockCrops.AGE, 7), 2);
                }
            }
        }
    }

    // Естественные извилистые тропинки с выпирающими краями
    private static void buildNaturalPath(World world, Random rand, BlockPos from, BlockPos to) {
        int steps = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ()));
        double phase = rand.nextDouble() * Math.PI * 2.0;

        for (int i = 0; i <= steps; i++) {
            double t = (steps == 0) ? 0.0 : (double) i / steps;
            double wiggle = Math.sin(t * Math.PI * 2.0 + phase) * 2.2 * Math.sin(t * Math.PI);
            int px = (int) Math.round(from.getX() + (to.getX() - from.getX()) * t + wiggle);
            int pz = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * t - wiggle * 0.7);

            for (int ox = -1; ox <= 2; ox++) {
                for (int oz = -1; oz <= 2; oz++) {
                    boolean core = (ox == 0 || ox == 1) && (oz == 0 || oz == 1);
                    boolean protrudingEdge = !core && rand.nextInt(4) == 0;
                    if (!core && !protrudingEdge) continue;

                    BlockPos ground = world.getTopSolidOrLiquidBlock(new BlockPos(px + ox, 0, pz + oz)).down();
                    if (ground.getY() >= 63 && world.getBlockState(ground).getBlock() == Blocks.GRASS) {
                        IBlockState block = (rand.nextInt(5) == 0) ? Blocks.GRAVEL.getDefaultState() : Blocks.GRASS_PATH.getDefaultState();
                        world.setBlockState(ground, block, 2);
                    }
                }
            }
        }
    }

    // Лагерь жителя-скитальца: палатка, костёр, скамейки, коновязь с ослом и припасы
    private static void buildWandererCamp(World world, Random rand, BlockPos base) {
        IBlockState groundState = world.getBlockState(base.down());
        if (!groundState.isFullCube() || groundState.getBlock() == Blocks.LEAVES || groundState.getBlock() == Blocks.LEAVES2) {
            return;
        }

        EnumDyeColor[] tentColors = {EnumDyeColor.BLUE, EnumDyeColor.RED, EnumDyeColor.GREEN, EnumDyeColor.ORANGE, EnumDyeColor.CYAN};
        EnumDyeColor mainColor = tentColors[rand.nextInt(tentColors.length)];
        IBlockState colorWool = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, mainColor);
        IBlockState whiteWool = Blocks.WOOL.getDefaultState();
        IBlockState fence = Blocks.OAK_FENCE.getDefaultState();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int y = 0; y <= 4; y++) {
                    world.setBlockState(base.add(dx, y, dz), Blocks.AIR.getDefaultState(), 2);
                }
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    world.setBlockState(base.add(dx, -1, dz), Blocks.PLANKS.getDefaultState(), 2);
                }
            }
        }

        world.setBlockState(base.add(0, 0, -2), fence, 2);
        world.setBlockState(base.add(0, 1, -2), fence, 2);
        world.setBlockState(base.add(0, 2, -2), fence, 2);
        world.setBlockState(base.add(0, 0, 2), fence, 2);
        world.setBlockState(base.add(0, 1, 2), fence, 2);
        world.setBlockState(base.add(0, 2, 2), fence, 2);

        for (int dz = -2; dz <= 2; dz++) {
            IBlockState stripe = (Math.abs(dz) % 2 == 0) ? colorWool : whiteWool;
            world.setBlockState(base.add(0, 3, dz), stripe, 2);
            world.setBlockState(base.add(-1, 2, dz), stripe, 2);
            world.setBlockState(base.add(1, 2, dz), stripe, 2);
            world.setBlockState(base.add(-2, 1, dz), stripe, 2);
            world.setBlockState(base.add(2, 1, dz), stripe, 2);
        }
        world.setBlockState(base.add(-1, 1, 2), colorWool, 2);
        world.setBlockState(base.add(1, 1, 2), colorWool, 2);
        world.setBlockState(base.add(0, 1, 2), whiteWool, 2);

        world.setBlockState(base.add(0, 0, 0), Blocks.CARPET.getDefaultState().withProperty(BlockCarpet.COLOR, mainColor), 2);
        world.setBlockState(base.add(-1, 0, 1), Blocks.CRAFTING_TABLE.getDefaultState(), 2);

        BlockPos chestPos = base.add(1, 0, 1);
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState(), 2);
        TileEntity te = world.getTileEntity(chestPos);
        if (te instanceof TileEntityChest) {
            ((TileEntityChest) te).setLootTable(LootTableList.CHESTS_SPAWN_BONUS_CHEST, rand.nextLong());
        }

        // Кострище и брёвна-скамейки перед палаткой
        BlockPos firePos = world.getTopSolidOrLiquidBlock(base.add(0, 0, -5));
        if (firePos.getY() >= 64 && Math.abs(firePos.getY() - base.getY()) <= 2) {
            world.setBlockState(firePos.down(), Blocks.NETHERRACK.getDefaultState(), 2);
            world.setBlockState(firePos, Blocks.FIRE.getDefaultState(), 2);
            world.setBlockState(firePos.add(1, -1, 0), Blocks.COBBLESTONE.getDefaultState(), 2);
            world.setBlockState(firePos.add(-1, -1, 0), Blocks.COBBLESTONE.getDefaultState(), 2);
            world.setBlockState(firePos.add(0, -1, 1), Blocks.COBBLESTONE.getDefaultState(), 2);
            world.setBlockState(firePos.add(0, -1, -1), Blocks.COBBLESTONE.getDefaultState(), 2);

            IBlockState logX = Blocks.LOG.getDefaultState().withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.X);
            IBlockState logZ = Blocks.LOG.getDefaultState().withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Z);
            BlockPos seat1 = world.getTopSolidOrLiquidBlock(firePos.add(0, 0, -2));
            BlockPos seat2 = world.getTopSolidOrLiquidBlock(firePos.add(2, 0, 0));
            if (seat1.getY() >= 64) world.setBlockState(seat1, logX, 2);
            if (seat2.getY() >= 64) world.setBlockState(seat2, logZ, 2);
        }

        // Коновязь, сено, котёл и осёл рядом с палаткой
        BlockPos stablePos = world.getTopSolidOrLiquidBlock(base.add(-4, 0, -1));
        if (stablePos.getY() >= 64 && Math.abs(stablePos.getY() - base.getY()) <= 3) {
            world.setBlockState(stablePos, fence, 2);
            world.setBlockState(stablePos.up(), fence, 2);
            world.setBlockState(stablePos.up(2), Blocks.TORCH.getDefaultState(), 2);
            world.setBlockState(stablePos.add(-1, 0, 1), Blocks.HAY_BLOCK.getDefaultState(), 2);
            world.setBlockState(stablePos.add(0, 0, 2), Blocks.CAULDRON.getDefaultState().withProperty(BlockCauldron.LEVEL, 3), 2);

            EntityDonkey donkey = new EntityDonkey(world);
            donkey.setPosition(stablePos.getX() - 1.5, stablePos.getY() + 1.0, stablePos.getZ() - 0.5);
            world.spawnEntity(donkey);
        }

        // Житель-скиталец
        EntityVillager wanderer = new EntityVillager(world, 1);
        wanderer.setPosition(base.getX() + 0.5, base.getY() + 0.5, base.getZ() - 2.5);
        world.spawnEntity(wanderer);
    }
}

