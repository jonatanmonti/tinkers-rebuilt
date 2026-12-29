package slimeknights.mantle.platform.inject;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.platform.legacy.Capability;
import slimeknights.mantle.platform.legacy.LazyOptional;

import javax.annotation.Nullable;

/** Capability access for block entities */
public interface BlockEntityExtension {
  default <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
    return Capability.find((BlockEntity) (Object) this, capability, side);
  }

  default <T> LazyOptional<T> getCapability(Capability<T> capability) {
    return getCapability(capability, null);
  }

  /** Called when the block entity is removed or unloaded, to notify capability users */
  default void invalidateCaps() {}

  /** Called the tick after the block entity is added to the world, see {@code ModEntry} */
  default void onLoad() {}

  /** Tells the client that the data used by the model changed */
  default void requestModelDataUpdate() {
    BlockEntity self = (BlockEntity) (Object) this;
    if (self.getLevel() != null && self.getLevel().isClientSide()) {
      self.getLevel().sendBlockUpdated(self.getBlockPos(), self.getBlockState(), self.getBlockState(), net.minecraft.world.level.block.Block.UPDATE_IMMEDIATE);
    }
  }

  /** Area which must be visible for the renderer to run */
  default net.minecraft.world.phys.AABB getRenderBoundingBox() {
    return new net.minecraft.world.phys.AABB(((BlockEntity) (Object) this).getBlockPos());
  }
}
