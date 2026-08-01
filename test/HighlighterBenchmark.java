import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/** Reports highlighting cost for representative generated-code file sizes. */
public final class HighlighterBenchmark {
    public static void main(String[] args) throws Exception {
        int[] sizes = {100_000, 500_000, 1_500_000};
        for (int size : sizes) {
            long[] elapsed = new long[1];
            long[] editElapsed = new long[1];
            SwingUtilities.invokeAndWait(() -> {
                JFrame window = null;
                try {
                    Class<?> windowType = Class.forName("io.lumacode.LumaCode$MainWindow");
                    Constructor<?> wc = windowType.getDeclaredConstructor();
                    wc.setAccessible(true);
                    window = (JFrame)wc.newInstance();
                    Class<?> tabType = Class.forName("io.lumacode.LumaCode$DocumentTab");
                    Constructor<?> tc = tabType.getDeclaredConstructor(windowType, java.nio.file.Path.class,
                            String.class, String.class, java.nio.charset.Charset.class, boolean.class);
                    tc.setAccessible(true);
                    String line = "public final String url = \"https://example.com\"; // comment 12345\n";
                    String content = line.repeat(size / line.length() + 1).substring(0, size);
                    long start = System.nanoTime();
                    Object tab = tc.newInstance(window, null, "benchmark.java", content, StandardCharsets.UTF_8, false);
                    elapsed[0] = (System.nanoTime() - start) / 1_000_000;
                    Field highlighterField = tabType.getDeclaredField("highlighter");
                    highlighterField.setAccessible(true);
                    Object highlighter = highlighterField.get(tab);
                    javax.swing.JTextPane editor = (javax.swing.JTextPane)get(tabType, tab, "editor");
                    long editStart = System.nanoTime();
                    editor.getDocument().insertString(Math.min(1000, editor.getDocument().getLength()), "x", null);
                    Method pending = highlighter.getClass().getDeclaredMethod("rehighlightPending");
                    pending.setAccessible(true);
                    pending.invoke(highlighter);
                    editElapsed[0] = (System.nanoTime() - editStart) / 1_000_000;
                    Method stop = highlighter.getClass().getDeclaredMethod("stop");
                    stop.setAccessible(true);
                    stop.invoke(highlighter);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                } finally {
                    if (window != null) window.dispose();
                }
            });
            System.out.println(size + " bytes: open " + elapsed[0] + " ms, edit " + editElapsed[0] + " ms");
        }
    }

    private static Object get(Class<?> type, Object instance, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }
}
