package slimeknights.mantle.platform.fluids;

import net.minecraft.nbt.CompoundTag;
import lombok.Getter;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Predicate;

/** Standard implementation of a tank */
public class FluidTank implements IFluidHandler, IFluidTank {
  protected Predicate<FluidStack> validator;
  @Getter
  protected FluidStack fluid = FluidStack.EMPTY;
  @Getter
  protected int capacity;

  public FluidTank(int capacity) {
    this(capacity, stack -> true);
  }

  public FluidTank(int capacity, Predicate<FluidStack> validator) {
    this.capacity = capacity;
    this.validator = validator;
  }

  public FluidTank setCapacity(int capacity) {
    this.capacity = capacity;
    return this;
  }

  public FluidTank setValidator(Predicate<FluidStack> validator) {
    this.validator = validator;
    return this;
  }

  public void setFluid(FluidStack stack) {
    this.fluid = stack;
  }

  @Override
  public int getFluidAmount() {
    return fluid.getAmount();
  }

  public boolean isEmpty() {
    return fluid.isEmpty();
  }

  public int getSpace() {
    return Math.max(0, capacity - fluid.getAmount());
  }

  @Override
  public boolean isFluidValid(FluidStack stack) {
    return validator.test(stack);
  }

  @Override
  public int getTanks() { return 1; }
  @Override
  public FluidStack getFluidInTank(int tank) { return getFluid(); }
  @Override
  public int getTankCapacity(int tank) { return getCapacity(); }
  @Override
  public boolean isFluidValid(int tank, FluidStack stack) { return isFluidValid(stack); }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    if (resource.isEmpty() || !isFluidValid(resource)) {
      return 0;
    }
    if (!fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(fluid, resource)) {
      return 0;
    }
    int filled = Math.min(capacity - fluid.getAmount(), resource.getAmount());
    if (filled <= 0) {
      return 0;
    }
    if (action.execute()) {
      if (fluid.isEmpty()) {
        fluid = resource.copyWithAmount(filled);
      } else {
        fluid.grow(filled);
      }
      onContentsChanged();
    }
    return filled;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(resource, fluid)) {
      return FluidStack.EMPTY;
    }
    return drain(resource.getAmount(), action);
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    int drained = Math.min(maxDrain, fluid.getAmount());
    if (drained <= 0) {
      return FluidStack.EMPTY;
    }
    FluidStack result = fluid.copyWithAmount(drained);
    if (action.execute()) {
      fluid.shrink(drained);
      if (fluid.isEmpty()) {
        fluid = FluidStack.EMPTY;
      }
      onContentsChanged();
    }
    return result;
  }

  protected void onContentsChanged() {}

  public FluidTank read(ValueInput input) {
    setFluid(input.read("Fluid", FluidStack.OPTIONAL_CODEC).orElse(FluidStack.EMPTY));
    return this;
  }

  public void write(ValueOutput output) {
    if (!fluid.isEmpty()) {
      output.store("Fluid", FluidStack.OPTIONAL_CODEC, fluid);
    }
  }

  public FluidTank readFromNBT(CompoundTag nbt) {
    setFluid(FluidStack.loadFluidStackFromNBT(nbt));
    return this;
  }

  public CompoundTag writeToNBT(CompoundTag nbt) {
    return fluid.writeToNBT(nbt);
  }
}
