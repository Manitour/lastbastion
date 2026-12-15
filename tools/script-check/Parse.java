// Parses KubeJS scripts with the pack's own Rhino (the one KubeJS runs them with). Used by tools/script-check.js.
// Run: java -cp <rhino jar> tools/script-check/Parse.java <file> [<file> ...]   Prints "FAIL <file>: <message>" per broken file.
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.nio.file.Files;
import java.nio.file.Path;

public class Parse {
  public static void main(String[] args) throws Exception {
    ContextFactory factory = new ContextFactory();
    int bad = 0;
    for (String file : args) {
      Context cx = factory.enter();
      try {
        cx.compileString(Files.readString(Path.of(file)), Path.of(file).getFileName().toString(), 1, null);
      } catch (Throwable e) {
        bad++;
        System.out.println("FAIL " + file + ": " + String.valueOf(e.getMessage()).replace('\n', ' '));
      }
    }
    System.out.println("parsed " + args.length + " files, " + bad + " broken");
  }
}
