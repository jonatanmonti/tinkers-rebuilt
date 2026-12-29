package slimeknights.mantle.platform.inject;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Set;
import java.util.UUID;

/** Type checked access to compound tags */
public interface TagExtension {
  /** ID used in {@link #contains(String,int)} to match any number */
  int ANY_NUMERIC = 99;

  private CompoundTag self() {
    return (CompoundTag) (Object) this;
  }

  default boolean contains(String key, int type) {
    Tag tag = self().get(key);
    if (tag == null) {
      return false;
    }
    byte id = tag.getId();
    return id == type || type == ANY_NUMERIC && id >= Tag.TAG_BYTE && id <= Tag.TAG_DOUBLE;
  }

  /** Gets a list, empty if the first element is not the requested type */
  default ListTag getList(String key, int type) {
    ListTag list = self().getListOrEmpty(key);
    return list.isEmpty() || list.getFirst().getId() == type ? list : new ListTag();
  }

  default Set<String> getAllKeys() {
    return self().keySet();
  }

  default boolean hasUUID(String key) {
    return self().getIntArray(key).filter(array -> array.length == 4).isPresent();
  }

  default UUID getUUID(String key) {
    return UUIDUtil.uuidFromIntArray(self().getIntArray(key).orElseThrow());
  }

  default void putUUID(String key, UUID uuid) {
    self().put(key, new IntArrayTag(UUIDUtil.uuidToIntArray(uuid)));
  }
}
