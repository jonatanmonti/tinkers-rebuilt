package slimeknights.mantle.platform.event.entity;

import lombok.Setter;
import lombok.Getter;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import slimeknights.mantle.platform.event.CancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class ProjectileImpactEvent extends CancellableEvent {
  private final Projectile entity;
  private final HitResult rayTraceResult;
  @Setter
  private ImpactResult impactResult = ImpactResult.DEFAULT;

  /** What to do after the impact */
  public enum ImpactResult { DEFAULT, SKIP_ENTITY, STOP_AT_CURRENT, STOP_AT_CURRENT_NO_DAMAGE }

  public Projectile getProjectile() { return entity; }

  public ProjectileImpactEvent(Projectile entity, HitResult rayTraceResult) {
    this.entity = entity;
    this.rayTraceResult = rayTraceResult;
  }

}
