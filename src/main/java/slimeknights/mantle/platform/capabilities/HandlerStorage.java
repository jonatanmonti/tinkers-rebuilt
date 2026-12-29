package slimeknights.mantle.platform.capabilities;

import com.google.common.collect.MapMaker;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.block.entity.MantleBlockEntity;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.mantle.platform.items.IItemHandler;
import slimeknights.mantle.platform.legacy.Capability;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;

import java.util.Iterator;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * Lets hoppers and the pipes from other mods use our inventories and tanks.
 * Our handlers can only simulate a single operation, so just one kind of it is done in each transaction. The real change happens once the transaction ends.
 */
public abstract class HandlerStorage<V extends TransferVariant<?>> extends SnapshotParticipant<HandlerStorage.Pending<V>> implements Storage<V> {
  /** Value for the slot when inserting */
  private static final int INSERT = -1;

  /** Operation waiting for the end of the transaction */
  protected record Pending<V>(V variant, int slot, long amount) {}

  private final Pending<V> none;
  private Pending<V> pending;

  protected HandlerStorage(V blank) {
    this.none = new Pending<>(blank, INSERT, 0);
    this.pending = none;
  }

  /** Registers the storages for all our block entities */
  public static void register() {
    register(ItemStorage.SIDED, ForgeCapabilities.ITEM_HANDLER, Items::new);
    register(FluidStorage.SIDED, ForgeCapabilities.FLUID_HANDLER, Fluids::new);
  }

  private static <T, V> void register(BlockApiLookup<Storage<V>,Direction> lookup, Capability<T> capability, Function<T,Storage<V>> constructor) {
    // the same handler must have the same storage during a transaction
    Map<T,Storage<V>> storages = new MapMaker().weakKeys().weakValues().makeMap();
    lookup.registerFallback((level, pos, state, be, side) -> {
      // Fabric already supports vanilla containers
      if (!(be instanceof MantleBlockEntity) || capability == (Object)ForgeCapabilities.ITEM_HANDLER && be instanceof Container) {
        return null;
      }
      T handler = be.getCapability(capability, side).orElse(null);
      return handler == null ? null : storages.computeIfAbsent(handler, constructor);
    });
  }

  /** Runs the operation, returning the amount that was moved */
  protected abstract long run(V variant, int slot, long amount, boolean simulate);

  /** Gets the number of slots */
  protected abstract int getSlots();

  /** Gets the resource in the slot */
  protected abstract V getResource(int slot);

  /** Gets the amount in the slot */
  protected abstract long getAmount(int slot);

  /** Gets the limit of the slot */
  protected abstract long getCapacity(int slot);

  private long move(V variant, int slot, long maxAmount, TransactionContext transaction) {
    StoragePreconditions.notBlankNotNegative(variant, maxAmount);
    if (pending != none && (pending.slot != slot || !pending.variant.equals(variant))) {
      return 0;
    }
    long previous = pending.amount;
    long moved = run(variant, slot, previous + maxAmount, true) - previous;
    if (moved <= 0) {
      return 0;
    }
    updateSnapshots(transaction);
    pending = new Pending<>(variant, slot, previous + moved);
    return moved;
  }

  @Override
  public long insert(V variant, long maxAmount, TransactionContext transaction) {
    return move(variant, INSERT, maxAmount, transaction);
  }

  @Override
  public long extract(V variant, long maxAmount, TransactionContext transaction) {
    for (int i = 0; i < getSlots(); i++) {
      if (getResource(i).equals(variant)) {
        long moved = move(variant, i, maxAmount, transaction);
        if (moved > 0) {
          return moved;
        }
      }
    }
    return 0;
  }

  @Override
  public Iterator<StorageView<V>> iterator() {
    return IntStream.range(0, getSlots()).<StorageView<V>>mapToObj(View::new).iterator();
  }

  @Override
  protected Pending<V> createSnapshot() {
    return pending;
  }

  @Override
  protected void readSnapshot(Pending<V> snapshot) {
    pending = snapshot;
  }

  @Override
  protected void onFinalCommit() {
    Pending<V> operation = pending;
    pending = none;
    if (operation.amount > 0) {
      run(operation.variant, operation.slot, operation.amount, false);
    }
  }

  /** View of a single slot */
  private class View implements StorageView<V> {
    private final int slot;
    private View(int slot) {
      this.slot = slot;
    }

    @Override
    public long extract(V variant, long maxAmount, TransactionContext transaction) {
      return HandlerStorage.this.getResource(slot).equals(variant) ? move(variant, slot, maxAmount, transaction) : 0;
    }

    @Override
    public boolean isResourceBlank() {
      return getResource().isBlank();
    }

    @Override
    public V getResource() {
      return HandlerStorage.this.getResource(slot);
    }

    @Override
    public long getAmount() {
      long amount = HandlerStorage.this.getAmount(slot);
      return pending.slot == slot ? amount - pending.amount : amount;
    }

    @Override
    public long getCapacity() {
      return HandlerStorage.this.getCapacity(slot);
    }
  }

  /** Storage for items */
  private static class Items extends HandlerStorage<ItemVariant> {
    private final IItemHandler handler;
    private Items(IItemHandler handler) {
      super(ItemVariant.blank());
      this.handler = handler;
    }

    @Override
    protected long run(ItemVariant variant, int slot, long amount, boolean simulate) {
      int maxStack = variant.toStack().getMaxStackSize();
      if (slot != INSERT) {
        ItemStack extracted = handler.extractItem(slot, (int)Math.min(amount, maxStack), simulate);
        return variant.matches(extracted) ? extracted.getCount() : 0;
      }
      long remaining = amount;
      for (int i = 0; i < handler.getSlots() && remaining > 0; i++) {
        int count = (int)Math.min(remaining, maxStack);
        remaining -= count - handler.insertItem(i, variant.toStack(count), simulate).getCount();
      }
      return amount - remaining;
    }

    @Override
    protected int getSlots() {
      return handler.getSlots();
    }

    @Override
    protected ItemVariant getResource(int slot) {
      return ItemVariant.of(handler.getStackInSlot(slot));
    }

    @Override
    protected long getAmount(int slot) {
      return handler.getStackInSlot(slot).getCount();
    }

    @Override
    protected long getCapacity(int slot) {
      return handler.getSlotLimit(slot);
    }
  }

  /** Storage for fluids, we use a thousandth of a bucket as unit */
  private static class Fluids extends HandlerStorage<FluidVariant> {
    private static final long UNIT = FluidConstants.BUCKET / 1000;
    private final IFluidHandler handler;
    private Fluids(IFluidHandler handler) {
      super(FluidVariant.blank());
      this.handler = handler;
    }

    @Override
    protected long run(FluidVariant variant, int slot, long amount, boolean simulate) {
      int units = (int)Math.min(amount / UNIT, Integer.MAX_VALUE);
      if (units <= 0) {
        return 0;
      }
      FluidStack stack = new FluidStack(variant.typeHolder(), units, variant.getComponentsPatch());
      FluidAction action = simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE;
      return UNIT * (slot == INSERT ? handler.fill(stack, action) : handler.drain(stack, action).getAmount());
    }

    @Override
    protected int getSlots() {
      return handler.getTanks();
    }

    @Override
    protected FluidVariant getResource(int slot) {
      FluidStack stack = handler.getFluidInTank(slot);
      return stack.isEmpty() ? FluidVariant.blank() : FluidVariant.of(stack.getFluid(), stack.getComponentsPatch());
    }

    @Override
    protected long getAmount(int slot) {
      return handler.getFluidInTank(slot).getAmount() * UNIT;
    }

    @Override
    protected long getCapacity(int slot) {
      return handler.getTankCapacity(slot) * UNIT;
    }
  }
}
