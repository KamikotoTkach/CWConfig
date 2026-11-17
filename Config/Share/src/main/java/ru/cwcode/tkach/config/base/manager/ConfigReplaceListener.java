package ru.cwcode.tkach.config.base.manager;

/**
 * Called on the thread that replaced the config, after the new instance's {@code onLoad}.
 * Every replacement goes through {@link ConfigManager#updateConfig}: reload, web editor, fetch.
 * The first load of a name is not a replacement and is not reported.
 */
@FunctionalInterface
public interface ConfigReplaceListener<C> {
  void onReplace(C previous, C current);
}
