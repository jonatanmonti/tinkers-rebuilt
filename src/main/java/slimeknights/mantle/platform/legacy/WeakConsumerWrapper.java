package slimeknights.mantle.platform.legacy;

import java.lang.ref.WeakReference;
import java.util.function.BiConsumer;

/** Listener which does not keep its owner loaded */
public class WeakConsumerWrapper<TE,C> implements NonNullConsumer<C> {
  private final WeakReference<TE> owner;
  private final BiConsumer<TE,C> consumer;

  public WeakConsumerWrapper(TE owner, BiConsumer<TE,C> consumer) {
    this.owner = new WeakReference<>(owner);
    this.consumer = consumer;
  }

  @Override
  public void accept(C value) {
    TE owner = this.owner.get();
    if (owner != null) {
      consumer.accept(owner, value);
    }
  }
}
