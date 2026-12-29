package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
@Setter
public class LivingFallEvent extends LivingEvent implements ICancellableEvent {
  private double distance;
  private float damageMultiplier;
  private boolean canceled = false;

  @Override
  public boolean isCanceled() { return canceled; }

  @Override
  public void setCanceled(boolean canceled) { this.canceled = canceled; }

  public LivingFallEvent(LivingEntity entity, double distance, float damageMultiplier) {
    super(entity);
    this.distance = distance;
    this.damageMultiplier = damageMultiplier;
  }
}
