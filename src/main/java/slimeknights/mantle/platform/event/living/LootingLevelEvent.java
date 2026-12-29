package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import javax.annotation.Nullable;

/** Fired to change the looting level used for drops */
@Getter
public class LootingLevelEvent extends LivingEvent {
  @Nullable
  private final DamageSource damageSource;
  @Setter
  private int lootingLevel;

  public LootingLevelEvent(LivingEntity entity, @Nullable DamageSource damageSource, int lootingLevel) {
    super(entity);
    this.damageSource = damageSource;
    this.lootingLevel = lootingLevel;
  }
}
