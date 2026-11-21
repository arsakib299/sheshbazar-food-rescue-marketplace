package com.sheshbazar.tools;

import com.sheshbazar.config.AppConfig;
import com.sheshbazar.config.AppContext;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.service.CatalogService.ImportResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Assigns the freely licensed demo photos in {@code db/product-images/} to existing products.
 * <p>
 * Safe to run more than once and against a database with real data: a photo is only added when the product with
 * that id still has the expected name and has no photo yet. A seller's own upload is never replaced and nothing
 * else about a product (price, stock, batches, listings) is touched. Uses the normal DB settings (DB_URL, DB_USER,
 * DB_PASSWORD or db.properties).
 * <pre>
 * java -cp "target/classes;target/sheshbazar/WEB-INF/lib/*" com.sheshbazar.tools.ImportProductImages db/product-images [--dry-run]
 * </pre>
 * manifest.tsv columns: product_id, product name, file, source page, author, licence, licence URL.
 */
public final class ImportProductImages {

    private ImportProductImages() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.err.println("Usage: ImportProductImages <image folder> [--dry-run]");
            System.exit(2);
        }
        Path dir = Path.of(args[0]);
        boolean dryRun = args.length > 1 && "--dry-run".equals(args[1]);
        List<String> lines = Files.readAllLines(dir.resolve("manifest.tsv"), StandardCharsets.UTF_8);
        Map<ImportResult, Integer> counts = new EnumMap<>(ImportResult.class);
        int failed = 0;
        try (AppContext app = new AppContext(new AppConfig())) {
            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\t", -1);
                if (f.length < 7) {
                    System.out.println("SKIP malformed line: " + line);
                    failed++;
                    continue;
                }
                long id = Long.parseLong(f[0].trim());
                try {
                    byte[] data = Files.readAllBytes(dir.resolve(f[2].trim()));
                    if (dryRun) {
                        System.out.printf("CHECK %d %s <- %s%n", id, f[1], f[2]);
                        continue;
                    }
                    ImportResult r = app.catalogService().importImage(id, f[1], data, blank(f[3]), blank(f[4]),
                            blank(f[5]), blank(f[6]));
                    counts.merge(r, 1, Integer::sum);
                    System.out.printf("%-17s %3d %s%n", r, id, f[1]);
                } catch (BusinessException e) {
                    System.out.printf("REJECTED %d %s (%s)%n", id, f[2], e.getMessageKey());
                    failed++;
                }
            }
        }
        System.out.println("Summary: " + counts + (failed > 0 ? ", failed " + failed : ""));
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
