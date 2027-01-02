package slimeknights.mantle.platform;

import slimeknights.mantle.platform.event.player.PlayerInteractEvent;
import slimeknights.mantle.platform.event.player.PlayerEvent;
import slimeknights.mantle.platform.event.living.LivingEquipmentChangeEvent;
import slimeknights.mantle.platform.event.ServerStoppingEvent;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import slimeknights.tconstruct.common.TinkerStartup;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.MantleMod;
import slimeknights.mantle.platform.common.FuelItem;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.platform.event.OnDatapackSyncEvent;
import slimeknights.mantle.platform.event.TagsUpdatedEvent;
import slimeknights.mantle.platform.registries.DeferredRegister;
import slimeknights.mantle.platform.registries.PlatformRegistries;

/** Main entry point, starts each of the mods in the jar in the order they need */
public class ModEntry implements ModInitializer {
  @Override
  public void onInitialize() {
    PlatformRegistries.init();
    MantleMod.construct();
    TinkerStartup.construct();

    DeferredRegister.registerAll();
    IngredientType.registerSerializers();

    MantleMod.setup();
    TinkerStartup.setup();
    registerCallbacks();
    registerBlockEntityLoading();
  }

  /** Block entities added since the last tick, they get told they are loaded once their chunk is ready */
  private static final java.util.Queue<net.minecraft.world.level.block.entity.BlockEntity> LOADED = new java.util.concurrent.ConcurrentLinkedQueue<>();

  /** Runs the load and unload methods of our block entities */
  private static void registerBlockEntityLoading() {
    net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
      if (entity instanceof slimeknights.mantle.block.entity.MantleBlockEntity) {
        LOADED.add(entity);
      }
    });
    net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(server -> {
      net.minecraft.world.level.block.entity.BlockEntity entity;
      while ((entity = LOADED.poll()) != null) {
        if (!entity.isRemoved()) {
          entity.onLoad();
        }
      }
    });
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> LOADED.clear());
    net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> entity.invalidateCaps());
  }

  /** Passing keeps going in Fabric, so a canceled event needs another result */
  private static InteractionResult canceled(InteractionResult result) {
    return result == InteractionResult.PASS ? InteractionResult.SUCCESS : result;
  }

  /** Connects the Fabric callbacks to our own events */
  private static void registerCallbacks() {
    ServerLifecycleEvents.SERVER_STARTING.register(Platform::setServer);
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> Platform.setServer(null));
    ServerLifecycleEvents.SERVER_STOPPING.register(server -> Platform.EVENT_BUS.post(new ServerStoppingEvent(server)));
    ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, from, to) -> Platform.EVENT_BUS.post(new LivingEquipmentChangeEvent(entity, slot, from, to)));
    ServerPlayerEvents.COPY_FROM.register((from, to, alive) -> Platform.EVENT_BUS.post(new PlayerEvent.Clone(to, from, !alive)));
    ServerPlayerEvents.AFTER_RESPAWN.register((from, to, alive) -> Platform.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(to)));
    ServerPlayerEvents.JOIN.register(player -> Platform.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player)));
    ServerPlayerEvents.LEAVE.register(player -> Platform.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player)));
    ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> Platform.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(player)));
    AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
      PlayerInteractEvent.LeftClickBlock event = Platform.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player, pos, direction));
      return event.isCanceled() ? canceled(event.getCancellationResult()) : InteractionResult.PASS;
    });
    UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
      PlayerInteractEvent.RightClickBlock event = Platform.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, hand, hit.getBlockPos(), hit, InteractionResult.PASS));
      return event.isCanceled() ? canceled(event.getCancellationResult()) : InteractionResult.PASS;
    });
    CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> Platform.EVENT_BUS.post(new TagsUpdatedEvent()));
    ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> Platform.EVENT_BUS.post(new OnDatapackSyncEvent(player.level().getServer().getPlayerList(), player)));
    slimeknights.mantle.platform.common.DispenserBehaviors.init();
    DefaultItemComponentEvents.MODIFY.register(context -> context.modify(FuelItem.class::isInstance, (builder, item) -> {
      int time = ((FuelItem) item).getBurnTime(ItemStack.EMPTY, null);
      if (time > 0) {
        builder.set(DataComponents.COOKING_FUEL, new CookingFuel(new ResolvableInt.Constant(time), ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)));
      }
    }));
    // 150% efficiency compared to lava bucket, compare to casting blaze rods, which cast into 120%
    DefaultItemComponentEvents.MODIFY.register(context -> context.modify(item -> item == slimeknights.tconstruct.fluids.TinkerFluids.blazingBlood.asItem(), (builder, item) ->
      builder.set(DataComponents.COOKING_FUEL, new CookingFuel(new ResolvableInt.Constant(30000), ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)))));
  }
}
