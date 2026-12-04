package com.pixeovalley.client.persistence;

import static org.junit.jupiter.api.Assertions.*;

import com.pixeovalley.core.sim.EquipSlot;
import com.pixeovalley.core.sim.OwnedItem;
import com.pixeovalley.core.sim.Rarity;
import com.pixeovalley.core.sim.Vault;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Kho phải giữ túi đồ và trang bị đang mặc qua một lần lưu rồi tải lại. */
class VaultStoreTest {

    private static final class MemoryStorage implements SettingsStorage {
        final Map<String, String> values = new HashMap<>();

        @Override
        public String get(String key) {
            return values.get(key);
        }

        @Override
        public void put(String key, String value) {
            values.put(key, value);
        }

        @Override
        public void flush() {
        }
    }

    @Test
    void bagAndLoadoutSurviveSaveAndLoad() {
        MemoryStorage storage = new MemoryStorage();
        VaultStore store = new VaultStore(storage);
        Vault vault = new Vault();
        vault.addToBag(OwnedItem.of("sword", Rarity.EPIC));
        vault.addToBag(OwnedItem.of("axe", Rarity.RARE));
        vault.equipFromBag(0, EquipSlot.WEAPON);
        store.save(vault);

        Vault loaded = new VaultStore(storage).load();
        assertEquals(vault.bag(), loaded.bag());
        assertEquals(vault.loadout(), loaded.loadout());
    }
}
