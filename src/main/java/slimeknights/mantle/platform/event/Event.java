package slimeknights.mantle.platform.event;

import lombok.Getter;
import lombok.Setter;

/** Base class for events posted to {@link IEventBus} */
@Getter
@Setter
public abstract class Event {
  private Result result = Result.DEFAULT;

  /** Outcome of events which can force or block the default behavior */
  public enum Result { DENY, DEFAULT, ALLOW }
}
