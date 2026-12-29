package slimeknights.mantle.platform.event;

import slimeknights.mantle.platform.data.ContextReloadListener;
import slimeknights.mantle.platform.conditions.ICondition.IContext;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.function.BiConsumer;

/** Fired on startup to add datapack listeners */
@RequiredArgsConstructor
public class AddReloadListenerEvent extends Event {
  private final BiConsumer<Identifier,PreparableReloadListener> consumer;

  public void addListener(Identifier id, PreparableReloadListener listener) {
    consumer.accept(id, listener);
  }

  /** Adds a listener named after its class */
  public void addListener(PreparableReloadListener listener) {
    addListener(Identifier.fromNamespaceAndPath("tconstruct", listener.getClass().getSimpleName().toLowerCase(Locale.ROOT)), listener);
  }

  /** Gets the context for conditions, valid while listeners are being applied */
  public IContext getConditionContext() {
    return ContextReloadListener.CURRENT_CONTEXT;
  }
}
