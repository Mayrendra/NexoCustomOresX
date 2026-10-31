# NexoCustomOresX v1.4.0
**Author: By Rendra**

Plugin bridge Minecraft modern berperforma tinggi yang mengintegrasikan **Nexo**, **MMOItems**, **WorldGuard 7.x**, dan **Geyser Bedrock crossplay** dengan **In-Game Custom RPG Profile & Dashboard GUI (Matching 100% dengan Layout Referensi In-Game, Tanpa Book UI)**, **Tabel Spesifikasi Custom Ores Resmi**, **Rotasi 3 Dunia Custom 24 Jam (World Border 5000x5000)**, **Master Konfigurasi `ores.yml`**, **Sistem Anti-Dupe & Cybersecurity Shield**, dan **Anti-Rollback Database Vault**.

---

## 📁 Struktur Direktori Proyek (File Explorer)

```
NexoCustomOresX/
├── NexoCustomOresX-1.3.jar               # Plugin Versi 1.3 Terkini (Siap Digunakan)
├── NexoCustomOresX-1.2.jar               # Plugin Versi 1.2 (Tetap Tersimpan Aman)
├── pom.xml                               # Maven Build Descriptor (Target Java 21-26)
├── plugin-src/                           # Source Code & POM untuk Kemudahan Navigasi Explorer
│   ├── src/
│   └── pom.xml
├── landing_page.html                     # Visual Showcase & Web Simulator
├── README.md                             # Dokumentasi Teknis Lengkap & Panduan
├── Nexo/                                 # Asset Resource Pack & Konfigurasi Nexo
│   ├── items/
│   │   ├── ores.yml                      # 5 Custom Ores (NOTEBLOCK Mechanics & Worldgen)
│   │   └── minerals.yml                  # Raw Ores, Ingots, Gemstones, Crystals, Scraps
│   ├── recipes/
│   │   └── smelting.yml                  # Blast Furnace & Smelting Recipes
│   └── pack/assets/
│       ├── nexo/
│       ├── NexoCustomOresX/              # Asset Models & Textures (Java & Bedrock)
│       └── nexocustomoresx/              # RFC Lowercase Compliant Namespace
├── src/                                  # Source Code Utama Plugin
│   └── main/java/com/rendra/nexocustomoresx/
│       ├── NexoCustomOresX.java          # Lifecycle Utama, Startup Banner & Synchronous Shutdown
│       ├── commands/
│       │   ├── CustomOresCommand.java    # /customores (Player RPG GUI Dashboard)
│       │   ├── NexoCustomCommand.java    # /nexocustom (Operator Center Panel)
│       │   └── PolyglotCommand.java      # /polyglot (14 Languages Voice Hub)
│       ├── database/                     # DatabaseManager (MySQL & SQLite)
│       ├── hooks/                        # WorldGuardHook, NexoHook, MMOItemsHook, GeyserHook
│       ├── listeners/
│       │   ├── CustomGUIListener.java    # Inventory Click & Drag Controller
│       │   ├── OreMiningListener.java    # Drop Handler & MMOItems Connector
│       │   ├── PlayerSecurityListener.java # Join Session & Vault Rollback Protection
│       │   └── SecurityProtectionListener.java # Anti-Piston, Anti-Dupe, Anti-Exploit
│       ├── managers/
│       │   ├── OreConfigManager.java     # ores.yml Loader & Validator
│       │   ├── DesignSystemManager.java  # 6 In-Game UI Color Themes
│       │   ├── CustomOrePopulator.java   # Auto Ore Injector for Custom Worlds
│       │   ├── AntiDupeManager.java      # Rate Limiting & Inventory Checksum Hashing
│       │   ├── SecurityScanner.java      # Antivirus, JVM Scan & Thread Audit
│       │   ├── WorldRotationManager.java # 24h 3/5 Worlds Rotation Timer
│       │   ├── RollbackPreventionManager.java # Synchronous Database Snapshots
│       │   └── TranslationManager.java   # 14 Global Languages Auto-Translator
│       ├── models/                       # UserData (Ores Mined, Inventory Checksum, Joined)
│       └── ui/
│           └── CustomUIManager.java      # 100% In-Game GUI Dashboard & Sub-Menus
├── target/
│   └── NexoCustomOresX-1.3.jar           # Binary Output Hasil Maven Package
├── worlds/                               # 5 Dunia Custom Asli (MCA Anvil Chunks + Zipped)
│   ├── world_aurium_highlands.zip
│   ├── world_sunstone_barrens.zip
│   ├── world_moonstone_caverns.zip
│   ├── world_frostite_glacier.zip
│   └── world_voidite_abyss.zip
└── server/                               # Server Paper 1.21.x / 26.3 Siap Jalan
    ├── start.bat
    ├── server.properties
    ├── world_aurium_highlands/
    ├── world_sunstone_barrens/
    ├── world_moonstone_caverns/
    ├── world_frostite_glacier/
    ├── world_voidite_abyss/
    └── plugins/
        ├── NexoCustomOresX-1.1.jar       # Versi 1.1 Tetap Tersimpan
        ├── NexoCustomOresX-1.2.jar       # Versi 1.2 Tetap Tersimpan
        ├── NexoCustomOresX-1.3.jar       # Versi 1.3 Aktif
        ├── NexoCustomOresX/              # Configs, ores.yml, design_tokens.yml, Locales
        ├── Geyser-Spigot/                # Bedrock Custom Mappings
        └── WorldGuard/
```

---

## ⛏ Tabel Spesifikasi Custom Ores Resmi (Sesuai Referensi)

| Ore | Ada di mana | Dipakai untuk | Required Tool | MMOItems Link | Drops / Bahan |
|---|---|---|---|---|---|
| **Aurium** | Di mana saja, permukaan sampai Y 0 | Senjata tier 2, semua gem Rough | `IRON Pickaxe+` | `SWORD: AURIUM_BLADE` | `raw_aurium`, `aurium_ingot` |
| **Sunstone** | Gurun, badlands | Senjata tier 3, gem serang | `IRON Pickaxe+` | `SWORD: SUNSTONE_SCIMITAR` | `sunstone_gem` |
| **Moonstone** | Gua dalam, lebih banyak di malam hari | Gem pertahanan dan armor | `DIAMOND Pickaxe+` | `ARMOR: MOONSTONE_CHESTPLATE` | `moonstone_shard` |
| **Frostite** | Tundra, gunung es | Gem kontrol (slow, dll.) | `IRON Pickaxe+` | `GEM_STONE: GLACIAL_SLOW` | `frostite_crystal` |
| **Voidite** | Paling dalam (di bawah Y -40), langka | Senjata tier 4, gem Radiant | **NETHERITE Pickaxe ONLY** | `SWORD: VOID_REAPER` | `voidite_scrap`, `voidite_ingot` |

---

## 🎮 Tampilan In-Game RPG Profile GUI (`Your Profile [!]`)

Antarmuka in-game kini mereplikasi struktur visual dari referensi kartu profil:

1. **Header Profile Card (Slot 4 - Player Head):**
   - Nama Pemain & Badge Platform (`☕ Java` atau `📱 Bedrock via Geyser`).
   - `Title: None / Novice Miner / Grand Geologist`
   - `Rank: default / ADMIN`
   - `Team: -`
   - `Status: Online ●`
   - `📅 Since: Tanggal Pertama Bergabung`
   - `🔥 Streak: 1 day streak`
   - `⏱ Played: Jam & Menit Waktu Bermain`
   - `✔ Ping: Indikator Latensi Jaringan (ms)`
2. **Section ◈ GEAR ◈ (Slot 10 - Diamond Chestplate):**
   - 🗡 `Main hand – [Item / Empty]`
   - 🛡 `Off hand – [Item / Empty]`
   - 🪖 `Helmet – [Item / Empty]`
   - 🦺 `Chestplate – [Item / Empty]`
   - 👖 `Leggings – [Item / Empty]`
   - 👢 `Boots – [Item / Empty]`
3. **Section ◈ RECORDS ◈ (Slot 12 - Netherite Pickaxe):**
   - `🏆 Duel Wins: 0` | `❌ Duel Losses: 0` | `🗡 Win Rate: 0%`
   - `🚪 Dungeons: 0` | `👑 Bosses Slain: 0` | `🔶 Nether Trips: 0`
   - `💀 Mobs Slain: 1` | `⛏ Blocks Mined: X` | `❤ Deaths: 1`
   - `💎 Custom Ores Mined: [Total]`
   - `🛡 Anti-Rollback Vault: ACTIVE ✔`
4. **Section ◈ SKIN COLLECTION 0/0 ◈ (Slot 14 - Golden Sword):**
   - Progress bar persen koleksi senjata: Sword, Axe, Pickaxe, Bow, Crossbow `[■■■■■■■■■■] 0/0`.
5. **Section ◈ ACHIEVEMENTS 1/21 ◈ (Slot 16 - Nether Star):**
   - Indikator progres capaian server `[■■□□□□□□□□□□□□□□□□□□] 1/21`.
6. **Tombol Interaktif Navigasi:**
   - **Slot 20:** `◈ CUSTOM ORES ENCYCLOPEDIA ◈` — Menampilkan ensiklopedia 5 ore dengan tabel sebaran dan MMOItems.
   - **Slot 22:** `◈ 24H WORLDS GATEWAY ◈` — Portal teleportasi ke 3 dunia custom aktif dengan countdown rotasi 24 jam.
   - **Slot 24:** `◈ IN-GAME DESIGN STUDIO ◈` — Pemilih tema visual warna in-game (Royal Gold, Solar Flame, Lunar Cyan, Cryo Frost, Abyssal Void, Cyberpunk Neon).
   - **Slot 29:** `◈ POLYGLOT VOICE HUB ◈` — Pemilih bahasa instan (14 bahasa dunia).
   - **Slot 31:** `◈ SECURITY & VAULT INTEGRITY ◈` — Status proteksi SHA-256 database vault.
   - **Slot 33:** `◈ OPERATOR CENTER ◈` — Tombol khusus Operator/OP untuk membuka `/nexocustom`.
   - **Slot 49:** `[ Close ]` — Tombol penutup menu.

---

## 🛠 Perbaikan Bug & Peningkatan v1.3

1. **Fix Crash Saat Server Shutdown (`IllegalPluginAccessException`):**
   - Pada Paper 26.x, pemanggilan scheduler asynchronous saat `onDisable()` ditolak oleh JVM.
   - `RollbackPreventionManager` kini menggunakan `saveSnapshotSync()` langsung pada thread utama saat server dimatikan, memastikan seluruh data inventori pemain tersimpan tanpa error.
2. **Fix Nexo CustomBlock Mechanics:**
   - Tipe blok custom diubah menjadi `NOTEBLOCK` (tanpa underscore) sesuai spesifikasi resmi Nexo item mechanic.
3. **Fix Lowercase Texture Path Validation:**
   - Path tekstur dan model dinormalkan menjadi huruf kecil (`nexocustomoresx:block/ores/...` dan `nexocustomoresx:item/minerals/...`) untuk mematuhi aturan resource pack Minecraft Java.
4. **Bebas Book UI & Tidak Otomatis Terbuka Saat Join:**
   - Pemain tidak lagi dipaksa membuka menu buku saat baru masuk ke server. Menu hanya muncul jika pemain mengeksekusi `/customores`.

---

## ⌨️ Daftar Perintah

### Untuk Pemain:
- `/customores` — Membuka RPG Profile & Dashboard GUI (`Your Profile [!]`).
- `/customores wiki` — Membuka Ensiklopedia Custom Ores.
- `/customores worlds` — Membuka Gateway 24 Jam 5 Dunia Custom.
- `/customores theme` — Mengganti tema palet warna antarmuka pemain.
- `/customores tp <nama_world>` — Teleportasi langsung ke dunia aktif yang sedang terbuka.
- `/polyglot` — Mengganti bahasa terjemahan (14 bahasa).

### Untuk Operator (`nexocustomores.admin`):
- `/nexocustom` atau `/nexocustom menu` — Membuka GUI Operator Center.
- `/nexocustom antivirus` — Menjalankan audit integritas memori JVM dan deteksi thread backdoor.
- `/nexocustom scan <radius>` — Memindai duplikasi ore dalam chunk radius.
- `/nexocustom cycle` — Memaksa rotasi 24 jam 3 dunia custom secara instan.
- `/nexocustom ores reload` — Memuat ulang file master `ores.yml`.
- `/nexocustom rollback <player>` — Memulihkan snapshot inventori pemain dari database vault.
- `/nexocustom reload` — Memuat ulang seluruh file konfigurasi.

---

## 🚀 Cara Menjalankan Server

1. Buka folder `server/`.
2. Jalankan `start.bat`.
3. Server akan memuat:
   - Banner resmi startup: `NexusCustomOresX v1.3.0 - Author By Rendra`.
   - 5 Dunia custom bertema ore (`world_aurium_highlands`, `world_sunstone_barrens`, `world_moonstone_caverns`, `world_frostite_glacier`, `world_voidite_abyss`) dengan batas border 5000x5000.
   - Custom ores otomatis diinjeksi ke worldgen saat chunk baru dibentuk.
   - Resource pack Nexo untuk Java dan Bedrock Geyser otomatis terpasang.

## v1.4 notes

- Fixes the MiniMessage formatting exception in the `/customores stats` dashboard path.
- Loads ore definitions from the supplied top-level Nexo `ores.yml` structure and uses their configured height and vein values during new chunk generation.
- Places registered Nexo blocks through the Nexo block API when available.
- The source archive includes the five pre-generated themed world archives and Nexo resource-pack assets.
- Build: `mvn -DskipTests package` (Java 21+).