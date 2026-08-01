import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Constructor;

/** Ensures typing a long line does not visually push subsequent code lines. */
public final class EditorLayoutSmokeTest {
    public static void main(String[] args) throws Exception {
        final Throwable[] failure = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Class<?> type = Class.forName("io.lumacode.LumaCode$CodeEditor");
                Constructor<?> constructor = type.getDeclaredConstructor();
                constructor.setAccessible(true);
                JTextPane editor = (JTextPane)constructor.newInstance();
                editor.setText("first\nsecond\nthird\n");
                JScrollPane scroll = new JScrollPane(editor);
                scroll.setSize(new Dimension(320, 180));
                scroll.doLayout();
                editor.setSize(new Dimension(320, 500));

                int secondLine = editor.getText().indexOf("second");
                Rectangle2D before = editor.modelToView2D(secondLine);
                editor.getDocument().insertString(5, "x".repeat(800), null);
                editor.setSize(new Dimension(Math.max(320, editor.getPreferredSize().width), 500));
                scroll.doLayout();
                Rectangle2D after = editor.modelToView2D(secondLine + 800);

                if (before == null || after == null || Math.abs(before.getY() - after.getY()) > 0.1)
                    throw new AssertionError("A later line moved vertically after typing a long first line.");
                if (editor.getScrollableTracksViewportWidth())
                    throw new AssertionError("Long code lines are still wrapping to the viewport width.");
            } catch (Throwable ex) {
                failure[0] = ex;
            }
        });
        if (failure[0] != null) throw new AssertionError(failure[0]);
        System.out.println("Editor layout smoke test passed: long lines do not move following lines");
    }
}
