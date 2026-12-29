package slimeknights.mantle.platform.event;

import lombok.Getter;
import lombok.Setter;

/** Simple implementation of {@link ICancellableEvent} */
@Getter @Setter
public abstract class CancellableEvent extends Event implements ICancellableEvent {
  private boolean canceled = false;
}
