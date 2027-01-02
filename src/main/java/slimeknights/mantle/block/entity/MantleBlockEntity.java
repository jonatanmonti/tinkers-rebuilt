package slimeknights.mantle.block.entity;

import net.minecraft.core.HolderGetter;
import slimeknights.mantle.block.InventoryBlock;
import slimeknights.mantle.platform.model.ModelData;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.Mantle;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.TagValueInput;
import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Block entity with additional utilities to make NBT syncing easier. */
public class MantleBlockEntity extends BlockEntity implements RenderDataBlockEntity {

  public MantleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
    super(type, pos, state);
  }

  /** Checks if the level is not null and its serverside side */
  public boolean isServerSide() {
    return this.level != null && !level.isClientSide();
  }

  /** Checks if the level is not null and its client side */
  public boolean isClient() {
    return this.level != null && level.isClientSide();
  }

  /**
   * Marks the chunk dirty without performing comparator updates (twice!!) or block state checks
   * Used since most of our markDirty calls only adjust TE data
   * @see #setChanged()
   */
  public void setChangedFast() {
    if (level != null) {
      level.blockEntityChanged(worldPosition);
    }
  }
  
  
  /* Syncing */

  /**
   * If true, this TE syncs when {@link net.minecraft.world.level.Level#blockUpdated(BlockPos, Block) is called
   * Syncs data from {@link #saveSynced(CompoundTag, Provider) }
   */
  protected boolean shouldSyncOnUpdate() {
    return false;
  }

  @Override
  @Nullable
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return shouldSyncOnUpdate() ? ClientboundBlockEntityDataPacket.create(this) : null;
  }

  /**
   * Write to NBT that is synced to the client in {@link #getUpdateTag(HolderGetter.Provider)} and in {@link #saveAdditional(CompoundTag, Provider)}
   *
   * @param nbt         NBT
   * @param registries  Registry access for saving
   */
  protected void saveSynced(CompoundTag nbt, Provider registries) {
    saveSynced(nbt);
  }

  /** Version of {@link #saveSynced(CompoundTag, Provider)} for data that needs no registries */
  protected void saveSynced(CompoundTag nbt) {}

  @Override
  public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
    CompoundTag nbt = new CompoundTag();
    saveSynced(nbt, registries());
    return nbt;
  }

  /** Writes data saved with the world */
  protected void saveAdditional(CompoundTag nbt, Provider registries) {
    saveSynced(nbt, registries);
    saveAdditional(nbt);
  }

  /** Version of {@link #saveAdditional(CompoundTag, Provider)} for data that needs no registries. Synced data is already saved. */
  protected void saveAdditional(CompoundTag nbt) {}

  /** Reads data from either the world or the update tag */
  protected void loadAdditional(CompoundTag nbt, Provider registries) {
    load(nbt);
  }

  /** Version of {@link #loadAdditional(CompoundTag, Provider)} for data that needs no registries */
  protected void load(CompoundTag nbt) {}

  /** Removes data which the item has in components */
  protected void removeComponentsFromTag(CompoundTag nbt) {}


  /* Bridge to the vanilla methods, we need to read several fields at once so direct tag access is simplier */

  @Override
  protected final void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (output instanceof TagValueOutput tagOutput) {
      saveAdditional(tagOutput.output, registries());
    } else {
      Mantle.logger.error("Unable to save block entity at {}, unexpected output {}", worldPosition, output.getClass());
    }
  }

  @Override
  protected final void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    if (input instanceof TagValueInput tagInput) {
      // the level is not set while loading, so prefer the registries from the input
      loadAdditional(tagInput.input, input.lookup() instanceof Provider lookup ? lookup : registries());
    }
  }

  /** Gets the registries for saving */
  protected final Provider registries() {
    return level != null ? level.registryAccess() : SafeClientAccess.getRegistryAccess();
  }

  /** Gets data for the block model */
  public ModelData getModelData() {
    return ModelData.EMPTY;
  }

  @Override
  public Object getRenderData() {
    return getModelData();
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    super.preRemoveSideEffects(pos, state);
    if (level != null && state.getBlock() instanceof InventoryBlock block) {
      block.onBlockEntityRemoved(state, level, pos, this);
    }
  }
}
