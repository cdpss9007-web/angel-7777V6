package com.example.angelporcelainfly;

import com.example.angelporcelainfly.block.HeavenCloudFloorBlock;
import com.example.angelporcelainfly.block.HeavenlyKeyholeBlock;
import com.example.angelporcelainfly.block.HeavenlyStairCloudBlock;
import com.example.angelporcelainfly.block.SacredLightCloudBlock;
import com.example.angelporcelainfly.block.entity.HeavenlyKeyholeBlockEntity;
import com.example.angelporcelainfly.block.entity.SacredLightCloudBlockEntity;
import com.example.angelporcelainfly.effect.OracleEffect;
import com.example.angelporcelainfly.effect.SacredLightEffect;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.example.angelporcelainfly.item.AngelPorcelainFlyStatueItem;
import com.example.angelporcelainfly.item.AngelVariantSpawnEggItem;
import com.example.angelporcelainfly.item.HeavenlyKeyItem;
import com.example.angelporcelainfly.item.OracleScrollItem;
import com.example.angelporcelainfly.item.SacredBinderItem;
import com.example.angelporcelainfly.event.PhotonOrbManager;
import com.example.angelporcelainfly.network.PhotonChargeActionPayload;
import com.example.angelporcelainfly.network.PhotonOrbClientTracker;
import com.example.angelporcelainfly.network.PhotonOrbSyncPayload;
import com.example.angelporcelainfly.network.HeavenlyGateClientTracker;
import com.example.angelporcelainfly.network.HeavenlyGateSyncPayload;
import com.example.angelporcelainfly.network.SacredBeamPayload;
import com.example.angelporcelainfly.network.SacredBeamTracker;
import net.minecraft.server.level.ServerPlayer;
import com.example.angelporcelainfly.item.SacredLightCloudItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AngelPorcelainFlyMod.MOD_ID)
public class AngelPorcelainFlyMod {
    public static final String MOD_ID = "angelporcelainfly";

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // 飛行白瓷天使實體（支援豎琴、號角、捲軸書本、光球、聖劍、圓盾、空手共 7 種聖物形態）
    public static final DeferredHolder<EntityType<?>, EntityType<AngelPorcelainFlyEntity>> ANGEL_PORCELAIN_FLY =
            ENTITY_TYPES.register("angel_porcelain_fly", () -> EntityType.Builder
                    .of(AngelPorcelainFlyEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 1.55F)
                    .clientTrackingRange(10)
                    .build("angel_porcelain_fly"));

    // 聖潔之光白雲朵方塊與方塊實體
    public static final DeferredBlock<SacredLightCloudBlock> SACRED_LIGHT_CLOUD =
            BLOCKS.register("sacred_light_cloud", () -> new SacredLightCloudBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.SNOW)
                            .strength(0.35F)
                            .sound(SoundType.WOOL)
                            .noCollission()
                            .noOcclusion()
                            .lightLevel(state -> 12)
                            .isViewBlocking((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SacredLightCloudBlockEntity>> SACRED_LIGHT_CLOUD_BE =
            BLOCK_ENTITIES.register("sacred_light_cloud", () -> BlockEntityType.Builder
                    .of(SacredLightCloudBlockEntity::new, SACRED_LIGHT_CLOUD.get())
                    .build(null));

    public static final DeferredItem<Item> SACRED_LIGHT_CLOUD_ITEM =
            ITEMS.register("sacred_light_cloud", () -> new SacredLightCloudItem(
                    SACRED_LIGHT_CLOUD.get(), new Item.Properties()));

    // 天國鎖孔方塊、方塊實體與物品（以天國之鑰開啟持續 5 分鐘的天國天梯雲朵與 16 格高天門）
    public static final DeferredBlock<HeavenlyKeyholeBlock> HEAVENLY_KEYHOLE =
            BLOCKS.register("heavenly_keyhole", () -> new HeavenlyKeyholeBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.SNOW)
                            .strength(1.5F, 6.0F)
                            .sound(SoundType.STONE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(HeavenlyKeyholeBlock.UNLOCKED) ? 15 : 12)
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeavenlyKeyholeBlockEntity>> HEAVENLY_KEYHOLE_BE =
            BLOCK_ENTITIES.register("heavenly_keyhole", () -> BlockEntityType.Builder
                    .of(HeavenlyKeyholeBlockEntity::new, HEAVENLY_KEYHOLE.get())
                    .build(null));

    public static final DeferredItem<Item> HEAVENLY_KEYHOLE_ITEM =
            ITEMS.register("heavenly_keyhole", () -> new BlockItem(
                    HEAVENLY_KEYHOLE.get(), new Item.Properties().rarity(Rarity.RARE)));

    // 天國天梯雲朵方塊（可穩固步行攀登的發光雲階，15 級光源）
    public static final DeferredBlock<HeavenlyStairCloudBlock> HEAVENLY_STAIR_CLOUD =
            BLOCKS.register("heavenly_stair_cloud", () -> new HeavenlyStairCloudBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.SNOW)
                            .strength(0.35F)
                            .noLootTable()
                            .sound(SoundType.WOOL)
                            .noOcclusion()
                            .lightLevel(state -> 15)
                            .isViewBlocking((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
            ));

    // 天國雲朵地板方塊（天國聖殿與白色至高者神位前的純白金暉雲海地板，15 級柔和聖光）
    public static final DeferredBlock<HeavenCloudFloorBlock> HEAVEN_CLOUD_FLOOR =
            BLOCKS.register("heaven_cloud_floor", () -> new HeavenCloudFloorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.SNOW)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .sound(SoundType.WOOL)
                            .lightLevel(state -> 15)
            ));

    public static final DeferredItem<Item> HEAVEN_CLOUD_FLOOR_ITEM =
            ITEMS.register("heaven_cloud_floor", () -> new BlockItem(
                    HEAVEN_CLOUD_FLOOR.get(), new Item.Properties().rarity(Rarity.RARE)));

    // 天國之鑰（開啟天國鎖孔，召喚 5 分鐘天國天梯雲朵與 16 格高天門）
    public static final DeferredItem<Item> HEAVENLY_KEY =
            ITEMS.register("heavenly_key", () -> new HeavenlyKeyItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // 神諭卷軸（持有時背後顯現 64 道背景光，獲得聖潔之光 VII + 神諭 BUFF，並可與 7 位不同器具的天使簽下契約）
    public static final DeferredItem<Item> ORACLE_SCROLL =
            ITEMS.register("oracle_scroll", () -> new OracleScrollItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // 神聖束縛器（簽訂 7 天使契約且持有神諭者無條件擁有，神聖光束直線範圍攻擊，777 傷害僅對敵對生物有效）
    public static final DeferredItem<Item> SACRED_BINDER =
            ITEMS.register("sacred_binder", () -> new SacredBinderItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // 七位天使雕像物品（豎琴 / 號角 / 捲軸書本 / 光球 / 聖劍 / 圓盾 / 空手）
    public static final DeferredItem<Item> ANGEL_PORCELAIN_FLY_STATUE =
            ITEMS.register("angel_porcelain_fly_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.LYRE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_HORN_STATUE =
            ITEMS.register("angel_porcelain_horn_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.HORN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SCROLL_STATUE =
            ITEMS.register("angel_porcelain_scroll_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.SCROLL_BOOK, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_ORB_STATUE =
            ITEMS.register("angel_porcelain_orb_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.LIGHT_ORB, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SWORD_STATUE =
            ITEMS.register("angel_porcelain_sword_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.SWORD, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SHIELD_STATUE =
            ITEMS.register("angel_porcelain_shield_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.SHIELD, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_EMPTY_STATUE =
            ITEMS.register("angel_porcelain_empty_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.EMPTY_HAND, new Item.Properties().stacksTo(16)));

    // 七位天使生怪蛋
    public static final DeferredItem<Item> ANGEL_PORCELAIN_FLY_SPAWN_EGG =
            ITEMS.register("angel_porcelain_fly_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.LYRE, 0xFAF8F3, 0xE8C45A, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_HORN_SPAWN_EGG =
            ITEMS.register("angel_porcelain_horn_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.HORN, 0xFAF8F3, 0xF2B949, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SCROLL_SPAWN_EGG =
            ITEMS.register("angel_porcelain_scroll_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.SCROLL_BOOK, 0xFAF8F3, 0xD9B36C, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_ORB_SPAWN_EGG =
            ITEMS.register("angel_porcelain_orb_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.LIGHT_ORB, 0xFFFDF5, 0xFFE382, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SWORD_SPAWN_EGG =
            ITEMS.register("angel_porcelain_sword_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.SWORD, 0xFAF8F3, 0xE6C365, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SHIELD_SPAWN_EGG =
            ITEMS.register("angel_porcelain_shield_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.SHIELD, 0xFAF8F3, 0xD8B04C, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_EMPTY_SPAWN_EGG =
            ITEMS.register("angel_porcelain_empty_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.EMPTY_HAND, 0xFFFDF8, 0xF7E199, new Item.Properties()));

    // 正面狀態效果：聖潔之光 & 神諭
    public static final DeferredHolder<MobEffect, SacredLightEffect> SACRED_LIGHT_EFFECT =
            MOB_EFFECTS.register("sacred_light", SacredLightEffect::new);

    public static final DeferredHolder<MobEffect, OracleEffect> ORACLE_EFFECT =
            MOB_EFFECTS.register("oracle", OracleEffect::new);

    // 專屬創造模式物品欄
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ANGEL_FLY_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.angelporcelainfly.main"))
                    .icon(() -> new ItemStack(ANGEL_PORCELAIN_FLY_STATUE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ORACLE_SCROLL.get());
                        output.accept(SACRED_BINDER.get());
                        output.accept(HEAVENLY_KEY.get());
                        output.accept(HEAVENLY_KEYHOLE_ITEM.get());
                        output.accept(SACRED_LIGHT_CLOUD_ITEM.get());
                        output.accept(HEAVEN_CLOUD_FLOOR_ITEM.get());
                        output.accept(ANGEL_PORCELAIN_FLY_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_HORN_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_SCROLL_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_ORB_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_SWORD_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_SHIELD_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_EMPTY_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_FLY_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_HORN_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_SCROLL_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_ORB_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_SWORD_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_SHIELD_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_EMPTY_SPAWN_EGG.get());
                    })
                    .build());

    public AngelPorcelainFlyMod(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerPayloads);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                SacredBeamPayload.TYPE,
                SacredBeamPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        SacredBeamTracker.addBeam(
                                payload.startX(), payload.startY(), payload.startZ(),
                                payload.endX(), payload.endY(), payload.endZ(),
                                payload.photonBloom()
                        )
                )
        );

        registrar.playToClient(
                PhotonOrbSyncPayload.TYPE,
                PhotonOrbSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        PhotonOrbClientTracker.update(payload.chargingOrbs(), payload.flyingOrbs())
                )
        );

        registrar.playToServer(
                PhotonChargeActionPayload.TYPE,
                PhotonChargeActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        PhotonOrbManager.handleChargeAction(serverPlayer, payload.action());
                    }
                })
        );

        registrar.playToClient(
                HeavenlyGateSyncPayload.TYPE,
                HeavenlyGateSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        HeavenlyGateClientTracker.update(payload.gates())
                )
        );
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ANGEL_PORCELAIN_FLY.get(), AngelPorcelainFlyEntity.createAttributes().build());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ANGEL_PORCELAIN_FLY_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_HORN_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_SCROLL_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_ORB_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_SWORD_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_SHIELD_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_EMPTY_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SACRED_LIGHT_CLOUD_ITEM);
            event.accept(HEAVENLY_KEYHOLE_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ORACLE_SCROLL);
            event.accept(SACRED_BINDER);
            event.accept(HEAVENLY_KEY);
        }
    }
}
