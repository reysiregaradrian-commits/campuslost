package org.delcom.ifs25018springbootcampuslost.domain.entity;

/** Kategori barang pada laporan. Dipakai untuk tampilan dan memperkuat pencocokan. */
public enum ReportCategory {
    WALLET_CARD("Dompet & kartu"),
    ELECTRONICS("Elektronik"),
    KEYS("Kunci"),
    BAG("Tas"),
    CLOTHING("Pakaian & aksesori"),
    BOOKS("Buku & alat tulis"),
    BOTTLE("Botol & wadah"),
    OTHER("Lainnya");

    private final String label;

    ReportCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Aman terhadap nilai kosong atau tidak dikenal: kembali ke {@link #OTHER}. */
    public static ReportCategory fromName(String name) {
        if (name == null || name.isBlank()) {
            return OTHER;
        }
        try {
            return valueOf(name.trim());
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
