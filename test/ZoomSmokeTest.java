import javax.swing.*;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Regression coverage for toolbar/shortcut zoom and synchronized editor styles. */
public final class ZoomSmokeTest {
    public static void main(String[] args) throws Exception {
        Throwable[] failure = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            JFrame window = null;
            try {
                Class<?> windowType = Class.forName("io.lumacode.LumaCode$MainWindow");
                var constructor = windowType.getDeclaredConstructor();
                constructor.setAccessible(true);
                window = (JFrame)constructor.newInstance();
                invoke(windowType, window, "newDocument");

                JLabel label = (JLabel)get(windowType, window, "zoomLabel");
                require(label.getText().equals("100%"), "Default zoom is not 100%");
                JTabbedPane tabs = (JTabbedPane)get(windowType, window, "tabs");
                Object tab = tabs.getSelectedComponent();
                Class<?> tabType = tab.getClass();
                JTextPane editor = (JTextPane)get(tabType, tab, "editor");
                editor.setText("public class Test {}");

                invoke(windowType, window, "setZoom", int.class, 150);
                require(label.getText().equals("150%"), "Zoom label did not update");
                require(editor.getFont().getSize() == 21, "Editor font did not scale to 150%");
                StyledDocument document = editor.getStyledDocument();
                require(!document.getCharacterElement(1).getAttributes().isDefined(StyleConstants.FontSize),
                        "Syntax style overrides the editor zoom instead of inheriting it");

                Object lines = get(tabType, tab, "lineNumbers");
                require(((JComponent)lines).getFont().getSize() == 18, "Line numbers did not scale");
                invoke(windowType, window, "setZoom", int.class, 999);
                require(label.getText().equals("200%"), "Maximum zoom was not clamped to 200%");
                invoke(windowType, window, "setZoom", int.class, -1);
                require(label.getText().equals("50%"), "Minimum zoom was not clamped to 50%");
                invoke(windowType, window, "resetZoom");
                require(label.getText().equals("100%") && editor.getFont().getSize() == 14,
                        "Ctrl+0 reset behavior did not restore 100%");

                InputMap shortcuts = window.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
                require(shortcuts.get(KeyStroke.getKeyStroke("control EQUALS")) != null, "Ctrl++ is not bound");
                require(shortcuts.get(KeyStroke.getKeyStroke("control MINUS")) != null, "Ctrl+- is not bound");
                require(shortcuts.get(KeyStroke.getKeyStroke("control 0")) != null, "Ctrl+0 is not bound");

                Object highlighter = get(tabType, tab, "highlighter");
                invoke(highlighter.getClass(), highlighter, "stop");
            } catch (Throwable ex) {
                failure[0] = ex;
            } finally {
                if (window != null) window.dispose();
            }
        });
        if (failure[0] != null) throw new AssertionError(failure[0]);
        System.out.println("Zoom smoke test passed: 50-200%, reset, styles and shortcuts");
    }

    private static Object get(Class<?> type, Object instance, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static void invoke(Class<?> type, Object instance, String name) throws Exception {
        Method method = type.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(instance);
    }

    private static void invoke(Class<?> type, Object instance, String name, Class<?> parameter, Object value) throws Exception {
        Method method = type.getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        method.invoke(instance, value);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
