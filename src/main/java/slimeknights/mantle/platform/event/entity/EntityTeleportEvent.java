package slimeknights.mantle.platform.event.entity;

import net.minecraft.world.entity.LivingEntity;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.Entity;
import slimeknights.mantle.platform.event.CancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
@Setter
public class EntityTeleportEvent extends CancellableEvent {
  private final Entity entity;
  private double targetX;
  private double targetY;
  private double targetZ;

  public EntityTeleportEvent(Entity entity, double targetX, double targetY, double targetZ) {
    this.entity = entity;
    this.targetX = targetX;
    this.targetY = targetY;
    this.targetZ = targetZ;
  }

  /** Fired when an enderman or similar mob teleports */
  public static class EnderEntity extends EntityTeleportEvent {
    public EnderEntity(LivingEntity entity, double targetX, double targetY, double targetZ) {
      super(entity, targetX, targetY, targetZ);
    }
  }
}
