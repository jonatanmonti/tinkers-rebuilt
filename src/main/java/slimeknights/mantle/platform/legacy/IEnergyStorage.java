package slimeknights.mantle.platform.legacy;

/** Energy storage, there is no energy mod support for now */
public interface IEnergyStorage {
  int receiveEnergy(int maxReceive, boolean simulate);
  int extractEnergy(int maxExtract, boolean simulate);
  int getEnergyStored();
  int getMaxEnergyStored();
  boolean canExtract();
  boolean canReceive();
}
