package com.asbestosstar.futurecar;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(FutureCar.MODID)
public class FutureCar
{
    // Define mod id in a common place for everything to reference
    public static final String MODID = "futurecar";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

 // In FutureCar.java, inside the class fields
    public static final RegistryObject<Block> CHARGER_BLOCK = BLOCKS.register("charger_block", ChargerBlock::new);
    public static final RegistryObject<Item> CHARGER_BLOCK_ITEM = ITEMS.register("charger_block", () -> new BlockItem(CHARGER_BLOCK.get(), new Item.Properties()));



    
    public static final DeferredRegister<EntityType<?>> ENTITY = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);

    
    
    
    public static final RegistryObject<EntityType<FutureCarEntity>> FUTURECAR = ENTITY.register("futurecar", () -> EntityType.Builder.of(FutureCarEntity::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build("futurecar"));

    
    
    
    public static final RegistryObject<Item> FUTURE_CAR_SUMMON = ITEMS.register("future_car_summon", () -> new FutureCarSpawn());
    
    
    // Creates a creative tab with the id "examplemod:example_tab" for the example item, that is placed after the combat tab
    public static final RegistryObject<CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("future_car_group", () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> CHARGER_BLOCK_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(FUTURE_CAR_SUMMON.get()); // Add the example item to the tab. For your own tabs, this method is preferred over the event
                output.accept(CHARGER_BLOCK_ITEM.get());
            }).build());

    
    public FutureCar(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();


        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);

        
        ENTITY.register(modEventBus);
        
        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        
        
        
    }

    private static final int TICK_INTERVAL = 200; // 10s
    private static int ticker = 0;

    @SubscribeEvent
    public static void onWorldTick(net.minecraftforge.event.TickEvent.LevelTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (!(e.level instanceof net.minecraft.server.level.ServerLevel level)) return;
        if (!level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;

        if (++ticker % TICK_INTERVAL != 0) return;

        for (net.minecraft.server.level.ServerPlayer player : level.players()) {
            if (level.random.nextFloat() > 0.25f) continue; // 25% chance per check

            int dx = 32 + level.random.nextInt(16);
            int dz = 32 + level.random.nextInt(16);
            if (level.random.nextBoolean()) dx = -dx;
            if (level.random.nextBoolean()) dz = -dz;

            int x = net.minecraft.util.Mth.floor(player.getX() + dx);
            int z = net.minecraft.util.Mth.floor(player.getZ() + dz);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);

            int nearby = level.getEntitiesOfClass(FutureCarEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(48)).size();
            if (nearby >= 3) continue;

            FutureCarEntity car = FutureCar.FUTURECAR.get().create(level);
            if (car != null) {
                car.moveTo(x + 0.5, y + 0.1, z + 0.5, level.random.nextFloat() * 360f, 0f);
                level.addFreshEntity(car);
            }
        }
    }


    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS)
            event.accept(CHARGER_BLOCK_ITEM);
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        // Do something when the server starts
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
    
        

    	
    	@SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {

    }
    	
    	
    	
        @SubscribeEvent
        public static void onRenderRegister(EntityRenderersEvent event)
        {


        	
            EntityRenderers.register(FUTURECAR.get(), FutureCarRenderer::new);
            //EntityRenderers.register(FUTURECAR.get(), BoatFutureCarRenderer::new);

        	
        }

    
    
    
    }
    

    
    
    
    
}
