package slimeknights.mantle.platform.legacy;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/** Result of using an item, along with the item to leave in the hand */
public record InteractionResultHolder<T>(InteractionResult result, T object) {
  public InteractionResult getResult() { return result; }
  public T getObject() { return object; }

  public static <T> InteractionResultHolder<T> success(T object) { return new InteractionResultHolder<>(InteractionResult.SUCCESS, object); }
  public static <T> InteractionResultHolder<T> consume(T object) { return new InteractionResultHolder<>(InteractionResult.CONSUME, object); }
  public static <T> InteractionResultHolder<T> pass(T object) { return new InteractionResultHolder<>(InteractionResult.PASS, object); }
  public static <T> InteractionResultHolder<T> fail(T object) { return new InteractionResultHolder<>(InteractionResult.FAIL, object); }
  public static <T> InteractionResultHolder<T> sidedSuccess(T object, boolean client) { return client ? success(object) : consume(object); }

  /** Converts to the vanilla result */
  public static InteractionResult unwrap(InteractionResultHolder<ItemStack> holder) {
    return holder.result instanceof InteractionResult.Success success ? success.heldItemTransformedTo(holder.object) : holder.result;
  }
}
