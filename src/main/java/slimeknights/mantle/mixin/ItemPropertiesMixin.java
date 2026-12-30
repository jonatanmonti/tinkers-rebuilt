package slimeknights.mantle.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.DependantName;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.registries.DeferredRegister;

/** Fills in the ID from the object being registered, so properties can be shared like in other loaders */
@Mixin(Item.Properties.class)
public class ItemPropertiesMixin {
  @Shadow
  private ResourceKey<Item> id;
  @Shadow
  private DependantName<Item,String> descriptionId;

  /** Items from blocks are named after the block, which the game only does when asked in each item */
  @Inject(method = "<init>", at = @At("RETURN"))
  private void mantle$nameBlocks(CallbackInfo info) {
    DependantName<Item,String> original = descriptionId;
    descriptionId = key -> {
      Identifier name = key.identifier();
      if ((name.getNamespace().equals("tconstruct") || name.getNamespace().equals("mantle")) && BuiltInRegistries.BLOCK.containsKey(name)) {
        return name.toLanguageKey("block");
      }
      return original.get(key);
    };
  }

  @Inject(method = {"itemIdOrThrow"}, at = @At("HEAD"))
  private void mantle$fillId(CallbackInfoReturnable<?> info) {
    ResourceKey<Item> current = DeferredRegister.currentKey(Registries.ITEM);
    if (current != null) {
      id = current;
    }
  }
}
