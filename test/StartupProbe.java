
import io.lumacode.LumaCode;
import java.awt.Window;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.Container;
import java.awt.Component;

/** Marker for external process-to-editor measurements using the real application entry point. */
public final class StartupProbe {
    public static void main(String[] args) throws Exception {
        LumaCode.main(new String[0]);
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JFrame frame && frame.isShowing() && hasDocument(frame)) {
                    String marker = System.getenv("LUMACODE_STARTUP_MARKER");
                    if (marker != null) {
                        try { java.nio.file.Files.createFile(java.nio.file.Path.of(marker)); }
                        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
                        System.exit(0); // Measurement copy: do not wait for AWT shutdown.
                    } else {
                        System.out.println("LUMACODE_EDITOR_READY");
                    }
                    frame.dispose();
                    return;
                }
            }
            throw new AssertionError("No editable tab after startup");
        });
    }

    private static boolean hasDocument(Container parent) {
        for (Component item : parent.getComponents()) {
            if (item instanceof JTabbedPane tabs && tabs.getSelectedComponent() != null) return true;
            if (item instanceof Container nested && hasDocument(nested)) return true;
        }
        return false;
    }
}

