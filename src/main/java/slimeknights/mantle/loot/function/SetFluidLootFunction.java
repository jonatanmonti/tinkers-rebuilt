package slimeknights.mantle.loot.function;

import net.minecraft.world.level.storage.loot.ValidationContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.mantle.platform.fluids.IFluidHandlerItem;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;

import java.util.Optional;

/** Loot function to set the fluid on a dropped item */
public class SetFluidLootFunction extends LootItemConditionalFunction {
  public static final MapCodec<SetFluidLootFunction> CODEC = RecordCodecBuilder.mapCodec(inst -> commonFields(inst).and(
    FluidStack.CODEC.fieldOf("fluid").forGetter(f -> f.fluid)
  ).apply(inst, SetFluidLootFunction::new));

  /** Fluid to add to the item */
  private final FluidStack fluid;

  public SetFluidLootFunction(Optional<Holder<LootItemCondition>> condition, FluidStack fluid) {
    super(condition);
    this.fluid = fluid;
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    IFluidHandlerItem handler = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
    if (handler != null) {
      handler.fill(fluid.copy(), FluidAction.EXECUTE);
      return handler.getContainer();
    }
    return stack;
  }

  @Override
  public MapCodec<SetFluidLootFunction> codec() {
    return CODEC;
  }

  @Override
  protected void validateCustom(ValidationContext context) {}
}
