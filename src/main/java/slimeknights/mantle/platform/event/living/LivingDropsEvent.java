package slimeknights.mantle.platform.event.living;

import java.util.Collection;
import lombok.Getter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class LivingDropsEvent extends LivingEvent implements ICancellableEvent {
  private final DamageSource source;
  private final Collection<ItemEntity> drops;
  private final int lootingLevel;
  private final boolean recentlyHit;
  private boolean canceled = false;

  @Override
  public boolean isCanceled() { return canceled; }

  @Override
  public void setCanceled(boolean canceled) { this.canceled = canceled; }

  public LivingDropsEvent(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, int lootingLevel, boolean recentlyHit) {
    super(entity);
    this.source = source;
    this.drops = drops;
    this.lootingLevel = lootingLevel;
    this.recentlyHit = recentlyHit;
  }
}
