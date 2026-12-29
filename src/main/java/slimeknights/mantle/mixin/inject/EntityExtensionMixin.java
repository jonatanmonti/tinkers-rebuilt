package slimeknights.mantle.mixin.inject;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.inject.EntityExtension;
import slimeknights.mantle.platform.legacy.CapabilityDispatcher;

/** Attaches capabilities to entities, saving them with the entity */
@Mixin(Entity.class)
public abstract class EntityExtensionMixin implements EntityExtension {
  @Unique
  private CapabilityDispatcher mantle$capabilities;

  @Override
  public CapabilityDispatcher mantle$capabilities() {
    if (mantle$capabilities == null) {
      mantle$capabilities = CapabilityDispatcher.gather((Entity) (Object) this);
    }
    return mantle$capabilities;
  }

  @Inject(method = "saveWithoutId", at = @At("TAIL"))
  private void mantle$saveCapabilities(ValueOutput output, CallbackInfo info) {
    if (mantle$capabilities != null) {
      mantle$capabilities.save(output);
    }
  }

  @Inject(method = "load", at = @At("TAIL"))
  private void mantle$loadCapabilities(ValueInput input, CallbackInfo info) {
    CapabilityDispatcher.load(input, this::mantle$capabilities);
  }
}
