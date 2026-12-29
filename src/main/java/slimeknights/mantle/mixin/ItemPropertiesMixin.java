package slimeknights.mantle.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.registries.DeferredRegister;

/** Fills in the ID from the object being registered, so properties can be shared like in other loaders */
@Mixin(Item.Properties.class)
public class ItemPropertiesMixin {
  @Shadow
  private ResourceKey<Item> id;

  @Inject(method = {"itemIdOrThrow"}, at = @At("HEAD"))
  private void mantle$fillId(CallbackInfoReturnable<?> info) {
    ResourceKey<Item> current = DeferredRegister.currentKey(Registries.ITEM);
    if (current != null) {
      id = current;
    }
  }
}
