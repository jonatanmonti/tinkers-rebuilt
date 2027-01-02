package slimeknights.mantle.block;

import slimeknights.mantle.platform.network.BufferMenuType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import slimeknights.mantle.platform.capabilities.Capabilities;
import slimeknights.mantle.platform.items.IItemHandler;
import slimeknights.mantle.inventory.BaseContainerMenu;

import javax.annotation.Nullable;

/**
 * Base class for blocks with an inventory. Can be used with any block that is {@link MenuProvider} and exposes an {@link Capabilities.ItemHandler#BLOCK} capability.
 * @see slimeknights.mantle.block.entity.InventoryBlockEntity
 */
@SuppressWarnings("WeakerAccess")
public abstract class InventoryBlock extends Block implements EntityBlock {
  protected InventoryBlock(BlockBehaviour.Properties builder) {
    super(builder);
  }


  /* UI */

  /**
   * Called when the block is activated to open the UI. Override to return {@link InteractionResult#PASS} for blocks with no UI
   * @param player Player instance
   * @param world  World instance
   * @param pos    Block position
   * @return {@link InteractionResult#CONSUME} on opening the container, or {@link InteractionResult#SUCCESS} client side if opening is expected.
   *        {@link InteractionResult#PASS} if no container is opened, should be done both sides.
   */
  protected InteractionResult openGui(BlockState state, Level world, BlockPos pos, Player player) {
    if (!world.isClientSide()) {
      MenuProvider container = this.getMenuProvider(state, world, pos);
      if (container != null) {
        if (player instanceof ServerPlayer serverPlayer) {
          BufferMenuType.open(serverPlayer, container, pos);
          if (player.containerMenu instanceof BaseContainerMenu<?> menu) {
            menu.syncOnOpen(serverPlayer);
          }
        }
      }
      return InteractionResult.CONSUME;
    }
    return InteractionResult.SUCCESS;
  }

  @Override
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    return this.openGui(state, level, pos, player);
  }

  @Override
  @Nullable
  protected MenuProvider getMenuProvider(BlockState state, Level worldIn, BlockPos pos) {
    return worldIn.getBlockEntity(pos) instanceof MenuProvider menu ? menu : null;
  }


  /* Inventory handling */

  @Override
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }

  /** Called by the block entity right before its removed */
  public void onBlockEntityRemoved(BlockState state, Level level, BlockPos pos, BlockEntity be) {
    // the block was already replaced in the level, so the lookup needs the old state and its block entity
    IItemHandler inventory = Capabilities.ItemHandler.BLOCK.find(level, pos, state, be, null);
    if (inventory != null) {
      dropInventoryItems(state, level, pos, inventory);
    }
  }

  /**
   * Called when the block is replaced to drop contained items.
   * @param state       Block state
   * @param worldIn     Tile world
   * @param pos         Tile position
   * @param inventory   Item handler
   */
  @SuppressWarnings("unused") // API
  protected void dropInventoryItems(BlockState state, Level worldIn, BlockPos pos, IItemHandler inventory) {
    dropInventoryItems(worldIn, pos, inventory);
  }

  /**
   * Drops all items from the given inventory in world
   * @param world      World instance
   * @param pos        Position to drop
   * @param inventory  Inventory instance
   */
  public static void dropInventoryItems(Level world, BlockPos pos, IItemHandler inventory) {
    double x = pos.getX();
    double y = pos.getY();
    double z = pos.getZ();
    for(int i = 0; i < inventory.getSlots(); ++i) {
      Containers.dropItemStack(world, x, y, z, inventory.getStackInSlot(i));
    }
  }

  @Override
  protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
    super.triggerEvent(state, level, pos, id, param);
    BlockEntity be = level.getBlockEntity(pos);
    return be != null && be.triggerEvent(id, param);
  }
}
