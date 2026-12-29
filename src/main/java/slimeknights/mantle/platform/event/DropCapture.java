package slimeknights.mantle.platform.event;

import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Collects the items an entity drops on death, so the drops can be changed before they are added to the world */
public class DropCapture {
  private static final ThreadLocal<Deque<List<ItemEntity>>> ACTIVE = ThreadLocal.withInitial(ArrayDeque::new);

  private DropCapture() {}

  /** Starts collecting drops */
  public static void start() {
    ACTIVE.get().push(new ArrayList<>());
  }

  /** Finishes collecting drops */
  public static List<ItemEntity> finish() {
    return ACTIVE.get().pop();
  }

  /** Adds an item to the drops. Returns false if nobody is collecting */
  public static boolean capture(ItemEntity entity) {
    @Nullable List<ItemEntity> drops = ACTIVE.get().peek();
    if (drops == null) {
      return false;
    }
    drops.add(entity);
    return true;
  }
}
