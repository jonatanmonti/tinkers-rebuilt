package slimeknights.mantle.platform.inject;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import slimeknights.mantle.platform.legacy.Capability;
import slimeknights.mantle.platform.legacy.CapabilityDispatcher;
import slimeknights.mantle.platform.legacy.LazyOptional;

import javax.annotation.Nullable;

/** Capabilities and removed helpers for entities */
public interface EntityExtension {
  private Entity self() {
    return (Entity) (Object) this;
  }

  /** Gets the holder of the attached capabilities, implemented by the mixin */
  default CapabilityDispatcher mantle$capabilities() {
    throw new AssertionError("Implemented by mixin");
  }

  default <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
    return mantle$capabilities().getCapability(capability, side);
  }

  default <T> LazyOptional<T> getCapability(Capability<T> capability) {
    return getCapability(capability, null);
  }

  default Level getCommandSenderWorld() {
    return self().level();
  }

  default void setSecondsOnFire(int seconds) {
    self().igniteForSeconds(seconds);
  }

  /** Capabilities are never invalidated here, so there is nothing to revive */
  default void reviveCaps() {}

  default void invalidateCaps() {}

  default void moveTo(double x, double y, double z, float yRot, float xRot) {
    self().snapTo(x, y, z, yRot, xRot);
  }

  default void moveTo(net.minecraft.world.phys.Vec3 pos) {
    self().snapTo(pos);
  }

  /** Drops the stack at this entity, does nothing on the client */
  @Nullable
  default net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.world.item.ItemStack stack) {
    return spawnAtLocation(stack, 0);
  }

  @Nullable
  default net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.world.item.ItemStack stack, float offset) {
    return self().level() instanceof net.minecraft.server.level.ServerLevel server ? self().spawnAtLocation(server, stack, offset) : null;
  }

  /** Checks if the damage has no effect, client side always assumes it does */
  default boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
    return self().level() instanceof net.minecraft.server.level.ServerLevel server && self() instanceof net.minecraft.world.entity.LivingEntity living ? living.isInvulnerableTo(server, source) : self().isInvulnerable();
  }
}
