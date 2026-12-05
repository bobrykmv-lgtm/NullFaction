package gg.chaossmp.chaosnull;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Fluid;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Openable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Центральний мозок ШІ-бійців фракції NULL для Minecraft 1.21.11 (Paper / LeafMC / Java 21).
 *
 * Відповідає за:
 * - цифрову абетку, словники, кодування та декодування повідомлень лідера і міжботових пакетів;
 * - повний аналіз повідомлень з чату, розпізнавання мовленнєвих актів та контекст діалогу;
 * - індивідуальні папки та файли кожної особистості (config.yml, profile.yml, brainbote.yml)
 *   у plugins/ChaosNull/Brains/<Професія>/<Ім'яБота>/ з безпечним збереженням;
 * - наземну навігацію, обхід перешкод/дверей/сходів/прірв/небезпек, анти-застрягання та формації;
 * - професійну поведінку (PVPnull, Buildernull, Raidernull, Gatherernull), роботу з блоками/предметами,
 *   пріоритети і життєвий цикл завдань (WAITING, ACTIVE, PAUSED, COMPLETED, FAILED, CANCELLED);
 * - обмін ресурсами та бартер між ботами з виводом зрозумілих повідомлень російською мовою.
 */
public final class NullBotBrain {

    private static final String KNOWLEDGE_RESOURCE = "brain-knowledge.yml";
    private static final String TEMPLATES_RESOURCE = "brain-templates.yml";
    private static final String BRAINS_DIR_NAME = "Brains";

    private static final String FILE_CONFIG = "config.yml";
    private static final String FILE_PROFILE = "profile.yml";
    private static final String FILE_BRAINBOTE = "brainbote.yml";

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b(\\d{1,3})\\b");
    private static final Pattern COORD_PATTERN = Pattern.compile("(-?\\d{1,6})[\\s,;:/]+(-?\\d{1,4})[\\s,;:/]+(-?\\d{1,6})");
    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

    private final JavaPlugin plugin;
    private final Object fileIoLock = new Object();

    private final DigitalAlphabet alphabet = new DigitalAlphabet();
    private final DigitalDictionary dictionary = new DigitalDictionary();
    private final DigitalCodec codec = new DigitalCodec(alphabet, dictionary);
    private final ChatContextEngine chatEngine = new ChatContextEngine(dictionary, codec);
    private final GroundNavigationEngine navigationEngine = new GroundNavigationEngine();
    private final TaskScheduler taskScheduler = new TaskScheduler();
    private final ProfessionBehaviorEngine professionEngine = new ProfessionBehaviorEngine();
    private final InterBotCommunicationEngine commEngine = new InterBotCommunicationEngine();

    private final Map<UUID, BotMindState> brainsByEntityId = new ConcurrentHashMap<>();
    private final Map<String, BotMindState> brainsByName = new ConcurrentHashMap<>();

    private File brainsRootDir;
    private YamlConfiguration knowledgeConfig;
    private YamlConfiguration templatesConfig;
    private long lastGlobalPersistMs = 0L;
    private long persistIntervalMs = 15_000L;

    public NullBotBrain(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        synchronized (fileIoLock) {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Не вдалося створити папку плагіна: " + plugin.getDataFolder());
            }

            this.brainsRootDir = new File(plugin.getDataFolder(), BRAINS_DIR_NAME);
            if (!this.brainsRootDir.exists() && !this.brainsRootDir.mkdirs()) {
                plugin.getLogger().warning("Не вдалося створити папку Brains: " + this.brainsRootDir);
            }

            for (BotProfession prof : BotProfession.values()) {
                File profDir = new File(this.brainsRootDir, prof.folderName());
                if (!profDir.exists() && !profDir.mkdirs()) {
                    plugin.getLogger().warning("Не вдалося створити папку професії: " + profDir);
                }
            }

            this.knowledgeConfig = loadResourceYaml(KNOWLEDGE_RESOURCE);
            this.templatesConfig = loadResourceYaml(TEMPLATES_RESOURCE);

            copyResourceIfMissing(KNOWLEDGE_RESOURCE, new File(plugin.getDataFolder(), KNOWLEDGE_RESOURCE));
            copyResourceIfMissing(TEMPLATES_RESOURCE, new File(plugin.getDataFolder(), TEMPLATES_RESOURCE));

            alphabet.applyConfig(knowledgeConfig);
            dictionary.applyConfig(knowledgeConfig);

            int saveSec = knowledgeConfig != null
                    ? knowledgeConfig.getInt("decision-rules.save-state-interval-seconds", 15)
                    : 15;
            this.persistIntervalMs = Math.max(5L, saveSec) * 1000L;

            scanExistingBotFoldersOnDisk();
        }
    }

    public void shutdown() {
        synchronized (fileIoLock) {
            for (BotMindState state : new ArrayList<>(brainsByName.values())) {
                persistBotFiles(state, true);
            }
            brainsByEntityId.clear();
        }
    }

    private YamlConfiguration loadResourceYaml(String resourcePath) {
        InputStream stream = plugin.getResource(resourcePath);
        if (stream == null) {
            return new YamlConfiguration();
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException ex) {
            plugin.getLogger().warning("Помилка читання ресурсу " + resourcePath + ": " + ex.getMessage());
            return new YamlConfiguration();
        }
    }

    private void copyResourceIfMissing(String resourcePath, File targetFile) {
        if (targetFile.exists()) {
            return;
        }
        InputStream stream = plugin.getResource(resourcePath);
        if (stream == null) {
            return;
        }
        try {
            File parent = targetFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            Files.copy(stream, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            plugin.getLogger().warning("Не вдалося скопіювати ресурс " + resourcePath + ": " + ex.getMessage());
        } finally {
            try {
                stream.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void scanExistingBotFoldersOnDisk() {
        if (brainsRootDir == null || !brainsRootDir.exists()) {
            return;
        }
        for (BotProfession prof : BotProfession.values()) {
            File profDir = new File(brainsRootDir, prof.folderName());
            File[] botDirs = profDir.listFiles(File::isDirectory);
            if (botDirs == null) continue;

            for (File botDir : botDirs) {
                String botName = botDir.getName();
                if (botName.isBlank()) continue;
                BotMindState state = new BotMindState(botName, prof, botDir);
                ensureBotFilesAndLoad(state, null);
                brainsByName.put(botName.toLowerCase(Locale.ROOT), state);
            }
        }
    }

    public List<String> getSortedBotNamesAlphabetically() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (BotMindState state : brainsByName.values()) {
            names.add(state.botName);
        }
        return new ArrayList<>(names);
    }

    public BotMindState getBrainByEntityId(UUID entityId) {
        return entityId == null ? null : brainsByEntityId.get(entityId);
    }

    public BotMindState getBrainByName(String botName) {
        if (botName == null || botName.isBlank()) return null;
        return brainsByName.get(botName.toLowerCase(Locale.ROOT));
    }

    public Collection<BotMindState> getAllBrains() {
        return Collections.unmodifiableCollection(brainsByName.values());
    }

    /**
     * Створює або підключає мозок бота, автоматично генеруючи папку професії,
     * папку з іменем бота та три файли: config.yml, profile.yml, brainbote.yml.
     */
    public BotMindState attachOrCreateBot(LivingEntity entity,
                                         String requestedName,
                                         BotProfession profession,
                                         UUID leaderId,
                                         Location spawnLocation) {
        BotProfession effectiveProf = profession != null ? profession : BotProfession.PVP_NULL;
        String cleanName = sanitizeBotName(requestedName);
        if (cleanName.isBlank()) {
            cleanName = generatePersonaName(effectiveProf);
        }

        synchronized (fileIoLock) {
            File profDir = new File(brainsRootDir, effectiveProf.folderName());
            if (!profDir.exists()) {
                profDir.mkdirs();
            }

            File botDir = new File(profDir, cleanName);
            boolean alreadyExists = botDir.exists();
            BotMindState state = brainsByName.get(cleanName.toLowerCase(Locale.ROOT));

            if (state == null) {
                state = new BotMindState(cleanName, effectiveProf, botDir);
            } else if (!state.profession.equals(effectiveProf) || !state.botFolder.equals(botDir)) {
                state.profession = effectiveProf;
                state.botFolder = botDir;
            }

            state.entityId = entity != null ? entity.getUniqueId() : null;
            state.leaderId = leaderId;
            state.status = BotStatus.ACTIVE;

            if (spawnLocation != null) {
                state.currentLocation = spawnLocation.clone();
                state.lastKnownLocation = spawnLocation.clone();
                if (state.homeLocation == null) {
                    state.homeLocation = spawnLocation.clone();
                }
            }

            ensureBotFilesAndLoad(state, entity);
            if (!alreadyExists) {
                state.recordThought("Створено новий індивідуальний мозок і папку профілю для " + state.botName);
                state.recordDecision("Активація ролі " + state.profession.displayName(),
                        "Поява нового бійця у світі Minecraft");
                persistBotFiles(state, true);
            }

            brainsByName.put(cleanName.toLowerCase(Locale.ROOT), state);
            if (entity != null) {
                brainsByEntityId.put(entity.getUniqueId(), state);
            }
            return state;
        }
    }

    public void unregisterBotEntity(UUID entityId, boolean permanentDelete) {
        if (entityId == null) return;
        BotMindState state = brainsByEntityId.remove(entityId);
        if (state == null) return;

        state.entityId = null;
        state.status = permanentDelete ? BotStatus.REMOVED : BotStatus.OFFLINE;
        if (state.currentLocation != null) {
            state.lastKnownLocation = state.currentLocation.clone();
        }
        state.recordThought(permanentDelete
                ? "Бот видалений із системи, фіксую підсумковий стан"
                : "Бот вийшов зі світу, зберігаю позицію та плани");

        synchronized (fileIoLock) {
            persistBotFiles(state, true);
            if (permanentDelete) {
                brainsByName.remove(state.botName.toLowerCase(Locale.ROOT));
                deleteDirectoryRecursively(state.botFolder);
            }
        }
    }

    private void deleteDirectoryRecursively(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] children = dir.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isDirectory()) {
                    deleteDirectoryRecursively(child);
                } else {
                    child.delete();
                }
            }
        }
        dir.delete();
    }

    private String sanitizeBotName(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("[^A-Za-z0-9_-]", "");
    }

    private String generatePersonaName(BotProfession prof) {
        List<String> pool = switch (prof) {
            case PVP_NULL -> List.of("Shadow", "Viper", "Reaper", "Blade", "Kael", "Strider");
            case BUILDER_NULL -> List.of("StoneBuilder", "Mason", "Archon", "Bastion", "Craftor", "Pillar");
            case RAIDER_NULL -> List.of("Destroyer", "Breacher", "Havoc", "Rift", "Cinder", "Siege");
            case GATHERER_NULL -> List.of("Harvester", "Delver", "Forager", "Prospect", "Packer", "Reclaimer");
        };
        for (String base : pool) {
            if (!brainsByName.containsKey(base.toLowerCase(Locale.ROOT))) {
                return base;
            }
        }
        int suffix = ThreadLocalRandom.current().nextInt(10, 999);
        return pool.get(0) + suffix;
    }

    private void ensureBotFilesAndLoad(BotMindState state, LivingEntity entity) {
        if (!state.botFolder.exists()) {
            state.botFolder.mkdirs();
        }

        File cfgFile = new File(state.botFolder, FILE_CONFIG);
        File profFile = new File(state.botFolder, FILE_PROFILE);
        File brainFile = new File(state.botFolder, FILE_BRAINBOTE);

        boolean createdAny = false;

        if (!cfgFile.exists()) {
            YamlConfiguration cfg = new YamlConfiguration();
            ConfigurationSection tpl = templatesConfig != null
                    ? templatesConfig.getConfigurationSection("config-template") : null;
            if (tpl != null) {
                for (String key : tpl.getKeys(true)) {
                    if (!tpl.isConfigurationSection(key)) {
                        cfg.set(key, tpl.get(key));
                    }
                }
            } else {
                cfg.set("ai-difficulty", "VETERAN");
                cfg.set("decision-interval-ticks", 5);
                cfg.set("search-radius", 24);
                cfg.set("movement.max-step-height", 1.25);
                cfg.set("movement.can-open-doors", true);
                cfg.set("movement.avoid-lava", true);
                cfg.set("movement.avoid-deep-drops", true);
                cfg.set("movement.personal-spacing", 2.2);
                cfg.set("combat.engage-range", 18.0);
                cfg.set("combat.use-shield", true);
            }
            cfg.set("profession-settings.profession", state.profession.name());
            saveYamlSafely(cfg, cfgFile);
            createdAny = true;
        }

        if (!profFile.exists()) {
            YamlConfiguration prof = new YamlConfiguration();
            String nowIso = ISO_UTC.format(Instant.now());
            prof.set("name", state.botName);
            prof.set("profession", state.profession.folderName());
            prof.set("purpose", state.profession.defaultRole());
            prof.set("created-at", nowIso);
            prof.set("world", state.currentLocation != null && state.currentLocation.getWorld() != null
                    ? state.currentLocation.getWorld().getName() : "world");
            prof.set("current-coords.x", coordX(state.currentLocation));
            prof.set("current-coords.y", coordY(state.currentLocation));
            prof.set("current-coords.z", coordZ(state.currentLocation));
            prof.set("last-known-coords.x", coordX(state.lastKnownLocation));
            prof.set("last-known-coords.y", coordY(state.lastKnownLocation));
            prof.set("last-known-coords.z", coordZ(state.lastKnownLocation));
            prof.set("health", entity != null ? entity.getHealth() : 20.0);
            prof.set("max-health", resolveMaxHealth(entity));
            prof.set("inventory-summary", new ArrayList<String>());
            prof.set("equipment-summary", new ArrayList<String>());
            prof.set("allies", new ArrayList<String>());
            prof.set("current-target", "NONE");
            prof.set("last-action", "INITIALIZED");
            prof.set("previous-task", "NONE");
            prof.set("status", state.status.name());
            prof.set("traits.courage", 0.85);
            prof.set("traits.discipline", 0.90);
            prof.set("traits.teamwork", 0.85);
            saveYamlSafely(prof, profFile);
            createdAny = true;
        }

        if (!brainFile.exists()) {
            YamlConfiguration br = new YamlConfiguration();
            br.set("recent-thoughts", new ArrayList<>(state.recentThoughts));
            br.set("current-plan", state.currentPlan);
            br.set("future-plans", new ArrayList<>(state.futurePlans));
            br.set("active-tasks", new ArrayList<String>());
            br.set("previous-tasks", new ArrayList<String>());
            br.set("recent-decisions", new ArrayList<String>());
            br.set("decision-reasons", new ArrayList<String>());
            br.set("received-orders", new ArrayList<String>());
            br.set("pending-orders", new ArrayList<String>());
            br.set("situation-notes", new ArrayList<String>());
            br.set("needs", new ArrayList<String>());
            br.set("problems", new ArrayList<String>());
            br.set("outgoing-requests", new ArrayList<String>());
            br.set("bot-interactions", new ArrayList<String>());
            saveYamlSafely(br, brainFile);
            createdAny = true;
        }

        if (!createdAny) {
            loadExistingPersonalFiles(state);
        } else {
            state.createdAtIso = ISO_UTC.format(Instant.now());
            loadConfigOnly(state, cfgFile);
        }
    }

    private void loadConfigOnly(BotMindState state, File cfgFile) {
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(cfgFile);
        state.decisionIntervalTicks = Math.max(2, cfg.getInt("decision-interval-ticks", 5));
        state.searchRadius = Math.max(8, cfg.getInt("search-radius", 24));
        state.maxStepHeight = Math.max(0.6, cfg.getDouble("movement.max-step-height", 1.25));
        state.canOpenDoors = cfg.getBoolean("movement.can-open-doors", true);
        state.avoidLava = cfg.getBoolean("movement.avoid-lava", true);
        state.avoidDeepDrops = cfg.getBoolean("movement.avoid-deep-drops", true);
        state.personalSpacing = Math.max(1.2, cfg.getDouble("movement.personal-spacing", 2.2));
        state.engageRange = Math.max(4.0, cfg.getDouble("combat.engage-range", 18.0));
        state.useShield = cfg.getBoolean("combat.use-shield", true);
    }

    private void loadExistingPersonalFiles(BotMindState state) {
        File cfgFile = new File(state.botFolder, FILE_CONFIG);
        if (cfgFile.exists()) {
            loadConfigOnly(state, cfgFile);
        }

        File profFile = new File(state.botFolder, FILE_PROFILE);
        if (profFile.exists()) {
            YamlConfiguration prof = YamlConfiguration.loadConfiguration(profFile);
            state.createdAtIso = prof.getString("created-at", ISO_UTC.format(Instant.now()));
            String worldName = prof.getString("world", "world");
            World w = Bukkit.getWorld(worldName);
            double lx = prof.getDouble("last-known-coords.x", 0.0);
            double ly = prof.getDouble("last-known-coords.y", 64.0);
            double lz = prof.getDouble("last-known-coords.z", 0.0);
            if (w != null) {
                state.lastKnownLocation = new Location(w, lx, ly, lz);
                if (state.currentLocation == null) {
                    state.currentLocation = state.lastKnownLocation.clone();
                }
            }
            state.lastActionSummary = prof.getString("last-action", "LOADED");
            state.previousTaskSummary = prof.getString("previous-task", "NONE");
            state.currentTargetSummary = prof.getString("current-target", "NONE");
            state.courage = prof.getDouble("traits.courage", 0.85);
            state.discipline = prof.getDouble("traits.discipline", 0.90);
            state.teamwork = prof.getDouble("traits.teamwork", 0.85);
        }

        File brainFile = new File(state.botFolder, FILE_BRAINBOTE);
        if (brainFile.exists()) {
            YamlConfiguration br = YamlConfiguration.loadConfiguration(brainFile);
            state.currentPlan = br.getString("current-plan", state.currentPlan);
            state.recentThoughts.clear();
            for (String s : br.getStringList("recent-thoughts")) {
                state.recentThoughts.add(s);
            }
            state.futurePlans.clear();
            state.futurePlans.addAll(br.getStringList("future-plans"));
            state.receivedOrders.clear();
            state.receivedOrders.addAll(br.getStringList("received-orders"));
            state.pendingOrders.clear();
            state.pendingOrders.addAll(br.getStringList("pending-orders"));
            state.recentDecisions.clear();
            state.recentDecisions.addAll(br.getStringList("recent-decisions"));
            state.decisionReasons.clear();
            state.decisionReasons.addAll(br.getStringList("decision-reasons"));
            state.needs.clear();
            state.needs.addAll(br.getStringList("needs"));
            state.problems.clear();
            state.problems.addAll(br.getStringList("problems"));
            state.outgoingRequests.clear();
            state.outgoingRequests.addAll(br.getStringList("outgoing-requests"));
            state.botInteractions.clear();
            state.botInteractions.addAll(br.getStringList("bot-interactions"));
        }
    }

    private void persistBotFiles(BotMindState state, boolean force) {
        if (state == null || state.botFolder == null) return;
        long now = System.currentTimeMillis();
        if (!force && !state.dirty && (now - state.lastSavedMs < persistIntervalMs)) {
            return;
        }

        synchronized (fileIoLock) {
            if (!state.botFolder.exists()) {
                state.botFolder.mkdirs();
            }

            File cfgFile = new File(state.botFolder, FILE_CONFIG);
            YamlConfiguration cfg = cfgFile.exists()
                    ? YamlConfiguration.loadConfiguration(cfgFile)
                    : new YamlConfiguration();
            cfg.set("ai-difficulty", "VETERAN");
            cfg.set("decision-interval-ticks", state.decisionIntervalTicks);
            cfg.set("search-radius", state.searchRadius);
            cfg.set("movement.max-step-height", state.maxStepHeight);
            cfg.set("movement.can-open-doors", state.canOpenDoors);
            cfg.set("movement.avoid-lava", state.avoidLava);
            cfg.set("movement.avoid-deep-drops", state.avoidDeepDrops);
            cfg.set("movement.personal-spacing", state.personalSpacing);
            cfg.set("combat.engage-range", state.engageRange);
            cfg.set("combat.use-shield", state.useShield);
            cfg.set("profession-settings.profession", state.profession.name());
            saveYamlSafely(cfg, cfgFile);

            File profFile = new File(state.botFolder, FILE_PROFILE);
            YamlConfiguration prof = profFile.exists()
                    ? YamlConfiguration.loadConfiguration(profFile)
                    : new YamlConfiguration();
            Location loc = state.currentLocation != null ? state.currentLocation : state.lastKnownLocation;
            prof.set("name", state.botName);
            prof.set("profession", state.profession.folderName());
            prof.set("purpose", state.profession.defaultRole());
            prof.set("created-at", state.createdAtIso != null ? state.createdAtIso : ISO_UTC.format(Instant.now()));
            prof.set("world", loc != null && loc.getWorld() != null ? loc.getWorld().getName() : "world");
            prof.set("current-coords.x", coordX(state.currentLocation));
            prof.set("current-coords.y", coordY(state.currentLocation));
            prof.set("current-coords.z", coordZ(state.currentLocation));
            prof.set("last-known-coords.x", coordX(loc));
            prof.set("last-known-coords.y", coordY(loc));
            prof.set("last-known-coords.z", coordZ(loc));
            prof.set("health", round2(state.lastObservedHealth));
            prof.set("max-health", round2(state.lastObservedMaxHealth));
            prof.set("inventory-summary", state.summarizeInventory());
            prof.set("equipment-summary", new ArrayList<>(state.equipmentSummary));
            prof.set("allies", getSortedBotNamesAlphabetically());
            prof.set("current-target", state.currentTargetSummary);
            prof.set("last-action", state.lastActionSummary);
            prof.set("previous-task", state.previousTaskSummary);
            prof.set("status", state.status.name());
            prof.set("traits.courage", state.courage);
            prof.set("traits.discipline", state.discipline);
            prof.set("traits.teamwork", state.teamwork);
            saveYamlSafely(prof, profFile);

            File brainFile = new File(state.botFolder, FILE_BRAINBOTE);
            YamlConfiguration br = brainFile.exists()
                    ? YamlConfiguration.loadConfiguration(brainFile)
                    : new YamlConfiguration();
            br.set("recent-thoughts", new ArrayList<>(state.recentThoughts));
            br.set("current-plan", state.currentPlan);
            br.set("future-plans", new ArrayList<>(state.futurePlans));
            br.set("active-tasks", taskScheduler.describeTasksByStatus(state, TaskStatus.ACTIVE));
            br.set("previous-tasks", taskScheduler.describePreviousTasks(state));
            br.set("recent-decisions", new ArrayList<>(state.recentDecisions));
            br.set("decision-reasons", new ArrayList<>(state.decisionReasons));
            br.set("received-orders", new ArrayList<>(state.receivedOrders));
            br.set("pending-orders", taskScheduler.describeTasksByStatus(state, TaskStatus.WAITING, TaskStatus.PAUSED));
            br.set("situation-notes", new ArrayList<>(state.situationNotes));
            br.set("needs", new ArrayList<>(state.needs));
            br.set("problems", new ArrayList<>(state.problems));
            br.set("outgoing-requests", new ArrayList<>(state.outgoingRequests));
            br.set("bot-interactions", new ArrayList<>(state.botInteractions));
            saveYamlSafely(br, brainFile);

            state.dirty = false;
            state.lastSavedMs = now;
        }
    }

    private void saveYamlSafely(YamlConfiguration yaml, File targetFile) {
        File tmpFile = new File(targetFile.getParentFile(), targetFile.getName() + ".tmp");
        try {
            yaml.save(tmpFile);
            Files.move(tmpFile.toPath(), targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            try {
                yaml.save(targetFile);
            } catch (IOException inner) {
                plugin.getLogger().warning("Не вдалося зберегти файл " + targetFile.getName() + ": " + inner.getMessage());
            } finally {
                if (tmpFile.exists()) {
                    tmpFile.delete();
                }
            }
        }
    }

    /**
     * Обробляє повідомлення лідера з чату: кодує у цифрову послідовність, розбирає намір і контекст,
     * створює/оновлює завдання та повертає звіт про реакцію.
     */
    public ChatProcessingResult handleLeaderChatMessage(Player leader, String rawMessage) {
        if (leader == null || rawMessage == null || rawMessage.isBlank()) {
            return ChatProcessingResult.ignored();
        }
        String clean = rawMessage.trim();
        long now = System.currentTimeMillis();

        List<BotMindState> targets = new ArrayList<>();
        for (BotMindState st : brainsByName.values()) {
            if (leader.getUniqueId().equals(st.leaderId) && st.entityId != null) {
                targets.add(st);
            }
        }
        if (targets.isEmpty()) {
            for (BotMindState st : brainsByName.values()) {
                if (st.entityId != null) {
                    targets.add(st);
                }
            }
        }
        if (targets.isEmpty()) {
            return ChatProcessingResult.ignored();
        }
        targets.sort(Comparator.comparing(b -> b.botName, String.CASE_INSENSITIVE_ORDER));

        ParsedMessage parsed = chatEngine.analyzeMessage(leader, clean, targets, now);
        DigitalFrame encoded = codec.encodeFromParsedMessage(leader.getName(), parsed, now);
        DigitalFrame decoded = codec.decodeFrame(encoded.wireFormat());

        if (parsed.speechAct() == SpeechAct.CHAT && parsed.actionType() == ActionType.UNKNOWN) {
            for (BotMindState st : targets) {
                st.recordThought("Почув розмову лідера: \"" + clean + "\" (не потребує наказу)");
                st.lastEncodedMessage = encoded.wireFormat();
                st.lastDecodedSummary = decoded.humanReadableSummary();
                st.markDirty();
            }
            return new ChatProcessingResult(false, encoded.wireFormat(), decoded.humanReadableSummary(), null, 0);
        }

        if (parsed.needsClarification()) {
            String clarification = chatEngine.buildClarificationQuestion(parsed);
            for (BotMindState st : targets) {
                st.recordProblem("Недостатньо деталей у повідомленні: \"" + clean + "\"");
                st.recordThought("Потребую уточнення від лідера перед виконанням");
                st.lastEncodedMessage = encoded.wireFormat();
                st.lastDecodedSummary = decoded.humanReadableSummary();
                st.markDirty();
            }
            return new ChatProcessingResult(true, encoded.wireFormat(), decoded.humanReadableSummary(), clarification, 0);
        }

        List<BotMindState> assignedBots = new ArrayList<>();
        for (BotMindState st : targets) {
            if (parsed.targetProfession() != null && st.profession != parsed.targetProfession()) {
                continue;
            }
            if (parsed.targetBotName() != null && !st.botName.equalsIgnoreCase(parsed.targetBotName())) {
                continue;
            }
            assignedBots.add(st);
        }

        if (assignedBots.isEmpty() && parsed.targetProfession() != null) {
            assignedBots.add(targets.get(0));
        }
        if (assignedBots.isEmpty()) {
            assignedBots.addAll(targets);
        }

        int createdCount = 0;
        for (BotMindState st : assignedBots) {
            st.lastEncodedMessage = encoded.wireFormat();
            st.lastDecodedSummary = decoded.humanReadableSummary();
            st.recordOrder(clean + " [" + encoded.wireFormat() + "]");

            BotTask task = taskScheduler.createTaskFromParsed(st, leader, parsed, now);
            if (task != null) {
                taskScheduler.submitTask(st, task, now);
                st.currentPlan = task.description;
                st.recordDecision("Прийнято завдання: " + task.description,
                        "Декодовано наказ лідера (" + decoded.humanReadableSummary() + ")");
                createdCount++;
            }
            st.markDirty();
        }

        String reply = chatEngine.buildLeaderAckRussian(assignedBots, parsed, createdCount);
        return new ChatProcessingResult(true, encoded.wireFormat(), decoded.humanReadableSummary(), reply, createdCount);
    }

    public void notifyLeaderAttackedTarget(Player leader, LivingEntity target) {
        if (leader == null || target == null || !target.isValid() || target.isDead()) return;
        long now = System.currentTimeMillis();
        for (BotMindState st : brainsByName.values()) {
            if (st.entityId == null || st.profession != BotProfession.PVP_NULL) continue;
            if (st.leaderId != null && !st.leaderId.equals(leader.getUniqueId())) continue;

            BotTask combatTask = new BotTask(
                    UUID.randomUUID(),
                    TaskType.COMBAT_TARGET,
                    TaskPriority.HIGH,
                    "Атакувати ціль лідера: " + target.getName(),
                    st.profession,
                    target.getLocation().clone(),
                    target.getUniqueId(),
                    null,
                    1,
                    now
            );
            taskScheduler.submitTask(st, combatTask, now);
            st.currentTargetId = target.getUniqueId();
            st.currentTargetSummary = target.getName() + " (" + target.getType().name() + ")";
            st.recordSituation("Лідер атакував " + target.getName() + " — підключаюся до бою");
            st.recordDecision("Перехід у бойову підтримку цілі " + target.getName(),
                    "Атака лідера по ворожій цілі");
            st.markDirty();
        }
    }

    public void notifyLeaderUnderAttack(Player leader, LivingEntity attacker) {
        if (leader == null) return;
        long now = System.currentTimeMillis();
        for (BotMindState st : brainsByName.values()) {
            if (st.entityId == null) continue;
            if (st.leaderId != null && !st.leaderId.equals(leader.getUniqueId())) continue;

            if (st.profession == BotProfession.PVP_NULL) {
                UUID targetId = attacker != null && attacker.isValid() ? attacker.getUniqueId() : null;
                Location loc = attacker != null ? attacker.getLocation().clone() : leader.getLocation().clone();
                BotTask defendTask = new BotTask(
                        UUID.randomUUID(),
                        TaskType.DEFEND_LEADER,
                        TaskPriority.CRITICAL,
                        "Захистити лідера " + leader.getName() + (attacker != null ? " від " + attacker.getName() : ""),
                        st.profession,
                        loc,
                        targetId,
                        null,
                        1,
                        now
                );
                taskScheduler.submitTask(st, defendTask, now);
                st.recordSituation("На лідера " + leader.getName() + " скоєно напад!");
                st.recordDecision("Миттєвий захист лідера", "Загроза життю лідера має найвищий пріоритет");
            } else {
                BotTask active = taskScheduler.getActiveTask(st);
                if (active != null && active.priority.weight() < TaskPriority.HIGH.weight()) {
                    active.status = TaskStatus.PAUSED;
                    active.pausedAtMs = now;
                    st.recordThought("Призупинив завдання \"" + active.description + "\" через загрозу лідеру");
                }
            }
            st.markDirty();
        }
    }

    /**
     * Головний тік мозку для конкретного бота у світі.
     */
    public void tickBot(LivingEntity entity, Player leader, int activeSquadCount, int squadIndex, long now) {
        if (entity == null || !entity.isValid() || entity.isDead()) return;

        BotMindState state = brainsByEntityId.get(entity.getUniqueId());
        if (state == null) {
            state = attachOrCreateBot(entity, entity.getName(), BotProfession.PVP_NULL,
                    leader != null ? leader.getUniqueId() : null, entity.getLocation());
        }

        state.currentLocation = entity.getLocation().clone();
        state.lastKnownLocation = state.currentLocation.clone();
        state.lastObservedHealth = entity.getHealth();
        state.lastObservedMaxHealth = resolveMaxHealth(entity);
        syncEquipmentSummary(entity, state);

        if (entity instanceof Zombie z) {
            z.setAI(false);
        }

        List<BotMindState> neighbors = collectNearbyBots(entity, state);
        commEngine.tickCollaboration(state, leader, neighbors, now);

        BotTask activeTask = taskScheduler.ensureActiveTask(state, leader, now);

        if (activeTask != null && (activeTask.type == TaskType.COMBAT_TARGET || activeTask.type == TaskType.DEFEND_LEADER)) {
            boolean stillFighting = professionEngine.stepCombat(entity, leader, state, activeTask, neighbors, now);
            if (!stillFighting) {
                taskScheduler.completeTask(state, activeTask, now);
                taskScheduler.resumePausedTasks(state, now);
            }
        } else {
            boolean done = professionEngine.stepTaskOrAutonomous(entity, leader, state, activeTask, activeSquadCount, squadIndex, neighbors, now);
            if (done && activeTask != null) {
                taskScheduler.completeTask(state, activeTask, now);
                taskScheduler.resumePausedTasks(state, now);
            }
        }

        if (now - lastGlobalPersistMs >= persistIntervalMs) {
            lastGlobalPersistMs = now;
            for (BotMindState st : new ArrayList<>(brainsByName.values())) {
                persistBotFiles(st, false);
            }
        }
    }

    private List<BotMindState> collectNearbyBots(LivingEntity self, BotMindState selfState) {
        List<BotMindState> list = new ArrayList<>();
        for (BotMindState other : brainsByEntityId.values()) {
            if (other == selfState || other.entityId == null || other.currentLocation == null) continue;
            if (!other.currentLocation.getWorld().equals(self.getWorld())) continue;
            if (other.currentLocation.distanceSquared(self.getLocation()) <= 16.0 * 16.0) {
                list.add(other);
            }
        }
        list.sort(Comparator.comparing(b -> b.botName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    private void syncEquipmentSummary(LivingEntity entity, BotMindState state) {
        List<String> eqList = new ArrayList<>();
        EntityEquipment eq = entity.getEquipment();
        if (eq != null) {
            addItemDesc(eqList, "MAIN_HAND", eq.getItemInMainHand());
            addItemDesc(eqList, "OFF_HAND", eq.getItemInOffHand());
            addItemDesc(eqList, "HELMET", eq.getHelmet());
            addItemDesc(eqList, "CHESTPLATE", eq.getChestplate());
            addItemDesc(eqList, "LEGGINGS", eq.getLeggings());
            addItemDesc(eqList, "BOOTS", eq.getBoots());
        }
        state.equipmentSummary = eqList;
    }

    private void addItemDesc(List<String> out, String slot, ItemStack stack) {
        if (stack != null && !stack.getType().isAir() && stack.getAmount() > 0) {
            out.add(slot + ":" + stack.getType().name() + "x" + stack.getAmount());
        }
    }

    private double resolveMaxHealth(LivingEntity entity) {
        if (entity == null) return 20.0;
        AttributeInstance attr = entity.getAttribute(Attribute.MAX_HEALTH);
        return attr != null ? attr.getValue() : 20.0;
    }

    private static double coordX(Location l) {
        return l != null ? round2(l.getX()) : 0.0;
    }

    private static double coordY(Location l) {
        return l != null ? round2(l.getY()) : 64.0;
    }

    private static double coordZ(Location l) {
        return l != null ? round2(l.getZ()) : 0.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // =========================================================================
    // ENUM ТА МОДЕЛІ ДАНИХ МОЗКУ
    // =========================================================================

    public enum BotProfession {
        PVP_NULL("PVPnull", "PR-PVP", "Бойовий солдат та захисник лідера"),
        BUILDER_NULL("Buildernull", "PR-BLD", "Будівельник укріплень, мостів та укриттів"),
        RAIDER_NULL("Raidernull", "PR-RDR", "Рейдер для прориву та розвідки ворожих позицій"),
        GATHERER_NULL("Gatherernull", "PR-GTH", "Збирач і постачальник ресурсів та спорядження");

        private final String folder;
        private final String code;
        private final String role;

        BotProfession(String folder, String code, String role) {
            this.folder = folder;
            this.code = code;
            this.role = role;
        }

        public String folderName() {
            return folder;
        }

        public String displayName() {
            return folder;
        }

        public String code() {
            return code;
        }

        public String defaultRole() {
            return role;
        }
    }

    public enum BotStatus {
        ACTIVE,
        OFFLINE,
        REMOVED
    }

    public enum SpeechAct {
        ORDER,
        QUESTION,
        REQUEST,
        SITUATION,
        CONFIRM,
        DENY,
        CHAT
    }

    public enum ActionType {
        UNKNOWN,
        MOVE_TO_LEADER,
        MOVE_TO_LOCATION,
        FOLLOW_FORMATION,
        BUILD_WALL,
        BUILD_BRIDGE,
        BUILD_SHELTER,
        EXPAND_STRUCTURE,
        RAID_AREA,
        DESTROY_STRUCTURE,
        GATHER_RESOURCE,
        DELIVER_RESOURCE,
        RETURN_FORTRESS,
        CHECK_AVAILABILITY,
        COMBAT_ASSIST
    }

    public enum TaskType {
        COMBAT_TARGET,
        DEFEND_LEADER,
        MOVE_TO_POINT,
        FOLLOW_LEADER,
        BUILD_STRUCTURE,
        EXPAND_SHELTER,
        RAID_OBJECTIVE,
        GATHER_RESOURCES,
        DELIVER_ITEMS,
        PATROL_AREA
    }

    public enum TaskPriority {
        LOW(1),
        NORMAL(2),
        HIGH(3),
        CRITICAL(4);

        private final int weight;

        TaskPriority(int weight) {
            this.weight = weight;
        }

        public int weight() {
            return weight;
        }
    }

    public enum TaskStatus {
        WAITING,
        ACTIVE,
        PAUSED,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    public enum ResourceCategory {
        STONE,
        WOOD,
        ORE,
        FOOD,
        SPECIAL
    }

    public record ParsedMessage(
            SpeechAct speechAct,
            ActionType actionType,
            BotProfession targetProfession,
            String targetBotName,
            ResourceCategory resourceCategory,
            Material materialHint,
            int quantity,
            Location coordinateHint,
            TaskPriority priority,
            boolean needsClarification,
            String rawText
    ) {}

    public record DigitalFrame(
            String wireFormat,
            String speechActCode,
            String professionCode,
            String actionCode,
            String objectCode,
            String quantityCode,
            String coordCode,
            String priorityCode,
            String stateCode,
            String humanReadableSummary
    ) {}

    public record ChatProcessingResult(
            boolean acted,
            String encodedDigital,
            String decodedSummary,
            String russianReply,
            int assignedTasksCount
    ) {
        static ChatProcessingResult ignored() {
            return new ChatProcessingResult(false, "", "", null, 0);
        }
    }

    public static final class BotTask {
        public final UUID id;
        public final TaskType type;
        public TaskPriority priority;
        public String description;
        public final BotProfession requiredProfession;
        public Location targetLocation;
        public UUID targetEntityId;
        public Material targetMaterial;
        public int targetQuantity;
        public int completedQuantity;
        public TaskStatus status;
        public final long createdAtMs;
        public long pausedAtMs;
        public int progressCursor;
        public final List<Location> planPoints = new ArrayList<>();

        public BotTask(UUID id,
                       TaskType type,
                       TaskPriority priority,
                       String description,
                       BotProfession requiredProfession,
                       Location targetLocation,
                       UUID targetEntityId,
                       Material targetMaterial,
                       int targetQuantity,
                       long createdAtMs) {
            this.id = id;
            this.type = type;
            this.priority = priority != null ? priority : TaskPriority.NORMAL;
            this.description = description;
            this.requiredProfession = requiredProfession;
            this.targetLocation = targetLocation;
            this.targetEntityId = targetEntityId;
            this.targetMaterial = targetMaterial;
            this.targetQuantity = Math.max(1, targetQuantity);
            this.status = TaskStatus.WAITING;
            this.createdAtMs = createdAtMs;
        }

        public String formatCompact() {
            return "[" + status.name() + "|" + priority.name() + "] " + description
                    + " (" + completedQuantity + "/" + targetQuantity + ")";
        }
    }

    public static final class BotMindState {
        public final String botName;
        public BotProfession profession;
        public File botFolder;
        public UUID entityId;
        public UUID leaderId;
        public BotStatus status = BotStatus.ACTIVE;
        public String createdAtIso = ISO_UTC.format(Instant.now());

        public Location currentLocation;
        public Location lastKnownLocation;
        public Location homeLocation;
        public double lastObservedHealth = 20.0;
        public double lastObservedMaxHealth = 20.0;

        public int decisionIntervalTicks = 5;
        public int searchRadius = 24;
        public double maxStepHeight = 1.25;
        public boolean canOpenDoors = true;
        public boolean avoidLava = true;
        public boolean avoidDeepDrops = true;
        public double personalSpacing = 2.2;
        public double engageRange = 18.0;
        public boolean useShield = true;

        public double courage = 0.85;
        public double discipline = 0.90;
        public double teamwork = 0.85;

        public final EnumMap<Material, Integer> inventory = new EnumMap<>(Material.class);
        public List<String> equipmentSummary = new ArrayList<>();

        public final Deque<String> recentThoughts = new ArrayDeque<>(25);
        public String currentPlan = "Очікування наказів або оцінка обстановки";
        public final List<String> futurePlans = new ArrayList<>();
        public final List<BotTask> tasks = new ArrayList<>();
        public final List<String> completedOrFailedHistory = new ArrayList<>();
        public final List<String> recentDecisions = new ArrayList<>();
        public final List<String> decisionReasons = new ArrayList<>();
        public final List<String> receivedOrders = new ArrayList<>();
        public final List<String> situationNotes = new ArrayList<>();
        public final List<String> needs = new ArrayList<>();
        public final List<String> problems = new ArrayList<>();
        public final List<String> outgoingRequests = new ArrayList<>();
        public final List<String> botInteractions = new ArrayList<>();

        public String currentTargetSummary = "NONE";
        public UUID currentTargetId;
        public String lastActionSummary = "IDLE";
        public String previousTaskSummary = "NONE";
        public ActionType lastActionType = ActionType.UNKNOWN;

        public String lastEncodedMessage = "";
        public String lastDecodedSummary = "";

        // Стан навігації та анти-застрягання
        public Location navDestination;
        public final Deque<Location> currentPath = new ArrayDeque<>();
        public Location lastProgressCheckLoc;
        public long lastProgressCheckMs = 0L;
        public int stuckCounter = 0;
        public int repathAttempts = 0;
        public long lastAttackMs = 0L;
        public long lastWorkStepMs = 0L;
        public long lastCommMs = 0L;
        public long lastLeaderReportMs = 0L;

        public boolean dirty = true;
        public long lastSavedMs = 0L;

        public BotMindState(String botName, BotProfession profession, File botFolder) {
            this.botName = botName;
            this.profession = profession;
            this.botFolder = botFolder;
            seedDefaultInventoryForProfession(profession);
        }

        private void seedDefaultInventoryForProfession(BotProfession prof) {
            switch (prof) {
                case BUILDER_NULL -> {
                    addItem(Material.COBBLESTONE, 64);
                    addItem(Material.OAK_PLANKS, 32);
                    addItem(Material.STONE_PICKAXE, 1);
                }
                case RAIDER_NULL -> {
                    addItem(Material.IRON_AXE, 1);
                    addItem(Material.IRON_PICKAXE, 1);
                    addItem(Material.COBBLESTONE, 16);
                }
                case GATHERER_NULL -> {
                    addItem(Material.IRON_PICKAXE, 1);
                    addItem(Material.IRON_AXE, 1);
                    addItem(Material.BREAD, 16);
                }
                case PVP_NULL -> {
                    addItem(Material.IRON_SWORD, 1);
                    addItem(Material.SHIELD, 1);
                    addItem(Material.GOLDEN_APPLE, 8);
                }
            }
        }

        public void markDirty() {
            this.dirty = true;
        }

        public int getItemCount(Material m) {
            return m == null ? 0 : inventory.getOrDefault(m, 0);
        }

        public void addItem(Material m, int amount) {
            if (m == null || m.isAir() || amount <= 0) return;
            inventory.put(m, inventory.getOrDefault(m, 0) + amount);
            markDirty();
        }

        public boolean consumeItem(Material m, int amount) {
            if (m == null || amount <= 0) return false;
            int have = getItemCount(m);
            if (have < amount) return false;
            int left = have - amount;
            if (left <= 0) {
                inventory.remove(m);
            } else {
                inventory.put(m, left);
            }
            markDirty();
            return true;
        }

        public List<String> summarizeInventory() {
            List<String> out = new ArrayList<>();
            for (Map.Entry<Material, Integer> e : inventory.entrySet()) {
                if (e.getValue() > 0) {
                    out.add(e.getKey().name() + "x" + e.getValue());
                }
            }
            Collections.sort(out);
            return out;
        }

        public void recordThought(String thought) {
            if (thought == null || thought.isBlank()) return;
            String line = "[" + shortTime() + "] " + thought;
            if (!line.equals(recentThoughts.peekLast())) {
                if (recentThoughts.size() >= 25) {
                    recentThoughts.pollFirst();
                }
                recentThoughts.addLast(line);
                markDirty();
            }
        }

        public void recordDecision(String decision, String reason) {
            String ts = shortTime();
            String dLine = "[" + ts + "] " + decision;
            String rLine = "[" + ts + "] " + reason;
            if (!dLine.equals(lastItem(recentDecisions))) {
                addCapped(recentDecisions, dLine, 20);
                addCapped(decisionReasons, rLine, 20);
                markDirty();
            }
        }

        public void recordOrder(String order) {
            addCapped(receivedOrders, "[" + shortTime() + "] " + order, 20);
            markDirty();
        }

        public void recordSituation(String note) {
            addCapped(situationNotes, "[" + shortTime() + "] " + note, 20);
            markDirty();
        }

        public void recordNeed(String need) {
            if (!needs.contains(need)) {
                addCapped(needs, need, 15);
                markDirty();
            }
        }

        public void recordProblem(String problem) {
            addCapped(problems, "[" + shortTime() + "] " + problem, 15);
            markDirty();
        }

        public void recordOutgoingRequest(String req) {
            addCapped(outgoingRequests, "[" + shortTime() + "] " + req, 20);
            markDirty();
        }

        public void recordInteraction(String inter) {
            addCapped(botInteractions, "[" + shortTime() + "] " + inter, 25);
            markDirty();
        }

        private static void addCapped(List<String> list, String value, int max) {
            list.add(value);
            while (list.size() > max) {
                list.remove(0);
            }
        }

        private static String lastItem(List<String> list) {
            return list.isEmpty() ? null : list.get(list.size() - 1);
        }

        private static String shortTime() {
            String full = ISO_UTC.format(Instant.now());
            int tIdx = full.indexOf('T');
            return tIdx >= 0 && full.length() >= tIdx + 9 ? full.substring(tIdx + 1, tIdx + 9) : full;
        }
    }

    // =========================================================================
    // ЦИФРОВА АБЕТКА, СЛОВНИК ТА КОДЕК
    // =========================================================================

    public static final class DigitalAlphabet {
        private String frameDelim = "|";
        private String sectionDelim = ":";
        private String itemDelim = "/";
        private String pairDelim = "-";
        private String tagDelim = "#";

        private final Map<Character, String> charToDigits = new LinkedHashMap<>();
        private final Map<String, Character> digitsToChar = new HashMap<>();

        public DigitalAlphabet() {
            int code = 100;
            String chars = "0123456789abcdefghijklmnopqrstuvwxyzабвгдеєжзиіїйклмнопрстуфхцчшщьюяёъыэ _.,!?-+:/|#";
            for (char ch : chars.toCharArray()) {
                char low = Character.toLowerCase(ch);
                String num = String.valueOf(code++);
                if (!charToDigits.containsKey(low)) {
                    charToDigits.put(low, num);
                    digitsToChar.put(num, low);
                }
            }
        }

        public void applyConfig(YamlConfiguration cfg) {
            if (cfg == null) return;
            ConfigurationSection delims = cfg.getConfigurationSection("digital-alphabet.delimiters");
            if (delims != null) {
                frameDelim = delims.getString("frame", frameDelim);
                sectionDelim = delims.getString("section", sectionDelim);
                itemDelim = delims.getString("item", itemDelim);
                pairDelim = delims.getString("pair", pairDelim);
                tagDelim = delims.getString("tag", tagDelim);
            }
        }

        public String frameDelim() {
            return frameDelim;
        }

        public String sectionDelim() {
            return sectionDelim;
        }

        public String itemDelim() {
            return itemDelim;
        }

        public String pairDelim() {
            return pairDelim;
        }

        public String encodeTextToNumericStream(String text) {
            if (text == null || text.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            for (char c : text.toCharArray()) {
                char low = Character.toLowerCase(c);
                String mapped = charToDigits.get(low);
                if (mapped == null) {
                    mapped = String.format(Locale.ROOT, "%04d", (int) low);
                }
                if (sb.length() > 0) sb.append(pairDelim);
                sb.append(mapped);
            }
            return sb.toString();
        }
    }

    public static final class DigitalDictionary {
        private final Map<String, String> actionPhrasesToCode = new LinkedHashMap<>();
        private final Map<String, ActionType> codeToActionType = new LinkedHashMap<>();
        private final Map<ActionType, String> actionTypeToCode = new EnumMap<>(ActionType.class);

        private final Map<String, ResourceCategory> aliasToCategory = new LinkedHashMap<>();
        private final Map<String, Material> aliasToMaterial = new LinkedHashMap<>();

        public DigitalDictionary() {
            registerAction(ActionType.MOVE_TO_LEADER, "ACT-001", List.of(
                    "идите ко мне", "иди ко мне", "подойдите сюда", "подойди сюда",
                    "всем собраться у меня", "собраться возле меня", "вернитесь к лидеру",
                    "идите до меня", "підійдіть сюди", "усім зібратися біля мене", "поверніться до лідера"
            ));
            registerAction(ActionType.FOLLOW_FORMATION, "ACT-002", List.of(
                    "следуйте за мной", "идите за мной", "строй", "в строй", "держите строй",
                    "ідіть за мною", "у стрій", "тримайте стрій"
            ));
            registerAction(ActionType.MOVE_TO_LOCATION, "ACT-003", List.of(
                    "отправляйтесь к", "идите к", "двигайтесь к", "вирушайте до",
                    "відміченій території", "отмеченной территории", "координаты", "координати"
            ));
            registerAction(ActionType.BUILD_WALL, "ACT-010", List.of(
                    "постройте стену", "построй стену", "стена", "укрепите территорию",
                    "побудуйте стіну", "збудуйте стіну", "стіна", "укріпіть територію"
            ));
            registerAction(ActionType.BUILD_BRIDGE, "ACT-011", List.of(
                    "постройте мост", "построй мост", "мост через лаву", "мост",
                    "побудуйте міст", "міст через лаву", "міст"
            ));
            registerAction(ActionType.BUILD_SHELTER, "ACT-012", List.of(
                    "постройте укрытие", "построй укрытие", "укрытие", "базу",
                    "побудуйте укриття", "укриття", "базу"
            ));
            registerAction(ActionType.EXPAND_STRUCTURE, "ACT-013", List.of(
                    "сделайте его больше", "сделай больше", "расширьте",
                    "зробіть його більшим", "зробіть більше", "розширте"
            ));
            registerAction(ActionType.RAID_AREA, "ACT-020", List.of(
                    "рейд", "налет", "наліт", "разведайте", "розвідайте",
                    "вирушайте до позначеної території", "отправляйтесь к отмеченной территории"
            ));
            registerAction(ActionType.DESTROY_STRUCTURE, "ACT-021", List.of(
                    "уничтожьте", "уничтожь", "сломайте", "сломай", "разрушьте",
                    "знищіть", "знищ", "зруйнуйте", "зруйнуй", "деревянную стену", "дерев'яну стіну"
            ));
            registerAction(ActionType.GATHER_RESOURCE, "ACT-030", List.of(
                    "нужен камень", "мне нужен камень", "добудьте камень", "принесите дерево",
                    "кто может принести дерево", "добудьте", "соберите", "накопайте",
                    "мені потрібен камінь", "потрібен камінь", "хто може принести дерево", "добудьте ресурси"
            ));
            registerAction(ActionType.DELIVER_RESOURCE, "ACT-031", List.of(
                    "принесите мне", "принеси мне", "передайте мне",
                    "принесіть мені", "принеси мені", "передайте мені"
            ));
            registerAction(ActionType.RETURN_FORTRESS, "ACT-040", List.of(
                    "все возвращайтесь в крепость", "возвращайтесь в крепость", "в крепость",
                    "всі повертайтеся до фортеці", "повертайтеся до фортеці", "до фортеці"
            ));
            registerAction(ActionType.CHECK_AVAILABILITY, "ACT-050", List.of(
                    "кто сейчас свободен", "кто свободен", "кто готов",
                    "хто зараз вільний", "хто вільний", "хто готовий"
            ));
            registerAction(ActionType.COMBAT_ASSIST, "ACT-060", List.of(
                    "нужна помощь в бою", "помогите в бою", "атакуйте", "в атаку",
                    "потрібна допомога в бою", "допоможіть у бою", "атакуйте", "в атаку"
            ));

            registerResource(ResourceCategory.STONE, Material.COBBLESTONE,
                    "камень", "булыжник", "камінь", "бруківка", "stone", "cobblestone");
            registerResource(ResourceCategory.WOOD, Material.OAK_LOG,
                    "дерево", "деревина", "доски", "бревно", "дерево", "деревина", "дошки", "колода", "wood", "log", "planks");
            registerResource(ResourceCategory.ORE, Material.IRON_INGOT,
                    "руда", "руды", "железо", "алмазы", "руда", "руди", "залізо", "алмази", "ore", "iron", "diamond");
            registerResource(ResourceCategory.FOOD, Material.BREAD,
                    "еда", "хлеб", "яблоки", "мясо", "їжа", "хліб", "яблука", "м'ясо", "food", "bread", "apple");
        }

        private void registerAction(ActionType type, String code, List<String> phrases) {
            actionTypeToCode.put(type, code);
            codeToActionType.put(code, type);
            for (String p : phrases) {
                actionPhrasesToCode.put(p.toLowerCase(Locale.ROOT), code);
            }
        }

        private void registerResource(ResourceCategory cat, Material mat, String... aliases) {
            for (String a : aliases) {
                String low = a.toLowerCase(Locale.ROOT);
                aliasToCategory.put(low, cat);
                aliasToMaterial.putIfAbsent(low, mat);
            }
        }

        public void applyConfig(YamlConfiguration cfg) {
            if (cfg == null) return;
            ConfigurationSection actionsSec = cfg.getConfigurationSection("actions");
            if (actionsSec != null) {
                for (String key : actionsSec.getKeys(false)) {
                    String code = actionsSec.getString(key + ".code", "");
                    List<String> phrases = actionsSec.getStringList(key + ".phrases");
                    ActionType mapped = mapActionKeyToType(key);
                    if (mapped != null && !code.isBlank()) {
                        registerAction(mapped, code, phrases);
                    }
                }
            }
        }

        private ActionType mapActionKeyToType(String key) {
            return switch (key.toLowerCase(Locale.ROOT)) {
                case "move-to-leader" -> ActionType.MOVE_TO_LEADER;
                case "build-wall" -> ActionType.BUILD_WALL;
                case "build-bridge" -> ActionType.BUILD_BRIDGE;
                case "build-shelter" -> ActionType.BUILD_SHELTER;
                case "raid-area" -> ActionType.RAID_AREA;
                case "destroy-wall" -> ActionType.DESTROY_STRUCTURE;
                case "gather-resource" -> ActionType.GATHER_RESOURCE;
                case "return-fortress" -> ActionType.RETURN_FORTRESS;
                case "check-availability" -> ActionType.CHECK_AVAILABILITY;
                case "combat-assist" -> ActionType.COMBAT_ASSIST;
                default -> null;
            };
        }

        public String codeForAction(ActionType type) {
            return actionTypeToCode.getOrDefault(type, "ACT-000");
        }

        public ActionType actionForCode(String code) {
            return codeToActionType.getOrDefault(code, ActionType.UNKNOWN);
        }

        public ActionType matchActionInText(String lowerText) {
            List> entries = new ArrayList<>(actionPhrasesToCode.entrySet());
            entries.sort((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()));
            for (Map.Entry<String, String> e : entries) {
                if (lowerText.contains(e.getKey())) {
                    return actionForCode(e.getValue());
                }
            }
            return ActionType.UNKNOWN;
        }

        public ResourceCategory matchResourceCategory(String lowerText) {
            for (Map.Entry<String, ResourceCategory> e : aliasToCategory.entrySet()) {
                if (lowerText.contains(e.getKey())) {
                    return e.getValue();
                }
            }
            return null;
        }

        public Material matchMaterial(String lowerText) {
            for (Map.Entry<String, Material> e : aliasToMaterial.entrySet()) {
                if (lowerText.contains(e.getKey())) {
                    return e.getValue();
                }
            }
            return null;
        }
    }

    public static final class DigitalCodec {
        private final DigitalAlphabet alphabet;
        private final DigitalDictionary dictionary;

        public DigitalCodec(DigitalAlphabet alphabet, DigitalDictionary dictionary) {
            this.alphabet = alphabet;
            this.dictionary = dictionary;
        }

        public DigitalFrame encodeFromParsedMessage(String sender, ParsedMessage parsed, long now) {
            String f = alphabet.frameDelim();
            String s = alphabet.sectionDelim();
            String it = alphabet.itemDelim();
            String pr = alphabet.pairDelim();

            String speechCode = "SA-" + parsed.speechAct().name();
            String profCode = parsed.targetProfession() != null ? parsed.targetProfession().code() : "PR-ALL";
            String actionCode = dictionary.codeForAction(parsed.actionType());
            String objCode = parsed.resourceCategory() != null
                    ? "OBJ-" + parsed.resourceCategory().name()
                    : (parsed.materialHint() != null ? "MAT-" + parsed.materialHint().name() : "OBJ-NONE");
            String qtyCode = "QTY" + pr + Math.max(0, parsed.quantity());
            String coordCode = parsed.coordinateHint() != null
                    ? "CRD" + pr + parsed.coordinateHint().getBlockX() + pr + parsed.coordinateHint().getBlockY() + pr + parsed.coordinateHint().getBlockZ()
                    : "CRD" + pr + "NONE";
            String prioCode = "PRI" + pr + parsed.priority().weight();
            String stateCode = parsed.needsClarification() ? "ST-CLARIFY" : "ST-READY";
            String textDigits = alphabet.encodeTextToNumericStream(parsed.rawText());
            String shortHash = Integer.toHexString((sender + "|" + parsed.rawText() + "|" + (now / 5000L)).hashCode()).toUpperCase(Locale.ROOT);

            String wire = "NF" + f
                    + "07" + s + speechCode + f
                    + "01" + s + profCode + f
                    + "02" + s + actionCode + f
                    + "03" + s + objCode + it + qtyCode + f
                    + "04" + s + coordCode + f
                    + "05" + s + prioCode + f
                    + "06" + s + stateCode + f
                    + "RAW" + s + shortHash + pr + (textDigits.length() > 36 ? textDigits.substring(0, 36) : textDigits);

            String summary = parsed.speechAct().name()
                    + " -> " + (parsed.targetProfession() != null ? parsed.targetProfession().folderName() : "ALL")
                    + " | " + parsed.actionType().name()
                    + (parsed.quantity() > 0 ? " (x" + parsed.quantity() + ")" : "");

            return new DigitalFrame(wire, speechCode, profCode, actionCode, objCode, qtyCode, coordCode, prioCode, stateCode, summary);
        }

        public DigitalFrame decodeFrame(String wire) {
            if (wire == null || wire.isBlank()) {
                return new DigitalFrame("", "SA-CHAT", "PR-ALL", "ACT-000", "OBJ-NONE", "QTY-0", "CRD-NONE", "PRI-2", "ST-EMPTY", "Порожній пакет");
            }
            String f = Pattern.quote(alphabet.frameDelim());
            String s = Pattern.quote(alphabet.sectionDelim());
            String[] parts = wire.split(f);

            String speech = "SA-CHAT", prof = "PR-ALL", act = "ACT-000", obj = "OBJ-NONE", qty = "QTY-0", crd = "CRD-NONE", pri = "PRI-2", st = "ST-READY";
            for (String part : parts) {
                String[] kv = part.split(s, 2);
                if (kv.length != 2) continue;
                switch (kv[0]) {
                    case "07" -> speech = kv[1];
                    case "01" -> prof = kv[1];
                    case "02" -> act = kv[1];
                    case "03" -> obj = kv[1];
                    case "04" -> crd = kv[1];
                    case "05" -> pri = kv[1];
                    case "06" -> st = kv[1];
                    default -> {
                    }
                }
                if (kv[0].equals("03") && kv[1].contains(alphabet.itemDelim())) {
                    String[] sub = kv[1].split(Pattern.quote(alphabet.itemDelim()), 2);
                    obj = sub[0];
                    qty = sub[1];
                }
            }
            String summary = speech + " | " + prof + " | " + act + " | " + obj + " (" + qty + ") | " + crd + " | " + pri + " | " + st;
            return new DigitalFrame(wire, speech, prof, act, obj, qty, crd, pri, st, summary);
        }

        public String encodeInterBotPacket(BotMindState sender,
                                             BotMindState receiver,
                                             String packetKind,
                                             String itemCode,
                                             int qty,
                                             int priority,
                                             String reason) {
            String f = alphabet.frameDelim();
            String s = alphabet.sectionDelim();
            return "IB" + f
                    + "SRC" + s + sender.botName + f
                    + "DST" + s + (receiver != null ? receiver.botName : "ANY") + f
                    + "TYP" + s + packetKind + f
                    + "ITM" + s + itemCode + f
                    + "QTY" + s + Math.max(0, qty) + f
                    + "PRI" + s + Math.max(1, Math.min(4, priority)) + f
                    + "RSN" + s + alphabet.encodeTextToNumericStream(reason);
        }
    }

    // =========================================================================
    // АНАЛІЗ ЧАТУ ТА КОНТЕКСТУ ДІАЛОГУ
    // =========================================================================

    public static final class ChatContextEngine {
        private final DigitalDictionary dictionary;
        private final DigitalCodec codec;

        private ActionType lastContextualAction = ActionType.UNKNOWN;
        private ResourceCategory lastContextualCategory = null;
        private Material lastContextualMaterial = null;
        private Location lastContextualLocation = null;
        private long lastContextualUpdateMs = 0L;

        public ChatContextEngine(DigitalDictionary dictionary, DigitalCodec codec) {
            this.dictionary = dictionary;
            this.codec = codec;
        }

        public ParsedMessage analyzeMessage(Player leader, String text, List<BotMindState> knownBots, long now) {
            String lower = text.toLowerCase(Locale.ROOT);

            BotProfession prof = detectProfession(lower);
            String botName = detectBotName(lower, knownBots);
            ResourceCategory cat = dictionary.matchResourceCategory(lower);
            Material mat = dictionary.matchMaterial(lower);
            int qty = extractQuantity(lower);
            Location coord = extractCoordinates(lower, leader != null ? leader.getWorld() : null);

            SpeechAct act = detectSpeechAct(lower, text);
            ActionType action = dictionary.matchActionInText(lower);

            boolean contextExpired = (now - lastContextualUpdateMs) > 90_000L;
            if (!contextExpired) {
                if (action == ActionType.UNKNOWN && (lower.contains("більш") || lower.contains("больш")
                        || lower.contains("ширш") || lower.contains("шир") || lower.contains("вищ") || lower.contains("выш"))) {
                    action = ActionType.EXPAND_STRUCTURE;
                    if (cat == null) cat = lastContextualCategory;
                    if (mat == null) mat = lastContextualMaterial;
                    if (coord == null && lastContextualLocation != null) coord = lastContextualLocation.clone();
                } else if (action == ActionType.UNKNOWN && (cat != null || mat != null)) {
                    action = ActionType.GATHER_RESOURCE;
                }
            }

            if (action == ActionType.UNKNOWN && prof != null) {
                action = switch (prof) {
                    case BUILDER_NULL -> ActionType.BUILD_WALL;
                    case RAIDER_NULL -> ActionType.RAID_AREA;
                    case GATHERER_NULL -> ActionType.GATHER_RESOURCE;
                    case PVP_NULL -> ActionType.COMBAT_ASSIST;
                };
            }

            TaskPriority priority = TaskPriority.NORMAL;
            if (action == ActionType.COMBAT_ASSIST || lower.contains("помощь") || lower.contains("допомога") || lower.contains("атак")) {
                priority = TaskPriority.HIGH;
            } else if (act == SpeechAct.CHAT && action == ActionType.UNKNOWN) {
                priority = TaskPriority.LOW;
            }

            boolean needsClarification = false;
            if (action == ActionType.DESTROY_STRUCTURE && !lower.contains("стен") && !lower.contains("стін")
                    && !lower.contains("блок") && coord == null && lastContextualLocation == null) {
                needsClarification = true;
            } else if (action == ActionType.RAID_AREA && coord == null && leader == null && lastContextualLocation == null) {
                needsClarification = true;
            }

            if (action != ActionType.UNKNOWN) {
                lastContextualAction = action;
                lastContextualUpdateMs = now;
            }
            if (cat != null) lastContextualCategory = cat;
            if (mat != null) lastContextualMaterial = mat;
            if (coord != null) lastContextualLocation = coord.clone();
            else if (leader != null && (action == ActionType.BUILD_WALL || action == ActionType.BUILD_BRIDGE || action == ActionType.BUILD_SHELTER)) {
                lastContextualLocation = leader.getLocation().clone();
            }

            return new ParsedMessage(
                    act, action, prof, botName, cat, mat, qty, coord, priority, needsClarification, text
            );
        }

        private BotProfession detectProfession(String lower) {
            if (containsAny(lower, "билдер", "билдеры", "білдер", "білдери", "строител", "будівельник")) {
                return BotProfession.BUILDER_NULL;
            }
            if (containsAny(lower, "рейдер", "рейдери", "штурм", "разруш", "руйнівник")) {
                return BotProfession.RAIDER_NULL;
            }
            if (containsAny(lower, "сборщик", "сборщики", "збирач", "збирачі", "шахтер", "шахтар", "лесоруб", "лісоруб")) {
                return BotProfession.GATHERER_NULL;
            }
            if (containsAny(lower, "пвп", "pvp", "боец", "бойцы", "бієць", "бійці", "солдат", "солдаты", "солдати")) {
                return BotProfession.PVP_NULL;
            }
            return null;
        }

        private String detectBotName(String lower, List<BotMindState> knownBots) {
            for (BotMindState b : knownBots) {
                String n = b.botName.toLowerCase(Locale.ROOT);
                if (n.length() >= 3 && lower.contains(n)) {
                    return b.botName;
                }
            }
            return null;
        }

        private SpeechAct detectSpeechAct(String lower, String raw) {
            if (raw.contains("?") || lower.startsWith("кто ") || lower.startsWith("хто ")
                    || lower.startsWith("где ") || lower.startsWith("де ") || lower.contains("может ")) {
                return SpeechAct.QUESTION;
            }
            if (containsAny(lower, "нужен", "нужна", "нужно", "потрібен", "потрібна", "потрібно", "принесите", "принесіть")) {
                return SpeechAct.REQUEST;
            }
            if (containsAny(lower, "постройте", "построй", "побудуйте", "збудуйте", "уничтожьте", "знищіть",
                    "идите", "ідіть", "поднимитесь", "поверніться", "возвращайтесь", "помогите", "допоможіть",
                    "отправляйтесь", "вирушайте", "собраться", "зібратися", "зробіть", "сделайте")) {
                return SpeechAct.ORDER;
            }
            if (containsAny(lower, "опасность", "небезпека", "враг", "ворог", "лава", "напали")) {
                return SpeechAct.SITUATION;
            }
            return SpeechAct.CHAT;
        }

        private int extractQuantity(String lower) {
            Matcher m = NUMBER_PATTERN.matcher(lower);
            while (m.find()) {
                int val = Integer.parseInt(m.group(1));
                if (val > 0 && val <= 512) {
                    return val;
                }
            }
            return 0;
        }

        private Location extractCoordinates(String lower, World world) {
            Matcher m = COORD_PATTERN.matcher(lower);
            if (m.find()) {
                double x = Double.parseDouble(m.group(1));
                double y = Double.parseDouble(m.group(2));
                double z = Double.parseDouble(m.group(3));
                return new Location(world, x, y, z);
            }
            return null;
        }

        public String buildClarificationQuestion(ParsedMessage parsed) {
            if (parsed.actionType() == ActionType.DESTROY_STRUCTURE) {
                return "[NullFaction] Уточните, какой именно объект или стену нужно разрушить и укажите направление или координаты.";
            }
            if (parsed.actionType() == ActionType.RAID_AREA) {
                return "[NullFaction] Уточните координаты или встаньте в нужной точке, чтобы рейдеры знали цель маршрута.";
            }
            return "[NullFaction] Уточните детали задачи, чтобы бойцы выполнили её точно.";
        }

        public String buildLeaderAckRussian(List<BotMindState> assignedBots, ParsedMessage parsed, int createdCount) {
            String names = assignedBots.stream().map(b -> b.botName).reduce((a, b) -> a + ", " + b).orElse("NULL");
            if (parsed.actionType() == ActionType.CHECK_AVAILABILITY) {
                String freeList = assignedBots.stream()
                        .map(b -> b.botName + " (" + b.profession.folderName() + ", план: " + b.currentPlan + ")")
                        .reduce((a, b) -> a + "; " + b)
                        .orElse("нет бойцов");
                return "[NullFaction] Статус отряда: " + freeList;
            }
            return "[NullFaction] Принято (" + createdCount + " задач) для [" + names + "]: "
                    + describeActionRussian(parsed.actionType(), parsed.resourceCategory(), parsed.quantity());
        }

        private String describeActionRussian(ActionType act, ResourceCategory cat, int qty) {
            String res = cat != null ? cat.name().toLowerCase(Locale.ROOT) : "ресурсов";
            String qStr = qty > 0 ? " (" + qty + " шт.)" : "";
            return switch (act) {
                case MOVE_TO_LEADER -> "выдвигаемся к лидеру";
                case FOLLOW_FORMATION -> "перестраиваемся в строй за лидером";
                case MOVE_TO_LOCATION -> "выдвигаемся в указанную точку";
                case BUILD_WALL -> "возводим защитную стену" + qStr;
                case BUILD_BRIDGE -> "строим мост через препятствие/лаву" + qStr;
                case BUILD_SHELTER -> "строим укритие" + qStr;
                case EXPAND_STRUCTURE -> "расширяем текущее сооружение" + qStr;
                case RAID_AREA -> "выдвигаемся на рейд/разведку территории";
                case DESTROY_STRUCTURE -> "разрушаем указанную конструкцию" + qStr;
                case GATHER_RESOURCE -> "добываем/ищем " + res + qStr;
                case DELIVER_RESOURCE -> "собираем и доставляем " + res + qStr;
                case RETURN_FORTRESS -> "возвращаемся на базу/фортецю";
                case COMBAT_ASSIST -> "переходим в боевую поддержку";
                default -> "анализируем обстановку";
            };
        }

        private static boolean containsAny(String text, String... needles) {
            for (String n : needles) {
                if (text.contains(n)) return true;
            }
            return false;
        }
    }

    // =========================================================================
    // ПЛАНУВАЛЬНИК ЗАВДАНЬ, ПРІОРИТЕТИ ТА СТАТУСИ
    // =========================================================================

    public static final class TaskScheduler {

        public BotTask createTaskFromParsed(BotMindState state, Player leader, ParsedMessage parsed, long now) {
            Location leaderLoc = leader != null ? leader.getLocation().clone() : state.currentLocation;
            Location targetLoc = parsed.coordinateHint() != null
                    ? parsed.coordinateHint().clone()
                    : (leaderLoc != null ? leaderLoc.clone() : state.currentLocation);

            int qty = parsed.quantity() > 0 ? parsed.quantity() : defaultQuantityForAction(parsed.actionType());

            return switch (parsed.actionType()) {
                case MOVE_TO_LEADER -> new BotTask(
                        UUID.randomUUID(), TaskType.MOVE_TO_POINT, TaskPriority.HIGH,
                        "Подойти к лидеру " + (leader != null ? leader.getName() : ""),
                        null, leaderLoc, leader != null ? leader.getUniqueId() : null, null, 1, now);
                case FOLLOW_FORMATION -> new BotTask(
                        UUID.randomUUID(), TaskType.FOLLOW_LEADER, TaskPriority.NORMAL,
                        "Следовать в строю за лидером",
                        null, leaderLoc, leader != null ? leader.getUniqueId() : null, null, 1, now);
                case MOVE_TO_LOCATION, RETURN_FORTRESS -> {
                    Location dest = parsed.actionType() == ActionType.RETURN_FORTRESS && state.homeLocation != null
                            ? state.homeLocation.clone() : targetLoc;
                    yield new BotTask(
                            UUID.randomUUID(), TaskType.MOVE_TO_POINT, parsed.priority(),
                            parsed.actionType() == ActionType.RETURN_FORTRESS
                                    ? "Повернутися на базу/фортецю"
                                    : "Рух до зазначеної точки",
                            parsed.targetProfession(), dest, null, null, 1, now);
                }
                case BUILD_WALL, BUILD_BRIDGE, BUILD_SHELTER -> new BotTask(
                        UUID.randomUUID(), TaskType.BUILD_STRUCTURE, parsed.priority(),
                        "Будівництво (" + parsed.actionType().name() + ")",
                        BotProfession.BUILDER_NULL, targetLoc, null,
                        resolveMaterialFromCategory(parsed.resourceCategory(), parsed.materialHint(), Material.COBBLESTONE),
                        qty, now);
                case EXPAND_STRUCTURE -> new BotTask(
                        UUID.randomUUID(), TaskType.EXPAND_SHELTER, parsed.priority(),
                        "Розширення споруди",
                        BotProfession.BUILDER_NULL, targetLoc, null,
                        resolveMaterialFromCategory(parsed.resourceCategory(), parsed.materialHint(), Material.COBBLESTONE),
                        Math.max(8, qty), now);
                case RAID_AREA, DESTROY_STRUCTURE -> new BotTask(
                        UUID.randomUUID(), TaskType.RAID_OBJECTIVE, parsed.priority(),
                        parsed.actionType() == ActionType.DESTROY_STRUCTURE
                                ? "Знищення конструкції"
                                : "Рейд до зазначеної території",
                        BotProfession.RAIDER_NULL, targetLoc, null, null, qty, now);
                case GATHER_RESOURCE -> new BotTask(
                        UUID.randomUUID(), TaskType.GATHER_RESOURCES, parsed.priority(),
                        "Добування ресурсів",
                        BotProfession.GATHERER_NULL, targetLoc, null,
                        resolveMaterialFromCategory(parsed.resourceCategory(), parsed.materialHint(), Material.COBBLESTONE),
                        qty, now);
                case DELIVER_RESOURCE -> new BotTask(
                        UUID.randomUUID(), TaskType.DELIVER_ITEMS, parsed.priority(),
                        "Доставка ресурсів лідеру",
                        BotProfession.GATHERER_NULL, leaderLoc, leader != null ? leader.getUniqueId() : null,
                        resolveMaterialFromCategory(parsed.resourceCategory(), parsed.materialHint(), Material.OAK_LOG),
                        qty, now);
                case COMBAT_ASSIST -> new BotTask(
                        UUID.randomUUID(), TaskType.COMBAT_TARGET, TaskPriority.HIGH,
                        "Бойова підтримка",
                        BotProfession.PVP_NULL, targetLoc, null, null, 1, now);
                case CHECK_AVAILABILITY, UNKNOWN -> null;
            };
        }

        private int defaultQuantityForAction(ActionType act) {
            return switch (act) {
                case BUILD_WALL, BUILD_BRIDGE -> 16;
                case BUILD_SHELTER, EXPAND_STRUCTURE -> 24;
                case GATHER_RESOURCE, DELIVER_RESOURCE -> 16;
                case RAID_AREA, DESTROY_STRUCTURE -> 12;
                default -> 1;
            };
        }

        private Material resolveMaterialFromCategory(ResourceCategory cat, Material hint, Material fallback) {
            if (hint != null) return hint;
            if (cat == null) return fallback;
            return switch (cat) {
                case STONE -> Material.COBBLESTONE;
                case WOOD -> Material.OAK_PLANKS;
                case ORE -> Material.RAW_IRON;
                case FOOD -> Material.BREAD;
                case SPECIAL -> fallback;
            };
        }

        public void submitTask(BotMindState state, BotTask incoming, long now) {
            if (state == null || incoming == null) return;

            BotTask currentActive = getActiveTask(state);
            if (currentActive != null && currentActive.id != incoming.id) {
                if (incoming.priority.weight() > currentActive.priority.weight()) {
                    currentActive.status = TaskStatus.PAUSED;
                    currentActive.pausedAtMs = now;
                    state.previousTaskSummary = currentActive.description;
                    state.recordThought("Поставив на паузу завдання \"" + currentActive.description + "\" заради вищого пріоритету");
                } else if (incoming.priority.weight() == currentActive.priority.weight()
                        && (incoming.type == TaskType.MOVE_TO_POINT || incoming.type == TaskType.FOLLOW_LEADER
                        || incoming.type == TaskType.BUILD_STRUCTURE || incoming.type == TaskType.EXPAND_SHELTER)) {
                    currentActive.status = TaskStatus.CANCELLED;
                    state.completedOrFailedHistory.add("[CANCELLED] " + currentActive.description);
                } else {
                    incoming.status = TaskStatus.WAITING;
                    state.tasks.add(incoming);
                    state.markDirty();
                    return;
                }
            }

            incoming.status = TaskStatus.ACTIVE;
            state.tasks.add(incoming);
            state.currentPlan = incoming.description;
            state.markDirty();
        }

        public BotTask getActiveTask(BotMindState state) {
            for (BotTask t : state.tasks) {
                if (t.status == TaskStatus.ACTIVE) {
                    return t;
                }
            }
            return null;
        }

        public BotTask ensureActiveTask(BotMindState state, Player leader, long now) {
            BotTask active = getActiveTask(state);
            if (active != null) {
                return active;
            }

            BotTask bestWaiting = null;
            for (BotTask t : state.tasks) {
                if (t.status == TaskStatus.WAITING || t.status == TaskStatus.PAUSED) {
                    if (bestWaiting == null || t.priority.weight() > bestWaiting.priority.weight()) {
                        bestWaiting = t;
                    }
                }
            }

            if (bestWaiting != null) {
                bestWaiting.status = TaskStatus.ACTIVE;
                state.currentPlan = bestWaiting.description;
                state.markDirty();
                return bestWaiting;
            }

            if (leader != null && leader.isOnline() && leader.getWorld().equals(state.currentLocation.getWorld())) {
                BotTask follow = new BotTask(
                        UUID.randomUUID(), TaskType.FOLLOW_LEADER, TaskPriority.LOW,
                        "Супровід лідера " + leader.getName(),
                        null, leader.getLocation().clone(), leader.getUniqueId(), null, 1, now);
                follow.status = TaskStatus.ACTIVE;
                state.tasks.add(follow);
                state.currentPlan = follow.description;
                return follow;
            }

            return null;
        }

        public void completeTask(BotMindState state, BotTask task, long now) {
            if (task == null) return;
            task.status = TaskStatus.COMPLETED;
            state.previousTaskSummary = task.description;
            state.completedOrFailedHistory.add("[COMPLETED] " + task.description);
            state.tasks.remove(task);
            state.recordThought("Завершив завдання: " + task.description);
            state.markDirty();
        }

        public void failTask(BotMindState state, BotTask task, String reason) {
            if (task == null) return;
            task.status = TaskStatus.FAILED;
            state.previousTaskSummary = task.description;
            state.completedOrFailedHistory.add("[FAILED: " + reason + "] " + task.description);
            state.recordProblem("Не вдалося виконати \"" + task.description + "\": " + reason);
            state.tasks.remove(task);
            state.markDirty();
        }

        public void resumePausedTasks(BotMindState state, long now) {
            if (getActiveTask(state) != null) return;
            for (BotTask t : state.tasks) {
                if (t.status == TaskStatus.PAUSED) {
                    t.status = TaskStatus.ACTIVE;
                    state.currentPlan = t.description;
                    state.recordThought("Відновив призупинене завдання: " + t.description + " (прогрес " + t.completedQuantity + "/" + t.targetQuantity + ")");
                    state.markDirty();
                    return;
                }
            }
        }

        public List<String> describeTasksByStatus(BotMindState state, TaskStatus... statuses) {
            Set<TaskStatus> set = Set.of(statuses);
            List<String> out = new ArrayList<>();
            for (BotTask t : state.tasks) {
                if (set.contains(t.status)) {
                    out.add(t.formatCompact());
                }
            }
            return out;
        }

        public List<String> describePreviousTasks(BotMindState state) {
            List<String> out = new ArrayList<>(state.completedOrFailedHistory);
            if (!"NONE".equals(state.previousTaskSummary) && out.isEmpty()) {
                out.add(state.previousTaskSummary);
            }
            return out;
        }
    }

    // =========================================================================
    // НАВІГАЦІЯ ЗЕМЛЕЮ, ОБХІД ПЕРЕШКОД ТА АНТИ-ЗАСТРЯГАННЯ
    // =========================================================================

    public static final class GroundNavigationEngine {

        public boolean moveToward(LivingEntity entity,
                                  BotMindState state,
                                  Location destination,
                                  List<BotMindState> neighbors,
                                  double baseSpeed,
                                  long now) {
            if (entity == null || destination == null || destination.getWorld() == null) {
                return false;
            }
            World world = entity.getWorld();
            if (!destination.getWorld().equals(world)) {
                return false;
            }

            Location current = entity.getLocation();
            double dx = destination.getX() - current.getX();
            double dz = destination.getZ() - current.getZ();
            double horizDistSq = dx * dx + dz * dz;

            if (horizDistSq <= 1.35 * 1.35) {
                stopHorizontal(entity);
                state.currentPath.clear();
                state.stuckCounter = 0;
                return true;
            }

            // Детектор застрягання
            if (state.lastProgressCheckLoc == null || !state.lastProgressCheckLoc.getWorld().equals(world)) {
                state.lastProgressCheckLoc = current.clone();
                state.lastProgressCheckMs = now;
            } else if (now - state.lastProgressCheckMs >= 800L) {
                double movedSq = current.distanceSquared(state.lastProgressCheckLoc);
                state.lastProgressCheckLoc = current.clone();
                state.lastProgressCheckMs = now;
                if (movedSq < 0.35 * 0.35) {
                    state.stuckCounter++;
                    handleStuckRecovery(entity, state, destination, neighbors, now);
                } else {
                    state.stuckCounter = 0;
                    state.repathAttempts = 0;
                }
            }

            Location waypoint = nextWaypoint(world, current, destination, state, now);
            Vector dir = waypoint.toVector().subtract(current.toVector());
            dir.setY(0.0);

            // Розподіл дистанції між бійцями, щоб не збивалися в одну купу
            for (BotMindState other : neighbors) {
                if (other.currentLocation == null || !other.currentLocation.getWorld().equals(world)) continue;
                Vector away = current.toVector().subtract(other.currentLocation.toVector());
                away.setY(0.0);
                double dSq = away.lengthSquared();
                double minDist = Math.max(1.5, state.personalSpacing * 0.75);
                if (dSq > 0.0001 && dSq < minDist * minDist) {
                    double dist = Math.sqrt(dSq);
                    double push = (minDist - dist) / minDist;
                    dir.add(away.normalize().multiply(push * 0.65));
                }
            }

            if (dir.lengthSquared() < 0.0001) {
                dir = new Vector(dx, 0.0, dz);
            }
            Vector norm = dir.normalize();

            // Перевірка блоку прямо по курсу: двері, сходинка, яма або лава
            Block frontBlock = current.clone().add(norm.clone().multiply(0.85)).getBlock();
            Block aboveFront = frontBlock.getRelative(BlockFace.UP);

            if (state.canOpenDoors && tryOpenDoorIfPresent(frontBlock, aboveFront)) {
                state.recordThought("Відчинив двері на маршруті");
            }

            boolean needJump = false;
            if (!isPassableBlock(frontBlock) || !isPassableBlock(aboveFront)) {
                // Пробуємо обійти під кутом або підстрибнути на 1 блок
                if (entity.isOnGround() && isPassableBlock(frontBlock.getRelative(BlockFace.UP, 2))) {
                    needJump = true;
                } else {
                    norm = pickSidestepDirection(world, current, destination, norm);
                }
            } else {
                // Перевірка прірви / лави попереду
                Block aheadGround = findSupportBelow(world, current.clone().add(norm.clone().multiply(1.1)));
                if (aheadGround == null || isHazardBlock(aheadGround, state)) {
                    norm = pickSidestepDirection(world, current, destination, norm);
                }
            }

            double vy = entity.getVelocity().getY();
            if (needJump && entity.isOnGround()) {
                vy = 0.44;
            }

            Vector moveVel = norm.multiply(baseSpeed);
            entity.setVelocity(new Vector(moveVel.getX(), vy, moveVel.getZ()));

            // Плавний поворот погляду у напрямку руху
            Vector lookVec = norm.clone().setY(0.05);
            if (lookVec.lengthSquared() > 0.0001) {
                Location lookLoc = current.clone().setDirection(lookVec);
                entity.setRotation(lookLoc.getYaw(), lookLoc.getPitch());
            }

            return false;
        }

        private void handleStuckRecovery(LivingEntity entity,
                                        BotMindState state,
                                        Location destination,
                                        List<BotMindState> neighbors,
                                        long now) {
            state.repathAttempts++;
            state.currentPath.clear();

            Block front = entity.getLocation().clone().add(entity.getLocation().getDirection().setY(0).normalize().multiply(0.8)).getBlock();
            if (state.canOpenDoors) {
                tryOpenDoorIfPresent(front, front.getRelative(BlockFace.UP));
            }

            if (entity.isOnGround()) {
                Vector sidestep = pickSidestepDirection(entity.getWorld(), entity.getLocation(), destination,
                        entity.getLocation().getDirection().setY(0));
                entity.setVelocity(sidestep.multiply(0.35).setY(0.45));
            }

            if (state.stuckCounter >= 3) {
                state.recordProblem("Виявлено застрягання біля " + shortCoords(entity.getLocation()) + ", шукаю обхідний маршрут");
                state.recordThought("Змінюю траєкторію обходу перешкоди (спроба #" + state.repathAttempts + ")");
                state.stuckCounter = 0;
            }

            if (state.repathAttempts >= 6) {
                state.recordProblem("Маршрут до " + shortCoords(destination) + " ускладнений, потрібна корекція позиції");
                state.repathAttempts = 0;
            }
        }

        private Location nextWaypoint(World world, Location current, Location destination, BotMindState state, long now) {
            if (state.currentPath.isEmpty()
                    || state.navDestination == null
                    || !state.navDestination.getWorld().equals(world)
                    || state.navDestination.distanceSquared(destination) > 4.0) {
                state.navDestination = destination.clone();
                state.currentPath.clear();
                List<Location> computed = computeLocalGridPath(world, current, destination, state);
                state.currentPath.addAll(computed);
            }

            while (!state.currentPath.isEmpty()) {
                Location head = state.currentPath.peekFirst();
                if (current.distanceSquared(head) <= 1.2 * 1.2) {
                    state.currentPath.pollFirst();
                } else {
                    return head;
                }
            }
            return destination;
        }

        /**
         * Локальний пошук шляху по землі (A* по горизонтальній сітці з перевіркою висоти та небезпек).
         */
        private List<Location> computeLocalGridPath(World world, Location start, Location goal, BotMindState state) {
            int sx = start.getBlockX();
            int sz = start.getBlockZ();
            int gx = goal.getBlockX();
            int gz = goal.getBlockZ();

            int maxRadius = 14;
            if (Math.abs(gx - sx) > maxRadius || Math.abs(gz - sz) > maxRadius) {
                int stepX = Integer.compare(gx - sx, 0) * Math.min(Math.abs(gx - sx), maxRadius);
                int stepZ = Integer.compare(gz - sz, 0) * Math.min(Math.abs(gz - sz), maxRadius);
                gx = sx + stepX;
                gz = sz + stepZ;
            }

            record GridNode(int x, int z) {}
            Map<GridNode, GridNode> cameFrom = new HashMap<>();
            Map<GridNode, Double> gScore = new HashMap<>();
            PriorityQueue<GridNode> open = new PriorityQueue<>(Comparator.comparingDouble(n -> gScore.getOrDefault(n, Double.POSITIVE_INFINITY) + heuristic(n.x, n.z, gx, gz)));

            GridNode startNode = new GridNode(sx, sz);
            GridNode goalNode = new GridNode(gx, gz);
            gScore.put(startNode, 0.0);
            open.add(startNode);

            Set<GridNode> closed = new HashSet<>();
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            int iterations = 0;

            while (!open.isEmpty() && iterations++ < 250) {
                GridNode curr = open.poll();
                if (curr.equals(goalNode)) {
                    return reconstructPath(world, cameFrom, curr, start.getY());
                }
                if (!closed.add(curr)) continue;

                for (int[] d : dirs) {
                    GridNode next = new GridNode(curr.x + d[0], curr.z + d[1]);
                    if (closed.contains(next)) continue;
                    if (Math.abs(next.x - sx) > maxRadius || Math.abs(next.z - sz) > maxRadius) continue;

                    double stepCost = (d[0] != 0 && d[1] != 0) ? 1.414 : 1.0;
                    if (!isWalkableColumn(world, next.x, next.z, start.getBlockY(), state)) {
                        stepCost += 6.0;
                    }

                    double tentativeG = gScore.getOrDefault(curr, Double.POSITIVE_INFINITY) + stepCost;
                    if (tentativeG < gScore.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                        cameFrom.put(next, curr);
                        gScore.put(next, tentativeG);
                        open.remove(next);
                        open.add(next);
                    }
                }
            }

            List<Location> fallback = new ArrayList<>();
            fallback.add(goal.clone());
            return fallback;
        }

        private List<Location> reconstructPath(World world, Map<GridNode, GridNode> cameFrom, GridNode end, double refY) {
            List<Location> path = new ArrayList<>();
            GridNode curr = end;
            while (curr != null) {
                double y = resolveGroundY(world, curr.x + 0.5, curr.z + 0.5, refY);
                path.add(new Location(world, curr.x + 0.5, y, curr.z + 0.5));
                curr = cameFrom.get(curr);
            }
            Collections.reverse(path);
            if (!path.isEmpty()) {
                path.remove(0);
            }
            return path;
        }

        private double heuristic(int x, int z, int gx, int gz) {
            return Math.hypot(gx - x, gz - z);
        }

        private boolean isWalkableColumn(World world, int x, int z, int refY, BotMindState state) {
            int y = Location.locToBlock(resolveGroundY(world, x + 0.5, z + 0.5, refY));
            Block feet = world.getBlockAt(x, y, z);
            Block head = world.getBlockAt(x, y + 1, z);
            Block below = world.getBlockAt(x, y - 1, z);
            if (!isPassableBlock(feet) || !isPassableBlock(head)) {
                return false;
            }
            return !isHazardBlock(below, state) && !isHazardBlock(feet, state);
        }

        private Vector pickSidestepDirection(World world, Location current, Location destination, Vector forward) {
            Vector base = forward.lengthSquared() > 0.001 ? forward.clone().normalize() : new Vector(1, 0, 0);
            double[] angles = {Math.toRadians(45), Math.toRadians(-45), Math.toRadians(90), Math.toRadians(-90)};
            for (double ang : angles) {
                double cos = Math.cos(ang);
                double sin = Math.sin(ang);
                Vector cand = new Vector(
                        base.getX() * cos - base.getZ() * sin,
                        0.0,
                        base.getX() * sin + base.getZ() * cos
                ).normalize();
                Block probe = current.clone().add(cand.clone().multiply(1.1)).getBlock();
                if (isPassableBlock(probe) && isPassableBlock(probe.getRelative(BlockFace.UP))) {
                    return cand;
                }
            }
            return base.multiply(-1.0);
        }

        private boolean tryOpenDoorIfPresent(Block b1, Block b2) {
            for (Block b : new Block[]{b1, b2}) {
                if (b == null) continue;
                BlockData data = b.getBlockData();
                if (data instanceof Openable openable && !openable.isOpen()) {
                    openable.setOpen(true);
                    b.setBlockData(openable);
                    b.getWorld().playSound(b.getLocation(), Sound.BLOCK_WOODEN_DOOR_OPEN, 0.8f, 1.0f);
                    return true;
                }
            }
            return false;
        }

        private Block findSupportBelow(World world, Location loc) {
            int bx = loc.getBlockX();
            int bz = loc.getBlockZ();
            int startY = loc.getBlockY();
            for (int y = startY; y >= Math.max(world.getMinHeight(), startY - 4); y--) {
                Block b = world.getBlockAt(bx, y, bz);
                if (!b.isPassable() || b.isLiquid()) {
                    return b;
                }
            }
            return null;
        }

        private boolean isPassableBlock(Block block) {
            if (block == null) return false;
            Material m = block.getType();
            if (m == Material.LAVA) return false;
            return block.isPassable();
        }

        private boolean isHazardBlock(Block block, BotMindState state) {
            if (block == null) return false;
            Material m = block.getType();
            if (state.avoidLava && (m == Material.LAVA || m == Material.MAGMA_BLOCK || m == Material.CAMPFIRE || m == Material.SOUL_CAMPFIRE)) {
                return true;
            }
            return m == Material.CACTUS || m == Material.SWEET_BERRY_BUSH || m == Material.FIRE || m == Material.SOUL_FIRE;
        }

        public double resolveGroundY(World world, double x, double z, double referenceY) {
            int bx = Location.locToBlock(x);
            int bz = Location.locToBlock(z);
            int startY = Math.min(world.getMaxHeight() - 1, Math.max(world.getMinHeight(), Location.locToBlock(referenceY) + 2));
            int minY = Math.max(world.getMinHeight(), startY - 12);
            for (int y = startY; y >= minY; y--) {
                Block b = world.getBlockAt(bx, y, bz);
                if (!b.isPassable() && !b.isLiquid()) {
                    return y + 1.0;
                }
            }
            return referenceY;
        }

        public Location computeFormationSlot(Location leaderLoc, int index, int totalCount, double spacing) {
            int cols = Math.max(1, (int) Math.ceil(Math.sqrt(Math.max(1, totalCount))));
            int row = index / cols;
            int col = index % cols;
            double centeredCol = col - (cols - 1) / 2.0;

            double yawRad = Math.toRadians(leaderLoc.getYaw());
            Vector back = new Vector(Math.sin(yawRad), 0.0, -Math.cos(yawRad)).normalize();
            Vector right = new Vector(-back.getZ(), 0.0, back.getX()).normalize();

            double distBack = 2.4 + row * Math.max(1.8, spacing);
            double distSide = centeredCol * Math.max(1.8, spacing);

            Location slot = leaderLoc.clone()
                    .add(back.multiply(distBack))
                    .add(right.multiply(distSide));
            if (slot.getWorld() != null) {
                slot.setY(resolveGroundY(slot.getWorld(), slot.getX(), slot.getZ(), leaderLoc.getY()));
            }
            return slot;
        }

        private void stopHorizontal(LivingEntity entity) {
            Vector v = entity.getVelocity();
            entity.setVelocity(new Vector(0.0, v.getY(), 0.0));
        }

        private String shortCoords(Location l) {
            if (l == null) return "(0,0,0)";
            return "(" + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ() + ")";
        }
    }

    // =========================================================================
    // ПРОФЕСІЇ, ЛОГІКА БЛОКІВ/ПРЕДМЕТІВ ТА БОЙОВА СИСТЕМА
    // =========================================================================

    public final class ProfessionBehaviorEngine {

        public boolean stepCombat(LivingEntity entity,
                                  Player leader,
                                  BotMindState state,
                                  BotTask task,
                                  List<BotMindState> neighbors,
                                  long now) {
            LivingEntity target = resolveTarget(entity, task, state);
            if (target == null) {
                if (task.type == TaskType.DEFEND_LEADER && leader != null && leader.isOnline()) {
                    target = findThreatNear(leader.getLocation(), entity, state.engageRange);
                }
            }
            if (target == null) {
                state.currentTargetId = null;
                state.currentTargetSummary = "NONE";
                return false;
            }

            state.currentTargetId = target.getUniqueId();
            state.currentTargetSummary = target.getName();
            equipBestCombatItem(entity, state, target);

            double distSq = entity.getLocation().distanceSquared(target.getLocation());
            double preferredRange = 2.7;

            if (distSq > preferredRange * preferredRange) {
                navigationEngine.moveToward(entity, state, target.getLocation(), neighbors, 0.34, now);
            } else {
                Vector v = entity.getVelocity();
                entity.setVelocity(new Vector(0.0, v.getY(), 0.0));
                faceLocation(entity, target.getEyeLocation());

                if (now - state.lastAttackMs >= 650L) {
                    state.lastAttackMs = now;
                    entity.swingMainHand();
                    double dmg = computeMeleeDamage(state);
                    target.damage(dmg, entity);
                    state.lastActionSummary = "ATTACK:" + target.getName();
                    state.recordThought("Атакував ціль " + target.getName() + " (" + dmg + " шкоди)");
                }
            }
            return true;
        }

        public boolean stepTaskOrAutonomous(LivingEntity entity,
                                          Player leader,
                                          BotMindState state,
                                          BotTask task,
                                          int squadCount,
                                          int squadIndex,
                                          List<BotMindState> neighbors,
                                          long now) {
            if (task == null) {
                return stepAutonomousByProfession(entity, leader, state, neighbors, now);
            }

            return switch (task.type) {
                case MOVE_TO_POINT -> {
                    Location dest = task.targetLocation != null ? task.targetLocation : state.currentLocation;
                    boolean arrived = navigationEngine.moveToward(entity, state, dest, neighbors, 0.31, now);
                    if (arrived) {
                        state.lastActionSummary = "ARRIVED:" + task.description;
                    }
                    yield arrived;
                }
                case FOLLOW_LEADER -> {
                    if (leader == null || !leader.isOnline() || !leader.getWorld().equals(entity.getWorld())) {
                        yield stepAutonomousByProfession(entity, leader, state, neighbors, now);
                    }
                    Location slot = navigationEngine.computeFormationSlot(
                            leader.getLocation(), squadIndex, Math.max(1, squadCount), state.personalSpacing);
                    navigationEngine.moveToward(entity, state, slot, neighbors, 0.32, now);
                    yield false;
                }
                case BUILD_STRUCTURE, EXPAND_SHELTER -> stepBuilderTask(entity, leader, state, task, neighbors, now);
                case RAID_OBJECTIVE -> stepRaiderTask(entity, leader, state, task, neighbors, now);
                case GATHER_RESOURCES -> stepGathererTask(entity, leader, state, task, neighbors, now);
                case DELIVER_ITEMS -> stepDeliverTask(entity, leader, state, task, neighbors, now);
                case PATROL_AREA -> stepAutonomousByProfession(entity, leader, state, neighbors, now);
                case COMBAT_TARGET, DEFEND_LEADER -> false;
            };
        }

        private boolean stepBuilderTask(LivingEntity entity,
                                        Player leader,
                                        BotMindState state,
                                        BotTask task,
                                        List<BotMindState> neighbors,
                                        long now) {
            if (task.completedQuantity >= task.targetQuantity) {
                return true;
            }
            if (now - state.lastWorkStepMs < 550L) {
                return false;
            }
            state.lastWorkStepMs = now;

            Material buildMat = pickBuilderMaterial(state, task.targetMaterial);
            if (buildMat == null || state.getItemCount(buildMat) <= 0) {
                Material fallback = task.targetMaterial != null ? task.targetMaterial : Material.COBBLESTONE;
                state.recordNeed("Потрібен матеріал для будівництва: " + fallback.name());
                commEngine.requestResourceFromPeers(state, fallback, Math.max(16, task.targetQuantity - task.completedQuantity),
                        neighbors, now);
                return false;
            }

            if (task.planPoints.isEmpty()) {
                Location origin = task.targetLocation != null ? task.targetLocation.clone() : entity.getLocation().clone();
                Vector dir = origin.getDirection().setY(0);
                if (dir.lengthSquared() < 0.01) dir = new Vector(0, 0, 1);
                dir.normalize();
                int count = Math.min(32, task.targetQuantity);
                for (int i = 0; i < count; i++) {
                    int row = i / 8;
                    int col = (i % 8) - 3;
                    Vector side = new Vector(-dir.getZ(), 0, dir.getX()).multiply(col);
                    Location spot = origin.clone().add(dir.clone().multiply(2 + row)).add(side);
                    spot.setY(navigationEngine.resolveGroundY(entity.getWorld(), spot.getX(), spot.getZ(), origin.getY()));
                    task.planPoints.add(spot);
                }
            }

            if (task.progressCursor >= task.planPoints.size()) {
                return true;
            }

            Location spot = task.planPoints.get(task.progressCursor);
            if (entity.getLocation().distanceSquared(spot) > 3.2 * 3.2) {
                navigationEngine.moveToward(entity, state, spot, neighbors, 0.30, now);
                return false;
            }

            Block targetBlock = spot.getBlock();
            if (targetBlock.getType() == Material.LAVA) {
                targetBlock.setType(buildMat, false);
            } else if (targetBlock.isPassable() && !targetBlock.isLiquid()) {
                targetBlock.setType(buildMat, false);
            }

            if (state.consumeItem(buildMat, 1)) {
                task.completedQuantity++;
                task.progressCursor++;
                state.lastActionSummary = "BUILT:" + buildMat.name() + " (" + task.completedQuantity + "/" + task.targetQuantity + ")";
                entity.swingMainHand();
            } else {
                task.progressCursor++;
            }

            return task.completedQuantity >= task.targetQuantity;
        }

        private boolean stepRaiderTask(LivingEntity entity,
                                       Player leader,
                                       BotMindState state,
                                       BotTask task,
                                       List<BotMindState> neighbors,
                                       long now) {
            if (task.completedQuantity >= task.targetQuantity) {
                return true;
            }
            Location dest = task.targetLocation != null ? task.targetLocation : entity.getLocation();
            if (entity.getLocation().distanceSquared(dest) > 4.5 * 4.5) {
                navigationEngine.moveToward(entity, state, dest, neighbors, 0.33, now);
                return false;
            }

            if (now - state.lastWorkStepMs < 600L) {
                return false;
            }
            state.lastWorkStepMs = now;

            Block breakable = findBreakableRaiderBlock(entity.getLocation(), leader, 4);
            if (breakable != null) {
                Material type = breakable.getType();
                if (type == Material.TNT) {
                    breakable.setType(Material.AIR);
                    entity.getWorld().spawn(breakable.getLocation().add(0.5, 0.5, 0.5), TNTPrimed.class);
                } else {
                    breakable.breakNaturally();
                    state.addItem(type, 1);
                }
                task.completedQuantity++;
                state.lastActionSummary = "RAID_BREAK:" + type.name();
                entity.swingMainHand();
            } else {
                task.completedQuantity++;
            }

            return task.completedQuantity >= task.targetQuantity;
        }

        private boolean stepGathererTask(LivingEntity entity,
                                         Player leader,
                                         BotMindState state,
                                         BotTask task,
                                         List<BotMindState> neighbors,
                                         long now) {
            if (task.completedQuantity >= task.targetQuantity) {
                return true;
            }
            if (now - state.lastWorkStepMs < 650L) {
                return false;
            }
            state.lastWorkStepMs = now;

            Material targetMat = task.targetMaterial != null ? task.targetMaterial : Material.COBBLESTONE;
            Block found = findResourceBlockNearby(entity.getLocation(), targetMat, 6);
            if (found != null) {
                if (entity.getLocation().distanceSquared(found.getLocation()) > 3.5 * 3.5) {
                    navigationEngine.moveToward(entity, state, found.getLocation(), neighbors, 0.30, now);
                    return false;
                }
                Material dropMat = found.getType() == Material.OAK_LOG ? Material.OAK_LOG
                        : (found.getType() == Material.IRON_ORE || found.getType() == Material.DEEPSLATE_IRON_ORE ? Material.RAW_IRON : targetMat);
                found.breakNaturally();
                state.addItem(dropMat, 1);
                task.completedQuantity++;
                state.lastActionSummary = "GATHERED:" + dropMat.name() + " (" + task.completedQuantity + "/" + task.targetQuantity + ")";
                entity.swingMainHand();
            } else {
                // Огляд території або збір впалих предметів поблизу
                for (Entity ent : entity.getNearbyEntities(5.0, 3.0, 5.0)) {
                    if (ent instanceof Item itemEnt && itemEnt.isValid()) {
                        Material m = itemEnt.getItemStack().getType();
                        int amt = itemEnt.getItemStack().getAmount();
                        state.addItem(m, amt);
                        itemEnt.remove();
                        task.completedQuantity += amt;
                        return task.completedQuantity >= task.targetQuantity;
                    }
                }
                Location wander = nextAutonomousWanderPoint(entity.getLocation(), state);
                navigationEngine.moveToward(entity, state, wander, neighbors, 0.27, now);
            }

            return task.completedQuantity >= task.targetQuantity;
        }

        private boolean stepDeliverTask(LivingEntity entity,
                                        Player leader,
                                        BotMindState state,
                                        BotTask task,
                                        List<BotMindState> neighbors,
                                        long now) {
            if (leader == null || !leader.isOnline() || !leader.getWorld().equals(entity.getWorld())) {
                return true;
            }
            if (entity.getLocation().distanceSquared(leader.getLocation()) > 3.0 * 3.0) {
                navigationEngine.moveToward(entity, state, leader.getLocation(), neighbors, 0.32, now);
                return false;
            }
            Material mat = task.targetMaterial != null ? task.targetMaterial : Material.OAK_LOG;
            int have = state.getItemCount(mat);
            int give = Math.min(have, Math.max(1, task.targetQuantity - task.completedQuantity));
            if (give > 0 && state.consumeItem(mat, give)) {
                leader.getInventory().addItem(new ItemStack(mat, give));
                task.completedQuantity += give;
                state.lastActionSummary = "DELIVERED:" + mat.name() + "x" + give;
            }
            return true;
        }

        private boolean stepAutonomousByProfession(LivingEntity entity,
                                                   Player leader,
                                                   BotMindState state,
                                                   List<BotMindState> neighbors,
                                                   long now) {
            if (state.profession == BotProfession.PVP_NULL) {
                LivingEntity threat = findThreatNear(entity.getLocation(), entity, state.engageRange);
                if (threat != null) {
                    BotTask t = new BotTask(UUID.randomUUID(), TaskType.COMBAT_TARGET, TaskPriority.HIGH,
                            "Знищення загрози " + threat.getName(), BotProfession.PVP_NULL,
                            threat.getLocation().clone(), threat.getUniqueId(), null, 1, now);
                    taskScheduler.submitTask(state, t, now);
                    return false;
                }
            }
            Location roam = nextAutonomousWanderPoint(entity.getLocation(), state);
            navigationEngine.moveToward(entity, state, roam, neighbors, 0.25, now);
            return false;
        }

        private Location nextAutonomousWanderPoint(Location current, BotMindState state) {
            double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
            double dist = 4.0 + ThreadLocalRandom.current().nextDouble() * 5.0;
            double x = current.getX() + Math.cos(angle) * dist;
            double z = current.getZ() + Math.sin(angle) * dist;
            double y = navigationEngine.resolveGroundY(current.getWorld(), x, z, current.getY());
            return new Location(current.getWorld(), x, y, z);
        }

        private LivingEntity resolveTarget(LivingEntity self, BotTask task, BotMindState state) {
            if (task.targetEntityId != null) {
                Entity e = Bukkit.getEntity(task.targetEntityId);
                if (e instanceof LivingEntity le && le.isValid() && !le.isDead() && !le.getUniqueId().equals(self.getUniqueId())) {
                    return le;
                }
            }
            return findThreatNear(self.getLocation(), self, state.engageRange);
        }

        private LivingEntity findThreatNear(Location center, LivingEntity self, double radius) {
            if (center == null || center.getWorld() == null) return null;
            LivingEntity best = null;
            double bestDistSq = radius * radius;
            for (Entity e : center.getWorld().getNearbyEntities(center, radius, radius * 0.5, radius)) {
                if (!(e instanceof LivingEntity le)) continue;
                if (le.getUniqueId().equals(self.getUniqueId())) continue;
                if (le instanceof Player) continue;
                if (brainsByEntityId.containsKey(le.getUniqueId())) continue;
                if (!le.isValid() || le.isDead()) continue;
                double dSq = le.getLocation().distanceSquared(center);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    best = le;
                }
            }
            return best;
        }

        private void equipBestCombatItem(LivingEntity entity, BotMindState state, LivingEntity target) {
            EntityEquipment eq = entity.getEquipment();
            if (eq == null) return;
            if (state.useShield && target.getLocation().distanceSquared(entity.getLocation()) > 3.5 * 3.5 && state.getItemCount(Material.SHIELD) > 0) {
                eq.setItemInOffHand(new ItemStack(Material.SHIELD, 1));
            }
            if (state.getItemCount(Material.DIAMOND_SWORD) > 0) {
                eq.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD, 1));
            } else if (state.getItemCount(Material.IRON_SWORD) > 0) {
                eq.setItemInMainHand(new ItemStack(Material.IRON_SWORD, 1));
            }
        }

        private double computeMeleeDamage(BotMindState state) {
            if (state.getItemCount(Material.DIAMOND_SWORD) > 0) return 7.5;
            if (state.getItemCount(Material.IRON_SWORD) > 0) return 6.0;
            return 4.0;
        }

        private Material pickBuilderMaterial(BotMindState state, Material preferred) {
            if (preferred != null && state.getItemCount(preferred) > 0) return preferred;
            if (state.getItemCount(Material.COBBLESTONE) > 0) return Material.COBBLESTONE;
            if (state.getItemCount(Material.OAK_PLANKS) > 0) return Material.OAK_PLANKS;
            if (state.getItemCount(Material.STONE) > 0) return Material.STONE;
            return null;
        }

        private Block findBreakableRaiderBlock(Location center, Player leader, int radius) {
            World w = center.getWorld();
            if (w == null) return null;
            int bx = center.getBlockX();
            int by = center.getBlockY();
            int bz = center.getBlockZ();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = 0; dy <= 2; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        Block b = w.getBlockAt(bx + dx, by + dy, bz + dz);
                        if (leader != null && leader.getWorld().equals(w) && b.getLocation().distanceSquared(leader.getLocation()) < 5.0 * 5.0) {
                            continue;
                        }
                        Material m = b.getType();
                        if (m == Material.AIR || m == Material.BEDROCK || m == Material.WATER || m == Material.LAVA) continue;
                        if (Tag.PLANKS.isTagged(m) || Tag.LOGS.isTagged(m) || Tag.FENCES.isTagged(m) || m == Material.COBBLESTONE || m == Material.TNT) {
                            return b;
                        }
                    }
                }
            }
            return null;
        }

        private Block findResourceBlockNearby(Location center, Material targetMat, int radius) {
            World w = center.getWorld();
            if (w == null) return null;
            int bx = center.getBlockX();
            int by = center.getBlockY();
            int bz = center.getBlockZ();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -2; dy <= 3; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        Block b = w.getBlockAt(bx + dx, by + dy, bz + dz);
                        Material m = b.getType();
                        if (targetMat == Material.OAK_LOG && Tag.LOGS.isTagged(m)) return b;
                        if ((targetMat == Material.RAW_IRON || targetMat == Material.IRON_INGOT)
                                && (m == Material.IRON_ORE || m == Material.DEEPSLATE_IRON_ORE)) return b;
                        if (m == targetMat) return b;
                    }
                }
            }
            return null;
        }

        private void faceLocation(LivingEntity entity, Location target) {
            Vector dir = target.toVector().subtract(entity.getEyeLocation().toVector());
            if (dir.lengthSquared() > 0.0001) {
                Location look = entity.getLocation().clone().setDirection(dir);
                entity.setRotation(look.getYaw(), look.getPitch());
            }
        }
    }

    // =========================================================================
    // СПІЛКУВАННЯ ТА ОБМІН РЕСУРСАМИ МІЖ БОТАМИ
    // =========================================================================

    public final class InterBotCommunicationEngine {

        public void tickCollaboration(BotMindState state, Player leader, List<BotMindState> neighbors, long now) {
            if (now - state.lastCommMs < 7_000L) return;

            if (state.profession == BotProfession.BUILDER_NULL && state.getItemCount(Material.COBBLESTONE) < 8) {
                requestResourceFromPeers(state, Material.COBBLESTONE, 24, neighbors, now);
            } else if (state.profession == BotProfession.PVP_NULL && state.getItemCount(Material.GOLDEN_APPLE) < 2) {
                requestResourceFromPeers(state, Material.GOLDEN_APPLE, 4, neighbors, now);
            }
        }

        public void requestResourceFromPeers(BotMindState requester,
                                             Material needed,
                                             int amount,
                                             List<BotMindState> neighbors,
                                             long now) {
            if (needed == null || amount <= 0) return;
            requester.lastCommMs = now;

            BotMindState donor = null;
            int bestSpare = 0;
            for (BotMindState peer : neighbors) {
                int spare = peer.getItemCount(needed) - 8;
                if (spare > bestSpare) {
                    bestSpare = spare;
                    donor = peer;
                }
            }

            if (donor == null) {
                for (BotMindState peer : brainsByName.values()) {
                    if (peer == requester || peer.entityId == null) continue;
                    int spare = peer.getItemCount(needed) - 8;
                    if (spare > bestSpare) {
                        bestSpare = spare;
                        donor = peer;
                    }
                }
            }

            if (donor != null && bestSpare > 0) {
                int transferAmt = Math.min(amount, bestSpare);
                String encodedReq = codec.encodeInterBotPacket(requester, donor, "REQUEST", needed.name(), transferAmt, 2, "Нестача ресурсу");
                requester.recordOutgoingRequest(encodedReq + " -> " + donor.botName + " (" + needed.name() + " x" + transferAmt + ")");

                if (donor.consumeItem(needed, transferAmt)) {
                    requester.addItem(needed, transferAmt);
                    String encodedGrant = codec.encodeInterBotPacket(donor, requester, "GRANT", needed.name(), transferAmt, 2, "Передано ресурс");
                    donor.recordInteraction("Передав " + needed.name() + " x" + transferAmt + " для " + requester.botName + " [" + encodedGrant + "]");
                    requester.recordInteraction("Отримав " + needed.name() + " x" + transferAmt + " від " + donor.botName + " [" + encodedGrant + "]");
                    sendLeaderFeedRussian(requester, leaderOrNull(requester),
                            "[Builder] Мне не хватает " + transferAmt + " ед. " + needed.name()
                                    + ". Запросил и получил у " + donor.botName + ".", now);
                }
            } else {
                String encodedNoRes = codec.encodeInterBotPacket(requester, null, "DENY", needed.name(), amount, 3, "Немає надлишку");
                requester.recordOutgoingRequest(encodedNoRes);
            }
        }

        private Player leaderOrNull(BotMindState state) {
            return state.leaderId != null ? Bukkit.getPlayer(state.leaderId) : null;
        }

        private void sendLeaderFeedRussian(BotMindState state, Player leader, String russianMessage, long now) {
            if (leader == null || !leader.isOnline()) return;
            if (now - state.lastLeaderReportMs < 8_000L) return;
            state.lastLeaderReportMs = now;
            leader.sendMessage(russianMessage);
        }
    }
}
