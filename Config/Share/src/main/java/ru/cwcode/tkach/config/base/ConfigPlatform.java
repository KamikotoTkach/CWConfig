package ru.cwcode.tkach.config.base;

import com.fasterxml.jackson.databind.Module;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public interface ConfigPlatform {
  List<Module> additionalJacksonModules();
  
  void info(String message);
  
  void warning(String message);

  default void warning(String message, Throwable throwable) {
    warning(message + ": " + throwable);
  }

  void runAsync(Runnable runnable);

  /**
   * Runs the task on the thread that owns game state (the Paper main thread), immediately when
   * already there. Platforms without such a thread run it in place.
   */
  default void runSync(Runnable runnable) {
    runnable.run();
  }
  
  void schedule(Runnable runnable, Duration frequency, boolean async);
  
  Path dataFolder();
  
  void disable();
  
  String name();
}
