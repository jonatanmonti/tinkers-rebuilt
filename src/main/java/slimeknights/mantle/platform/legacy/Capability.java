package slimeknights.mantle.platform.legacy;

import slimeknights.mantle.platform.capabilities.Capabilities;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.Container;
import slimeknights.mantle.platform.legacy.SidedInvWrapper;
import slimeknights.mantle.platform.items.InvWrapper;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import javax.annotation.Nullable;

/**
 * Type of a capability an object may provide, compared by identity.
 * For the vanilla like capabilities, the static methods also look at what other Fabric mods provide.
 */
public final class Capability<T> {
  private final String name;
  @Nullable
  private final BlockApiLookup<T,Direction> blockLookup;
  @Nullable
  private final ItemApiLookup<? extends T,Void> itemLookup;

  private Capability(String name, @Nullable BlockApiLookup<T,Direction> blockLookup, @Nullable ItemApiLookup<? extends T,Void> itemLookup) {
    this.name = name;
    this.blockLookup = blockLookup;
    this.itemLookup = itemLookup;
  }

  /** Creates a capability only used by our own objects */
  public static <T> Capability<T> create(String name) {
    return new Capability<>(name, null, null);
  }

  /** Creates a capability which is also found using Fabric lookups */
  public static <T> Capability<T> create(String name, @Nullable BlockApiLookup<T,Direction> blockLookup, @Nullable ItemApiLookup<? extends T,Void> itemLookup) {
    return new Capability<>(name, blockLookup, itemLookup);
  }

  /** Searches in block entities, set while running to not search again if they have nothing */
  private static final ThreadLocal<Boolean> SEARCHING = new ThreadLocal<>();

  /** Lets the block lookups find what the block entities provide */
  public static void registerLookups() {
    registerLookup(ForgeCapabilities.FLUID_HANDLER);
    registerLookup(ForgeCapabilities.ITEM_HANDLER);
    // inventories from vanilla and other mods
    Capabilities.ItemHandler.BLOCK.registerFallback((level, pos, state, be, side) -> {
      if (side != null && be instanceof WorldlyContainer worldly) {
        return new SidedInvWrapper(worldly, side);
      }
      return be instanceof Container container ? new InvWrapper(container) : null;
    });
  }

  private static <T> void registerLookup(Capability<T> capability) {
    capability.blockLookup.registerFallback((level, pos, state, be, side) -> {
      if (be == null || SEARCHING.get() != null) {
        return null;
      }
      SEARCHING.set(true);
      try {
        return be.getCapability(capability, side).orElse(null);
      } finally {
        SEARCHING.remove();
      }
    });
  }

  /** Returns the optional if the other capability is this one */
  public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, LazyOptional<T> optional) {
    return this == toCheck ? optional.cast() : LazyOptional.empty();
  }

  /** Gets a capability from a block entity */
  public static <T> LazyOptional<T> get(@Nullable BlockEntity be, Capability<T> capability, @Nullable Direction side) {
    return be == null ? LazyOptional.empty() : be.getCapability(capability, side);
  }

  /** Finds the capability through the block lookup, for block entities that do not provide it directly */
  public static <T> LazyOptional<T> find(BlockEntity be, Capability<T> capability, @Nullable Direction side) {
    if (be.getLevel() != null && capability.blockLookup != null) {
      return LazyOptional.ofNullable(capability.blockLookup.find(be.getLevel(), be.getBlockPos(), be.getBlockState(), be, side));
    }
    return LazyOptional.empty();
  }

  /** Gets a capability from an item stack */
  public static <T> LazyOptional<T> get(ItemStack stack, Capability<T> capability) {
    if (stack.isEmpty()) {
      return LazyOptional.empty();
    }
    ICapabilityProvider provider = stack.getItem().initCapabilities(stack, null);
    if (provider != null) {
      LazyOptional<T> optional = provider.getCapability(capability, null);
      if (optional.isPresent()) {
        return optional;
      }
    }
    // capabilities added to items of the game or other mods
    LazyOptional<T> attached = CapabilityDispatcher.gather(stack).getCapability(capability, null);
    if (attached.isPresent()) {
      return attached;
    }
    if (capability.itemLookup != null) {
      return LazyOptional.ofNullable(capability.itemLookup.find(stack, null));
    }
    return LazyOptional.empty();
  }

  @Override
  public String toString() {
    return "Capability[" + name + ']';
  }
}
