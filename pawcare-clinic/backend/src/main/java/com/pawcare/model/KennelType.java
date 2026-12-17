package com.pawcare.model;

public enum KennelType {
  SMALL(200_000), LARGE(250_000);

  private final int nightlyPrice;

  KennelType(int nightlyPrice) {
    this.nightlyPrice = nightlyPrice;
  }

  public int nightlyPrice() {
    return nightlyPrice;
  }
}
