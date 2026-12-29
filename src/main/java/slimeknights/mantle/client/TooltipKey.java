package slimeknights.mantle.client;

/** Key held while showing a tooltip */
public enum TooltipKey {
  NORMAL,
  SHIFT,
  CONTROL,
  ALT,
  /** Used on the server, as we do not know what is held */
  UNKNOWN;

  public boolean isShiftOrUnknown() {
    return this == SHIFT || this == UNKNOWN;
  }
}
