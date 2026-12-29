package slimeknights.mantle.platform.event;

/** Event which stops being passed to later listeners once canceled */
public interface ICancellableEvent {
  boolean isCanceled();
  void setCanceled(boolean canceled);
}
