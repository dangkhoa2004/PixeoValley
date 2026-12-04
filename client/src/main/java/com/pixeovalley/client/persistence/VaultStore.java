package com.pixeovalley.client.persistence;

import com.pixeovalley.core.sim.Vault;
import com.pixeovalley.core.sim.VaultCodec;
import java.util.HashMap;
import java.util.Map;

/**
 * Đọc và ghi {@link Vault} qua {@link SettingsStorage}. Mỗi trường được lưu dưới khóa "vault.&lt;tên&gt;".
 * Bản lưu cũ chỉ có tổng vàng ở khóa {@link #LEGACY_GOLD_KEY} sẽ được chuyển sang kho khi chưa có dữ liệu kho.
 */
public final class VaultStore {

    /** Khóa cũ lưu tổng vàng, từ trước khi có kho vĩnh viễn. */
    public static final String LEGACY_GOLD_KEY = "totalGold";

    private static final String PREFIX = "vault.";

    private final SettingsStorage storage;

    public VaultStore(SettingsStorage storage) {
        this.storage = storage;
    }

    /** Tải kho; chưa có dữ liệu thì trả về kho trống (vàng lấy từ bản lưu cũ nếu có). */
    public Vault load() {
        Map<String, String> data = new HashMap<>();
        for (String field : VaultCodec.KEYS) {
            String value = storage.get(PREFIX + field);
            if (value != null) {
                data.put(field, value);
            }
        }
        if (!data.containsKey(VaultCodec.GOLD)) {
            String legacy = storage.get(LEGACY_GOLD_KEY);
            if (legacy != null) {
                data.put(VaultCodec.GOLD, legacy);
            }
        }
        return VaultCodec.decode(data);
    }

    /** Ghi toàn bộ kho xuống đĩa. */
    public void save(Vault vault) {
        for (Map.Entry<String, String> entry : VaultCodec.encode(vault).entrySet()) {
            storage.put(PREFIX + entry.getKey(), entry.getValue());
        }
        storage.flush();
    }
}
