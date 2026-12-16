package ru.university.lindenread.common;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class EncodingDetector {

    public static Charset detectEncoding(InputStream inputStream) {
        try {
            byte[] buffer = new byte[4096];
            int read = inputStream.read(buffer, 0, buffer.length);
            if (read <= 0) {
                return StandardCharsets.UTF_8;
            }

            // Check BOM
            if (read >= 3 && buffer[0] == (byte) 0xEF && buffer[1] == (byte) 0xBB && buffer[2] == (byte) 0xBF) {
                return StandardCharsets.UTF_8;
            }
            if (read >= 2 && buffer[0] == (byte) 0xFE && buffer[1] == (byte) 0xFF) {
                return StandardCharsets.UTF_16BE;
            }
            if (read >= 2 && buffer[0] == (byte) 0xFF && buffer[1] == (byte) 0xFE) {
                return StandardCharsets.UTF_16LE;
            }

            // Simple heuristic for UTF-8 vs CP1251
            boolean isUtf8 = true;
            int i = 0;
            while (i < read) {
                byte b = buffer[i];
                if ((b & 0x80) != 0) {
                    if ((b & 0xE0) == 0xC0) {
                        if (i + 1 >= read || (buffer[i + 1] & 0xC0) != 0x80) { isUtf8 = false; break; }
                        i += 2;
                    } else if ((b & 0xF0) == 0xE0) {
                        if (i + 2 >= read || (buffer[i + 1] & 0xC0) != 0x80 || (buffer[i + 2] & 0xC0) != 0x80) { isUtf8 = false; break; }
                        i += 3;
                    } else {
                        isUtf8 = false;
                        break;
                    }
                } else {
                    i++;
                }
            }

            if (isUtf8) {
                return StandardCharsets.UTF_8;
            }

            // Fallback for Russian CP1251
            try {
                return Charset.forName("windows-1251");
            } catch (Exception e) {
                return StandardCharsets.UTF_8;
            }
        } catch (Exception e) {
            return StandardCharsets.UTF_8;
        }
    }
}
