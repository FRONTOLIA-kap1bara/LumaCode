import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Minimal dependency-free regression test for Japanese source-file encodings. */
public final class EncodingSmokeTest {
    public static void main(String[] args) throws Exception {
        Class<?> window = Class.forName("io.lumacode.LumaCode$MainWindow");
        Method read = window.getDeclaredMethod("readText", Path.class);
        read.setAccessible(true);
        Method write = window.getDeclaredMethod("writeText", Path.class, String.class, Charset.class, boolean.class);
        write.setAccessible(true);
        Class<?> decodedType = Class.forName("io.lumacode.LumaCode$MainWindow$DecodedText");
        Method text = decodedType.getDeclaredMethod("text");
        Method charset = decodedType.getDeclaredMethod("charset");
        text.setAccessible(true);
        charset.setAccessible(true);

        Path dir = Files.createTempDirectory("lumacode-encoding-");
        String expected = "// 日本語のコメント\nclass 軽量エディタ {}\n";
        check(read, write, text, charset, dir.resolve("utf8.java"), expected, StandardCharsets.UTF_8, false);
        check(read, write, text, charset, dir.resolve("sjis.java"), expected, Charset.forName("windows-31j"), false);
        check(read, write, text, charset, dir.resolve("euc.java"), expected, Charset.forName("EUC-JP"), false);
        check(read, write, text, charset, dir.resolve("utf16.java"), expected, StandardCharsets.UTF_16LE, true);
        System.out.println("Encoding smoke test passed: UTF-8 / Shift_JIS / EUC-JP / UTF-16LE");
    }

    private static void check(Method read, Method write, Method text, Method charsetAccessor, Path file,
                              String expected, Charset charset, boolean bom) throws Exception {
        byte[] body = expected.getBytes(charset);
        if (bom) {
            byte[] prefixed = new byte[body.length + 2];
            prefixed[0] = (byte)0xFF;
            prefixed[1] = (byte)0xFE;
            System.arraycopy(body, 0, prefixed, 2, body.length);
            body = prefixed;
        }
        Files.write(file, body);
        Object decoded = read.invoke(null, file);
        String actual = (String)text.invoke(decoded);
        Charset detected = (Charset)charsetAccessor.invoke(decoded);
        if (!expected.equals(actual)) throw new AssertionError("Decoded text differs for " + charset);
        if (!detected.equals(charset)) throw new AssertionError("Detected " + detected + " instead of " + charset);
        String edited = expected + "// 保存テスト\n";
        write.invoke(null, file, edited, detected, bom);
        Object reopened = read.invoke(null, file);
        if (!edited.equals(text.invoke(reopened))) throw new AssertionError("Round-trip save differs for " + charset);
        if (!detected.equals(charsetAccessor.invoke(reopened))) throw new AssertionError("Encoding changed after save for " + charset);
    }
}
