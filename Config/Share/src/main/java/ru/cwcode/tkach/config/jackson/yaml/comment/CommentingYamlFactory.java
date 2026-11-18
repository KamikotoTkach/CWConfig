package ru.cwcode.tkach.config.jackson.yaml.comment;

import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.core.io.IOContext;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactoryBuilder;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;

import java.io.IOException;
import java.io.Writer;

/** A {@link YAMLFactory} whose generators can write {@link ru.cwcode.tkach.config.annotation.Description} comments. */
public class CommentingYamlFactory extends YAMLFactory {
  public CommentingYamlFactory(YAMLFactoryBuilder builder) {
    super(builder);
  }

  protected CommentingYamlFactory(CommentingYamlFactory source, ObjectCodec codec) {
    super(source, codec);
  }

  @Override
  public YAMLFactory copy() {
    _checkInvalidCopy(CommentingYamlFactory.class);
    return new CommentingYamlFactory(this, null);
  }

  @Override
  protected YAMLGenerator _createGenerator(Writer out, IOContext ctxt) throws IOException {
    return new CommentingYamlGenerator(ctxt, _generatorFeatures, _yamlGeneratorFeatures, _quotingChecker,
                                       _objectCodec, out, _version);
  }
}
