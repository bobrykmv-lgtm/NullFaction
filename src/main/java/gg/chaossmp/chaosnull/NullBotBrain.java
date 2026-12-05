package gg.chaossmp.chaosnull;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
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
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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
 * Центральний мозок ШІ-бійців фракції NULL (Minecraft 1.21.11 / Paper & LeafMC / Java 21).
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
    private final InterBotCommunicationEngine commEngine = new InterBotCommunicationEngine();
    private final AntiMaceEngine antiMaceEngine = new AntiMaceEngine();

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
                antiMaceEngine.clearForBot(state.botName);
                persistBotFiles(state, true);
            }
            brainsByEntityId.clear();
        }
    }

    private YamlConfiguration loadResourceYaml(String resourcePath) {
        InputStream stream = plugin.getResource(resourcePath);
        if (stream == null) return new YamlConfiguration();
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException ex) {
            plugin.getLogger().warning("Помилка читання ресурсу " + resourcePath + ": " + ex.getMessage());
            return new YamlConfiguration();
        }
    }

    private void copyResourceIfMissing(String resourcePath, File targetFile) {
        if (targetFile.exists()) return;
        InputStream stream = plugin.getResource(resourcePath);
        if (stream == null) return;
        try {
            File parent = targetFile.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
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
        if (brainsRootDir == null || !brainsRootDir.exists()) return;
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
            if (!profDir.exists()) profDir.mkdirs();

            File botDir = new File(profDir, cleanName);
            boolean alreadyExists = botDir.exists();
            BotMindState state = brainsByName.get(cleanName.toLowerCase(Locale.ROOT));

            if (state == null) {
                state = new BotMindState(cleanName, effectiveProf, botDir);
            } else {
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
                state.recordThought("Створено новий індивідуальний мозок та папку для " + state.botName);
                state.recordDecision("Активація професії " + state.profession.displayName(),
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

        antiMaceEngine.clearForBot(state.botName);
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
                if (child.isDirectory()) deleteDirectoryRecursively(child);
                else child.delete();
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
        return pool.get(0) + ThreadLocalRandom.current().nextInt(10, 999);
    }

    private void ensureBotFilesAndLoad(BotMindState state, LivingEntity entity) {
        if (!state.botFolder.exists()) state.botFolder.mkdirs();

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
        if (cfgFile.exists()) loadConfigOnly(state, cfgFile);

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
            state.recentThoughts.addAll(br.getStringList("recent-thoughts"));
            state.futurePlans.clear();
            state.futurePlans.addAll(br.getStringList("future-plans"));
            state.receivedOrders.clear();
            state.receivedOrders.addAll(br.getStringList("received-orders"));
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
        if (!force && !state.dirty && (now - state.lastSavedMs < persistIntervalMs)) return;

        synchronized (fileIoLock) {
            if (!state.botFolder.exists()) state.botFolder.mkdirs();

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
                if (tmpFile.exists()) tmpFile.delete();
            }
        }
    }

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
                if (st.entityId != null) targets.add(st);
            }
        }
        if (targets.isEmpty()) return ChatProcessingResult.ignored();
        targets.sort(Comparator.comparing(b -> b.botName, String.CASE_INSENSITIVE_ORDER));

        ParsedMessage parsed = chatEngine.analyzeMessage(leader, clean, targets, now);
        DigitalFrame encoded = codec.encodeFromParsedMessage(leader.getName(), parsed, now);
        DigitalFrame decoded = codec.decodeFrame(encoded.wireFormat());

        if (parsed.speechAct() == SpeechAct.CHAT && parsed.actionType() == ActionType.UNKNOWN) {
            for (BotMindState st : targets) {
                st.recordThought("Почув розмову лідера: \"" + clean + "\"");
                st.lastEncodedMessage = encoded.wireFormat();
                st.lastDecodedSummary = decoded.humanReadableSummary();
                st.markDirty();
            }
            return new ChatProcessingResult(false, encoded.wireFormat(), decoded.humanReadableSummary(), null, 0);
        }

        if (parsed.needsClarification()) {
            String clarification = chatEngine.buildClarificationQuestion(parsed);
            for (BotMindState st : targets) {
                st.recordProblem("Потребую уточнення для: \"" + clean + "\"");
                st.lastEncodedMessage = encoded.wireFormat();
                st.lastDecodedSummary = decoded.humanReadableSummary();
                st.markDirty();
            }
            return new ChatProcessingResult(true, encoded.wireFormat(), decoded.humanReadableSummary(), clarification, 0);
        }

        List<BotMindState> assignedBots = new ArrayList<>();
        for (BotMindState st : targets) {
            if (parsed.targetProfession() != null && st.profession != parsed.targetProfession()) continue;
            if (parsed.targetBotName() != null && !st.botName.equalsIgnoreCase(parsed.targetBotName())) continue;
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

            if (parsed.actionType() == ActionType.FREE_MODE_ON) {
                st.freeMode = true;
                st.recordDecision("Увімкнено вільний режим", "Наказ лідера");
                createdCount++;
            } else if (parsed.actionType() == ActionType.FREE_MODE_OFF) {
                st.freeMode = false;
                st.recordDecision("Вимкнено вільний режим — повернення в стрій", "Наказ лідера");
                createdCount++;
            } else if (parsed.actionType() == ActionType.DIG_DOWN) {
                st.diggingToBase = true;
                st.recordDecision("Копання вниз", "Наказ лідера");
                createdCount++;
            }

            BotTask task = taskScheduler.createTaskFromParsed(st, leader, parsed, now);
            if (task != null) {
                taskScheduler.submitTask(st, task, now);
                st.currentPlan = task.description;
                st.recordDecision("Прийнято завдання: " + task.description, decoded.humanReadableSummary());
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
                    UUID.randomUUID(), TaskType.COMBAT_TARGET, TaskPriority.HIGH,
                    "Атакувати ціль лідера: " + target.getName(),
                    st.profession, target.getLocation().clone(), target.getUniqueId(), null, 1, now
            );
            taskScheduler.submitTask(st, combatTask, now);
            st.currentTargetId = target.getUniqueId();
            st.currentTargetSummary = target.getName();
            st.recordSituation("Лідер атакував " + target.getName());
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
                        UUID.randomUUID(), TaskType.DEFEND_LEADER, TaskPriority.CRITICAL,
                        "Захистити лідера " + leader.getName(),
                        st.profession, loc, targetId, null, 1, now
                );
                taskScheduler.submitTask(st, defendTask, now);
            } else {
                BotTask active = taskScheduler.getActiveTask(st);
                if (active != null && active.priority.weight() < TaskPriority.HIGH.weight()) {
                    active.status = TaskStatus.PAUSED;
                    active.pausedAtMs = now;
                }
            }
            st.recordSituation("Напад на лідера " + leader.getName());
            st.markDirty();
        }
    }

    public void tickBot(LivingEntity entity,
                        Player leader,
                        int activeSquadCount,
                        int squadIndex,
                        boolean watchedByLeader,
                        long now) {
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

        List<BotMindState> neighbors = collectNearbyBots(entity, state);
        List<LivingEntity> nearbyLiving = AntiMaceEngine.collectNearbyLiving(entity, 8.0);

        // 1. Логіка антимейса (перехоплення гравців/суттностей з булавою, які падають зверху)
        if (antiMaceEngine.tickAntiMace(state, entity, nearbyLiving, now)) {
            return;
        }

        // 2. Міжботове спілкування та обмін ресурсами
        commEngine.tickCollaboration(state, leader, neighbors, now);

        // 3. Якщо увімкнено копання вниз
        if (state.diggingToBase) {
            if (stepDiggingDown(entity, state, now)) {
                return;
            }
        }

        // 4. Активне завдання або стрій/вільний режим
        BotTask activeTask = taskScheduler.ensureActiveTask(state, leader, now);
        if (activeTask != null && (activeTask.type == TaskType.COMBAT_TARGET || activeTask.type == TaskType.DEFEND_LEADER)) {
            boolean stillFighting = stepCombatTask(entity, leader, state, activeTask, neighbors, now);
            if (!stillFighting) {
                taskScheduler.completeTask(state, activeTask, now);
                taskScheduler.resumePausedTasks(state, now);
            }
            return;
        }

        if (activeTask != null && activeTask.type != TaskType.FOLLOW_LEADER) {
            boolean done = stepDirectedTask(entity, leader, state, activeTask, neighbors, now);
            if (done) {
                taskScheduler.completeTask(state, activeTask, now);
                taskScheduler.resumePausedTasks(state, now);
            }
            return;
        }

        if (!state.freeMode && leader != null && leader.isOnline() && leader.getWorld().equals(entity.getWorld())) {
            if (watchedByLeader) {
                Vector v = entity.getVelocity();
                entity.setVelocity(new Vector(0.0, v.getY(), 0.0));
                faceLocation(entity, leader.getEyeLocation());
                return;
            }
            Location slot = navigationEngine.computeFormationSlot(
                    leader.getLocation(), squadIndex, Math.max(1, activeSquadCount), state.personalSpacing, state.desiredRows);
            navigationEngine.moveToward(entity, state, slot, neighbors, 0.32, now);
            faceLocation(entity, leader.getEyeLocation());
        } else {
            Location roam = nextWanderPoint(entity.getLocation(), leader);
            navigationEngine.moveToward(entity, state, roam, neighbors, 0.25, now);
        }

        if (now - lastGlobalPersistMs >= persistIntervalMs) {
            lastGlobalPersistMs = now;
            for (BotMindState st : new ArrayList<>(brainsByName.values())) {
                persistBotFiles(st, false);
            }
        }
    }

    private boolean stepDiggingDown(LivingEntity entity, BotMindState state, long now) {
        if (now - state.lastWorkStepMs < 450L) return true;
        state.lastWorkStepMs = now;
        World w = entity.getWorld();
        Block below = entity.getLocation().clone().add(0, -1, 0).getBlock();
        if (below.getType() == Material.BEDROCK || below.getY() <= w.getMinHeight()) {
            state.diggingToBase = false;
            state.recordThought("Дійшов до безпечного шару / бедрока, копання завершено");
            return false;
        }
        if (!below.isPassable() && !below.isLiquid()) {
            entity.swingMainHand();
            below.breakNaturally();
            entity.teleport(entity.getLocation().add(0, -0.5, 0));
        }
        return true;
    }

    private boolean stepCombatTask(LivingEntity entity,
                                   Player leader,
                                   BotMindState state,
                                   BotTask task,
                                   List<BotMindState> neighbors,
                                   long now) {
        LivingEntity target = null;
        if (task.targetEntityId != null) {
            Entity e = Bukkit.getEntity(task.targetEntityId);
            if (e instanceof LivingEntity le && le.isValid() && !le.isDead() && !le.getUniqueId().equals(entity.getUniqueId())) {
                target = le;
            }
        }
        if (target == null) {
            for (Entity e : entity.getNearbyEntities(state.engageRange, state.engageRange * 0.5, state.engageRange)) {
                if (e instanceof LivingEntity le && !(e instanceof Player) && !brainsByEntityId.containsKey(le.getUniqueId()) && le.isValid() && !le.isDead()) {
                    target = le;
                    break;
                }
            }
        }
        if (target == null) return false;

        state.currentTargetId = target.getUniqueId();
        state.currentTargetSummary = target.getName();

        // Поїдання золотого яблука при низькому HP
        if (entity.getHealth() < 10.0 && state.getItemCount(Material.GOLDEN_APPLE) > 0 && now - state.lastAppleEatMs > 3_500L) {
            state.lastAppleEatMs = now;
            state.consumeItem(Material.GOLDEN_APPLE, 1);
            double maxHp = resolveMaxHealth(entity);
            entity.setHealth(Math.min(maxHp, entity.getHealth() + 4.0));
            entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_GENERIC_EAT, 0.8f, 1.0f);
            state.recordThought("З'їв золоте яблуко для відновлення здоров'я");
        }

        // Якщо ціль вище — підставляємо ендерняк під ноги
        if (target.getLocation().getY() > entity.getLocation().getY() + 1.5 && state.getItemCount(Material.END_STONE) > 0) {
            Block under = entity.getLocation().getBlock();
            if (under.isPassable() && state.consumeItem(Material.END_STONE, 1)) {
                under.setType(Material.END_STONE, false);
                entity.teleport(entity.getLocation().add(0, 1.05, 0));
            }
        }

        double distSq = entity.getLocation().distanceSquared(target.getLocation());
        if (distSq > 2.8 * 2.8) {
            navigationEngine.moveToward(entity, state, target.getLocation(), neighbors, 0.35, now);
        } else {
            Vector v = entity.getVelocity();
            entity.setVelocity(new Vector(0.0, v.getY(), 0.0));
            faceLocation(entity, target.getEyeLocation());
            if (now - state.lastAttackMs >= 650L) {
                state.lastAttackMs = now;
                entity.swingMainHand();
                target.damage(6.5, entity);
                state.lastActionSummary = "ATTACK:" + target.getName();
            }
        }
        return true;
    }

    private boolean stepDirectedTask(LivingEntity entity,
                                     Player leader,
                                     BotMindState state,
                                     BotTask task,
                                     List<BotMindState> neighbors,
                                     long now) {
        if (task.completedQuantity >= task.targetQuantity) {
            if (task.deliverToLeader && leader != null && leader.isOnline()) {
                if (entity.getLocation().distanceSquared(leader.getLocation()) > 3.0 * 3.0) {
                    navigationEngine.moveToward(entity, state, leader.getLocation(), neighbors, 0.32, now);
                    return false;
                }
                Material mat = task.targetMaterial != null ? task.targetMaterial : Material.OAK_LOG;
                int give = Math.min(state.getItemCount(mat), 32);
                if (give > 0 && state.consumeItem(mat, give)) {
                    leader.getInventory().addItem(new ItemStack(mat, give));
                }
            }
            return true;
        }

        if (now - state.lastWorkStepMs < 600L) return false;
        state.lastWorkStepMs = now;

        return switch (task.type) {
            case MOVE_TO_POINT -> navigationEngine.moveToward(entity, state,
                    task.targetLocation != null ? task.targetLocation : entity.getLocation(), neighbors, 0.31, now);
            case BUILD_STRUCTURE, EXPAND_SHELTER -> {
                Material bMat = state.getItemCount(Material.COBBLESTONE) > 0 ? Material.COBBLESTONE
                        : (state.getItemCount(Material.OAK_PLANKS) > 0 ? Material.OAK_PLANKS : null);
                if (bMat == null) {
                    commEngine.requestResourceFromPeers(state, Material.COBBLESTONE, 24, neighbors, now);
                    yield false;
                }
                Location loc = task.targetLocation != null ? task.targetLocation : entity.getLocation();
                if (entity.getLocation().distanceSquared(loc) > 3.5 * 3.5) {
                    navigationEngine.moveToward(entity, state, loc, neighbors, 0.30, now);
                    yield false;
                }
                Block b = loc.getBlock();
                if ((b.isPassable() || b.getType() == Material.LAVA) && state.consumeItem(bMat, 1)) {
                    b.setType(bMat, false);
                    entity.swingMainHand();
                    task.completedQuantity++;
                }
                yield task.completedQuantity >= task.targetQuantity;
            }
            case RAID_OBJECTIVE -> {
                Location dest = task.targetLocation != null ? task.targetLocation : entity.getLocation();
                if (entity.getLocation().distanceSquared(dest) > 4.0 * 4.0) {
                    navigationEngine.moveToward(entity, state, dest, neighbors, 0.33, now);
                    yield false;
                }
                task.completedQuantity++;
                yield task.completedQuantity >= task.targetQuantity;
            }
            case GATHER_RESOURCES -> {
                Material gMat = task.targetMaterial != null ? task.targetMaterial : Material.COBBLESTONE;
                state.addItem(gMat, 2);
                task.completedQuantity += 2;
                yield task.completedQuantity >= task.targetQuantity;
            }
            default -> true;
        };
    }

    private Location nextWanderPoint(Location current, Player leader) {
        Location anchor = (leader != null && leader.isOnline() && leader.getWorld().equals(current.getWorld())
                && leader.getLocation().distanceSquared(current) > 25.0 * 25.0)
                ? leader.getLocation()
                : current;
        double ang = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
        double rad = 3.0 + ThreadLocalRandom.current().nextDouble() * 5.0;
        double x = anchor.getX() + Math.cos(ang) * rad;
        double z = anchor.getZ() + Math.sin(ang) * rad;
        double y = navigationEngine.resolveGroundY(current.getWorld(), x, z, anchor.getY());
        return new Location(current.getWorld(), x, y, z);
    }

    private void faceLocation(LivingEntity entity, Location target) {
        Vector dir = target.toVector().subtract(entity.getEyeLocation().toVector());
        if (dir.lengthSquared() > 0.0001) {
            Location look = entity.getLocation().clone().setDirection(dir);
            entity.setRotation(look.getYaw(), look.getPitch());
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

    private static double coordX(Location l) { return l != null ? round2(l.getX()) : 0.0; }
    private static double coordY(Location l) { return l != null ? round2(l.getY()) : 64.0; }
    private static double coordZ(Location l) { return l != null ? round2(l.getZ()) : 0.0; }
    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    // =========================================================================
    // АНТИМЕЙС: ПЕРЕХОПЛЕННЯ НАПАДНИКА З БУЛАВОЮ ПАВУТИНОЮ У ТОЧКУ ПАДІННЯ
    // =========================================================================

    public static final class AntiMaceEngine {
        private static final long WEB_COOLDOWN_MS = 1_400L;
        private static final long WEB_DURATION_MS = 3_200L;
        private static final double THREAT_RADIUS = 7.5;
        private static final double CANNOT_ESCAPE_DIST = 3.8;
        private static final double FALLING_VY = -0.15;

        private final Map<String, Long> lastWebMs = new HashMap<>();
        private final Map<String, PlacedWeb> placedWebs = new HashMap<>();

        private record PlacedWeb(Location loc, long expiresAt) {}

        public static List<LivingEntity> collectNearbyLiving(LivingEntity self, double radius) {
            World w = self.getWorld();
            if (w == null) return List.of();
            List<LivingEntity> out = new ArrayList<>();
            for (Entity e : w.getNearbyEntities(self.getLocation(), radius, radius, radius)) {
                if (e instanceof LivingEntity le && le.isValid() && !le.isDead()) {
                    out.add(le);
                }
            }
            return out;
        }

        public boolean tickAntiMace(BotMindState state, LivingEntity bot, List<LivingEntity> nearby, long now) {
            cleanupExpired(state.botName, now);

            LivingEntity maceAttacker = findFallingMaceAttacker(bot, nearby);
            if (maceAttacker == null) return false;

            double dist = bot.getLocation().distance(maceAttacker.getLocation());
            boolean cannotEscape = isCannotEscape(bot, maceAttacker, dist);

            if (cannotEscape && state.getItemCount(Material.COBWEB) > 0 && canPlace(state.botName, now)) {
                Location landing = predictLandingSpot(maceAttacker, bot.getLocation());
                if (placeWeb(state, bot, landing, now)) {
                    state.recordDecision("Антимейс: поставив паутину у точку падіння " + maceAttacker.getName(),
                            "Не встигаю втекти від удару булавою");
                    state.markDirty();
                    return true;
                }
            }

            if (!cannotEscape) {
                Vector away = bot.getLocation().toVector().subtract(maceAttacker.getLocation().toVector()).setY(0);
                if (away.lengthSquared() < 0.0001) away = new Vector(1, 0, 0);
                Vector norm = away.normalize().multiply(0.35);
                bot.setVelocity(new Vector(norm.getX(), bot.getVelocity().getY(), norm.getZ()));
                return true;
            }
            return false;
        }

        private LivingEntity findFallingMaceAttacker(LivingEntity bot, List<LivingEntity> candidates) {
            World w = bot.getWorld();
            if (w == null || candidates == null) return null;
            LivingEntity best = null;
            double bestDistSq = THREAT_RADIUS * THREAT_RADIUS;

            for (LivingEntity cand : candidates) {
                if (cand.getUniqueId().equals(bot.getUniqueId())) continue;
                if (!w.equals(cand.getWorld())) continue;
                if (!isHoldingMace(cand)) continue;

                double vy = cand.getVelocity().getY();
                double heightAbove = cand.getLocation().getY() - bot.getLocation().getY();
                if (!cand.isOnGround() && vy < FALLING_VY && heightAbove >= 1.2) {
                    double dSq = cand.getLocation().distanceSquared(bot.getLocation());
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq;
                        best = cand;
                    }
                }
            }
            return best;
        }

        private boolean isHoldingMace(LivingEntity living) {
            EntityEquipment eq = living.getEquipment();
            if (eq == null) return false;
            ItemStack main = eq.getItemInMainHand();
            if (main != null && main.getType() == Material.MACE) return true;
            ItemStack off = eq.getItemInOffHand();
            return off != null && off.getType() == Material.MACE;
        }

        private boolean isCannotEscape(LivingEntity bot, LivingEntity attacker, double dist) {
            if (dist <= CANNOT_ESCAPE_DIST) return true;
            double vy = Math.abs(attacker.getVelocity().getY());
            double heightDiff = Math.max(0.0, attacker.getLocation().getY() - bot.getLocation().getY());
            double fallTimeSec = heightDiff / Math.max(0.25, vy * 20.0);
            return fallTimeSec <= 0.35 && dist <= 5.2;
        }

        private Location predictLandingSpot(LivingEntity attacker, Location botLoc) {
            World w = attacker.getWorld();
            Location loc = attacker.getLocation();
            Vector vel = attacker.getVelocity();
            double px = (loc.getX() + vel.getX() * 3.0) * 0.7 + botLoc.getX() * 0.3;
            double pz = (loc.getZ() + vel.getZ() * 3.0) * 0.7 + botLoc.getZ() * 0.3;
            int bx = Location.locToBlock(px);
            int bz = Location.locToBlock(pz);
            int startY = Math.min(w.getMaxHeight() - 1, Math.max(w.getMinHeight(), loc.getBlockY()));
            int minY = Math.max(w.getMinHeight(), startY - 16);

            for (int y = startY; y >= minY; y--) {
                Block b = w.getBlockAt(bx, y, bz);
                if (!b.isPassable() && !b.isLiquid()) {
                    return new Location(w, bx + 0.5, y + 1.0, bz + 0.5);
                }
            }
            return new Location(w, bx + 0.5, botLoc.getY(), bz + 0.5);
        }

        private boolean canPlace(String botName, long now) {
            Long last = lastWebMs.get(botName);
            return last == null || (now - last) >= WEB_COOLDOWN_MS;
        }

        private boolean placeWeb(BotMindState state, LivingEntity bot, Location spot, long now) {
            if (spot == null || spot.getWorld() == null) return false;
            Block block = spot.getBlock();
            if (!block.isPassable() || block.isLiquid() || block.getType() == Material.COBWEB) {
                Block above = block.getRelative(0, 1, 0);
                if (above.isPassable() && !above.isLiquid() && above.getType() != Material.COBWEB) {
                    block = above;
                } else {
                    return false;
                }
            }
            if (!state.consumeItem(Material.COBWEB, 1)) return false;
            block.setType(Material.COBWEB, false);
            lastWebMs.put(state.botName, now);
            placedWebs.put(state.botName, new PlacedWeb(block.getLocation(), now + WEB_DURATION_MS));
            block.getWorld().playSound(block.getLocation(), Sound.BLOCK_COBWEB_PLACE, 0.9f, 1.1f);
            bot.swingMainHand();
            return true;
        }

        private void cleanupExpired(String botName, long now) {
            PlacedWeb pw = placedWebs.get(botName);
            if (pw == null) return;
            if (now >= pw.expiresAt) {
                World w = pw.loc.getWorld();
                if (w != null) {
                    Block b = w.getBlockAt(pw.loc);
                    if (b.getType() == Material.COBWEB) {
                        b.setType(Material.AIR, false);
                    }
                }
                placedWebs.remove(botName);
            }
        }

        public void clearForBot(String botName) {
            if (botName == null) return;
            cleanupExpired(botName, Long.MAX_VALUE);
            lastWebMs.remove(botName);
        }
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

        public String folderName() { return folder; }
        public String displayName() { return folder; }
        public String code() { return code; }
        public String defaultRole() { return role; }
    }

    public enum BotStatus { ACTIVE, OFFLINE, REMOVED }
    public enum SpeechAct { ORDER, QUESTION, REQUEST, SITUATION, CONFIRM, DENY, CHAT }

    public enum ActionType {
        UNKNOWN,
        MOVE_TO_LEADER,
        MOVE_TO_LOCATION,
        FOLLOW_FORMATION,
        FREE_MODE_ON,
        FREE_MODE_OFF,
        DIG_DOWN,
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
        LOW(1), NORMAL(2), HIGH(3), CRITICAL(4);
        private final int weight;
        TaskPriority(int weight) { this.weight = weight; }
        public int weight() { return weight; }
    }

    public enum TaskStatus { WAITING, ACTIVE, PAUSED, COMPLETED, FAILED, CANCELLED }
    public enum ResourceCategory { STONE, WOOD, ORE, FOOD, SPECIAL }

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
        public boolean deliverToLeader;
        public TaskStatus status;
        public final long createdAtMs;
        public long pausedAtMs;

        public BotTask(UUID id, TaskType type, TaskPriority priority, String description,
                       BotProfession requiredProfession, Location targetLocation, UUID targetEntityId,
                       Material targetMaterial, int targetQuantity, long createdAtMs) {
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

        public boolean freeMode = false;
        public boolean diggingToBase = false;
        public Integer desiredRows = null;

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

        public String lastEncodedMessage = "";
        public String lastDecodedSummary = "";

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
        public long lastAppleEatMs = 0L;

        public boolean dirty = true;
        public long lastSavedMs = 0L;

        public BotMindState(String botName, BotProfession profession, File botFolder) {
            this.botName = botName;
            this.profession = profession;
            this.botFolder = botFolder;
            seedDefaultInventory(profession);
        }

        private void seedDefaultInventory(BotProfession prof) {
            addItem(Material.COBWEB, 12);
            addItem(Material.GOLDEN_APPLE, 8);
            addItem(Material.END_STONE, 16);
            switch (prof) {
                case BUILDER_NULL -> {
                    addItem(Material.COBBLESTONE, 64);
                    addItem(Material.OAK_PLANKS, 32);
                }
                case RAIDER_NULL -> {
                    addItem(Material.IRON_AXE, 1);
                    addItem(Material.IRON_PICKAXE, 1);
                }
                case GATHERER_NULL -> {
                    addItem(Material.IRON_PICKAXE, 1);
                    addItem(Material.OAK_LOG, 16);
                }
                case PVP_NULL -> {
                    addItem(Material.IRON_SWORD, 1);
                    addItem(Material.SHIELD, 1);
                }
            }
        }

        public void markDirty() { this.dirty = true; }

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
            if (left <= 0) inventory.remove(m);
            else inventory.put(m, left);
            markDirty();
            return true;
        }

        public List<String> summarizeInventory() {
            List<String> out = new ArrayList<>();
            for (Map.Entry<Material, Integer> e : inventory.entrySet()) {
                if (e.getValue() > 0) out.add(e.getKey().name() + "x" + e.getValue());
            }
            Collections.sort(out);
            return out;
        }

        public void recordThought(String thought) {
            if (thought == null || thought.isBlank()) return;
            String line = "[" + shortTime() + "] " + thought;
            if (!line.equals(recentThoughts.peekLast())) {
                if (recentThoughts.size() >= 25) recentThoughts.pollFirst();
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
            while (list.size() > max) list.remove(0);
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
        private final Map<Character, String> charToDigits = new LinkedHashMap<>();

        public DigitalAlphabet() {
            int code = 100;
            String chars = "0123456789abcdefghijklmnopqrstuvwxyzабвгдеєжзиіїйклмнопрстуфхцчшщьюяёъыэ _.,!?-+:/|#";
            for (char ch : chars.toCharArray()) {
                char low = Character.toLowerCase(ch);
                charToDigits.putIfAbsent(low, String.valueOf(code++));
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
            }
        }

        public String frameDelim() { return frameDelim; }
        public String sectionDelim() { return sectionDelim; }
        public String itemDelim() { return itemDelim; }
        public String pairDelim() { return pairDelim; }

        public String encodeTextToNumericStream(String text) {
            if (text == null || text.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            for (char c : text.toCharArray()) {
                char low = Character.toLowerCase(c);
                String mapped = charToDigits.getOrDefault(low, String.format(Locale.ROOT, "%04d", (int) low));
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
            registerAction(ActionType.FREE_MODE_ON, "ACT-000A", List.of("вы свободны", "свободны", "вольный режим"));
            registerAction(ActionType.FREE_MODE_OFF, "ACT-000B", List.of("собираемся снова в строй", "в строй", "строй"));
            registerAction(ActionType.DIG_DOWN, "ACT-000C", List.of("копайте вниз", "копайте", "копай"));
            registerAction(ActionType.MOVE_TO_LEADER, "ACT-001", List.of(
                    "идите ко мне", "иди ко мне", "подойдите сюда", "подойди сюда",
                    "всем собраться у меня", "вернитесь к лидеру", "идите до меня",
                    "підійдіть сюди", "усім зібратися біля мене", "поверніться до лідера"
            ));
            registerAction(ActionType.FOLLOW_FORMATION, "ACT-002", List.of("следуйте за мной", "идите за мной", "ідіть за мною"));
            registerAction(ActionType.MOVE_TO_LOCATION, "ACT-003", List.of("отправляйтесь к", "вирушайте до", "координаты", "координати"));
            registerAction(ActionType.BUILD_WALL, "ACT-010", List.of("постройте стену", "побудуйте стіну", "укрепите территорию", "укріпіть територію"));
            registerAction(ActionType.BUILD_BRIDGE, "ACT-011", List.of("постройте мост", "побудуйте міст", "міст через лаву", "мост через лаву"));
            registerAction(ActionType.BUILD_SHELTER, "ACT-012", List.of("постройте укрытие", "побудуйте укриття", "укриття", "укрытие"));
            registerAction(ActionType.EXPAND_STRUCTURE, "ACT-013", List.of("зробіть його більшим", "сделайте его больше", "расширьте"));
            registerAction(ActionType.RAID_AREA, "ACT-020", List.of("вирушайте до позначеної території", "отправляйтесь к отмеченной территории", "рейд"));
            registerAction(ActionType.DESTROY_STRUCTURE, "ACT-021", List.of("знищіть стіну", "уничтожьте стену", "зруйнуйте", "сломайте"));
            registerAction(ActionType.GATHER_RESOURCE, "ACT-030", List.of(
                    "мені потрібен камінь", "мне нужен камень", "нужен камень",
                    "хто може принести дерево", "кто может принести дерево", "добудьте ресурси", "добудьте ресурсы"
            ));
            registerAction(ActionType.DELIVER_RESOURCE, "ACT-031", List.of("принесите мне", "принесіть мені"));
            registerAction(ActionType.RETURN_FORTRESS, "ACT-040", List.of("всі повертайтеся до фортеці", "все возвращайтесь в крепость"));
            registerAction(ActionType.CHECK_AVAILABILITY, "ACT-050", List.of("хто зараз вільний", "кто сейчас свободен"));
            registerAction(ActionType.COMBAT_ASSIST, "ACT-060", List.of("потрібна допомога в бою", "нужна помощь в бою", "помогите в бою", "атакуйте"));

            registerResource(ResourceCategory.STONE, Material.COBBLESTONE, "камень", "булыжник", "камінь", "бруківка", "stone");
            registerResource(ResourceCategory.WOOD, Material.OAK_LOG, "дерево", "деревина", "доски", "бревно", "дошки", "колода", "wood");
            registerResource(ResourceCategory.ORE, Material.RAW_IRON, "руда", "руди", "железо", "залізо", "ore");
            registerResource(ResourceCategory.FOOD, Material.BREAD, "еда", "хлеб", "яблоки", "їжа", "хліб", "яблука", "food");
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
                    ActionType mapped = mapKey(key);
                    if (mapped != null && !code.isBlank()) {
                        registerAction(mapped, code, phrases);
                    }
                }
            }
        }

        private ActionType mapKey(String key) {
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

        public String codeForAction(ActionType type) { return actionTypeToCode.getOrDefault(type, "ACT-000"); }
        public ActionType actionForCode(String code) { return codeToActionType.getOrDefault(code, ActionType.UNKNOWN); }

        public ActionType matchActionInText(String lowerText) {
            List> entries = new ArrayList<>(actionPhrasesToCode.entrySet());
            entries.sort((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()));
            for (Map.Entry<String, String> e : entries) {
                if (lowerText.contains(e.getKey())) return actionForCode(e.getValue());
            }
            return ActionType.UNKNOWN;
        }

        public ResourceCategory matchResourceCategory(String lowerText) {
            for (Map.Entry<String, ResourceCategory> e : aliasToCategory.entrySet()) {
                if (lowerText.contains(e.getKey())) return e.getValue();
            }
            return null;
        }

        public Material matchMaterial(String lowerText) {
            for (Map.Entry<String, Material> e : aliasToMaterial.entrySet()) {
                if (lowerText.contains(e.getKey())) return e.getValue();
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
            String objCode = parsed.resourceCategory() != null ? "OBJ-" + parsed.resourceCategory().name() : "OBJ-NONE";
            String qtyCode = "QTY" + pr + Math.max(0, parsed.quantity());
            String coordCode = parsed.coordinateHint() != null
                    ? "CRD" + pr + parsed.coordinateHint().getBlockX() + pr + parsed.coordinateHint().getBlockY() + pr + parsed.coordinateHint().getBlockZ()
                    : "CRD" + pr + "NONE";
            String prioCode = "PRI" + pr + parsed.priority().weight();
            String stateCode = parsed.needsClarification() ? "ST-CLARIFY" : "ST-READY";
            String digits = alphabet.encodeTextToNumericStream(parsed.rawText());
            String shortDigits = digits.length() > 36 ? digits.substring(0, 36) : digits;

            String wire = "NF" + f + "07" + s + speechCode + f + "01" + s + profCode + f + "02" + s + actionCode
                    + f + "03" + s + objCode + it + qtyCode + f + "04" + s + coordCode + f + "05" + s + prioCode
                    + f + "06" + s + stateCode + f + "DIG" + s + shortDigits;

            String summary = parsed.speechAct().name() + " -> "
                    + (parsed.targetProfession() != null ? parsed.targetProfession().folderName() : "ALL")
                    + " | " + parsed.actionType().name();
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
                    case "03" -> {
                        if (kv[1].contains(alphabet.itemDelim())) {
                            String[] sub = kv[1].split(Pattern.quote(alphabet.itemDelim()), 2);
                            obj = sub[0];
                            qty = sub[1];
                        } else obj = kv[1];
                    }
                    case "04" -> crd = kv[1];
                    case "05" -> pri = kv[1];
                    case "06" -> st = kv[1];
                    default -> {}
                }
            }
            return new DigitalFrame(wire, speech, prof, act, obj, qty, crd, pri, st,
                    speech + " | " + prof + " | " + act + " | " + obj + " (" + qty + ") | " + pri + " | " + st);
        }

        public String encodeInterBotPacket(BotMindState sender, BotMindState receiver, String kind, String itemCode, int qty, int prio, String reason) {
            String f = alphabet.frameDelim();
            String s = alphabet.sectionDelim();
            return "IB" + f + "SRC" + s + sender.botName + f + "DST" + s + (receiver != null ? receiver.botName : "ANY")
                    + f + "TYP" + s + kind + f + "ITM" + s + itemCode + f + "QTY" + s + Math.max(0, qty)
                    + f + "PRI" + s + Math.max(1, Math.min(4, prio))
                    + f + "RSN" + s + alphabet.encodeTextToNumericStream(reason);
        }
    }

    // =========================================================================
    // АНАЛІЗ ЧАТУ ТА КОНТЕКСТУ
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

            if ((now - lastContextualUpdateMs) <= 90_000L) {
                if (action == ActionType.UNKNOWN && (lower.contains("більш") || lower.contains("больш")
                        || lower.contains("ширш") || lower.contains("шир"))) {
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

            TaskPriority priority = (action == ActionType.COMBAT_ASSIST || lower.contains("допомога") || lower.contains("помощь"))
                    ? TaskPriority.HIGH : TaskPriority.NORMAL;

            boolean needsClarification = false;
            if (action == ActionType.DESTROY_STRUCTURE && !lower.contains("стін") && !lower.contains("стен")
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

            return new ParsedMessage(act, action, prof, botName, cat, mat, qty, coord, priority, needsClarification, text);
        }

        private BotProfession detectProfession(String lower) {
            if (containsAny(lower, "білдер", "білдери", "билдер", "билдеры", "будівельник", "строител")) return BotProfession.BUILDER_NULL;
            if (containsAny(lower, "рейдер", "рейдери", "рейдеры", "руйнівник", "разруш")) return BotProfession.RAIDER_NULL;
            if (containsAny(lower, "збирач", "збирачі", "сборщик", "сборщики", "шахтар", "шахтер")) return BotProfession.GATHERER_NULL;
            if (containsAny(lower, "пвп", "pvp", "бієць", "бійці", "боец", "бойцы", "солдат")) return BotProfession.PVP_NULL;
            return null;
        }

        private String detectBotName(String lower, List<BotMindState> knownBots) {
            for (BotMindState b : knownBots) {
                String n = b.botName.toLowerCase(Locale.ROOT);
                if (n.length() >= 3 && lower.contains(n)) return b.botName;
            }
            return null;
        }

        private SpeechAct detectSpeechAct(String lower, String raw) {
            if (raw.contains("?") || lower.startsWith("хто ") || lower.startsWith("кто ")) return SpeechAct.QUESTION;
            if (containsAny(lower, "потрібен", "потрібна", "потрібно", "нужен", "нужна", "нужно", "принесіть", "принесите")) return SpeechAct.REQUEST;
            if (containsAny(lower, "побудуйте", "збудуйте", "постройте", "знищіть", "зруйнуйте", "уничтожьте",
                    "ідіть", "підійдіть", "поверніться", "вирушайте", "ідите", "подойдите", "возвращайтесь", "отправляйтесь", "зробіть", "сделайте")) {
                return SpeechAct.ORDER;
            }
            if (containsAny(lower, "небезпека", "ворог", "опасность", "враг")) return SpeechAct.SITUATION;
            return SpeechAct.CHAT;
        }

        private int extractQuantity(String lower) {
            Matcher m = NUMBER_PATTERN.matcher(lower);
            while (m.find()) {
                int v = Integer.parseInt(m.group(1));
                if (v > 0 && v <= 512) return v;
            }
            return 0;
        }

        private Location extractCoordinates(String lower, World world) {
            Matcher m = COORD_PATTERN.matcher(lower);
            if (m.find()) {
                return new Location(world, Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3)));
            }
            return null;
        }

        public String buildClarificationQuestion(ParsedMessage parsed) {
            if (parsed.actionType() == ActionType.DESTROY_STRUCTURE) {
                return "[NullFaction] Уточніть, який саме об'єкт або стіну потрібно зруйнувати та вкажіть координати чи напрямок.";
            }
            return "[NullFaction] Уточніть координати або мету завдання, щоб бійці виконали його точно.";
        }

        public String buildLeaderAckRussian(List<BotMindState> assignedBots, ParsedMessage parsed, int createdCount) {
            String names = assignedBots.stream().map(b -> b.botName).reduce((a, b) -> a + ", " + b).orElse("NULL");
            if (parsed.actionType() == ActionType.CHECK_AVAILABILITY) {
                String info = assignedBots.stream()
                        .map(b -> b.botName + " (" + b.profession.folderName() + ": " + b.currentPlan + ")")
                        .reduce((a, b) -> a + "; " + b)
                        .orElse("немає бійців");
                return "[NullFaction] Статус загону: " + info;
            }
            return "[NullFaction] Прийнято (" + createdCount + ") для [" + names + "]: " + parsed.actionType().name();
        }

        private static boolean containsAny(String s, String... needles) {
            for (String n : needles) if (s.contains(n)) return true;
            return false;
        }
    }

    // =========================================================================
    // ПЛАНУВАЛЬНИК ЗАВДАНЬ
    // =========================================================================

    public static final class TaskScheduler {
        public BotTask createTaskFromParsed(BotMindState state, Player leader, ParsedMessage parsed, long now) {
            Location leaderLoc = leader != null ? leader.getLocation().clone() : state.currentLocation;
            Location targetLoc = parsed.coordinateHint() != null ? parsed.coordinateHint().clone()
                    : (leaderLoc != null ? leaderLoc.clone() : state.currentLocation);
            int qty = parsed.quantity() > 0 ? parsed.quantity() : 16;

            return switch (parsed.actionType()) {
                case MOVE_TO_LEADER -> new BotTask(UUID.randomUUID(), TaskType.MOVE_TO_POINT, TaskPriority.HIGH,
                        "Підійти до лідера", null, leaderLoc, leader != null ? leader.getUniqueId() : null, null, 1, now);
                case FOLLOW_FORMATION, FREE_MODE_OFF -> new BotTask(UUID.randomUUID(), TaskType.FOLLOW_LEADER, TaskPriority.NORMAL,
                        "Слідувати у строю за лідером", null, leaderLoc, leader != null ? leader.getUniqueId() : null, null, 1, now);
                case MOVE_TO_LOCATION, RETURN_FORTRESS -> new BotTask(UUID.randomUUID(), TaskType.MOVE_TO_POINT, parsed.priority(),
                        parsed.actionType() == ActionType.RETURN_FORTRESS ? "Повернутися до фортеці" : "Рух до точки",
                        parsed.targetProfession(),
                        parsed.actionType() == ActionType.RETURN_FORTRESS && state.homeLocation != null ? state.homeLocation.clone() : targetLoc,
                        null, null, 1, now);
                case BUILD_WALL, BUILD_BRIDGE, BUILD_SHELTER, EXPAND_STRUCTURE -> new BotTask(UUID.randomUUID(),
                        parsed.actionType() == ActionType.EXPAND_STRUCTURE ? TaskType.EXPAND_SHELTER : TaskType.BUILD_STRUCTURE,
                        parsed.priority(), "Будівництво (" + parsed.actionType().name() + ")",
                        BotProfession.BUILDER_NULL, targetLoc, null,
                        parsed.materialHint() != null ? parsed.materialHint() : Material.COBBLESTONE, qty, now);
                case RAID_AREA, DESTROY_STRUCTURE -> new BotTask(UUID.randomUUID(), TaskType.RAID_OBJECTIVE, parsed.priority(),
                        "Рейд / руйнування", BotProfession.RAIDER_NULL, targetLoc, null, null, qty, now);
                case GATHER_RESOURCE, DELIVER_RESOURCE -> {
                    BotTask t = new BotTask(UUID.randomUUID(),
                            parsed.actionType() == ActionType.DELIVER_RESOURCE ? TaskType.DELIVER_ITEMS : TaskType.GATHER_RESOURCES,
                            parsed.priority(), "Добування/доставка ресурсів", BotProfession.GATHERER_NULL, targetLoc, null,
                            parsed.materialHint() != null ? parsed.materialHint() : Material.COBBLESTONE, qty, now);
                    t.deliverToLeader = parsed.actionType() == ActionType.DELIVER_RESOURCE;
                    yield t;
                }
                case COMBAT_ASSIST -> new BotTask(UUID.randomUUID(), TaskType.COMBAT_TARGET, TaskPriority.HIGH,
                        "Бойова підтримка", BotProfession.PVP_NULL, targetLoc, null, null, 1, now);
                default -> null;
            };
        }

        public void submitTask(BotMindState state, BotTask incoming, long now) {
            if (state == null || incoming == null) return;
            BotTask current = getActiveTask(state);
            if (current != null && current.id != incoming.id) {
                if (incoming.priority.weight() > current.priority.weight()) {
                    current.status = TaskStatus.PAUSED;
                    current.pausedAtMs = now;
                    state.previousTaskSummary = current.description;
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
                if (t.status == TaskStatus.ACTIVE) return t;
            }
            return null;
        }

        public BotTask ensureActiveTask(BotMindState state, Player leader, long now) {
            BotTask active = getActiveTask(state);
            if (active != null) return active;

            BotTask best = null;
            for (BotTask t : state.tasks) {
                if (t.status == TaskStatus.WAITING || t.status == TaskStatus.PAUSED) {
                    if (best == null || t.priority.weight() > best.priority.weight()) best = t;
                }
            }
            if (best != null) {
                best.status = TaskStatus.ACTIVE;
                state.currentPlan = best.description;
                state.markDirty();
                return best;
            }
            return null;
        }

        public void completeTask(BotMindState state, BotTask task, long now) {
            if (task == null) return;
            task.status = TaskStatus.COMPLETED;
            state.previousTaskSummary = task.description;
            state.completedOrFailedHistory.add("[COMPLETED] " + task.description);
            state.tasks.remove(task);
            state.markDirty();
        }

        public void resumePausedTasks(BotMindState state, long now) {
            if (getActiveTask(state) != null) return;
            for (BotTask t : state.tasks) {
                if (t.status == TaskStatus.PAUSED) {
                    t.status = TaskStatus.ACTIVE;
                    state.currentPlan = t.description;
                    state.markDirty();
                    return;
                }
            }
        }

        public List<String> describeTasksByStatus(BotMindState state, TaskStatus... statuses) {
            Set<TaskStatus> set = Set.of(statuses);
            List<String> out = new ArrayList<>();
            for (BotTask t : state.tasks) {
                if (set.contains(t.status)) out.add(t.formatCompact());
            }
            return out;
        }

        public List<String> describePreviousTasks(BotMindState state) {
            List<String> out = new ArrayList<>(state.completedOrFailedHistory);
            if (!"NONE".equals(state.previousTaskSummary) && out.isEmpty()) out.add(state.previousTaskSummary);
            return out;
        }
    }

    // =========================================================================
    // НАВІГАЦІЯ ЗЕМЛЕЮ ТА СТРІЙ
    // =========================================================================

    public static final class GroundNavigationEngine {
        public boolean moveToward(LivingEntity entity, BotMindState state, Location destination,
                                  List<BotMindState> neighbors, double baseSpeed, long now) {
            if (entity == null || destination == null || destination.getWorld() == null) return false;
            World world = entity.getWorld();
            if (!destination.getWorld().equals(world)) return false;

            Location current = entity.getLocation();
            double dx = destination.getX() - current.getX();
            double dz = destination.getZ() - current.getZ();
            if (dx * dx + dz * dz <= 1.35 * 1.35) {
                Vector v = entity.getVelocity();
                entity.setVelocity(new Vector(0.0, v.getY(), 0.0));
                state.currentPath.clear();
                state.stuckCounter = 0;
                return true;
            }

            if (state.lastProgressCheckLoc == null || !state.lastProgressCheckLoc.getWorld().equals(world)) {
                state.lastProgressCheckLoc = current.clone();
                state.lastProgressCheckMs = now;
            } else if (now - state.lastProgressCheckMs >= 800L) {
                double movedSq = current.distanceSquared(state.lastProgressCheckLoc);
                state.lastProgressCheckLoc = current.clone();
                state.lastProgressCheckMs = now;
                if (movedSq < 0.35 * 0.35) {
                    state.stuckCounter++;
                    state.currentPath.clear();
                    if (entity.isOnGround()) {
                        Vector sidestep = pickSidestep(world, current, current.getDirection().setY(0));
                        entity.setVelocity(sidestep.multiply(0.35).setY(0.45));
                    }
                    if (state.stuckCounter >= 3) {
                        state.recordProblem("Обхід перешкоди біля " + current.getBlockX() + "," + current.getBlockY() + "," + current.getBlockZ());
                        state.stuckCounter = 0;
                    }
                } else {
                    state.stuckCounter = 0;
                }
            }

            Location wp = nextWaypoint(world, current, destination, state);
            Vector dir = wp.toVector().subtract(current.toVector()).setY(0.0);

            for (BotMindState other : neighbors) {
                if (other.currentLocation == null || !other.currentLocation.getWorld().equals(world)) continue;
                Vector away = current.toVector().subtract(other.currentLocation.toVector()).setY(0.0);
                double dSq = away.lengthSquared();
                double minDist = Math.max(1.5, state.personalSpacing * 0.75);
                if (dSq > 0.0001 && dSq < minDist * minDist) {
                    double push = (minDist - Math.sqrt(dSq)) / minDist;
                    dir.add(away.normalize().multiply(push * 0.65));
                }
            }

            Vector norm = dir.lengthSquared() > 0.0001 ? dir.normalize() : new Vector(dx, 0.0, dz).normalize();
            Block front = current.clone().add(norm.clone().multiply(0.85)).getBlock();
            Block aboveFront = front.getRelative(BlockFace.UP);

            if (state.canOpenDoors) tryOpenDoor(front, aboveFront);

            boolean jump = false;
            if (!isPassable(front) || !isPassable(aboveFront)) {
                if (entity.isOnGround() && isPassable(front.getRelative(BlockFace.UP, 2))) jump = true;
                else norm = pickSidestep(world, current, norm);
            } else {
                Block below = findSupport(world, current.clone().add(norm.clone().multiply(1.1)));
                if (below == null || isHazard(below, state)) {
                    norm = pickSidestep(world, current, norm);
                }
            }

            double vy = entity.getVelocity().getY();
            if (jump && entity.isOnGround()) vy = 0.44;
            Vector vel = norm.multiply(baseSpeed);
            entity.setVelocity(new Vector(vel.getX(), vy, vel.getZ()));
            return false;
        }

        private Location nextWaypoint(World world, Location current, Location dest, BotMindState state) {
            if (state.currentPath.isEmpty() || state.navDestination == null
                    || !state.navDestination.getWorld().equals(world) || state.navDestination.distanceSquared(dest) > 4.0) {
                state.navDestination = dest.clone();
                state.currentPath.clear();
                state.currentPath.addAll(computeLocalPath(world, current, dest, state));
            }
            while (!state.currentPath.isEmpty()) {
                Location head = state.currentPath.peekFirst();
                if (current.distanceSquared(head) <= 1.2 * 1.2) state.currentPath.pollFirst();
                else return head;
            }
            return dest;
        }

        private List<Location> computeLocalPath(World world, Location start, Location goal, BotMindState state) {
            int sx = start.getBlockX(), sz = start.getBlockZ();
            int gx = goal.getBlockX(), gz = goal.getBlockZ();
            int rad = 12;
            gx = sx + Math.max(-rad, Math.min(rad, gx - sx));
            gz = sz + Math.max(-rad, Math.min(rad, gz - sz));

            record Node(int x, int z) {}
            Map<Node, Node> cameFrom = new HashMap<>();
            Map<Node, Double> gScore = new HashMap<>();
            PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> gScore.getOrDefault(n, Double.POSITIVE_INFINITY) + Math.hypot(gx - n.x, gz - n.z)));

            Node sNode = new Node(sx, sz);
            Node gNode = new Node(gx, gz);
            gScore.put(sNode, 0.0);
            open.add(sNode);
            Set<Node> closed = new HashSet<>();
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            int iters = 0;

            while (!open.isEmpty() && iters++ < 200) {
                Node curr = open.poll();
                if (curr.equals(gNode)) {
                    List<Location> path = new ArrayList<>();
                    Node c = curr;
                    while (c != null) {
                        double y = resolveGroundY(world, c.x + 0.5, c.z + 0.5, start.getY());
                        path.add(new Location(world, c.x + 0.5, y, c.z + 0.5));
                        c = cameFrom.get(c);
                    }
                    Collections.reverse(path);
                    if (!path.isEmpty()) path.remove(0);
                    return path;
                }
                if (!closed.add(curr)) continue;
                for (int[] d : dirs) {
                    Node next = new Node(curr.x + d[0], curr.z + d[1]);
                    if (closed.contains(next) || Math.abs(next.x - sx) > rad || Math.abs(next.z - sz) > rad) continue;
                    double cost = (d[0] != 0 && d[1] != 0) ? 1.414 : 1.0;
                    if (!isWalkable(world, next.x, next.z, start.getBlockY(), state)) cost += 6.0;
                    double tg = gScore.getOrDefault(curr, Double.POSITIVE_INFINITY) + cost;
                    if (tg < gScore.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                        cameFrom.put(next, curr);
                        gScore.put(next, tg);
                        open.remove(next);
                        open.add(next);
                    }
                }
            }
            return List.of(goal.clone());
        }

        private boolean isWalkable(World w, int x, int z, int refY, BotMindState state) {
            int y = Location.locToBlock(resolveGroundY(w, x + 0.5, z + 0.5, refY));
            Block feet = w.getBlockAt(x, y, z);
            Block head = w.getBlockAt(x, y + 1, z);
            Block below = w.getBlockAt(x, y - 1, z);
            return isPassable(feet) && isPassable(head) && !isHazard(below, state) && !isHazard(feet, state);
        }

        private Vector pickSidestep(World w, Location current, Vector forward) {
            Vector base = forward.lengthSquared() > 0.001 ? forward.clone().normalize() : new Vector(1, 0, 0);
            double[] angles = {Math.toRadians(45), Math.toRadians(-45), Math.toRadians(90), Math.toRadians(-90)};
            for (double ang : angles) {
                double cos = Math.cos(ang), sin = Math.sin(ang);
                Vector c = new Vector(base.getX() * cos - base.getZ() * sin, 0, base.getX() * sin + base.getZ() * cos).normalize();
                Block p = current.clone().add(c.clone().multiply(1.1)).getBlock();
                if (isPassable(p) && isPassable(p.getRelative(BlockFace.UP))) return c;
            }
            return base.multiply(-1.0);
        }

        private void tryOpenDoor(Block b1, Block b2) {
            for (Block b : new Block[]{b1, b2}) {
                if (b == null) continue;
                BlockData d = b.getBlockData();
                if (d instanceof Openable openable && !openable.isOpen()) {
                    openable.setOpen(true);
                    b.setBlockData(openable);
                    b.getWorld().playSound(b.getLocation(), Sound.BLOCK_WOODEN_DOOR_OPEN, 0.8f, 1.0f);
                    return;
                }
            }
        }

        private Block findSupport(World w, Location loc) {
            int bx = loc.getBlockX(), bz = loc.getBlockZ(), sy = loc.getBlockY();
            for (int y = sy; y >= Math.max(w.getMinHeight(), sy - 4); y--) {
                Block b = w.getBlockAt(bx, y, bz);
                if (!b.isPassable() || b.isLiquid()) return b;
            }
            return null;
        }

        private boolean isPassable(Block b) {
            return b != null && b.getType() != Material.LAVA && b.isPassable();
        }

        private boolean isHazard(Block b, BotMindState state) {
            if (b == null) return false;
            Material m = b.getType();
            if (state.avoidLava && (m == Material.LAVA || m == Material.MAGMA_BLOCK)) return true;
            return m == Material.CACTUS || m == Material.FIRE || m == Material.SOUL_FIRE;
        }

        public double resolveGroundY(World w, double x, double z, double refY) {
            int bx = Location.locToBlock(x), bz = Location.locToBlock(z);
            int sy = Math.min(w.getMaxHeight() - 1, Math.max(w.getMinHeight(), Location.locToBlock(refY) + 2));
            for (int y = sy; y >= Math.max(w.getMinHeight(), sy - 12); y--) {
                Block b = w.getBlockAt(bx, y, bz);
                if (!b.isPassable() && !b.isLiquid()) return y + 1.0;
            }
            return refY;
        }

        public Location computeFormationSlot(Location leaderLoc, int index, int totalCount, double spacing, Integer rowsHint) {
            int cols;
            int rows;
            if (rowsHint != null && rowsHint >= 1) {
                rows = Math.min(rowsHint, Math.max(1, totalCount));
                cols = Math.max(1, (int) Math.ceil((double) totalCount / rows));
            } else {
                cols = Math.max(1, (int) Math.ceil(Math.sqrt(Math.max(1, totalCount))));
                rows = Math.max(1, (int) Math.ceil((double) totalCount / cols));
            }
            int row = (rowsHint != null && rowsHint >= 1) ? (index % rows) : (index / cols);
            int col = (rowsHint != null && rowsHint >= 1) ? (index / rows) : (index % cols);
            double centeredCol = col - (cols - 1) / 2.0;

            double yawRad = Math.toRadians(leaderLoc.getYaw());
            Vector back = new Vector(Math.sin(yawRad), 0.0, -Math.cos(yawRad)).normalize();
            Vector right = new Vector(-back.getZ(), 0.0, back.getX()).normalize();

            Location slot = leaderLoc.clone()
                    .add(back.multiply(2.2 + row * Math.max(1.4, spacing)))
                    .add(right.multiply(centeredCol * Math.max(1.4, spacing)));
            if (slot.getWorld() != null) {
                slot.setY(resolveGroundY(slot.getWorld(), slot.getX(), slot.getZ(), leaderLoc.getY()));
            }
            return slot;
        }
    }

    // =========================================================================
    // СПІЛКУВАННЯ МІЖ БОТАМИ
    // =========================================================================

    public final class InterBotCommunicationEngine {
        public void tickCollaboration(BotMindState state, Player leader, List<BotMindState> neighbors, long now) {
            if (now - state.lastCommMs < 7_000L) return;
            if (state.profession == BotProfession.BUILDER_NULL && state.getItemCount(Material.COBBLESTONE) < 8) {
                requestResourceFromPeers(state, Material.COBBLESTONE, 24, neighbors, now);
            }
        }

        public void requestResourceFromPeers(BotMindState requester, Material needed, int amount, List<BotMindState> neighbors, long now) {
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
            if (donor != null && bestSpare > 0) {
                int transferAmt = Math.min(amount, bestSpare);
                String pkt = codec.encodeInterBotPacket(requester, donor, "REQUEST", needed.name(), transferAmt, 2, "Нестача ресурсу");
                requester.recordOutgoingRequest(pkt + " -> " + donor.botName + " (" + needed.name() + " x" + transferAmt + ")");
                if (donor.consumeItem(needed, transferAmt)) {
                    requester.addItem(needed, transferAmt);
                    donor.recordInteraction("Передав " + needed.name() + " x" + transferAmt + " для " + requester.botName);
                    requester.recordInteraction("Отримав " + needed.name() + " x" + transferAmt + " від " + donor.botName);
                    Player leader = requester.leaderId != null ? Bukkit.getPlayer(requester.leaderId) : null;
                    if (leader != null && leader.isOnline() && now - requester.lastLeaderReportMs >= 8_000L) {
                        requester.lastLeaderReportMs = now;
                        leader.sendMessage("[Builder] Мне не хватает " + transferAmt + " ед. " + needed.name()
                                + ". Запросил и получил у " + donor.botName + ".");
                    }
                }
            }
        }
    }
}
