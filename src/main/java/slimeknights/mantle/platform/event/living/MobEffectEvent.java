package slimeknights.mantle.platform.event.living;

import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.Event;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class MobEffectEvent extends Event {
  private final LivingEntity entity;

  public MobEffectEvent(LivingEntity entity) {
    this.entity = entity;
  }

  @Getter
  @Setter
  public static class Applicable extends MobEffectEvent {
    private final MobEffectInstance effectInstance;
    private @Nullable Boolean allowed;

    public Applicable(LivingEntity entity, MobEffectInstance effectInstance, @Nullable Boolean allowed) {
      super(entity);
      this.effectInstance = effectInstance;
      this.allowed = allowed;
    }
  }

  @Getter
  public static class Added extends MobEffectEvent {
    private final @Nullable MobEffectInstance oldEffectInstance;
    private final MobEffectInstance effectInstance;
    private final @Nullable Entity effectSource;

    public Added(LivingEntity entity, @Nullable MobEffectInstance oldEffectInstance, MobEffectInstance effectInstance, @Nullable Entity effectSource) {
      super(entity);
      this.oldEffectInstance = oldEffectInstance;
      this.effectInstance = effectInstance;
      this.effectSource = effectSource;
    }
  }

}
