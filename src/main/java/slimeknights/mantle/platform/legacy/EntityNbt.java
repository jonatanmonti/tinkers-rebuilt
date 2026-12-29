package slimeknights.mantle.platform.legacy;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Lets entities keep saving to a tag */
public class EntityNbt {
  private EntityNbt() {}

  private static final MapCodec<CompoundTag> CODEC = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

  /** Merges the tag into the output */
  public static void write(ValueOutput output, CompoundTag tag) {
    if (!tag.isEmpty()) {
      output.store(CODEC, tag);
    }
  }

  /** Reads the whole input as a tag */
  public static CompoundTag read(ValueInput input) {
    return input.read(CODEC).orElseGet(CompoundTag::new);
  }
}
