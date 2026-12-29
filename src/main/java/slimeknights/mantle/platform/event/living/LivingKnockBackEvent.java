package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.CancellableEvent;

/** Fired before knockback is applied */
@Getter
public class LivingKnockBackEvent extends CancellableEvent {
  private final LivingEntity entity;
  @Setter
  private double strength;
  @Setter
  private double ratioX;
  @Setter
  private double ratioZ;

  public LivingKnockBackEvent(LivingEntity entity, double strength, double ratioX, double ratioZ) {
    this.entity = entity;
    this.strength = strength;
    this.ratioX = ratioX;
    this.ratioZ = ratioZ;
  }
}
