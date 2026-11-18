package ru.cwcode.tkach.locale.velocity.placeholders;

/**
 * A number added through {@code Placeholders.add(key, int/long/double/float)} on the proxy. It used to be
 * stored as text, so a bare tag still prints {@link #toString()}; tag arguments see it as a number.
 */
public final class PlainNumber extends Number {
  private final Number value;

  public PlainNumber(Number value) {
    this.value = value;
  }

  @Override
  public int intValue() {
    return value.intValue();
  }

  @Override
  public long longValue() {
    return value.longValue();
  }

  @Override
  public float floatValue() {
    return value.floatValue();
  }

  @Override
  public double doubleValue() {
    return value.doubleValue();
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
