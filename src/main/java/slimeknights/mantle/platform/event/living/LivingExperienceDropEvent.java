package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.platform.event.CancellableEvent;

import javax.annotation.Nullable;

/** Fired before an entity drops experience */
@Getter
public class LivingExperienceDropEvent extends CancellableEvent {
  private final LivingEntity entity;
  @Nullable
  private final Player attackingPlayer;
  @Setter
  private int droppedExperience;

  public LivingExperienceDropEvent(LivingEntity entity, @Nullable Player attackingPlayer, int droppedExperience) {
    this.entity = entity;
    this.attackingPlayer = attackingPlayer;
    this.droppedExperience = droppedExperience;
  }
}
