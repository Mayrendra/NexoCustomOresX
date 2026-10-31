# NexoCustomOresX v1.2.0
**Author: By Rendra**

Plugin bridge Minecraft modern berperforma tinggi yang mengintegrasikan **Nexo**, **MMOItems**, **WorldGuard 7.x**, dan **Geyser Bedrock crossplay** dengan **In-Game Design System Builder (Native Minecraft Book & MiniMessage, Bukan HTML)**, **Sistem Anti-Dupe & Anti-Virus Terkini**, **Rotasi 3 Dunia Custom 24 Jam (Maksimal World Border 5000x5000)**, **Master Konfigurasi `ores.yml`**, dan **Anti-Rollback Database Vault**.

---

## 📁 Struktur Direktori Bersih (Workspace)

```
NexoCustomOresX/
├── NexoCustomOresX-1.2.jar               # Plugin Versi 1.2 Siap Pakai (di Folder Utama)
├── pom.xml                               # Maven Project File (Target NexoCustomOresX-1.2.jar)
├── landing_page.html                     # Visual Showcase & Web Simulator
├── README.md                             # Dokumentasi Teknis Lengkap & Panduan
├── Nexo/                                 # Folder Konfigurasi & Model Nexo (Khusus Custom Ores)
│   ├── items/
│   │   ├── ores.yml                      # 5 Custom Ores (Stone & Deepslate)
│   │   └── minerals.yml                  # Raw Ores, Ingots, Crystals, Shards, Scraps
│   ├── recipes/
│   │   └── smelting.yml                  # Blast Furnace & Smithing Table
│   └── pack/textures/                    # Tekstur pixel-art 16x16 PNG resmi
├── src/                                  # Source Code Lengkap Java 21-26
│   └── main/java/com/rendra/nexocustomoresx/
│       ├── NexoCustomOresX.java          # Lifecycle Utama, Startup Banner & Task Sync
│       ├── commands/                     # NexoCustomCommand (/nexocustom), CustomOresCommand (/customores), PolyglotCommand (/polyglot)
│       ├── database/                     # DatabaseManager (MySQL & SQLite)
│       ├── hooks/                        # WorldGuardHook, NexoHook, MMOItemsHook, GeyserHook
│       ├── listeners/                    # OreMiningListener, PlayerSecurityListener, SecurityProtectionListener
│       ├── managers/                     # OreConfigManager, DesignSystemManager, CustomOrePopulator, AntiDupeManager, SecurityScanner, WorldRotationManager, RollbackPreventionManager, TranslationManager
│       ├── models/                       # UserData
│       └── ui/                           # WebPortalUIManager (Web Portal In-Game)
├── target/
│   └── NexoCustomOresX-1.2.jar           # Output Binary JAR Hasil Kompilasi
├── worlds/                               # Template 5 Dunia Custom (Format ZIP)
│   ├── world_aurium_highlands.zip
│   ├── world_sunstone_barrens.zip
│   ├── world_moonstone_caverns.zip
│   ├── world_frostite_glacier.zip
│   └── world_voidite_abyss.zip
└── server/                               # Server Bundle Paper 1.21.x
    ├── start.bat                         # Startup Script Windows
    ├── server.properties
    └── plugins/
        ├── NexoCustomOresX-1.1.jar       # Versi 1.1 Tetap Tersimpan
        ├── NexoCustomOresX-1.2.jar       # Versi 1.2 Aktif
        ├── NexoCustomOresX/              # Config, ores.yml, design_tokens.yml, MySQL, Security, Locales (14 Bahasa)
        ├── Geyser-Spigot/                # Pemetaan Custom Ore Bedrock
        └── WorldGuard/
```

---

## 🎨 In-Game Design System Builder (100% In-Game, Bukan HTML)

Plugin menyediakan sistem tema antarmuka visual dinamis langsung di dalam game Minecraft menggunakan **Adventure Component API**, **Unicode Frame Glyphs**, dan **MiniMessage Tokens**:

1. **Player Theme Customization (`/customores theme`):**
   - Membuka buku panduan interaktif virtual (Book UI) di tangan pemain.
   - Pemain dapat memilih tema visual untuk portal, pesan obrolan, dan notifikasi:
     - 👑 **Royal Aurium Gold** (`ROYAL_GOLD`): Palet emas kerajaan `#FFE040` / `#DF9B00`.
     - ☀️ **Solar Flame** (`SOLAR_FLAME`): Palet surya membara `#FF7A00` / `#FF1E00`.
     - 🌙 **Lunar Cyan** (`LUNAR_CYAN`): Palet kristal bulan `#00E5FF` / `#0088FF`.
     - ❄️ **Glacial Cryo** (`CRYO_FROST`): Palet es glasial `#A0E8FF` / `#5EC4FF`.
     - 🌌 **Abyssal Void** (`ABYSSAL_VOID`): Palet misteri kosmik `#B388FF` / `#7B2CBF`.
     - ⚡ **Cyberpunk Neon** (`CYBERPUNK_NEON`): Palet neon futuristik `#FF007F` / `#00F0FF`.
2. **Operator Global Management (`/nexocustom theme`):**
   - `/nexocustom theme list` — Melihat seluruh design tokens yang terdaftar.
   - `/nexocustom theme setserver <theme_id>` — Menetapkan tema bawaan server untuk seluruh pemain baru.
   - Konfigurasi disimpan dan dapat diedit di `design_tokens.yml`.

---

## ⚙️ Master Konfigurasi `ores.yml`

Seluruh properti ore dikelola terpusat di `ores.yml`:
- **Worldgen:** `min_y`, `max_y`, `vein_size`, `veins_per_chunk`, filter `biomes`.
- **Mining Mechanics:** `hardness`, `required_tool_tier` (WOOD, STONE, IRON, DIAMOND, NETHERITE), `xp_min`, `xp_max`, `sound_effect`, `particle_effect`.
- **MMOItems Linkage:** `weapon_type`, `weapon_id`, `weapon_tier`, `gem_type`, `gem_category`, `material_drop`.

---

## ⛏ Spesifikasi Custom Ores & MMOItems

| Custom Ore | Sebaran Ketinggian Y & Biome | Hasil Senjata MMOItems | Tipe Gem MMOItems | Tool Minimal |
|---|---|---|---|---|
| **Aurium** | Di mana saja, permukaan s/d Y 0 | Senjata Tier 2 (`SWORD: AURIUM_BLADE`) | Semua gem *Rough* | Iron Pickaxe+ |
| **Sunstone** | Gurun, Badlands, Nether | Senjata Tier 3 (`SWORD: SUNSTONE_SCIMITAR`) | Gem Serang (*Attack Gems*) | Iron Pickaxe+ |
| **Moonstone** | Gua dalam, lebih banyak malam hari | Armor Pertahanan (`ARMOR: MOONSTONE_CHESTPLATE`) | Gem Pertahanan (*Defense Gems*) | Diamond Pickaxe+ |
| **Frostite** | Tundra, Gunung Es | Gem Kontrol (`GEM_STONE: GLACIAL_SLOW`) | Gem Kontrol (Slow / Freeze CC) | Iron Pickaxe+ |
| **Voidite** | Paling dalam (di bawah Y -40), sangat langka | Senjata Tier 4 (`SWORD: VOID_REAPER`) | Gem Kosmik *Radiant* | **Netherite Pickaxe ONLY** |

---

## 🛡 Keamanan Server & Anti-Exploit

1. **Auto Ore World Populator (`CustomOrePopulator`):**
   - Menginjeksi ore custom secara otomatis ke dalam chunk saat 5 custom world di-load, tanpa perlu spawn manual.
2. **Piston Duplication Shield:**
   - Membatalkan event `BlockPistonExtendEvent` dan `BlockPistonRetractEvent` jika mendorong custom ore.
3. **Player-Placed Ore Tracker:**
   - Mencatat koordinat ore yang diletakkan oleh pemain untuk mencegah eksploitasi penambangan berulang (*infinite re-mine dupe*).
4. **World Border Guard:**
   - Membatasi batas gerak di X/Z ±2495 (area 5000x5000) dan mengembalikan pemain yang mencoba melakukan boundary clipping.
5. **Anti-Dupe Packet Throttling:**
   - Memvalidasi interval paket pemecahan blok dan kesesuaian tool.
6. **Anti-Virus & Audit Keamanan (`/nexocustom antivirus`):**
   - Memindai celah keamanan, force-OP backdoor signature, dan status integritas server.
7. **Anti-Rollback Database Vault:**
   - Menyimpan hash inventori asinkron ke database MySQL/SQLite setiap kali memegang atau menambang custom ore.
   - Pemulihan instan melalui `/nexocustom rollback <player>`.

---

## 🎮 Daftar Perintah NexoCustomOresX v1.2

### Perintah Operator / Administrator (`/nexocustom`):
*Dukungan penuh Tab Completion untuk semua argumen.*
- `/nexocustom inspect <player>` — Mengaudit riwayat vault snapshot, skor dupe, dan status karantina.
- `/nexocustom rollback <player>` — Memulihkan inventori pemain dari vault database.
- `/nexocustom scan [radius]` — Memindai chunk sekitar untuk mendeteksi ore custom dan anomali.
- `/nexocustom freeze <player>` & `/nexocustom unfreeze <player>` — Mengunci / membebaskan pemain tersangka eksploit.
- `/nexocustom quarantine <player>` — Mengisolasi pemain tersangka ke ruang observasi aman.
- `/nexocustom antivirus` — Menjalankan audit keamanan & integritas server lengkap.
- `/nexocustom cycle` — Memaksa rotasi 3 dunia custom 24 jam secara instan.
- `/nexocustom border <world> <size>` — Mengatur batas border dunia (maksimal 5000x5000).
- `/nexocustom ores <reload|list|info <ore>>` — Mengelola konfigurasi `ores.yml`.
- `/nexocustom theme <list|setserver <theme>|builder>` — Mengelola In-Game Design System tokens.
- `/nexocustom give <player> <item> [qty]` — Memberikan custom ore atau mineral Nexo.
- `/nexocustom reload` — Memuat ulang seluruh konfigurasi, ores.yml, design tokens, dan 14 bahasa.

### Perintah Pemain (`/customores`):
*Alias: `/oremenu`, `/oreportal`, `/ores`*
- `/customores` — Membuka In-Game Web Portal Dashboard interaktif.
- `/customores wiki` — Membuka Ensiklopedia Custom Ores & MMOItems.
- `/customores worlds` — Membuka portal akses 3 custom world yang sedang aktif dalam rotasi 24 jam.
- `/customores tp <world>` — Teleport langsung ke custom world yang aktif.
- `/customores stats` — Membuka analitik statistik penambangan dan status anti-rollback vault.
- `/customores theme` — Membuka In-Game Design System Studio untuk memilih tema tampilan.
- `/customores help` — Menampilkan panduan bantuan perintah pemain.
- `/polyglot [code]` — Pengubah bahasa (14 bahasa dunia dengan bendera interaktif).

---

## 🔑 Hak Akses / Permissions

### Permissions Pemain:
- `nexocustomores.player.*` — Memberikan seluruh hak akses fitur pemain (bawaan: true).
- `nexocustomores.player.use` — Mengizinkan akses perintah `/customores`.
- `nexocustomores.player.menu` — Mengizinkan pembukaan menu web portal.
- `nexocustomores.player.teleport` — Mengizinkan teleportasi ke custom world yang aktif.
- `nexocustomores.player.stats` — Mengizinkan akses analitik penambangan pribadi.
- `nexocustomores.player.theme` — Mengizinkan pemilihan tema UI via In-Game Design System Builder.
- `nexocustomores.player.polyglot` — Mengizinkan penggantian bahasa via `/polyglot`.

### Permissions Administrator:
- `nexocustomores.admin` — Memberikan akses penuh ke `/nexocustom` (bawaan: OP).
- `nexocustomores.bypass.worldguard` — Mengizinkan bypass proteksi region WorldGuard untuk custom ore (bawaan: OP).
