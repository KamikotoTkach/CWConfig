package ru.cwcode.tkach.config.paper;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import ru.cwcode.cwutils.scheduler.Scheduler;
import ru.cwcode.tkach.config.base.ConfigPlatform;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public class PaperPluginConfigPlatform implements ConfigPlatform {
  JavaPlugin plugin;
  List<com.fasterxml.jackson.databind.Module> additionalJacksonModules = new ArrayList<>();
  
  public PaperPluginConfigPlatform(JavaPlugin plugin) {
    this.plugin = plugin;
    
    additionalJacksonModules.add(PaperConfigMappers.module());
  }
  
  @Override
  public List<com.fasterxml.jackson.databind.Module> additionalJacksonModules() {
    return additionalJacksonModules;
  }
  
  @Override
  public void info(String message) {
    plugin.getLogger().info(message);
  }
  
  @Override
  public void warning(String message) {
    plugin.getLogger().warning(message);
  }

  @Override
  public void warning(String message, Throwable throwable) {
    plugin.getLogger().log(Level.WARNING, message, throwable);
  }

  @Override
  public void runAsync(Runnable runnable) {
    plugin.getServer().getScheduler().runTaskAsynchronously(plugin, runnable);
  }

  @Override
  public void runSync(Runnable runnable) {
    if (Bukkit.isPrimaryThread()) {
      runnable.run();
    } else {
      plugin.getServer().getScheduler().runTask(plugin, runnable);
    }
  }
  
  @Override
  public void schedule(Runnable runnable, Duration frequency, boolean async) {
    Scheduler.create()
             .async(async)
             .perform(runnable)
             .infinite()
             .register(plugin, frequency.toMillis() / 50);
  }
  
  @Override
  public Path dataFolder() {
    return plugin.getDataFolder().toPath();
  }
  
  @Override
  public void disable() {
    plugin.getServer().getPluginManager().disablePlugin(plugin);
  }
  
  @Override
  public String name() {
    return plugin.getName();
  }
}
