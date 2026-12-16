import javax.swing.*;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/** Regression coverage for editing, search navigation, replacement errors and lexical colors. */
public final class EditorBehaviorSmokeTest {
    public static void main(String[] args) throws Exception {
        Throwable[] failure = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            JFrame window = null;
            try {
                Class<?> windowType = Class.forName("io.lumacode.LumaCode$MainWindow");
                Constructor<?> windowConstructor = windowType.getDeclaredConstructor();
                windowConstructor.setAccessible(true);
                window = (JFrame)windowConstructor.newInstance();

                Class<?> tabType = Class.forName("io.lumacode.LumaCode$DocumentTab");
                Constructor<?> tabConstructor = tabType.getDeclaredConstructor(
                        windowType, java.nio.file.Path.class, String.class, String.class,
                        java.nio.charset.Charset.class, boolean.class);
                tabConstructor.setAccessible(true);
                String source = "String url = \"https://example.com\"; // comment\n";
                Object tab = tabConstructor.newInstance(window, null, "test.java", source, StandardCharsets.UTF_8, false);
                JTextPane editor = (JTextPane)get(tabType, tab, "editor");

                StyledDocument styled = editor.getStyledDocument();
                Color stringColor = StyleConstants.getForeground(styled.getCharacterElement(source.indexOf("https") + 2).getAttributes());
                Color commentColor = StyleConstants.getForeground(styled.getCharacterElement(source.indexOf("comment") + 2).getAttributes());
                require(stringColor.equals(new Color(0xC3E88D)), "// inside a string was not kept as a string");
                require(commentColor.equals(new Color(0x8B9CAF)), "A real line comment was not colored as a comment");

                editor.setCaretPosition(editor.getDocument().getLength());
                editor.getDocument().insertString(editor.getCaretPosition(), "x", null);
                editor.getActionMap().get("undo-text").actionPerformed(new ActionEvent(editor, 0, "undo"));
                require(editor.getText().equals(source), "Undo did not restore edited text");
                editor.getActionMap().get("redo-text").actionPerformed(new ActionEvent(editor, 0, "redo"));
                require(editor.getText().equals(source + "x"), "Redo did not restore the edit");

                editor.select(0, editor.getDocument().getLength());
                editor.replaceSelection("alpha beta alpha gamma alpha");
                editor.setCaretPosition(0);
                Object search = invoke(tabType, tab, "search");
                Class<?> searchType = search.getClass();
                JTextField find = (JTextField)get(searchType, search, "find");
                find.setText("alpha");
                invoke(searchType, search, "next");
                require(editor.getSelectionStart() == 0, "Next did not select the first result");
                invoke(searchType, search, "next");
                require(editor.getSelectionStart() == 11, "Next did not select the second result");
                invoke(searchType, search, "previous");
                require(editor.getSelectionStart() == 0, "Previous stayed on the same result");

                JCheckBox regex = (JCheckBox)get(searchType, search, "regex");
                JTextField replacement = (JTextField)get(searchType, search, "replace");
                JLabel count = (JLabel)get(searchType, search, "count");
                regex.setSelected(true);
                find.setText("(alpha)");
                replacement.setText("$missing");
                editor.select(0, 5);
                invoke(searchType, search, "replaceOne");
                require(count.getText().contains("正しくありません"), "Invalid regex replacement was not handled");

                regex.setSelected(false);
                find.setText("alpha");
                editor.setText("日本語\r\nalpha\r\nalpha");
                editor.setCaretPosition(0);
                invoke(searchType, search, "next");
                require("alpha".equals(editor.getSelectedText()), "CRLF shifted the search selection");
                replacement.setText("置換");
                invoke(searchType, search, "replaceAll");
                require("日本語\r\n置換\r\n置換".equals(editor.getText()), "Replace all changed CRLF line endings");

                Object highlighter = get(tabType, tab, "highlighter");
                invoke(highlighter.getClass(), highlighter, "stop");
            } catch (Throwable ex) {
                failure[0] = ex;
            } finally {
                if (window != null) window.dispose();
            }
        });
        if (failure[0] != null) throw new AssertionError(failure[0]);
        System.out.println("Editor behavior smoke test passed: undo/redo, search, replacement and syntax colors");
    }

    private static Object get(Class<?> type, Object instance, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static Object invoke(Class<?> type, Object instance, String name) throws Exception {
        Method method = type.getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(instance);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
