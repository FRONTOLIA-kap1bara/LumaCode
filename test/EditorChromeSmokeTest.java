
import io.lumacode.LumaCode;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Exercises the real entry point and the redesigned controls without external dependencies. */
public final class EditorChromeSmokeTest {
    public static void main(String[] args) throws Exception {
        LumaCode.main(new String[0]);
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = null;
            try {
                for (Window window : Window.getWindows()) {
                    if (window instanceof JFrame candidate && candidate.isShowing()) frame = candidate;
                }
                require(frame != null, "Startup did not show the editor window");
                frame.setSize(860, 560);
                frame.validate();
                List<Component> controls = new ArrayList<>();
                collect(frame.getContentPane(), controls);
                JTabbedPane tabs = controls.stream().filter(JTabbedPane.class::isInstance)
                        .map(JTabbedPane.class::cast).findFirst().orElseThrow();
                require(tabs.getTabCount() == 1, "Expected one ready-to-edit tab at startup");
                JButton newTab = button(controls, "\u65b0\u898f");
                require(newTab.isShowing() && newTab.getWidth() > 0, "New tab is unavailable at minimum size");
                newTab.doClick(0);
                require(tabs.getTabCount() == 2, "New should open a blank tab without a file picker");
                button(controls, "100%").doClick(0);
                button(controls, "\u7f6e\u63db").doClick(0);
                frame.validate();
                List<Component> documentControls = new ArrayList<>();
                collect(tabs.getSelectedComponent(), documentControls);
                require(documentControls.stream().filter(JTextField.class::isInstance)
                        .allMatch(field -> field.isShowing() && field.getWidth() > 100),
                        "Search and replace fields are clipped at the minimum width");
                require(documentControls.stream().filter(JTextField.class::isInstance).count() == 2,
                        "Search and replace should expose two separate inputs");
                if (args.length != 0) {
                    frame.setSize(1140, 700);
                    frame.validate();
                    JTextPane editor = documentControls.stream().filter(JTextPane.class::isInstance)
                            .map(JTextPane.class::cast).findFirst().orElseThrow();
                    editor.setText("// LumaCode preview\n\npublic class Example {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, LumaCode!\");\n    }\n}\n");
                    editor.setCaretPosition(0);
                    Container content = frame.getContentPane();
                    BufferedImage shot = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = shot.createGraphics();
                    try { content.printAll(g); }
                    finally { g.dispose(); }
                    ImageIO.write(shot, "png", new File(args[0]));
                }
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                if (frame != null) frame.dispose();
            }
        });
        System.out.println("Editor chrome smoke test passed: real startup, new tab, and minimum-width search");
    }

    private static void collect(Component item, List<Component> target) {
        target.add(item);
        if (item instanceof Container group) for (Component child : group.getComponents()) collect(child, target);
    }

    private static JButton button(List<Component> controls, String title) {
        return controls.stream().filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(item -> title.equals(item.getText())).findFirst().orElseThrow();
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}

