package slimeknights.tconstruct.shared.command;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/** Formats a list of objects as a table for the log */
public class TablePrinter<T> {
  private record Column<T>(String name, Function<T,String> getter) {}

  private final List<Column<T>> columns = new ArrayList<>();
  private final List<T> rows = new ArrayList<>();

  /** Adds a column */
  public void header(String name, Function<T,String> getter) {
    columns.add(new Column<>(name, getter));
  }

  /** Adds a row */
  public void add(T row) {
    rows.add(row);
  }

  /** Adds all rows */
  public void add(Collection<? extends T> rows) {
    this.rows.addAll(rows);
  }

  /** Writes the table */
  public void build(StringBuilder builder) {
    List<String[]> lines = new ArrayList<>();
    lines.add(columns.stream().map(Column::name).toArray(String[]::new));
    for (T row : rows) {
      lines.add(columns.stream().map(column -> column.getter.apply(row)).toArray(String[]::new));
    }
    int[] widths = new int[columns.size()];
    for (String[] line : lines) {
      for (int i = 0; i < widths.length; i++) {
        widths[i] = Math.max(widths[i], line[i].length());
      }
    }
    for (String[] line : lines) {
      builder.append('|');
      for (int i = 0; i < widths.length; i++) {
        builder.append(' ').append(line[i]).append(" ".repeat(widths[i] - line[i].length())).append(" |");
      }
      builder.append(System.lineSeparator());
    }
  }
}
