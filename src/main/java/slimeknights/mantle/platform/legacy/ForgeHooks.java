package slimeknights.mantle.platform.legacy;

import java.util.Optional;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.core.component.DataComponents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.common.FuelItem;
import slimeknights.mantle.platform.event.living.LivingFallEvent;
import slimeknights.mantle.platform.event.living.LivingGetProjectileEvent;
import slimeknights.mantle.platform.event.player.CriticalHitEvent;
import slimeknights.mantle.platform.event.player.PlayerInteractEvent;

import javax.annotation.Nullable;

/** Events fired by our own logic */
public class ForgeHooks {
  /** Burn time of coal, used when the exact time is unknown */
  private static final int DEFAULT_BURN_TIME = 1600;

  private ForgeHooks() {}

  public static PlayerInteractEvent.RightClickBlock onRightClickBlock(Player player, InteractionHand hand, BlockPos pos, BlockHitResult hit) {
    return Platform.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, hand, pos, hit, InteractionResult.PASS));
  }

  /** Returns null if nothing handled the interaction */
  @Nullable
  public static InteractionResult onInteractEntityAt(Player player, Entity target, Vec3 hit, InteractionHand hand) {
    PlayerInteractEvent.EntityInteract event = Platform.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(player, hand, target, InteractionResult.PASS));
    return event.isCanceled() ? event.getCancellationResult() : null;
  }

  public static ItemStack getProjectile(LivingEntity living, ItemStack weapon, ItemStack ammo) {
    return Platform.EVENT_BUS.post(new LivingGetProjectileEvent(living, weapon, ammo)).getProjectileItemStack();
  }

  /** Returns null if the hit is not critical */
  @Nullable
  public static CriticalHitEvent getCriticalHit(Player player, Entity target, boolean vanillaCritical, float modifier) {
    CriticalHitEvent event = Platform.EVENT_BUS.post(new CriticalHitEvent(player, target, modifier, vanillaCritical, vanillaCritical));
    return event.isCriticalHit() ? event : null;
  }

  /** Asks other mods if the block can be broken, returning -1 if it cannot */
  public static int onBlockBreakEvent(Level level, GameType type, Player player, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos)) ? 0 : -1;
  }

  /** Gets the burn time a stack has in a furnace. Clients of a remote server do not know the exact time, just whether it is a fuel. */
  public static int getBurnTime(ItemStack stack, @Nullable RecipeType<?> type) {
    if (stack.getItem() instanceof FuelItem fuel) {
      return fuel.getBurnTime(stack, type);
    }
    CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
    if (fuel == null) {
      return 0;
    }
    if (fuel.burnTime() instanceof ResolvableInt.Constant(int time)) {
      return time;
    }
    MinecraftServer server = Platform.getServer();
    if (server == null) {
      return DEFAULT_BURN_TIME;
    }
    BlockState furnace = Blocks.FURNACE.defaultBlockState();
    FurnaceBlockEntity entity = new FurnaceBlockEntity(BlockPos.ZERO, furnace);
    LootParams params = new LootParams.Builder(server.overworld())
      .withParameter(LootContextParams.BLOCK_STATE, furnace)
      .withParameter(LootContextParams.BLOCK_ENTITY, entity)
      .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
      .withParameter(LootContextParams.CONTAINER, entity)
      .create(LootContextParamSets.CONTAINER_PROCESS);
    return fuel.burnTime().get(new LootContext.Builder(params).create(Optional.empty()), 0);
  }

  /** Result is distance and damage multiplier, null if canceled */
  @Nullable
  public static float[] onLivingFall(LivingEntity entity, double distance, float multiplier) {
    LivingFallEvent event = Platform.EVENT_BUS.post(new LivingFallEvent(entity, distance, multiplier));
    return event.isCanceled() ? null : new float[] {(float) event.getDistance(), event.getDamageMultiplier()};
  }
}
