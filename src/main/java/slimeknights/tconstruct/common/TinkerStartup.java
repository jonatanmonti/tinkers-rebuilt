package slimeknights.tconstruct.common;

import slimeknights.mantle.loot.LootDataManager;
import slimeknights.tconstruct.fluids.TinkerFluids;
import net.minecraft.world.item.Items;
import slimeknights.mantle.platform.fluids.FluidAttributes;
import slimeknights.mantle.platform.fluids.FluidBucketWrapper;
import slimeknights.tconstruct.common.recipe.RecipeCacheInvalidator;
import slimeknights.mantle.recipe.helper.RecipeIdContext;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.data.ContextReloadListener;
import slimeknights.mantle.platform.event.AddReloadListenerEvent;
import slimeknights.mantle.platform.event.lifecycle.EntityAttributeCreationEvent;
import slimeknights.mantle.platform.event.lifecycle.EntityAttributeModificationEvent;
import slimeknights.mantle.platform.event.lifecycle.FMLCommonSetupEvent;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.fluids.FluidEvents;
import slimeknights.tconstruct.shared.CommonsEvents;
import slimeknights.tconstruct.tools.logic.DoubleJumpHandler;
import slimeknights.tconstruct.tools.logic.InteractionHandler;
import slimeknights.tconstruct.tools.logic.ModifierEvents;
import slimeknights.tconstruct.tools.logic.ToolEvents;
import slimeknights.tconstruct.tools.modifiers.ModifierLootModifier;
import slimeknights.tconstruct.world.WorldEvents;

/** Runs the startup steps that other loaders do for the mod */
public class TinkerStartup {
  private TinkerStartup() {}

  /** Creates the mod and queues its registries */
  public static void construct() {
    TinkerDispensers.init();
    // must be listening before the registries are filled
    Platform.MOD_BUS.register(Sounds.class);
    Platform.MOD_BUS.register(TConstruct.class);
    for (Class<?> clazz : new Class<?>[] {FluidEvents.class, CommonsEvents.class, DoubleJumpHandler.class, InteractionHandler.class, ModifierEvents.class, ToolEvents.class, WorldEvents.class}) {
      Platform.EVENT_BUS.register(clazz);
    }
    new TConstruct();
  }

  /** Runs once all objects are registered */
  public static void setup() {
    RecipeIdContext.beforeLoad(RecipeCacheInvalidator::beforeRecipes);
    FluidAttributes.register(TConstruct.MOD_ID);
    FluidBucketWrapper.registerSpecial(Items.MILK_BUCKET, TinkerFluids.milk::get);
    FluidBucketWrapper.registerSpecial(Items.POWDER_SNOW_BUCKET, TinkerFluids.powderedSnow::get);
    Platform.MOD_BUS.post(new EntityAttributeCreationEvent());
    Platform.MOD_BUS.post(new EntityAttributeModificationEvent());
    Platform.MOD_BUS.post(new FMLCommonSetupEvent());
    Platform.EVENT_BUS.post(new AddReloadListenerEvent(ContextReloadListener::register));
    LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
      LootDataManager.replaceLoot(table, context, drops);
      ModifierLootModifier.apply(drops, context);
      LootDataManager.addLoot(table, context, drops);
    });
  }
}
