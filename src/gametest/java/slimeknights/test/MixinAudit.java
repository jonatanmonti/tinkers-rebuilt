package slimeknights.test;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** Loads the given classes to see every mixin that fails in a new version of the game. Only with TC_AUDIT set */
public class MixinAudit implements PreLaunchEntrypoint {
  @Override
  public void onPreLaunch() {
    String classes = System.getenv("TC_AUDIT");
    if (classes != null) {
      for (String name : classes.split(",")) {
        try {
          Class.forName(name, false, MixinAudit.class.getClassLoader());
        } catch (Throwable e) {
          Throwable cause = e;
          while (cause.getCause() != null) cause = cause.getCause();
          System.out.println("AUDIT " + name + " " + cause);
        }
      }
      System.out.println("AUDIT DONE");
      System.exit(0);
    }
  }
}
