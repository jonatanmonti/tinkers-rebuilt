package slimeknights.mantle.platform.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.platform.event.Event;

/** Fired when a player attacks to determine if its a critical hit */
@Getter
public class CriticalHitEvent extends Event {
  private final Player entity;
  private final Entity target;
  @Setter
  private float damageMultiplier;
  private final boolean vanillaCritical;
  @Setter
  private boolean criticalHit;

  public CriticalHitEvent(Player entity, Entity target, float damageMultiplier, boolean vanillaCritical, boolean criticalHit) {
    this.entity = entity;
    this.target = target;
    this.damageMultiplier = damageMultiplier;
    this.vanillaCritical = vanillaCritical;
    this.criticalHit = criticalHit;
  }

  @Setter
  private boolean disableSweep = true;

  public boolean disableSweep() {
    return criticalHit && disableSweep;
  }
}
