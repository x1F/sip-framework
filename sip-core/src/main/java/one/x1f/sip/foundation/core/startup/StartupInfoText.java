package one.x1f.sip.foundation.core.startup;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;

/**
 * Text of the adapter startup info. Lays out headings, aligned properties and trees, and makes sure
 * that a part that fails does not prevent the other parts from being written.
 */
@Slf4j
final class StartupInfoText {

  static final String INDENT = "  ";

  private static final int WIDTH = 100;
  private static final String PROPERTY_FORMAT = INDENT + "%-17s%s";

  private final StringBuilder text = new StringBuilder();

  /**
   * Returns a short description of an exception, for the notes that replace parts that failed.
   *
   * @param e the exception
   * @return class name and message of the exception
   */
  static String describe(Throwable e) {
    return e.getMessage() == null
        ? e.getClass().getSimpleName()
        : e.getClass().getSimpleName() + ": " + e.getMessage();
  }

  void line(String line) {
    text.append(System.lineSeparator()).append(line);
  }

  void entry(String entry) {
    line(INDENT + entry);
  }

  void blank() {
    line("");
  }

  void heading(String heading) {
    line(" " + heading.toUpperCase(Locale.ROOT));
  }

  void rule() {
    line("─".repeat(WIDTH));
  }

  void doubleRule() {
    line("═".repeat(WIDTH));
  }

  /**
   * Writes a property. It is left out if its value is empty, and replaced by a note if the value
   * cannot be determined.
   *
   * @param key name of the property
   * @param value supplier of the value
   */
  void property(String key, Supplier<String> value) {
    String resolved;
    try {
      resolved = value.get();
    } catch (Exception | LinkageError e) {
      log.debug("Could not determine {} for the startup info", key, e);
      resolved = "could not be determined (" + describe(e) + ")";
    }
    if (resolved != null && !resolved.isBlank()) {
      line(PROPERTY_FORMAT.formatted(key, resolved));
    }
  }

  /**
   * Writes a tree with a title.
   *
   * @param title title of the tree
   * @param nodes top-level nodes
   */
  void tree(String title, List<Node> nodes) {
    if (nodes.isEmpty()) {
      entry(title + ": none");
      return;
    }
    entry(title);
    appendNodes(nodes, INDENT);
  }

  /**
   * Writes a part of the startup info. If the part fails, a note is written instead, and the
   * remaining parts are still written.
   *
   * @param name name of the part, used in the note
   * @param writer writes the part
   */
  void section(String name, Consumer<StartupInfoText> writer) {
    try {
      writer.accept(this);
    } catch (Exception | LinkageError e) {
      log.debug("Could not determine the {} for the startup info", name, e);
      entry("The " + name + " could not be determined (" + describe(e) + ")");
    }
  }

  private void appendNodes(List<Node> nodes, String prefix) {
    for (int i = 0; i < nodes.size(); i++) {
      boolean last = i == nodes.size() - 1;
      Node node = nodes.get(i);
      line(prefix + (last ? "└─ " : "├─ ") + node.label());
      appendNodes(node.children(), prefix + (last ? "   " : "│  "));
    }
  }

  @Override
  public String toString() {
    return text.toString();
  }

  /**
   * Node of a tree in the startup info.
   *
   * @param label text of the node
   * @param children child nodes
   */
  record Node(String label, List<Node> children) {

    Node(String label) {
      this(label, List.of());
    }

    /**
     * Creates a node, or a node with a note if creating it fails. This way, a single element that
     * cannot be described does not hide the rest of the tree.
     *
     * @param factory creates the node
     * @param fallbackLabel label of the node if creating it fails
     * @return the node
     */
    static Node safely(Supplier<Node> factory, String fallbackLabel) {
      try {
        return factory.get();
      } catch (Exception | LinkageError e) {
        log.debug("Could not describe {} for the startup info", fallbackLabel, e);
        return new Node(fallbackLabel + "  (details could not be determined: " + describe(e) + ")");
      }
    }
  }
}
