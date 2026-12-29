package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
@Setter
public class LivingDamageEvent extends LivingEvent implements ICancellableEvent {
  private final DamageSource source;
  private float amount;
  private boolean canceled = false;

  @Override
  public boolean isCanceled() { return canceled; }

  @Override
  public void setCanceled(boolean canceled) { this.canceled = canceled; }

  public LivingDamageEvent(LivingEntity entity, DamageSource source, float amount) {
    super(entity);
    this.source = source;
    this.amount = amount;
  }
}
