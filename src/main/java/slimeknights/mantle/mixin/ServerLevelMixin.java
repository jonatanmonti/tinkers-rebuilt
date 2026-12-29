package slimeknights.mantle.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.DropCapture;
import slimeknights.mantle.platform.event.living.MobSpawnEvent;
import slimeknights.mantle.platform.event.living.PendingSpawn;

/** Lets items replace the entity they drop as */
@Mixin(ServerLevel.class)
public class ServerLevelMixin {
  @ModifyVariable(method = "addFreshEntity", at = @At("HEAD"), argsOnly = true)
  private Entity mantle$customItemEntity(Entity entity) {
    if (entity.getClass() == ItemEntity.class) {
      ItemStack stack = ((ItemEntity)entity).getItem();
      if (!stack.isEmpty() && stack.getItem().hasCustomEntity(stack)) {
        Entity replacement = stack.getItem().createEntity((ServerLevel)(Object)this, entity, stack);
        if (replacement != null) {
          return replacement;
        }
      }
    }
    return entity;
  }

  @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
  private void mantle$beforeAdd(Entity entity, CallbackInfoReturnable<Boolean> cir) {
    if (entity instanceof ItemEntity item && DropCapture.capture(item)) {
      cir.setReturnValue(true);
    } else if (entity instanceof Mob mob) {
      EntitySpawnReason reason = ((PendingSpawn)mob).mantle$takeSpawnReason();
      if (reason != null) {
        ServerLevel level = (ServerLevel)(Object)this;
        Platform.EVENT_BUS.post(new MobSpawnEvent.FinalizeSpawn(mob, level, level.getCurrentDifficultyAt(mob.blockPosition()), reason, null));
      }
    }
  }
}
