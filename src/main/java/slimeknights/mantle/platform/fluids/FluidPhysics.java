package slimeknights.mantle.platform.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** How entities behave inside our fluids. The game only knows about water and lava. */
public class FluidPhysics {
  private FluidPhysics() {}

  /** Fluids an entity is touching, added to all entities */
  public interface Holder {
    /** Gets the fluids from the last update, null if not touching any of ours */
    @Nullable
    Contact mantle$getFluidContact();
  }

  /**
   * Fluids an entity is touching
   * @param type    Fluid with the highest surface
   * @param height  Height of the surface over the feet of the entity
   * @param eyes    Fluid at the eyes, null if they are outside
   */
  public record Contact(FluidType type, double height, @Nullable FluidType eyes) {}

  /** Finds our fluids touching the entity. If push is set, moves the entity with the current. */
  @Nullable
  public static Contact update(Entity entity, boolean push) {
    AABB box = entity.getBoundingBox().deflate(0.001);
    Level level = entity.level();
    BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
    BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
    if (!level.hasChunksAt(min, max)) {
      return null;
    }
    FluidType type = null;
    double height = 0;
    Vec3 current = Vec3.ZERO;
    int count = 0;
    for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
      FluidState state = level.getFluidState(pos);
      if (!(state.getType() instanceof ITypedFluid typed)) {
        continue;
      }
      double over = pos.getY() + state.getHeight(level, pos) - box.minY;
      if (over < 0) {
        continue;
      }
      if (type == null || over > height) {
        type = typed.getFluidType();
        height = Math.max(over, height);
      }
      if (push) {
        Vec3 flow = state.getFlow(level, pos);
        if (height < 0.4) {
          flow = flow.scale(height);
        }
        current = current.add(flow.scale(typed.getFluidType().getMotionScale()));
        count++;
      }
    }
    if (type == null) {
      return null;
    }
    if (count > 0 && current.lengthSqr() > 0) {
      current = entity instanceof Player ? current.scale(1.0 / count) : current.normalize().scale(type.getMotionScale());
      Vec3 old = entity.getDeltaMovement();
      if (Math.abs(old.x) < 0.003 && Math.abs(old.z) < 0.003 && current.length() < 0.0045) {
        current = current.normalize().scale(0.0045);
      }
      entity.setDeltaMovement(old.add(current));
    }
    return new Contact(type, height, atPoint(level, entity.getEyePosition()));
  }

  /** Gets our fluid at the given point, null if none */
  @Nullable
  public static FluidType atPoint(Level level, Vec3 point) {
    BlockPos pos = BlockPos.containing(point);
    FluidState state = level.getFluidState(pos);
    return state.getType() instanceof ITypedFluid typed && point.y < pos.getY() + state.getHeight(level, pos) ? typed.getFluidType() : null;
  }

  /** Gets the fluids touched by the entity */
  @Nullable
  public static Contact get(Entity entity) {
    return ((Holder)entity).mantle$getFluidContact();
  }

  /** Checks if the entity is inside one of our fluids */
  public static boolean isInside(Entity entity) {
    return get(entity) != null;
  }

  /** Height of our fluid over the feet of the entity */
  public static double getHeight(Entity entity) {
    Contact contact = get(entity);
    return contact == null ? 0 : contact.height;
  }

  /** Checks if the entity is inside a fluid where it can swim */
  public static boolean canSwim(Entity entity) {
    Contact contact = get(entity);
    return contact != null && contact.type.isCanSwim();
  }

  /** Checks if the eyes of the entity are inside a fluid where it can swim */
  public static boolean canStartSwimming(Entity entity) {
    Contact contact = get(entity);
    return contact != null && contact.eyes != null && contact.eyes.isCanSwim();
  }

  /** Checks if the entity runs out of air in the fluid at its eyes */
  public static boolean isDrowning(LivingEntity entity) {
    Contact contact = get(entity);
    return contact != null && contact.eyes != null && contact.eyes.canDrownIn(entity);
  }
}
