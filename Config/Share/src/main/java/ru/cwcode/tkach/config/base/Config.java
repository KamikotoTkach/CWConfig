package ru.cwcode.tkach.config.base;

import ru.cwcode.tkach.config.base.manager.ConfigManager;

import java.util.List;

public abstract class Config<C extends Config<C>> {
  protected transient boolean saveAllEnabled = true;
  transient protected ConfigManager<C> manager = null;
  transient String name;
  
  public void setManager(ConfigManager<C> manager) {
    this.manager = manager;
  }
  
  public boolean saveAllEnabled() {
    return saveAllEnabled;
  }
  
  public void setSaveAllEnabled(boolean isEnabled) {
    saveAllEnabled = isEnabled;
  }
  
  public void onLoad() {}
  public void onUnload() {}

  /**
   * Called after {@link #onLoad()} on every load and replacement. Add a human-readable line per
   * problem: they are logged as one block and kept in the load state for health checks, but never
   * block loading. Checks that need other plugins belong in services, not here.
   */
  public void validate(List<String> problems) {}
  
  public void save() {
    manager.save((C) this);
  }
  
  public void save(boolean async) {
    if (!async) {
      save();
      return;
    }
    
    manager.platform().runAsync(() -> manager.save((C) this));
  }
  
  public String name() {
    return name;
  }
  
  public void setName(String name) {
    this.name = name;
  }
  
  @Override
  public String toString() {
    return manager.toString((C) this);
  }
}
