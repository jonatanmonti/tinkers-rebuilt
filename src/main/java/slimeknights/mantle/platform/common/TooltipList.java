package slimeknights.mantle.platform.common;

import net.minecraft.network.chat.Component;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** List view of the vanilla tooltip consumer, as our helpers all take lists. Lines are sent to the consumer once {@link #close()} runs. */
public class TooltipList extends AbstractList<Component> implements AutoCloseable {
  private final List<Component> lines = new ArrayList<>();
  private final Consumer<Component> consumer;

  public TooltipList(Consumer<Component> consumer) {
    this.consumer = consumer;
  }

  @Override
  public Component get(int index) {
    return lines.get(index);
  }

  @Override
  public Component set(int index, Component element) {
    return lines.set(index, element);
  }

  @Override
  public void add(int index, Component element) {
    lines.add(index, element);
  }

  @Override
  public Component remove(int index) {
    return lines.remove(index);
  }

  @Override
  public int size() {
    return lines.size();
  }

  @Override
  public void close() {
    lines.forEach(consumer);
    lines.clear();
  }
}
