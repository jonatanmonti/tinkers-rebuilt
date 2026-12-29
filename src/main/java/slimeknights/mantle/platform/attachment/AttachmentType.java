package slimeknights.mantle.platform.attachment;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

/** Extra data on an entity which is neither saved nor synced */
public final class AttachmentType<T> {
  private final net.fabricmc.fabric.api.attachment.v1.AttachmentType<T> type;
  private final Function<AttachmentTarget,T> constructor;

  private AttachmentType(Identifier id, Function<AttachmentTarget,T> constructor) {
    this.type = AttachmentRegistry.create(id);
    this.constructor = constructor;
  }

  public static <T> AttachmentType<T> create(Identifier id, Function<AttachmentTarget,T> constructor) {
    return new AttachmentType<>(id, constructor);
  }

  /** Gets the data, creating it if missing */
  public T get(AttachmentTarget holder) {
    return holder.getAttachedOrCreate(type, () -> constructor.apply(holder));
  }
}
