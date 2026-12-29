package slimeknights.mantle.platform.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.platform.network.IPayloadContext;

/** Packet for a block entity, ignored if its no longer there */
public interface BlockEntityPacket<T> extends IThreadsafePacket {
  BlockPos pos();

  Class<T> blockEntityType();

  void handleBlockEntity(IPayloadContext context, T be);

  @Override
  default void handleThreadsafe(IPayloadContext context) {
    BlockEntity be = context.player().level().getBlockEntity(pos());
    if (blockEntityType().isInstance(be)) {
      handleBlockEntity(context, blockEntityType().cast(be));
    }
  }
}
