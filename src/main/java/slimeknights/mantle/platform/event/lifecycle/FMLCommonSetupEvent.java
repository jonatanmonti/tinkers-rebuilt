package slimeknights.mantle.platform.event.lifecycle;

import slimeknights.mantle.platform.event.Event;

/** Fired once all registries are filled */
public class FMLCommonSetupEvent extends Event {
  /** Everything runs in the main thread, so this just calls the action */
  public void enqueueWork(Runnable action) {
    action.run();
  }
}
