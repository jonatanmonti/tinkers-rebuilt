package slimeknights.mantle.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.registries.DeferredRegister;

/** Fills in the ID from the object being registered, so properties can be shared like in other loaders */
@Mixin(BlockBehaviour.Properties.class)
public class BlockPropertiesMixin {
  @Shadow
  private ResourceKey<Block> id;

  @Inject(method = {"effectiveDrops", "effectiveDescriptionId"}, at = @At("HEAD"))
  private void mantle$fillId(CallbackInfoReturnable<?> info) {
    ResourceKey<Block> current = DeferredRegister.currentKey(Registries.BLOCK);
    if (current != null) {
      id = current;
    }
  }
}
