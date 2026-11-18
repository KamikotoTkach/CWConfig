package ru.cwcode.tkach.locale.time;

import java.time.Duration;

/** A value shown in messages as a duration, with the same formats as {@link Duration}. */
public interface DurationValue {
  Duration toDuration();
}
