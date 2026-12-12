package com.example.angelporcelainfly;

import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.item.AngelPorcelainFlyStatueItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AngelPorcelainFlyMod.MOD_ID)
public class AngelPorcelainFlyMod {
    public static final String MOD_ID = "angelporcelainfly";

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<AngelPorcelainFlyEntity>> ANGEL_PORCELAIN_FLY =
            ENTITY_TYPES.register("angel_porcelain_fly", () -> EntityType.Builder
                    .of(AngelPorcelainFlyEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 1.55F)
                    .clientTrackingRange(8)
                    .build("angel_porcelain_fly"));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_FLY_STATUE =
            ITEMS.register("angel_porcelain_fly_statue", () -> new AngelPorcelainFlyStatueItem(
                    new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_FLY_SPAWN_EGG =
            ITEMS.register("angel_porcelain_fly_spawn_egg", () -> new DeferredSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, 0xFAF8F3, 0xE8C45A, new Item.Properties()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ANGEL_FLY_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.angelporcelainfly.main"))
                    .icon(() -> new ItemStack(ANGEL_PORCELAIN_FLY_STATUE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ANGEL_PORCELAIN_FLY_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_FLY_SPAWN_EGG.get());
                    })
                    .build());

    public AngelPorcelainFlyMod(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::addCreative);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ANGEL_PORCELAIN_FLY.get(), AngelPorcelainFlyEntity.createAttributes().build());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ANGEL_PORCELAIN_FLY_SPAWN_EGG);
        }
    }
}
