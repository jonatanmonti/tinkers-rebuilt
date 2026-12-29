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
public class ShieldBlockEvent extends LivingEvent implements ICancellableEvent {
  private final DamageSource damageSource;
  private final float originalBlockedDamage;
  private float blockedDamage;
  /** If false, the shield does not lose durability */
  private boolean shieldTakesDamage = true;
  private boolean canceled = false;

  @Override
  public boolean isCanceled() { return canceled; }

  @Override
  public void setCanceled(boolean canceled) { this.canceled = canceled; }

  public ShieldBlockEvent(LivingEntity entity, DamageSource damageSource, float originalBlockedDamage, float blockedDamage) {
    super(entity);
    this.damageSource = damageSource;
    this.originalBlockedDamage = originalBlockedDamage;
    this.blockedDamage = blockedDamage;
  }
}
