package slimeknights.mantle.block.entity;

import slimeknights.mantle.platform.common.StackNbt;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponentMap.Builder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Extension of tile entity to make it nameable without requiring it to implement vanilla's container interface.
 * @see net.minecraft.world.level.block.entity.BaseContainerBlockEntity
 */
@Getter
public abstract class NameableBlockEntity extends MantleBlockEntity implements INameableMenuProvider {
  private static final String TAG_CUSTOM_NAME = "CustomName";

  /** Default title for this tile entity */
  private final Component defaultName;
  /** Title set to this tile entity */
  @Nullable
  @Setter
  private Component customName;

  public NameableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Component defaultTitle) {
    super(type, pos, state);
    this.defaultName = defaultTitle;
  }


  /* Item stack components */

  @Override
  protected void applyImplicitComponents(DataComponentGetter componentInput) {
    super.applyImplicitComponents(componentInput);
    this.customName = componentInput.get(DataComponents.CUSTOM_NAME);
  }

  @Override
  protected void collectImplicitComponents(Builder components) {
    super.collectImplicitComponents(components);
    components.set(DataComponents.CUSTOM_NAME, this.customName);
  }

  @Override
  public void removeComponentsFromTag(CompoundTag tag) {
    // custom name is passed to the stack directly, don't keep it in BE data
    super.removeComponentsFromTag(tag);
    tag.remove(TAG_CUSTOM_NAME);
  }


  /* BE NBT */

  @Override
  protected void loadAdditional(CompoundTag tags, Provider registries) {
    super.loadAdditional(tags, registries);
    this.customName = StackNbt.parseText(tags.get(TAG_CUSTOM_NAME), registries);
  }

  @Override
  public void saveSynced(CompoundTag tags, Provider registries) {
    super.saveSynced(tags, registries);
    if (this.customName != null) {
      tags.put(TAG_CUSTOM_NAME, StackNbt.saveText(this.customName, registries));
    }
  }
}
