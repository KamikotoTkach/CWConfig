package ru.cwcode.tkach.config.base.data;

import org.jetbrains.annotations.Nullable;
import ru.cwcode.tkach.config.base.manager.ConfigMapper;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

/**
 * How the current instance under {@code name} got there. Read by health probes through
 * {@code ConfigManager.managers}, so it must not depend on any DI container.
 *
 * @param error                  mapping error of a {@link ConfigLoadStatus#FALLBACK}
 * @param backup                 copy of the broken file of a {@link ConfigLoadStatus#FALLBACK}
 * @param problems               remarks from {@code Config.validate}; they never block loading
 * @param environmentSubstituted the file had resolved {@code ${ENV}} placeholders, so writing it
 *                               back would store their values
 */
public record ConfigLoadState(String name,
                              ConfigLoadStatus status,
                              @Nullable ConfigMapper.MappingException error,
                              @Nullable Path backup,
                              List<String> problems,
                              boolean environmentSubstituted,
                              Instant loadedAt) {

  public ConfigLoadState {
    problems = List.copyOf(problems);
  }

  public boolean isFallback() {
    return status == ConfigLoadStatus.FALLBACK;
  }

  public boolean hasProblems() {
    return !problems.isEmpty();
  }

  public boolean isHealthy() {
    return !isFallback() && !hasProblems();
  }
}
