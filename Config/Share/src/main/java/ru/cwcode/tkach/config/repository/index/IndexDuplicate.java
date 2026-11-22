package ru.cwcode.tkach.config.repository.index;

import ru.cwcode.tkach.config.server.ServerPlatform;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Two entries that share a {@link UniqueIndex} key: {@code kept} is the one the index returns,
 * {@code ignored} was left out. Sources are file names for config groups, {@code entry #N} for repositories.
 */
public record IndexDuplicate<I>(I key, String kept, String ignored) {
  private static final int SUMMARY_LIMIT = 10;

  /** One line for a log: the first few duplicates as {@code 'key' (kept A, ignored B)}, then a count of the rest. */
  public static String summary(List<? extends IndexDuplicate<?>> duplicates) {
    String shown = duplicates.stream()
                             .limit(SUMMARY_LIMIT)
                             .map(IndexDuplicate::describe)
                             .collect(Collectors.joining("; "));
    int rest = duplicates.size() - SUMMARY_LIMIT;
    return rest > 0 ? shown + "; ... and " + rest + " more" : shown;
  }

  /** A localized warning {@code localeKey(owner, summary)}; plain English while no localization is set up (tests). */
  public static String warning(String localeKey, String owner, List<? extends IndexDuplicate<?>> duplicates) {
    String summary = summary(duplicates);
    if (ServerPlatform.l10n == null) return "[" + owner + "] Duplicate index keys, the first entry wins: " + summary;
    return ServerPlatform.l10n.get(localeKey, owner, summary);
  }

  public String describe() {
    return "'" + key + "' (kept " + kept + ", ignored " + ignored + ")";
  }
}
