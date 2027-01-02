package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.client.FluidOverlay;

import java.util.List;

/** Adds the fog inside our fluids */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
  @Unique
  private static List<FogEnvironment> mantle$environments;

  @ModifyExpressionValue(method = {"computeFogColor", "setupFog"}, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = "Lnet/minecraft/client/renderer/fog/FogRenderer;FOG_ENVIRONMENTS:Ljava/util/List;"))
  private List<FogEnvironment> mantle$fluidFog(List<FogEnvironment> original) {
    if (mantle$environments == null) {
      mantle$environments = FluidOverlay.addFog(original);
    }
    return mantle$environments;
  }
}
