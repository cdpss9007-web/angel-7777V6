package com.example.angelporcelainfly.world;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * 天國聖殿與「白色至高者神位」建築生成器：
 * - 在天國維度 (angelporcelainfly:heaven) 中央生成純白金暉雲朵地板、白金聖道、
 *   七階昇華白玉聖階、高聳的「白色至高者神位」寶座，以及後方「歸返人間光門」底座。
 */
public class HeavenSanctuaryBuilder {

    public static final int FLOOR_Y = 100;
    public static final double ARRIVAL_X = 0.5D;
    public static final double ARRIVAL_Y = 101.0D;
    public static final double ARRIVAL_Z = 12.5D;
    public static final float ARRIVAL_YAW = 180.0F; // 正面向北望向「白色至高者神位」

    public static final double RETURN_PORTAL_X = 0.5D;
    public static final double RETURN_PORTAL_Y = 101.0D;
    public static final double RETURN_PORTAL_Z = 19.5D;

    public static void ensureSanctuaryBuilt(ServerLevel heavenLevel) {
        BlockPos markerPos = new BlockPos(0, FLOOR_Y, -12);
        if (heavenLevel.getBlockState(markerPos).is(Blocks.GOLD_BLOCK)) {
            return; // 聖殿已建構完成
        }

        BlockState cloudFloor = AngelPorcelainFlyMod.HEAVEN_CLOUD_FLOOR.get().defaultBlockState();
        BlockState smoothQuartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState quartzPillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState chiseledQuartz = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        BlockState quartzSlabBottom = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState quartzSlabTop = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState goldBlock = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState endRod = Blocks.END_ROD.defaultBlockState();

        // 1. 鋪設主聖殿圓形雲朵地板（半徑 24 格，層次分明的蓬鬆雲海邊緣）
        for (int dx = -25; dx <= 25; dx++) {
            for (int dz = -25; dz <= 25; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= 23.5D) {
                    heavenLevel.setBlock(new BlockPos(dx, FLOOR_Y, dz), cloudFloor, 2);
                    if (dist <= 21.0D) {
                        heavenLevel.setBlock(new BlockPos(dx, FLOOR_Y - 1, dz), cloudFloor, 2);
                    }
                    if (dist <= 16.0D && (dx + dz) % 2 == 0) {
                        heavenLevel.setBlock(new BlockPos(dx, FLOOR_Y - 2, dz), cloudFloor, 2);
                    }
                }
            }
        }

        // 2. 在主聖殿外圍點綴 6 座漂浮雲朵浮島，增添天國雲海層次感
        int[][] cloudIslands = new int[][]{
                {-30, -8}, {30, -8},
                {-28, 12}, {28, 12},
                {-18, -28}, {18, -28}
        };
        for (int[] island : cloudIslands) {
            int cx = island[0];
            int cz = island[1];
            for (int ix = -4; ix <= 4; ix++) {
                for (int iz = -4; iz <= 4; iz++) {
                    if (ix * ix + iz * iz <= 15) {
                        heavenLevel.setBlock(new BlockPos(cx + ix, FLOOR_Y, cz + iz), cloudFloor, 2);
                        if (ix * ix + iz * iz <= 7) {
                            heavenLevel.setBlock(new BlockPos(cx + ix, FLOOR_Y - 1, cz + iz), cloudFloor, 2);
                        }
                    }
                }
            }
        }

        // 3. 鋪設從傳送抵達點 (Z = +15) 直通白色至高者神位前 (Z = -4) 的純白金邊聖道
        for (int z = -4; z <= 16; z++) {
            for (int x = -2; x <= 2; x++) {
                BlockPos p = new BlockPos(x, FLOOR_Y, z);
                if (Math.abs(x) == 2) {
                    heavenLevel.setBlock(p, (z % 2 == 0) ? goldBlock : chiseledQuartz, 2);
                } else {
                    heavenLevel.setBlock(p, smoothQuartz, 2);
                }
            }
        }

        // 聖道兩側 6 對白瓷金柱聖燈
        for (int z : new int[]{14, 9, 4, -1}) {
            for (int side : new int[]{-4, 4}) {
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 1, z), chiseledQuartz, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 2, z), quartzPillar, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 3, z), quartzPillar, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 4, z), goldBlock, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 5, z), seaLantern, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 6, z), endRod, 2);
            }
        }

        // 4. 建造「白色至高者神位」前的七階純白聖階與神聖聖壇 (Z = -5 到 Z = -16)
        // 寬 11 格 × 深 11 格的純白神殿基座
        for (int x = -6; x <= 6; x++) {
            for (int z = -16; z <= -5; z++) {
                heavenLevel.setBlock(new BlockPos(x, FLOOR_Y, z), smoothQuartz, 2);
                if (Math.abs(x) == 6 || z == -16 || z == -5) {
                    heavenLevel.setBlock(new BlockPos(x, FLOOR_Y, z), goldBlock, 2);
                }
            }
        }

        // 七階平順半階白玉聖階（Z = -5 升至 Z = -11，高度從 100.5 升至 104.0）
        for (int step = 0; step < 7; step++) {
            int sz = -5 - step;
            int baseY = FLOOR_Y + 1 + (step / 2);
            boolean isTopHalf = (step % 2 == 1);
            int halfWidth = 4 - (step / 4);

            for (int x = -halfWidth; x <= halfWidth; x++) {
                if (step >= 2) {
                    for (int fillY = FLOOR_Y + 1; fillY < baseY; fillY++) {
                        heavenLevel.setBlock(new BlockPos(x, fillY, sz), smoothQuartz, 2);
                    }
                }
                BlockState stepState = isTopHalf ? smoothQuartz : quartzSlabBottom;
                if (Math.abs(x) == halfWidth) {
                    heavenLevel.setBlock(new BlockPos(x, baseY, sz), isTopHalf ? goldBlock : quartzSlabBottom, 2);
                } else {
                    heavenLevel.setBlock(new BlockPos(x, baseY, sz), stepState, 2);
                }
            }
        }

        // 神位至高聖台（Z = -12 到 Z = -15，頂面高度 Y = 104）
        for (int x = -4; x <= 4; x++) {
            for (int z = -15; z <= -12; z++) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
                    heavenLevel.setBlock(new BlockPos(x, y, z), smoothQuartz, 2);
                }
                if (Math.abs(x) == 4 || z == -15) {
                    heavenLevel.setBlock(new BlockPos(x, FLOOR_Y + 3, z), goldBlock, 2);
                }
            }
        }

        // 5. 雕刻「白色至高者神位」純白黃金寶座（位於 (0, 104, -13)）
        int throneY = FLOOR_Y + 4; // 104
        // 寶座底座與黃金聖紋
        for (int x = -2; x <= 2; x++) {
            for (int z = -14; z <= -12; z++) {
                heavenLevel.setBlock(new BlockPos(x, throneY, z), (x == 0 && z == -13) ? goldBlock : smoothQuartz, 2);
            }
        }
        // 寶座純白座墊與黃金扶手
        heavenLevel.setBlock(new BlockPos(0, throneY, -13), quartzSlabTop, 2);
        for (int side : new int[]{-1, 1}) {
            heavenLevel.setBlock(new BlockPos(side, throneY + 1, -13), chiseledQuartz, 2);
            heavenLevel.setBlock(new BlockPos(side, throneY + 1, -12), goldBlock, 2);
            heavenLevel.setBlock(new BlockPos(side, throneY + 2, -13), endRod, 2);
        }
        // 寶座高聳純白聖背與光耀背屏（Z = -14，高至 Y = 111）
        for (int x = -1; x <= 1; x++) {
            for (int h = 1; h <= 6; h++) {
                BlockState backMat = (x == 0 && (h == 3 || h == 5)) ? seaLantern
                        : (x == 0 ? smoothQuartz : quartzPillar);
                heavenLevel.setBlock(new BlockPos(x, throneY + h, -14), backMat, 2);
            }
        }
        heavenLevel.setBlock(new BlockPos(0, throneY + 7, -14), goldBlock, 2);
        heavenLevel.setBlock(new BlockPos(0, throneY + 8, -14), endRod, 2);

        // 神位兩側環列 4 座純白飛翼聖柱（高 14 格）
        for (int side : new int[]{-5, 5}) {
            for (int pz : new int[]{-14, -9}) {
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 1, pz), goldBlock, 2);
                for (int h = 2; h <= 11; h++) {
                    heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + h, pz), quartzPillar, 2);
                }
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 12, pz), chiseledQuartz, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 13, pz), seaLantern, 2);
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + 14, pz), endRod, 2);
            }
        }

        // 神位頂部橫跨聖拱楣（Y = 113）
        for (int x = -5; x <= 5; x++) {
            heavenLevel.setBlock(new BlockPos(x, FLOOR_Y + 13, -14), (Math.abs(x) % 2 == 0) ? goldBlock : smoothQuartz, 2);
        }

        // 標記座標點，確保不會重複生成
        heavenLevel.setBlock(markerPos, goldBlock, 2);

        // 6. 在抵達點後方 (Z = +19) 建造「歸返人間光門」白玉門框（方便隨時返回主世界）
        for (int side : new int[]{-2, 2}) {
            for (int h = 1; h <= 5; h++) {
                heavenLevel.setBlock(new BlockPos(side, FLOOR_Y + h, 19), (h == 5) ? goldBlock : quartzPillar, 2);
            }
        }
        for (int x = -2; x <= 2; x++) {
            heavenLevel.setBlock(new BlockPos(x, FLOOR_Y + 6, 19), (x == 0) ? seaLantern : smoothQuartz, 2);
        }
    }
}
