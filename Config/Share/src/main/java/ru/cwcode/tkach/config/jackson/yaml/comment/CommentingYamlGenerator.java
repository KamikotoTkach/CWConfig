package ru.cwcode.tkach.config.jackson.yaml.comment;

import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.core.io.IOContext;
import com.fasterxml.jackson.core.json.JsonWriteContext;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import com.fasterxml.jackson.dataformat.yaml.util.StringQuotingChecker;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.events.CommentEvent;

import java.io.IOException;
import java.io.Writer;
import java.util.Map;

/**
 * A {@link YAMLGenerator} that can put block comments in front of the next key. The emitter
 * places them at the key's indentation, so nested objects get correctly indented comments.
 */
public class CommentingYamlGenerator extends YAMLGenerator {
  public CommentingYamlGenerator(IOContext ctxt, int jsonFeatures, int yamlFeatures,
                                 StringQuotingChecker quotingChecker, ObjectCodec codec, Writer out,
                                 DumperOptions.Version version) throws IOException {
    super(ctxt, jsonFeatures, yamlFeatures, quotingChecker, codec, out, version);
  }

  @Override
  protected DumperOptions buildDumperOptions(int jsonFeatures, int yamlFeatures, DumperOptions.Version version) {
    DumperOptions options = super.buildDumperOptions(jsonFeatures, yamlFeatures, version);
    options.setProcessComments(true);
    return options;
  }

  /**
   * While on, arrays and objects that start are written in one line: {@code [1, 2]}, {@code {a: 1}}.
   * Turn it on and off at the same nesting level; key comments are skipped in between.
   *
   * @return the previous mode, to restore afterwards
   */
  public boolean setInline(boolean inline) {
    boolean previous = isInline();
    _outputOptions.setDefaultFlowStyle(inline ? DumperOptions.FlowStyle.FLOW : DumperOptions.FlowStyle.BLOCK);
    return previous;
  }

  private boolean isInline() {
    return _outputOptions.getDefaultFlowStyle() == DumperOptions.FlowStyle.FLOW;
  }

  /**
   * Writes {@code lines} as comments before the key that is written next. Skipped inside every
   * list element and map value but the first, so a collection of objects carries it once.
   */
  public void writeKeyComment(String[] lines) throws IOException {
    if (isInline() || !isFirstOccurrence()) return;

    for (String line : lines) {
      for (String part : line.split("\n", -1)) {
        _emit(new CommentEvent(CommentType.BLOCK, part, null, null));
      }
    }
  }

  private boolean isFirstOccurrence() {
    JsonWriteContext context = (JsonWriteContext) getOutputContext();
    for (JsonWriteContext current = context.getParent(); current != null; current = current.getParent()) {
      boolean collection = current.inArray() || current.getCurrentValue() instanceof Map;
      if (collection && current.getCurrentIndex() > 0) return false;
    }
    return true;
  }
}
