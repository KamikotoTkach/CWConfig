package ru.cwcode.tkach.config.commands;

import ru.cwcode.commands.ArgumentSet;
import ru.cwcode.commands.Command;
import ru.cwcode.commands.arguments.ExactStringArg;
import ru.cwcode.commands.arguments.basic.StringArg;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.manager.ConfigManager;

import java.util.function.Consumer;

public class ReloadCommands {
  public static <C extends Config<C>> Command get(ConfigManager<C> configManager) {
    return get(configManager, c -> {});
  }
  
  /**
   * @deprecated the consumer only sees {@code config reload}; subscribe with
   * {@link ConfigManager#addReplaceListener}, which also covers the web editor and {@code fetch}.
   */
  @Deprecated
  public static <C extends Config<C>> Command get(ConfigManager<C> configManager, Consumer<C> reloadedConfigConsumer) {
    return new Command("config")
       .subCommands(
          new Command("reload")
             .arguments(
                new ArgumentSet(new ReloadCommand<>(configManager, reloadedConfigConsumer), new ConfigArg<>(configManager::isReloadable, configManager)),
                new ArgumentSet(new ReloadAllCommand<>(configManager, reloadedConfigConsumer), new ExactStringArg("all").optional())
             ),
          new Command("group")
             .arguments(
                new ArgumentSet(new GroupReloadCommand(configManager), new GroupArg(configManager), new ExactStringArg("reload"))
             ),
          new Command("save")
             .arguments(
                new ArgumentSet(new SaveCommand<>(configManager), new ConfigArg<>(x -> true, configManager)),
                new ArgumentSet(new SaveAllCommand<>(configManager), new ExactStringArg("all").optional())
             ),
          new Command("share")
             .arguments(
                new ArgumentSet(new ShareCommand<>(configManager), new ConfigArg<>(x -> true, configManager))
             ),
          new Command("fetch")
             .arguments(
                new ArgumentSet(new FetchCommand<>(configManager), new ConfigArg<>(x -> true, configManager), new StringArg("url"))
             ),
          new Command("backup")
             .arguments(
                new ArgumentSet(new BackupCommand<>(configManager), new ConfigArg<>(x -> true, configManager)),
                new ArgumentSet(new BackupAllCommand<>(configManager), new ExactStringArg("all").optional())
             )
       );
  }
}
