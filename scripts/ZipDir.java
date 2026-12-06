import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * Zips a folder with forward-slash entry names, which Patchbay's installer requires.
 * Windows PowerShell 5.1's Compress-Archive writes "folder\file" instead, and Patchbay rejects
 * such a zip with: it has an unsafe path (quick-insert-slots\mod.json).
 *
 * Usage: java ZipDir <sourceFolder> <out.zip>
 */
public final class ZipDir {
    public static void main(String[] args) throws Exception {
        Path src = Paths.get(args[0]).toAbsolutePath().normalize();
        Path zip = Paths.get(args[1]).toAbsolutePath();
        Files.deleteIfExists(zip);
        List<Path> files = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.walk(src)) {
            s.filter(Files::isRegularFile).forEach(files::add);
        }
        files.sort(Comparator.comparing(Path::toString));
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.setLevel(Deflater.BEST_COMPRESSION);
            for (Path p : files) {
                String name = src.relativize(p).toString().replace(File.separatorChar, '/');
                ZipEntry e = new ZipEntry(name);
                e.setTime(Files.getLastModifiedTime(p).toMillis());
                out.putNextEntry(e);
                Files.copy(p, out);
                out.closeEntry();
            }
        }
        System.out.println("ZIP_OK " + zip + " " + Files.size(zip) + " bytes");
    }
}
