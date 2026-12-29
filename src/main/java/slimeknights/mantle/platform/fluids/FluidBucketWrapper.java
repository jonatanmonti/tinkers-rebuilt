package slimeknights.mantle.platform.fluids;

import slimeknights.mantle.platform.legacy.ForgeCapabilities;
import slimeknights.mantle.platform.legacy.ICapabilityProvider;
import slimeknights.mantle.platform.capabilities.Capabilities;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.item.Item;
import java.util.function.Supplier;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Fluid handler for a bucket */
public class FluidBucketWrapper implements IFluidHandlerItem {
  protected ItemStack container;

  public FluidBucketWrapper(ItemStack container) {
    this.container = container;
  }

  @Override
  public ItemStack getContainer() {
    return container;
  }

  /** Buckets that do not extend the bucket item */
  private static final Map<Item,Supplier<? extends Fluid>> SPECIAL_BUCKETS = new ConcurrentHashMap<>();

  /** Registers the fluid for a bucket that does not extend the bucket item */
  public static void registerSpecial(Item bucket, Supplier<? extends Fluid> fluid) {
    SPECIAL_BUCKETS.put(bucket, fluid);
  }

  /** Makes all buckets work as fluid containers */
  public static void init() {
    Capabilities.FluidHandler.ITEM.registerFallback((stack, context) -> {
      // items providing their own handler
      ICapabilityProvider provider = stack.getItem().initCapabilities(stack, null);
      if (provider != null) {
        IFluidHandlerItem handler = provider.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null);
        if (handler != null) {
          return handler;
        }
      }
      return stack.getItem() instanceof BucketItem || SPECIAL_BUCKETS.containsKey(stack.getItem()) ? new FluidBucketWrapper(stack) : null;
    });
  }

  public FluidStack getFluid() {
    Supplier<? extends Fluid> special = SPECIAL_BUCKETS.get(container.getItem());
    if (special != null) {
      return new FluidStack(special.get(), FluidType.BUCKET_VOLUME);
    }
    if (container.getItem() instanceof BucketItem bucket) {
      return new FluidStack(bucket.getContent(), FluidType.BUCKET_VOLUME);
    }
    return FluidStack.EMPTY;
  }

  @Override
  public int getTanks() {
    return 1;
  }

  @Override
  public FluidStack getFluidInTank(int tank) {
    return getFluid();
  }

  @Override
  public int getTankCapacity(int tank) {
    return FluidType.BUCKET_VOLUME;
  }

  @Override
  public boolean isFluidValid(int tank, FluidStack stack) {
    return !FluidType.of(stack.getFluid()).getBucket(stack).isEmpty();
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    if (container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME || !getFluid().isEmpty() || !isFluidValid(0, resource)) {
      return 0;
    }
    if (action.execute()) {
      container = FluidType.of(resource.getFluid()).getBucket(resource);
    }
    return FluidType.BUCKET_VOLUME;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    if (container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME) {
      return FluidStack.EMPTY;
    }
    FluidStack fluid = getFluid();
    if (!fluid.isEmpty() && FluidStack.isSameFluidSameComponents(fluid, resource)) {
      return drain(resource.getAmount(), action);
    }
    return FluidStack.EMPTY;
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    if (container.getCount() != 1 || maxDrain < FluidType.BUCKET_VOLUME) {
      return FluidStack.EMPTY;
    }
    FluidStack fluid = getFluid();
    if (!fluid.isEmpty() && action.execute()) {
      container = new ItemStack(Items.BUCKET);
    }
    return fluid;
  }
}
