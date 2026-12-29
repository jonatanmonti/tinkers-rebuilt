package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.CancellableEvent;

/** Fired when an entity is about to die */
@Getter
public class LivingDeathEvent extends CancellableEvent {
  private final LivingEntity entity;
  private final DamageSource source;

  public LivingDeathEvent(LivingEntity entity, DamageSource source) {
    this.entity = entity;
    this.source = source;
  }
}
