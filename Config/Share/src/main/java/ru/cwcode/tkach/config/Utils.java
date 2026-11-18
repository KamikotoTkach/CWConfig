package ru.cwcode.tkach.config;

import ru.cwcode.tkach.config.base.manager.ConfigLoader;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Utils {
  private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([\\w.]+)}");
  
  public static void appendTextToLine(Path filePath, int lineNumber, String textToAppend) {
    try {
    
    if (lineNumber < 1) {
      throw new IllegalArgumentException("Line number should be > 0");
    }
    
    List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
    
    if (lineNumber > lines.size()) {
      throw new IllegalArgumentException(
        "Line " + lineNumber + " does greater than file size (" + lines.size() + ")"
      );
    }
    
    int lineIndex = lineNumber - 1;
    
    String currentLine = lines.get(lineIndex);
    String updatedLine = currentLine + textToAppend;
    lines.set(lineIndex, updatedLine);
    
    Files.write(filePath, lines, StandardCharsets.UTF_8,
                StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING);
    } catch (Exception e) {
      Logger.getAnonymousLogger().log(Level.WARNING, "Cannot append to line %s in file %s".formatted(lineNumber, filePath), e);
    }
  }
  
  /** File text, empty for a missing file; an existing file that cannot be read is logged. */
  public static String readString(Path path) {
    try {
      return readFile(path).orElse("");
    } catch (IOException e) {
      Logger.getAnonymousLogger().log(Level.WARNING, "Cannot read " + path, e);
      return "";
    }
  }

  /**
   * File text, or empty when the file does not exist. Throws when it exists but cannot be read
   * (permissions, a non-UTF-8 encoding), so callers tell the two apart.
   */
  public static Optional<String> readFile(Path path) throws IOException {
    if (!Files.exists(path)) return Optional.empty();
    try {
      return Optional.of(Files.readString(path, StandardCharsets.UTF_8));
    } catch (NoSuchFileException e) {
      return Optional.empty();
    }
  }
  
  public static boolean writeString(Path path, String text) {
    try {
      if (!Files.exists(path)) {
        createParentDirs(path.toFile());
      }
      
      Files.writeString(path, text, StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
      return true;
    } catch (IOException e) {
      Logger.getAnonymousLogger().log(Level.WARNING, "Cannot write " + path, e);
      return false;
    }
  }
  
  public static void createParentDirs(File file) throws IOException {
    if (file == null) return;
    File parent = file.getCanonicalFile().getParentFile();
    if (parent == null) {
      return;
    }
    
    parent.mkdirs();
    
    if (!parent.isDirectory()) {
      throw new IOException("Unable to create parent directories of " + file);
    }
  }
  
  public static <T> Optional<T> getNewInstance(Class<T> type) {
    try {
      Constructor<T> declaredConstructor = type.getDeclaredConstructor();
      declaredConstructor.setAccessible(true);
      return Optional.of(declaredConstructor.newInstance());
    } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
      Logger.getAnonymousLogger().log(Level.WARNING, "Cannot create " + type.getName(), e);
    }
    
    return Optional.empty();
  }
  
  public static void copy(Path original, Path backup) {
    try {
      createParentDirs(backup.toFile());
      Files.copy(original, backup, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      Logger.getAnonymousLogger().log(Level.WARNING, "Cannot copy %s to %s".formatted(original, backup), e);
    }
  }
  
  public static boolean containsResolvedEnvironmentPlaceholder(String input) {
    if (input == null) return false;

    Matcher matcher = PLACEHOLDER_PATTERN.matcher(input);
    while (matcher.find()) {
      if (System.getenv(matcher.group(1)) != null) return true;
    }
    return false;
  }

  public static ConfigLoader.Preprocessor getEnvironmentReplacerPreprocessor() {
    return (input) -> {
      if (input == null || input.isEmpty()) {
        return input;
      }
      
      Matcher matcher = PLACEHOLDER_PATTERN.matcher(input);
      StringBuilder result = new StringBuilder();
      
      while (matcher.find()) {
        String envKey = matcher.group(1);
        String envValue = System.getenv(envKey);
        
        matcher.appendReplacement(result, Matcher.quoteReplacement(envValue != null ? envValue : matcher.group(0)));
      }
      
      matcher.appendTail(result);
      
      return result.toString();
    };
  }
}
