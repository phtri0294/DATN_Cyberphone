package cyberphone.com.warehouse.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * CODE0049 REVIEW-ONLY: identify candidate SKU collisions that exact Java
 * String.equals in the existing cohort checker can miss with SQL Server
 * VARCHAR(80) + UNIQUE index under an *unknown* effective collation/code page.
 *
 * Normalized comparisons are deliberately only RISK INDICATORS: Java lower-
 * casing/NFKC/accent stripping does NOT implement SQL Server collation rules.
 * Never permits stock mutation, DDL, HTTP exposure or G3 release.
 */
public final class InventoryCatalogSkuCollationReviewPolicy {
    private InventoryCatalogSkuCollationReviewPolicy() { }

    public enum Concern {
        EXACT_DUPLICATE_DIFFERENT_VARIANTS,
        POSSIBLE_CASE_INSENSITIVE_COLLISION,
        POSSIBLE_ACCENT_INSENSITIVE_COLLISION,
        POSSIBLE_TRAILING_SPACE_COLLISION,
        POSSIBLE_UNICODE_COMPATIBILITY_COLLISION,
        REPEATED_VARIANT_SKU_DRIFT,
        NON_ASCII_VARCHAR_CODEPAGE_UNVERIFIED,
        SKU_EXCEEDS_DECLARED_VARCHAR80_LENGTH,
        SQL_SERVER_COLLATION_NOT_VERIFIED,
        SQL_SERVER_UNIQUE_INDEX_RUNTIME_NOT_VERIFIED,
        NO_SQL_ROW_LOCK_OR_SNAPSHOT_PROOF
    }
    public record SkuSample(long variantId, String sku) {
        public SkuSample {
            if (variantId <= 0 || sku == null || sku.isBlank())
                throw new IllegalArgumentException("valid variantId and nonblank SKU required");
        }
    }
    public record Review(List<Concern> concerns, int samples, boolean warehouseWriteAuthorized) {
        public Review {
            concerns = List.copyOf(Objects.requireNonNull(concerns, "concerns"));
            if (samples < 2 || samples > 512)
                throw new IllegalArgumentException("invalid sample count");
            if (warehouseWriteAuthorized)
                throw new IllegalArgumentException("SKU review never authorizes Warehouse writes");
        }
        public boolean has(Concern c) { return concerns.contains(Objects.requireNonNull(c)); }
    }
    private static String noAccents(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }
    private static String nfkcLower(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }
    private static boolean nonAscii(String s) { return s.codePoints().anyMatch(c -> c > 127); }
    private static String noTrailingAsciiSpace(String s) { return s.replaceAll(" +$", ""); }

    /** Fail-closed structural checks; all semantic comparisons are conservative review hints. */
    public static Review review(List<SkuSample> input) {
        Objects.requireNonNull(input, "samples");
        if (input.size() < 2 || input.size() > 512)
            throw new IllegalArgumentException("expected 2..512 samples");
        List<SkuSample> samples = List.copyOf(input);
        EnumSet<Concern> result = EnumSet.of(Concern.SQL_SERVER_COLLATION_NOT_VERIFIED,
                Concern.SQL_SERVER_UNIQUE_INDEX_RUNTIME_NOT_VERIFIED,
                Concern.NO_SQL_ROW_LOCK_OR_SNAPSHOT_PROOF);
        for (SkuSample a : samples) {
            if (nonAscii(a.sku())) result.add(Concern.NON_ASCII_VARCHAR_CODEPAGE_UNVERIFIED);
            if (a.sku().length() > 80) result.add(Concern.SKU_EXCEEDS_DECLARED_VARCHAR80_LENGTH);
        }
        for (int i = 0; i < samples.size(); ++i) {
            SkuSample a = samples.get(i);
            for (int j = i + 1; j < samples.size(); ++j) {
                SkuSample b = samples.get(j);
                if (a.variantId() == b.variantId()) {
                    if (!a.sku().equals(b.sku())) result.add(Concern.REPEATED_VARIANT_SKU_DRIFT);
                    continue;
                }
                if (a.sku().equals(b.sku())) {
                    result.add(Concern.EXACT_DUPLICATE_DIFFERENT_VARIANTS);
                    continue;
                }
                if (a.sku().equalsIgnoreCase(b.sku()))
                    result.add(Concern.POSSIBLE_CASE_INSENSITIVE_COLLISION);
                if (noAccents(a.sku()).equalsIgnoreCase(noAccents(b.sku())))
                    result.add(Concern.POSSIBLE_ACCENT_INSENSITIVE_COLLISION);
                if (noTrailingAsciiSpace(a.sku()).equals(noTrailingAsciiSpace(b.sku())))
                    result.add(Concern.POSSIBLE_TRAILING_SPACE_COLLISION);
                if (nfkcLower(a.sku()).equals(nfkcLower(b.sku())))
                    result.add(Concern.POSSIBLE_UNICODE_COMPATIBILITY_COLLISION);
            }
        }
        return new Review(new ArrayList<>(result), samples.size(), false);
    }
}
