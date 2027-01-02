package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Lets our items update their data when loaded from disk, in case materials or modifiers changed */
@Mixin(ItemStack.class)
public class ItemStackCodecMixin {
  @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/MapCodec;recursive(Ljava/lang/String;Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
  private static MapCodec<ItemStack> mantle$verifyTag(MapCodec<ItemStack> codec) {
    return codec.xmap(ItemStackCodecMixin::mantle$verify, stack -> stack);
  }

  @Unique
  private static ItemStack mantle$verify(ItemStack stack) {
    CompoundTag tag = stack.getTag();
    if (tag != null) {
      stack.getItem().verifyTagAfterLoad(tag);
    }
    return stack;
  }
}
