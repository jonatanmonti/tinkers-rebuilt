package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.DropChances;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.living.GetEquipmentDropChanceEvent;
import slimeknights.mantle.platform.event.living.PendingSpawn;

/** Fires events about the equipment of mobs */
@Mixin(Mob.class)
public class MobMixin implements PendingSpawn {
  @Unique
  private @Nullable EntitySpawnReason mantle$spawnReason;

  @Inject(method = "finalizeSpawn", at = @At("HEAD"))
  private void mantle$finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData data, CallbackInfoReturnable<SpawnGroupData> cir) {
    mantle$spawnReason = reason;
  }

  @Override
  public @Nullable EntitySpawnReason mantle$takeSpawnReason() {
    EntitySpawnReason reason = mantle$spawnReason;
    mantle$spawnReason = null;
    return reason;
  }

  @WrapOperation(method = "dropCustomDeathLoot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/DropChances;byEquipment(Lnet/minecraft/world/entity/EquipmentSlot;)F"))
  private float mantle$dropChance(DropChances chances, EquipmentSlot slot, Operation<Float> original, @Local(argsOnly = true) DamageSource source) {
    float chance = original.call(chances, slot);
    if (chance != 0) {
      chance = Platform.EVENT_BUS.post(new GetEquipmentDropChanceEvent((Mob)(Object)this, source, slot, chances.isPreserved(slot), chance)).getChance();
    }
    return chance;
  }
}
