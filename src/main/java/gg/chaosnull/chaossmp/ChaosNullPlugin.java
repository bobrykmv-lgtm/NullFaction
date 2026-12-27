package gg.chaossmp.chaosnull;

import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.block.Container;
import org.bukkit.entity.Animals;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import java.util.Collection;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Warden;
import org.bukkit.entity.WindCharge;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChaosNullPlugin extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final String DEFAULT_STAGED_KEY = "__default__";
    private static final long FIVE_MINUTES_TICKS = 5L * 60L * 20L;
    private static final double AGGRO_RANGE_SQ = 38.0 * 38.0;
    private static final double MELEE_HIT_RANGE_SQ = 2.95 * 2.95;
    private static final double MIN_SWORD_DAMAGE_FOR_AUTO_AGGRO = 2.0;
    private static final int MIN_BOTS = 0;
    private static final int ABSOLUTE_MAX_BOTS = 10000;
    private static final int DEFAULT_MAX_TOTAL_BOTS = 10000;
    private static final long PATH_REFRESH_MS = 500L;
    private static final double BOT_NORMAL_HP = 20.0;
    private static final double BOT_MAX_HP = 20.0;

    private static final long APPLE_EAT_DURATION_MS = 1_500L;
    private static final long APPLE_TICK_EFFECT_MS = 350L;
    private static final long APPLE_REUSE_COOLDOWN_MS = 6_500L;

    private static final long COBWEB_MIN_REACTION_DELAY_MS = 950L;
    private static final long COBWEB_BOT_COOLDOWN_MS = 7_500L;
    private static final long COBWEB_TARGET_GRACE_MS = 6_200L;

    private static final long WIND_CHARGE_COOLDOWN_MS = 3_400L;
    private static final long FIREWORK_COOLDOWN_MS = 1_450L;
    private static final long MACE_STRIKE_COOLDOWN_MS = 950L;
    private static final long SPEAR_STRIKE_COOLDOWN_MS = 750L;
    private static final int COMBAT_GROUP_UNIT_SIZE = 4;
    private static final int DEFAULT_ROLE_TOTEMS = 1;

    private static final long BOW_NORMAL_COOLDOWN_MS = 22_000L;
    private static final long BOW_HARDCORE_COOLDOWN_MS = 8_500L;
    private static final long XP_BOTTLE_COOLDOWN_MS = 1_200L;
    private static final long END_STONE_COOLDOWN_MS = 900L;
    private static final long PEARL_COOLDOWN_MS = 3_000L;
    private static final long DIG_COOLDOWN_MS = 450L;
    private static final double ARMOR_LOW_DURABILITY_RATIO = 0.30;
    private static final long HARDCORE_DURATION_MS = 180_000L;
    private static final long CHAT_THROTTLE_MS = 4_000L;
    private static final long SOCIAL_BANTER_INTERVAL_MS = 20_000L;
    private static final long TRADE_COOLDOWN_MS = 5_500L;
    private static final long REQUEST_COOLDOWN_MS = 5_500L;
    private static final long VOLLEY_NORMAL_COOLDOWN_MS = 26_000L;
    private static final long VOLLEY_HARDCORE_COOLDOWN_MS = 11_000L;
    private static final long BOW_CHARGE_DURATION_MS = 650L;

    private static final List<Material> TRADEABLE_POOL = List.of(
            Material.COBBLESTONE, Material.OAK_PLANKS, Material.OAK_LOG, Material.END_STONE,
            Material.RAW_IRON, Material.IRON_INGOT, Material.COAL, Material.BREAD,
            Material.GOLDEN_APPLE, Material.COBWEB, Material.EXPERIENCE_BOTTLE, Material.ENDER_PEARL,
            Material.ARROW, Material.TNT, Material.FLINT_AND_STEEL, Material.WIND_CHARGE,
            Material.FIREWORK_ROCKET
    );

    private static final Pattern ROWS_PATTERN = Pattern.compile(
            "(?:в|на|у)?\\s*(\\d+|один|одна|два|две|дві|три|четыре|чотири|пять|п'ять)\\s*(?:ряд|ряда|рядов|рядів)"
    );

    private static final Pattern SECOND_TEAM_PATTERN = Pattern.compile(
            "(?:вторая|2-?я|двух|два|второй|вторую|друга|другу|2-?а|2)\\s*(?:команда|команду|команди|группа|группу|група|групу)"
    );

    private static final Pattern RETREAT_EXACT_PATTERN = Pattern.compile(
            "^\\s*(?:ну+л+ь?\\s+)?(?:отступаем|відступаємо)[!?.\\s]*$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    // «назад» — приказ только когда это вся команда, а не часть разговора
    private static final Pattern BACK_ORDER_PATTERN = Pattern.compile(
            "^\\s*(?:(?:ну+л+ь?|все|боты|всі|боти)[,\\s]+)?назад[!.\\s]*$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final List<String> DEATH_MESSAGES = List.of(
            "{nick} умер.",
            "Боец {nick} пал в бою.",
            "Потерян боец: {nick}.",
            "{nick} больше не сражается.",
            "{nick} погиб во время сражения.",
            "{nick} пал, его место займёт другой солдат."
    );

    private static final List<String> COMMANDER_PHRASES = List.of(
            "Не отступаем!",
            "Держим позиции!",
            "Защищайте своих!",
            "Мы ещё не проиграли!",
            "За нашего лидера!"
    );

    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<String> nullMembers = new HashSet<>();
    private final Set<String> definedGroups = new HashSet<>();
    private final Map<String, ItemStack> groupShulkers = new LinkedHashMap<>();
    private final Map<String, Boolean> groupInvisibility = new LinkedHashMap<>();
    private final Map<String, String> userGroups = new HashMap<>();
    private final NamespacedKey nullTotemKey = new NamespacedKey(this, "totem_of_null");
    private final NamespacedKey botOwnerKey = new NamespacedKey(this, "null_bot_owner");
    private final NamespacedKey nullRodKey = new NamespacedKey(this, "null_rod");
    private final Map<UUID, Long> nullBalances = new HashMap<>();
    private final Map<UUID, Deque<String>> economyHistory = new HashMap<>();
    private final Map<UUID, Long> rodCooldowns = new HashMap<>();
    private long rodCooldownMs = 60_000L;
    private BukkitTask economySaveTask;
    private int rodBotCount = 50;
    private int rodPearlCount = 24;
    private int rodSpawnBatchSize = 4;
    private long rodSpawnBatchDelayTicks = 5L;
    private int rodWeatherDurationTicks = 240;
    private boolean rodEnabled = true;
    private final Map<UUID, Map<String, ItemStack>> stagedShulkers = new HashMap<>();

    private final Map<UUID, NullBot> activeBots = new HashMap<>();
    // Shared construction locks prevent two builders from trying to modify the same block.
    private final Map<String, UUID> cityBuildBlockOwners = new HashMap<>();
    private final Map<String, Long> cityBuildBlockLockTimes = new HashMap<>();
    private final Map<String, Long> cityBuildConflictNotices = new HashMap<>();
    private final Set<UUID> raidOwners = new HashSet<>();
    private final Map<UUID, Integer> nextStopGroupNumber = new HashMap<>();
    private final Map<UUID, Long> targetCobwebGraceUntilMs = new HashMap<>();

    private final Map<UUID, ItemStack[]> stagedBotArmor = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotSword = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotAxe = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotKirka = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotShield = new HashMap<>();

    private final EnumMap<NullRole, RoleKitPreset> savedRolePresets = new EnumMap<>(NullRole.class);
    private final Map<UUID, EnumMap<NullRole, RoleKitPreset>> stagedRolePresets = new HashMap<>();

    private RoleKitPreset savedCommanderPreset = new RoleKitPreset();
    private final Map<UUID, RoleKitPreset> stagedCommanderPresets = new HashMap<>();

    private final RulesSystem rulesSystem = new RulesSystem();
    private final DigitalDictionary digitalDictionary = new DigitalDictionary();
    private final DigitalEncoder digitalEncoder = new DigitalEncoder(digitalDictionary);
    private final DigitalDecoder digitalDecoder = new DigitalDecoder(digitalDictionary);
    private final ResourceTransfer resourceTransfer = new ResourceTransfer();
    private final ItemPickup itemPickup = new ItemPickup();
    private final WorkWeb workWeb = new WorkWeb();
    private final BuilderAI builderAI = new BuilderAI();
    private final RaiderAI raiderAI = new RaiderAI();
    private final GathererAI gathererAI = new GathererAI();
    private final FighterAI fighterAI = new FighterAI();
    private final HardcoreMode hardcoreMode = new HardcoreMode();
    private final LeaderCommandProcessor leaderCommandProcessor = new LeaderCommandProcessor();
    private final DigitalCommunication digitalCommunication = new DigitalCommunication();
    private final CobwebTacticsEngine cobwebTacticsEngine = new CobwebTacticsEngine();
    private final MacerCombatController macerCombatController = new MacerCombatController();
    private final SpearElytraController spearElytraController = new SpearElytraController();
    private final MaceElytraController maceElytraController = new MaceElytraController();
    private final FormationLayoutEngine formationLayoutEngine = new FormationLayoutEngine();
    private final FormationMemory formationMemory = new FormationMemory();
    private final BattlefieldMemory battlefieldMemory = new BattlefieldMemory();
    private final ReconSystem reconSystem = new ReconSystem();
    private final CommanderSystem commanderSystem = new CommanderSystem();
    private final NullBotBrain nullBotBrain = new NullBotBrain();
    private final NullCitySystem nullCitySystem = new NullCitySystem();
    private final NullGovernanceSystem nullGovernanceSystem = new NullGovernanceSystem();
    private final VillageLifeSystem villageLifeSystem = new VillageLifeSystem();
    private final NullTownOperationsSystem nullTownOperationsSystem = new NullTownOperationsSystem();

    private ItemStack[] savedBotArmor = new ItemStack[4];
    private ItemStack savedBotSword = null;
    private ItemStack savedBotAxe = null;
    private ItemStack savedBotKirka = null;
    private ItemStack savedBotShield = null;

    private int maxBotsPerSpawn = ABSOLUTE_MAX_BOTS;
    private int maxTotalBots = DEFAULT_MAX_TOTAL_BOTS;
    private int goldenApplesPerBot = 32;
    private int cobwebsPerBot = 24;
    private int xpBottlesPerBot = 64;
    private int strengthPotionsPerBot = 8;
    private int speedPotionsPerBot = 8;
    private int fireResistancePotionsPerBot = 8;
    private int endStonesPerBot = 64;
    private int enderPearlsPerBot = 16;
    private int arrowsPerBot = 32;
    private int windChargesPerBot = 32;
    private int fireworksPerBot = 24;
    private int combatRoleTotems = DEFAULT_ROLE_TOTEMS;
    private double botHealThresholdHp = 8.0;
    private double formationBackDistance = 2.4;
    private double formationRowSpacing = 1.6;
    private double formationColSpacing = 1.6;

    private boolean freeModeDefault = false;
    private boolean leaderChatFeedEnabled = true;
    private long chatThrottleMs = CHAT_THROTTLE_MS;
    private long socialBanterIntervalMs = SOCIAL_BANTER_INTERVAL_MS;
    private boolean allowTntRaiding = true;
    private boolean allowFireRaiding = true;
    private int protectedRadiusFromLeader = 6;
    private long hardcoreDurationMs = HARDCORE_DURATION_MS;
    private double hardcoreHealth = 24.0;
    private int hardcoreStrengthAmplifier = 1;

    private String leaderName = "";
    private ItemStack savedStarterShulker = null;
    private BukkitTask botAiTask;
    private long lastSocialBanterMs = 0L;
    private long lastCrowdVolleyMs = 0L;

    @Override
    public void onEnable() {
        for (NullRole role : NullRole.values()) {
            savedRolePresets.put(role, new RoleKitPreset());
        }
        savedCommanderPreset.ensureDefaults(NullRole.ME);
        saveDefaultConfig();
        ensureDefaultConfigKeys();
        loadData();

        var cmd = getCommand("chaosnull");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }

        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player online : Bukkit.getOnlinePlayers()) {
            syncPlayerInvisibility(online);
        }

        for (World world : Bukkit.getWorlds()) {
            removeOrphanBots(world.getEntities());
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                syncPlayerInvisibility(online);
            }
        }, FIVE_MINUTES_TICKS, FIVE_MINUTES_TICKS);

        this.botAiTask = Bukkit.getScheduler().runTaskTimer(this, this::tickBots, 2L, 2L);
        Bukkit.getScheduler().runTaskTimer(this, nullGovernanceSystem::tick, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, villageLifeSystem::tick, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, nullTownOperationsSystem::tick, 20L, 20L);
        Bukkit.getScheduler().runTaskLater(this, this::restoreBotRoster, 40L);

        getLogger().info("ChaosNull (LeafMC 1.21.11) включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size() + ", max-bots: " + maxBotsPerSpawn);
    }

    @Override
    public void onDisable() {
        if (botAiTask != null) {
            botAiTask.cancel();
            botAiTask = null;
        }
        if (economySaveTask != null) {
            economySaveTask.cancel();
            economySaveTask = null;
        }
        hardcoreMode.resetAll();
        clearTemporaryBucketBlocks();
        formationMemory.saveToConfig(getConfig());
        battlefieldMemory.saveToConfig(getConfig());
        rulesSystem.saveToConfig(getConfig());
        saveBotRoster();
        for (NullBot data : new ArrayList<>(activeBots.values())) {
            Entity entity = Bukkit.getEntity(data.botId);
            if (entity != null && entity.isValid()) entity.remove();
        }
        activeBots.clear();
        saveData();
    }


    /*
     * Persistent NULL roster. Bukkit entities do not survive a clean plugin
     * shutdown as managed bots, so we persist their logical state and recreate
     * their bodies after the worlds have loaded.
     */
    private void saveBotRoster() {
        getConfig().set("bot-roster", null);
        int saved = 0;
        for (NullBot data : activeBots.values()) {
            Entity raw = Bukkit.getEntity(data.botId);
            if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) continue;
            String base = "bot-roster." + data.botId;
            Location loc = bot.getLocation();
            getConfig().set(base + ".owner", data.ownerId.toString());
            getConfig().set(base + ".name", data.personaName);
            getConfig().set(base + ".role", data.role.name());
            getConfig().set(base + ".profession", data.primaryProfession.name());
            getConfig().set(base + ".spawn-order", data.spawnOrder);
            getConfig().set(base + ".world", loc.getWorld() == null ? "" : loc.getWorld().getName());
            getConfig().set(base + ".x", loc.getX());
            getConfig().set(base + ".y", loc.getY());
            getConfig().set(base + ".z", loc.getZ());
            getConfig().set(base + ".yaw", loc.getYaw());
            getConfig().set(base + ".pitch", loc.getPitch());
            getConfig().set(base + ".health", Math.max(1.0, bot.getHealth()));
            getConfig().set(base + ".free-mode", true);
            getConfig().set(base + ".golden-apples", data.goldenApples);
            getConfig().set(base + ".cobwebs", data.cobwebs);
            getConfig().set(base + ".xp-bottles", data.xpBottles);
            getConfig().set(base + ".strength-potions", data.strengthPotions);
            getConfig().set(base + ".speed-potions", data.speedPotions);
            getConfig().set(base + ".fire-resistance-potions", data.fireResistancePotions);
            getConfig().set(base + ".end-stones", data.endStones);
            getConfig().set(base + ".ender-pearls", data.enderPearls);
            getConfig().set(base + ".arrows", data.arrows);
            getConfig().set(base + ".wind-charges", data.windCharges);
            getConfig().set(base + ".fireworks", data.fireworks);
            getConfig().set(base + ".bows", data.bows);
            getConfig().set(base + ".totems", data.totems);
            getConfig().set(base + ".water-buckets", data.waterBuckets);
            getConfig().set(base + ".lava-buckets", data.lavaBuckets);
            getConfig().set(base + ".backpack", null);
            for (Map.Entry<Material, Integer> item : data.backpack.entrySet()) {
                getConfig().set(base + ".backpack." + item.getKey().name(), item.getValue());
            }
            getConfig().set(base + ".helmet", cloneOrNull(bot.getEquipment().getHelmet()));
            getConfig().set(base + ".chestplate", cloneOrNull(bot.getEquipment().getChestplate()));
            getConfig().set(base + ".leggings", cloneOrNull(bot.getEquipment().getLeggings()));
            getConfig().set(base + ".boots", cloneOrNull(bot.getEquipment().getBoots()));
            getConfig().set(base + ".main-hand", cloneOrNull(bot.getEquipment().getItemInMainHand()));
            getConfig().set(base + ".off-hand", cloneOrNull(bot.getEquipment().getItemInOffHand()));
            getConfig().set(base + ".history", new ArrayList<>(data.actionHistory));
            saved++;
        }
        getConfig().set("bot-roster-count", saved);
        saveConfig();
    }

    private void restoreBotRoster() {
        ConfigurationSection root = getConfig().getConfigurationSection("bot-roster");
        if (root == null || root.getKeys(false).isEmpty()) return;
        int restored = 0;
        for (String key : new ArrayList<>(root.getKeys(false))) {
            try {
                ConfigurationSection sec = root.getConfigurationSection(key);
                if (sec == null) continue;
                UUID ownerId = UUID.fromString(sec.getString("owner", ""));
                World world = Bukkit.getWorld(sec.getString("world", ""));
                if (world == null) {
                    getLogger().warning("Не удалось восстановить NULL-бота " + key + ": мир не загружен.");
                    continue;
                }
                NullRole role = NullRole.valueOf(sec.getString("role", "SOLDIER"));
                Profession profession = Profession.valueOf(sec.getString("profession", "GATHERERS"));
                Location loc = new Location(world, sec.getDouble("x"), sec.getDouble("y"), sec.getDouble("z"),
                        (float) sec.getDouble("yaw"), (float) sec.getDouble("pitch"));
                if (!loc.getBlock().isPassable() || !loc.clone().add(0, 1, 0).getBlock().isPassable()) {
                    loc = world.getHighestBlockAt(loc).getLocation().add(0.5, 1.0, 0.5);
                }
                Zombie bot = spawnBotBody(world, loc, ownerId, role);
                if (bot == null) continue;
                String nick = sec.getString("name", generateRandomBotNick());
                bot.customName(Component.text(nick));
                NullBot data = new NullBot(bot.getUniqueId(), ownerId, nick, role, profession,
                        true,
                        sec.getInt("golden-apples"), sec.getInt("cobwebs"), sec.getInt("xp-bottles"),
                        sec.getInt("end-stones"), sec.getInt("ender-pearls"), sec.getInt("arrows"),
                        sec.getInt("wind-charges"), sec.getInt("fireworks"), sec.getInt("bows"),
                        sec.getInt("totems"), sec.getInt("spawn-order"));
                data.freeMode = true;
                data.state = BotBehaviorState.FREE;
                data.strengthPotions = Math.max(0, sec.getInt("strength-potions", strengthPotionsPerBot));
                data.speedPotions = Math.max(0, sec.getInt("speed-potions", speedPotionsPerBot));
                data.fireResistancePotions = Math.max(0, sec.getInt("fire-resistance-potions", fireResistancePotionsPerBot));
                data.waterBuckets = Math.max(0, Math.min(3, sec.getInt("water-buckets", 3)));
                data.lavaBuckets = Math.max(0, Math.min(3, sec.getInt("lava-buckets", 3)));
                for (String materialName : sec.getConfigurationSection("backpack") == null
                        ? Collections.<String>emptyList()
                        : sec.getConfigurationSection("backpack").getKeys(false)) {
                    Material material = Material.matchMaterial(materialName);
                    int amount = sec.getInt("backpack." + materialName);
                    if (material != null && amount > 0) data.addBackpackItem(material, amount);
                }
                for (String entry : sec.getStringList("history")) data.recordAction(entry);
                activeBots.put(bot.getUniqueId(), data);
                applyRoleKitToBot(bot, data);
                EntityEquipment eq = bot.getEquipment();
                if (eq != null) {
                    ItemStack helmet = sec.getItemStack("helmet");
                    ItemStack chest = sec.getItemStack("chestplate");
                    ItemStack legs = sec.getItemStack("leggings");
                    ItemStack boots = sec.getItemStack("boots");
                    ItemStack hand = sec.getItemStack("main-hand");
                    ItemStack off = sec.getItemStack("off-hand");
                    if (helmet != null) eq.setHelmet(helmet);
                    if (chest != null) eq.setChestplate(chest);
                    if (legs != null) eq.setLeggings(legs);
                    if (boots != null) eq.setBoots(boots);
                    if (hand != null) eq.setItemInMainHand(hand);
                    if (off != null) eq.setItemInOffHand(off);
                }
                bot.setHealth(Math.min(bot.getHealth(), Math.max(1.0, Math.min(bot.getAttribute(Attribute.MAX_HEALTH).getValue(), sec.getDouble("health", bot.getHealth())))));
                commanderSystem.ensureCommanderExists(ownerId);
                restored++;
            } catch (Throwable ex) {
                getLogger().warning("Ошибка восстановления NULL-бота " + key + ": " + ex.getMessage());
            }
        }
        getConfig().set("bot-roster", null);
        saveConfig();
        if (restored > 0) getLogger().info("Восстановлено NULL-ботов: " + restored + ". Все перешли в свободный режим.");
    }

    private void sendLeaderReport(Player leader, boolean history) {
        List<String> lines = new ArrayList<>();
        lines.add("<dark_purple><bold>NULLFACTION | ОТЧЁТ ЛИДЕРУ</bold></dark_purple>");
        lines.add("<gray>Ботов в сети: <white>" + activeBots.size());
        int gathered = 0;
        int completed = 0;
        for (NullBot bot : activeBots.values()) {
            gathered += bot.backpack.values().stream().mapToInt(Integer::intValue).sum();
            completed += bot.actionHistory.size();
        }
        lines.add("<gray>Ресурсов в рюкзаках: <white>" + gathered);
        lines.add("<gray>Записей о действиях: <white>" + completed);
        int shown = 0;
        for (NullBot bot : activeBots.values()) {
            if (shown >= (history ? 20 : 8)) break;
            String last = bot.actionHistory.peekLast();
            if (last == null) continue;
            lines.add("<yellow>" + bot.personaName + "</yellow><gray>: " + last);
            shown++;
        }
        if (shown == 0) lines.add("<gray>Новых записей пока нет.");
        for (String line : lines) leader.sendMessage(mm.deserialize(line));
        getConfig().set("leader-reports.last-generated", System.currentTimeMillis());
        getConfig().set("leader-reports.last-lines", new ArrayList<>(lines));
        saveConfig();
    }

    private void ensureDefaultConfigKeys() {
        ConfigurationSection webSec = getConfig().getConfigurationSection("work-web.professions");
        if (webSec == null) {
            getConfig().set("work-web.professions.builders", 2);
            getConfig().set("work-web.professions.raiders", 2);
            getConfig().set("work-web.professions.gatherers", 4);
            getConfig().set("work-web.professions.fighters", 4);
        }
        if (!getConfig().isSet("bot-config.arrows-per-bot")) getConfig().set("bot-config.arrows-per-bot", 32);
        if (!getConfig().isSet("bot-config.wind-charges-per-bot")) getConfig().set("bot-config.wind-charges-per-bot", 32);
        if (!getConfig().isSet("bot-config.fireworks-per-bot")) getConfig().set("bot-config.fireworks-per-bot", 24);
        if (!getConfig().isSet("bot-config.strength-potions-per-bot")) getConfig().set("bot-config.strength-potions-per-bot", 8);
        if (!getConfig().isSet("bot-config.speed-potions-per-bot")) getConfig().set("bot-config.speed-potions-per-bot", 8);
        if (!getConfig().isSet("bot-config.fire-resistance-potions-per-bot")) getConfig().set("bot-config.fire-resistance-potions-per-bot", 8);
        if (!getConfig().isSet("bot-config.totems-per-role-bot")) getConfig().set("bot-config.totems-per-role-bot", DEFAULT_ROLE_TOTEMS);
        if (!getConfig().isSet("ai-civilization.free-mode-default")) getConfig().set("ai-civilization.free-mode-default", false);
        if (!getConfig().isSet("ai-civilization.leader-chat-feed")) getConfig().set("ai-civilization.leader-chat-feed", true);
        if (!getConfig().isSet("ai-civilization.chat-throttle-ms")) getConfig().set("ai-civilization.chat-throttle-ms", CHAT_THROTTLE_MS);
        if (!getConfig().isSet("ai-civilization.social-banter-interval-ms")) getConfig().set("ai-civilization.social-banter-interval-ms", SOCIAL_BANTER_INTERVAL_MS);
        if (!getConfig().isSet("raiders.allow-tnt")) getConfig().set("raiders.allow-tnt", true);
        if (!getConfig().isSet("raiders.allow-fire")) getConfig().set("raiders.allow-fire", true);
        if (!getConfig().isSet("raiders.leader-safe-radius")) getConfig().set("raiders.leader-safe-radius", 6);
        if (!getConfig().isSet("hardcore-mode.duration-ms")) getConfig().set("hardcore-mode.duration-ms", HARDCORE_DURATION_MS);
        if (!getConfig().isSet("hardcore-mode.health")) getConfig().set("hardcore-mode.health", 24.0);
        if (!getConfig().isSet("hardcore-mode.strength-amplifier")) getConfig().set("hardcore-mode.strength-amplifier", 2);
        if (!getConfig().isSet("economy.starting-balance")) getConfig().set("economy.starting-balance", 0L);
        if (!getConfig().isSet("economy.rewards.task-complete")) getConfig().set("economy.rewards.task-complete", 5L);
        if (!getConfig().isSet("economy.rewards.bot-kill")) getConfig().set("economy.rewards.bot-kill", 2L);
        if (!getConfig().isSet("economy.max-balance")) getConfig().set("economy.max-balance", 2_000_000_000L);
        if (!getConfig().isSet("null-rod.enabled")) getConfig().set("null-rod.enabled", true);
        if (!getConfig().isSet("null-rod.cooldown-ms")) getConfig().set("null-rod.cooldown-ms", 60_000L);
        if (!getConfig().isSet("null-rod.bot-count")) getConfig().set("null-rod.bot-count", 50);
        if (!getConfig().isSet("null-rod.ender-pearl-count")) getConfig().set("null-rod.ender-pearl-count", 24);
        if (!getConfig().isSet("null-rod.spawn-batch-size")) getConfig().set("null-rod.spawn-batch-size", 4);
        if (!getConfig().isSet("null-rod.spawn-batch-delay-ticks")) getConfig().set("null-rod.spawn-batch-delay-ticks", 5L);
        if (!getConfig().isSet("null-rod.weather-duration-ticks")) getConfig().set("null-rod.weather-duration-ticks", 240);
        rulesSystem.registerDefaultsIfMissing(getConfig());
    }

    private void loadData() {
        reloadConfig();
        ensureDefaultConfigKeys();

        String rawLeader = getConfig().getString("leader", "");
        leaderName = rawLeader == null ? "" : rawLeader.trim();

        nullMembers.clear();
        for (String name : getConfig().getStringList("members")) {
            if (name != null && !name.isBlank()) {
                nullMembers.add(name.toLowerCase(Locale.ROOT));
            }
        }

        ItemStack loadedShulker = getConfig().getItemStack("starter-shulker");
        if (loadedShulker != null && isShulkerBox(loadedShulker)) {
            savedStarterShulker = loadedShulker.clone();
            savedStarterShulker.setAmount(1);
        } else {
            savedStarterShulker = null;
        }

        nullBalances.clear();
        ConfigurationSection balancesSection = getConfig().getConfigurationSection("economy.balances");
        if (balancesSection != null) {
            for (String rawUuid : balancesSection.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(rawUuid);
                    nullBalances.put(id, Math.max(0L, balancesSection.getLong(rawUuid, 0L)));
                } catch (IllegalArgumentException ignored) {
                    getLogger().warning("Пропущен некорректный UUID в economy.balances: " + rawUuid);
                }
            }
        }
        economyHistory.clear();
        ConfigurationSection historySection = getConfig().getConfigurationSection("economy.history");
        if (historySection != null) {
            for (String rawUuid : historySection.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(rawUuid);
                    Deque<String> history = new ArrayDeque<>();
                    for (String entry : historySection.getStringList(rawUuid)) {
                        if (entry != null && !entry.isBlank()) history.addLast(entry);
                        while (history.size() > 20) history.removeFirst();
                    }
                    economyHistory.put(id, history);
                } catch (IllegalArgumentException ignored) {
                    getLogger().warning("Пропущен некорректный UUID в economy.history: " + rawUuid);
                }
            }
        }
        rodEnabled = getConfig().getBoolean("null-rod.enabled", true);
        rodCooldownMs = Math.max(5_000L, getConfig().getLong("null-rod.cooldown-ms", 60_000L));
        rodBotCount = Math.max(1, Math.min(100, getConfig().getInt("null-rod.bot-count", 50)));
        rodPearlCount = Math.max(1, Math.min(100, getConfig().getInt("null-rod.ender-pearl-count", 24)));
        rodSpawnBatchSize = Math.max(1, Math.min(10, getConfig().getInt("null-rod.spawn-batch-size", 4)));
        rodSpawnBatchDelayTicks = Math.max(1L, Math.min(100L, getConfig().getLong("null-rod.spawn-batch-delay-ticks", 5L)));
        rodWeatherDurationTicks = Math.max(40, Math.min(1200, getConfig().getInt("null-rod.weather-duration-ticks", 240)));

        definedGroups.clear();
        groupShulkers.clear();
        groupInvisibility.clear();
        ConfigurationSection groupsSection = getConfig().getConfigurationSection("groups");
        if (groupsSection != null) {
            for (String rawGroup : groupsSection.getKeys(false)) {
                String groupKey = normalizeGroupName(rawGroup);
                if (groupKey.isEmpty()) continue;
                definedGroups.add(groupKey);
                groupInvisibility.put(groupKey, groupsSection.getBoolean(rawGroup + ".invisibility", true));
                ItemStack groupItem = groupsSection.getItemStack(rawGroup + ".shulker");
                if (groupItem != null && isShulkerBox(groupItem)) {
                    ItemStack copy = groupItem.clone();
                    copy.setAmount(1);
                    groupShulkers.put(groupKey, copy);
                }
            }
        }

        userGroups.clear();
        ConfigurationSection userGroupsSection = getConfig().getConfigurationSection("user-groups");
        if (userGroupsSection != null) {
            for (String rawUser : userGroupsSection.getKeys(false)) {
                String assignedGroup = normalizeGroupName(userGroupsSection.getString(rawUser, ""));
                if (!assignedGroup.isEmpty() && definedGroups.contains(assignedGroup)) {
                    userGroups.put(rawUser.toLowerCase(Locale.ROOT), assignedGroup);
                }
            }
        }

        int configuredMax = getConfig().getInt("bot-config.max-bots", ABSOLUTE_MAX_BOTS);
        maxBotsPerSpawn = Math.max(1, Math.min(ABSOLUTE_MAX_BOTS, configuredMax));
        int configuredTotal = getConfig().getInt("bot-config.max-total-bots", DEFAULT_MAX_TOTAL_BOTS);
        if (configuredTotal == 30) {
            // 30 — старое значение по умолчанию, которое плагин сам записал в config.yml; поднимаем до нового максимума
            configuredTotal = DEFAULT_MAX_TOTAL_BOTS;
            getLogger().info("bot-config.max-total-bots: старое значение 30 заменено на " + DEFAULT_MAX_TOTAL_BOTS);
        }
        maxTotalBots = Math.max(1, Math.min(ABSOLUTE_MAX_BOTS, configuredTotal));
        goldenApplesPerBot = Math.max(0, Math.min(12, getConfig().getInt("bot-config.golden-apples-per-bot", 8)));
        cobwebsPerBot = Math.max(0, getConfig().getInt("bot-config.cobwebs-per-bot", 24));
        xpBottlesPerBot = Math.max(0, getConfig().getInt("bot-config.xp-bottles-per-bot", 64));
        strengthPotionsPerBot = Math.max(0, getConfig().getInt("bot-config.strength-potions-per-bot", 8));
        speedPotionsPerBot = Math.max(0, getConfig().getInt("bot-config.speed-potions-per-bot", 8));
        fireResistancePotionsPerBot = Math.max(0, getConfig().getInt("bot-config.fire-resistance-potions-per-bot", 8));
        endStonesPerBot = Math.max(0, getConfig().getInt("bot-config.end-stones-per-bot", 64));
        enderPearlsPerBot = Math.max(0, getConfig().getInt("bot-config.ender-pearls-per-bot", 16));
        arrowsPerBot = Math.max(0, getConfig().getInt("bot-config.arrows-per-bot", 32));
        windChargesPerBot = Math.max(0, getConfig().getInt("bot-config.wind-charges-per-bot", 32));
        fireworksPerBot = Math.max(0, getConfig().getInt("bot-config.fireworks-per-bot", 24));
        combatRoleTotems = Math.max(0, Math.min(2, getConfig().getInt("bot-config.totems-per-role-bot", DEFAULT_ROLE_TOTEMS)));
        botHealThresholdHp = Math.max(1.0, Math.min(BOT_MAX_HP, getConfig().getDouble("bot-config.heal-threshold-hp", 8.0)));

        formationBackDistance = Math.max(1.2, getConfig().getDouble("bot-config.formation.back-distance", 2.4));
        formationRowSpacing = Math.max(1.2, getConfig().getDouble("bot-config.formation.row-spacing", 1.6));
        formationColSpacing = Math.max(1.2, getConfig().getDouble("bot-config.formation.col-spacing", 1.6));

        savedBotArmor = new ItemStack[4];
        ConfigurationSection botArmorSec = getConfig().getConfigurationSection("bot-config.armor");
        if (botArmorSec != null) {
            savedBotArmor[0] = cloneOrNull(botArmorSec.getItemStack("helmet"));
            savedBotArmor[1] = cloneOrNull(botArmorSec.getItemStack("chestplate"));
            savedBotArmor[2] = cloneOrNull(botArmorSec.getItemStack("leggings"));
            savedBotArmor[3] = cloneOrNull(botArmorSec.getItemStack("boots"));
        }
        savedBotSword = cloneOrNull(getConfig().getConfigurationSection("bot-config") != null ? getConfig().getItemStack("bot-config.sword") : null);
        savedBotAxe = cloneOrNull(getConfig().getItemStack("bot-config.axe"));
        savedBotKirka = cloneOrNull(getConfig().getItemStack("bot-config.kirka"));
        savedBotShield = cloneShieldOrNull(getConfig().getItemStack("bot-config.shield"));

        for (NullRole role : NullRole.values()) {
            RoleKitPreset preset = new RoleKitPreset();
            ConfigurationSection roleSec = getConfig().getConfigurationSection("bot-config.roles." + role.configKey);
            if (roleSec != null) {
                preset.armor[0] = cloneOrNull(roleSec.getItemStack("armor.helmet"));
                preset.armor[1] = cloneOrNull(roleSec.getItemStack("armor.chestplate"));
                preset.armor[2] = cloneOrNull(roleSec.getItemStack("armor.leggings"));
                preset.armor[3] = cloneOrNull(roleSec.getItemStack("armor.boots"));
                preset.mace = cloneOrNull(roleSec.getItemStack("mace"));
                preset.sword = cloneOrNull(roleSec.getItemStack("sword"));
                preset.spear = cloneOrNull(roleSec.getItemStack("spear"));
                preset.elytra = cloneOrNull(roleSec.getItemStack("elytra"));
            }
            preset.ensureDefaults(role);
            savedRolePresets.put(role, preset);
        }

        savedCommanderPreset = new RoleKitPreset();
        ConfigurationSection commSec = getConfig().getConfigurationSection("bot-config.commander");
        if (commSec != null) {
            savedCommanderPreset.armor[0] = cloneOrNull(commSec.getItemStack("armor.helmet"));
            savedCommanderPreset.armor[1] = cloneOrNull(commSec.getItemStack("armor.chestplate"));
            savedCommanderPreset.armor[2] = cloneOrNull(commSec.getItemStack("armor.leggings"));
            savedCommanderPreset.armor[3] = cloneOrNull(commSec.getItemStack("armor.boots"));
            savedCommanderPreset.mace = cloneOrNull(commSec.getItemStack("mace"));
            savedCommanderPreset.sword = cloneOrNull(commSec.getItemStack("sword"));
            savedCommanderPreset.elytra = cloneOrNull(commSec.getItemStack("elytra"));
        }
        savedCommanderPreset.ensureDefaults(NullRole.ME);

        freeModeDefault = getConfig().getBoolean("ai-civilization.free-mode-default", false);
        leaderChatFeedEnabled = getConfig().getBoolean("ai-civilization.leader-chat-feed", true);
        chatThrottleMs = Math.max(1_500L, getConfig().getLong("ai-civilization.chat-throttle-ms", CHAT_THROTTLE_MS));
        socialBanterIntervalMs = Math.max(10_000L, getConfig().getLong("ai-civilization.social-banter-interval-ms", SOCIAL_BANTER_INTERVAL_MS));

        allowTntRaiding = getConfig().getBoolean("raiders.allow-tnt", true);
        allowFireRaiding = getConfig().getBoolean("raiders.allow-fire", true);
        protectedRadiusFromLeader = Math.max(2, getConfig().getInt("raiders.leader-safe-radius", 6));

        hardcoreDurationMs = Math.max(15_000L, getConfig().getLong("hardcore-mode.duration-ms", HARDCORE_DURATION_MS));
        hardcoreHealth = Math.max(10.0, Math.min(40.0, getConfig().getDouble("hardcore-mode.health", 24.0)));
        hardcoreStrengthAmplifier = Math.max(0, Math.min(4, getConfig().getInt("hardcore-mode.strength-amplifier", 2)));

        workWeb.loadWeightsFromConfig(getConfig().getConfigurationSection("work-web.professions"));
        rulesSystem.loadFromConfig(getConfig());
        formationMemory.loadFromConfig(getConfig());
        battlefieldMemory.loadFromConfig(getConfig());
        nullGovernanceSystem.loadFromConfig(getConfig());
        villageLifeSystem.loadFromConfig(getConfig());
        nullTownOperationsSystem.loadFromConfig(getConfig());
    }

    private void saveData() {
        getConfig().set("leader", leaderName);

        List<String> sortedMembers = new ArrayList<>(nullMembers);
        Collections.sort(sortedMembers);
        getConfig().set("members", sortedMembers);

        getConfig().set("economy.balances", null);
        for (Map.Entry<UUID, Long> entry : nullBalances.entrySet()) {
            getConfig().set("economy.balances." + entry.getKey(), Math.max(0L, entry.getValue()));
        }
        getConfig().set("economy.history", null);
        for (Map.Entry<UUID, Deque<String>> entry : economyHistory.entrySet()) {
            getConfig().set("economy.history." + entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        getConfig().set("null-rod.enabled", rodEnabled);
        getConfig().set("null-rod.cooldown-ms", rodCooldownMs);
        getConfig().set("null-rod.bot-count", rodBotCount);
        getConfig().set("null-rod.ender-pearl-count", rodPearlCount);
        getConfig().set("null-rod.spawn-batch-size", rodSpawnBatchSize);
        getConfig().set("null-rod.spawn-batch-delay-ticks", rodSpawnBatchDelayTicks);
        getConfig().set("null-rod.weather-duration-ticks", rodWeatherDurationTicks);

        if (savedStarterShulker != null) {
            getConfig().set("starter-shulker", savedStarterShulker.clone());
        } else {
            getConfig().set("starter-shulker", null);
        }

        for (String group : definedGroups) {
            getConfig().set("groups." + group + ".created", true);
            getConfig().set("groups." + group + ".invisibility", groupInvisibility.getOrDefault(group, true));
            ItemStack shulker = groupShulkers.get(group);
            if (shulker != null) {
                getConfig().set("groups." + group + ".shulker", shulker.clone());
            }
        }

        for (Map.Entry<String, String> entry : userGroups.entrySet()) {
            if (definedGroups.contains(entry.getValue())) {
                getConfig().set("user-groups." + entry.getKey(), entry.getValue());
            }
        }

        getConfig().set("bot-config.min-bots", MIN_BOTS);
        getConfig().set("bot-config.max-bots", maxBotsPerSpawn);
        getConfig().set("bot-config.max-total-bots", maxTotalBots);
        getConfig().set("bot-config.golden-apples-per-bot", goldenApplesPerBot);
        getConfig().set("bot-config.cobwebs-per-bot", cobwebsPerBot);
        getConfig().set("bot-config.xp-bottles-per-bot", xpBottlesPerBot);
        getConfig().set("bot-config.strength-potions-per-bot", strengthPotionsPerBot);
        getConfig().set("bot-config.speed-potions-per-bot", speedPotionsPerBot);
        getConfig().set("bot-config.fire-resistance-potions-per-bot", fireResistancePotionsPerBot);
        getConfig().set("bot-config.end-stones-per-bot", endStonesPerBot);
        getConfig().set("bot-config.ender-pearls-per-bot", enderPearlsPerBot);
        getConfig().set("bot-config.arrows-per-bot", arrowsPerBot);
        getConfig().set("bot-config.wind-charges-per-bot", windChargesPerBot);
        getConfig().set("bot-config.fireworks-per-bot", fireworksPerBot);
        getConfig().set("bot-config.totems-per-role-bot", combatRoleTotems);
        getConfig().set("bot-config.heal-threshold-hp", botHealThresholdHp);
        getConfig().set("bot-config.formation.back-distance", formationBackDistance);
        getConfig().set("bot-config.formation.row-spacing", formationRowSpacing);
        getConfig().set("bot-config.formation.col-spacing", formationColSpacing);
        getConfig().set("bot-config.armor.helmet", cloneOrNull(savedBotArmor[0]));
        getConfig().set("bot-config.armor.chestplate", cloneOrNull(savedBotArmor[1]));
        getConfig().set("bot-config.armor.leggings", cloneOrNull(savedBotArmor[2]));
        getConfig().set("bot-config.armor.boots", cloneOrNull(savedBotArmor[3]));
        getConfig().set("bot-config.sword", cloneOrNull(savedBotSword));
        getConfig().set("bot-config.axe", cloneOrNull(savedBotAxe));
        getConfig().set("bot-config.kirka", cloneOrNull(savedBotKirka));
        getConfig().set("bot-config.shield", cloneShieldOrNull(savedBotShield));

        for (NullRole role : NullRole.values()) {
            RoleKitPreset preset = savedRolePresets.get(role);
            if (preset == null) continue;
            String base = "bot-config.roles." + role.configKey;
            getConfig().set(base + ".armor.helmet", cloneOrNull(preset.armor[0]));
            getConfig().set(base + ".armor.chestplate", cloneOrNull(preset.armor[1]));
            getConfig().set(base + ".armor.leggings", cloneOrNull(preset.armor[2]));
            getConfig().set(base + ".armor.boots", cloneOrNull(preset.armor[3]));
            getConfig().set(base + ".mace", cloneOrNull(preset.mace));
            getConfig().set(base + ".sword", cloneOrNull(preset.sword));
            getConfig().set(base + ".spear", cloneOrNull(preset.spear));
            getConfig().set(base + ".elytra", cloneOrNull(preset.elytra));
        }

        if (savedCommanderPreset != null) {
            String base = "bot-config.commander";
            getConfig().set(base + ".armor.helmet", cloneOrNull(savedCommanderPreset.armor[0]));
            getConfig().set(base + ".armor.chestplate", cloneOrNull(savedCommanderPreset.armor[1]));
            getConfig().set(base + ".armor.leggings", cloneOrNull(savedCommanderPreset.armor[2]));
            getConfig().set(base + ".armor.boots", cloneOrNull(savedCommanderPreset.armor[3]));
            getConfig().set(base + ".mace", cloneOrNull(savedCommanderPreset.mace));
            getConfig().set(base + ".sword", cloneOrNull(savedCommanderPreset.sword));
            getConfig().set(base + ".elytra", cloneOrNull(savedCommanderPreset.elytra));
        }

        getConfig().set("ai-civilization.free-mode-default", freeModeDefault);
        getConfig().set("ai-civilization.leader-chat-feed", leaderChatFeedEnabled);
        getConfig().set("ai-civilization.chat-throttle-ms", chatThrottleMs);
        getConfig().set("ai-civilization.social-banter-interval-ms", socialBanterIntervalMs);
        nullGovernanceSystem.saveToConfig(getConfig());
        villageLifeSystem.saveToConfig(getConfig());
        nullTownOperationsSystem.saveToConfig(getConfig());
        getConfig().set("raiders.allow-tnt", allowTntRaiding);
        getConfig().set("raiders.allow-fire", allowFireRaiding);
        getConfig().set("raiders.leader-safe-radius", protectedRadiusFromLeader);
        getConfig().set("hardcore-mode.duration-ms", hardcoreDurationMs);
        getConfig().set("hardcore-mode.health", hardcoreHealth);
        getConfig().set("hardcore-mode.strength-amplifier", hardcoreStrengthAmplifier);
        workWeb.saveWeightsToConfig(getConfig());
        rulesSystem.saveToConfig(getConfig());
        formationMemory.saveToConfig(getConfig());
        battlefieldMemory.saveToConfig(getConfig());

        saveConfig();
    }

    private boolean isGroupInvisibilityEnabled(String groupName) {
        if (groupName == null || groupName.isEmpty()) return true;
        return groupInvisibility.getOrDefault(groupName, true);
    }

    private void applyGroupInvisibilityState(String groupName, boolean enabled) {
        String norm = normalizeGroupName(groupName);
        groupInvisibility.put(norm, enabled);
        for (Map.Entry<String, String> entry : userGroups.entrySet()) {
            if (norm.equals(entry.getValue())) {
                Player target = Bukkit.getPlayerExact(entry.getKey());
                if (target != null && target.isOnline()) {
                    if (enabled && !isStrictLeaderPlayer(target)) {
                        ensureInfiniteInvisibility(target);
                    } else if (!enabled && !isStrictLeaderPlayer(target)) {
                        clearInvisibility(target);
                    }
                }
            }
        }
    }

    private void syncPlayerInvisibility(Player player) {
        if (player == null || !player.isOnline()) return;
        if (isStrictLeaderPlayer(player)) {
            clearInvisibility(player);
            return;
        }
        String lower = player.getName().toLowerCase(Locale.ROOT);
        if (nullMembers.contains(lower)) {
            String assignedGroup = userGroups.get(lower);
            if (assignedGroup != null && !isGroupInvisibilityEnabled(assignedGroup)) {
                clearInvisibility(player);
                return;
            }
            ensureInfiniteInvisibility(player);
        }
    }

    private void ensureInfiniteInvisibility(Player player) {
        if (player == null || !player.isOnline() || isStrictLeaderPlayer(player)) return;
        PotionEffect existing = player.getPotionEffect(PotionEffectType.INVISIBILITY);
        if (existing == null || (!existing.isInfinite() && existing.getDuration() < 200)) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.INVISIBILITY,
                    PotionEffect.INFINITE_DURATION,
                    0,
                    false,
                    false,
                    false
            ));
        }
    }

    private void clearInvisibility(Player player) {
        if (player != null && player.isOnline()) {
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
    }

    private String normalizeGroupName(String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.ROOT).replace('.', '_');
    }

    private boolean isNullMember(Player player) {
        return nullMembers.contains(player.getName().toLowerCase(Locale.ROOT));
    }

    private boolean isPartOfNullSide(LivingEntity entity, UUID botOwnerId) {
        if (entity.getUniqueId().equals(botOwnerId)) return true;
        if (activeBots.containsKey(entity.getUniqueId())) return true;
        if (entity instanceof Player player) {
            return isNullMember(player) || isLeader(player);
        }
        return false;
    }

    private boolean canBotAttackEntity(LivingEntity entity, UUID botOwnerId) {
        return entity != null
                && entity.isValid()
                && !entity.isDead()
                && entity.getHealth() > 0.0
                && !entity.isInvulnerable()
                && !(entity instanceof ArmorStand)
                && !isProtectedPlayer(entity, botOwnerId)
                && !isPartOfNullSide(entity, botOwnerId);
    }

    /** Наблюдателей, творческий режим и скрытых (vanish) игроков боты не трогают. */
    private boolean isProtectedPlayer(LivingEntity entity, UUID botOwnerId) {
        if (!(entity instanceof Player player)) return false;
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return true;
        Player owner = Bukkit.getPlayer(botOwnerId);
        return owner != null && !owner.canSee(player);
    }

    private boolean hasLeader() {
        return leaderName != null && !leaderName.isBlank();
    }

    private boolean isLeader(CommandSender sender) {
        if (!(sender instanceof Player player)) return true;
        return hasLeader() && player.getName().equalsIgnoreCase(leaderName);
    }

    private boolean isStrictLeaderPlayer(CommandSender sender) {
        return sender instanceof Player player
                && hasLeader()
                && player.getName().equalsIgnoreCase(leaderName);
    }

    private boolean canUseGeneralCommands(CommandSender sender) {
        if (!(sender instanceof Player player)) return true;
        return player.isOp() || isLeader(player);
    }

    private boolean canManageLeader(CommandSender sender) {
        if (!(sender instanceof Player player)) return true;
        if (!hasLeader()) return player.isOp();
        return player.getName().equalsIgnoreCase(leaderName);
    }

    private boolean isShulkerBox(ItemStack item) {
        return item != null
                && item.getType() != Material.AIR
                && Tag.SHULKER_BOXES.isTagged(item.getType());
    }

    private boolean isCompletelyEmpty(Player player) {
        PlayerInventory inv = player.getInventory();
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() != Material.AIR && item.getAmount() > 0) return false;
        }
        for (ItemStack armor : inv.getArmorContents()) {
            if (armor != null && armor.getType() != Material.AIR && armor.getAmount() > 0) return false;
        }
        ItemStack offHand = inv.getItemInOffHand();
        return offHand == null || offHand.getType() == Material.AIR || offHand.getAmount() <= 0;
    }

    private void sendMsg(CommandSender sender, String key, String... replacements) {
        String raw = getConfig().getString("messages." + key, "");
        if (raw == null || raw.isEmpty()) return;
        String displayLeader = hasLeader() ? leaderName : "не назначен";
        raw = raw.replace("{leader}", displayLeader);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            raw = raw.replace(replacements[i], replacements[i + 1]);
        }
        sender.sendMessage(mm.deserialize(raw));
    }

    private void sendBotDirect(CommandSender sender, String text) {
        sender.sendMessage(mm.deserialize("<dark_purple>[NULL] <gray>" + text));
    }

    private void sendLeaderFeed(NullBot bot, String text, long now) {
        if (!leaderChatFeedEnabled) return;
        if (now - bot.lastLeaderChatMs < chatThrottleMs) return;
        Player leader = Bukkit.getPlayer(bot.ownerId);
        if (leader == null || !leader.isOnline()) return;
        bot.lastLeaderChatMs = now;
        leader.sendMessage(Component.text("[NULLFACTION] ", NamedTextColor.DARK_GRAY)
                .append(Component.text(bot.personaName + " [" + bot.role.shortTag + "] ", NamedTextColor.YELLOW))
                .append(Component.text(text, NamedTextColor.GRAY)));
    }

    private String getBotNick(Zombie bot) {
        String nick = bot.customName() != null
                ? PlainTextComponentSerializer.plainText().serialize(bot.customName())
                : "NULL_Bot";
        return nick.isBlank() ? "NULL_Bot" : nick;
    }

    private void broadcastBotJoined(Zombie bot) {
        Bukkit.broadcast(Component.text(getBotNick(bot) + " зашёл в игру", NamedTextColor.YELLOW));
    }

    private void broadcastBotGenuineDeath(Zombie bot, NullBot data, EntityDamageEvent lastDamage) {
        String nick = getBotNick(bot);
        String template = DEATH_MESSAGES.get(ThreadLocalRandom.current().nextInt(DEATH_MESSAGES.size()));
        String baseMsg = template.replace("{nick}", nick);

        String reasonSuffix = "";
        if (lastDamage != null && lastDamage.getCause() != null) {
            reasonSuffix = switch (lastDamage.getCause()) {
                case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK -> " (в ближнем бою)";
                case PROJECTILE -> " (от снаряда)";
                case FALL -> " (при падении)";
                case LAVA -> " (в лаве)";
                case FIRE, FIRE_TICK -> " (в огне)";
                case BLOCK_EXPLOSION, ENTITY_EXPLOSION -> " (от взрыва)";
                case VOID -> " (в бездне)";
                case DROWNING -> " (в воде)";
                case MAGIC, POISON, WITHER -> " (от эффектов)";
                default -> "";
            };
        }

        Bukkit.broadcast(Component.text(baseMsg + reasonSuffix, NamedTextColor.YELLOW));

        UUID commId = commanderSystem.getCommanderBotId();
        if (commId != null && activeBots.containsKey(commId)) {
            NullBot commData = activeBots.get(commId);
            commData.recordAction("Потерян боец " + nick + reasonSuffix);
            sendLeaderFeed(commData, "фиксирует потерю бойца " + nick + reasonSuffix + ". Координирую отряд.", System.currentTimeMillis());
        }
    }

    private void broadcastBotRemovedWithoutDeath(Zombie bot) {
        String nick = getBotNick(bot);
        Bukkit.broadcast(Component.text(nick + " вышел из игры", NamedTextColor.YELLOW));
    }

    private void dropBotCombatLoot(Zombie bot, NullBot data) {
        Location loc = bot.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        EntityEquipment eq = bot.getEquipment();
        if (eq != null) {
            for (ItemStack piece : new ItemStack[]{eq.getHelmet(), eq.getChestplate(), eq.getLeggings(), eq.getBoots()}) {
                if (piece != null && !piece.getType().isAir()) {
                    world.dropItemNaturally(loc, piece.clone());
                }
            }
            ItemStack handItem = eq.getItemInMainHand();
            if (handItem != null && !handItem.getType().isAir()
                    && handItem.getType() != Material.GOLDEN_APPLE
                    && handItem.getType() != Material.EXPERIENCE_BOTTLE
                    && handItem.getType() != Material.END_STONE
                    && handItem.getType() != Material.ENDER_PEARL
                    && handItem.getType() != Material.BOW
                    && handItem.getType() != Material.WIND_CHARGE
                    && handItem.getType() != Material.FIREWORK_ROCKET) {
                world.dropItemNaturally(loc, handItem.clone());
            } else if (data != null && data.previousMainHand != null && !data.previousMainHand.getType().isAir()) {
                world.dropItemNaturally(loc, data.previousMainHand.clone());
            } else if (data != null && data.getPrimaryWeapon() != null) {
                world.dropItemNaturally(loc, data.getPrimaryWeapon().clone());
            }
            ItemStack offHand = eq.getItemInOffHand();
            if (offHand != null && !offHand.getType().isAir()) {
                world.dropItemNaturally(loc, offHand.clone());
            }
            eq.setHelmet(null);
            eq.setChestplate(null);
            eq.setLeggings(null);
            eq.setBoots(null);
            eq.setItemInMainHand(null);
            eq.setItemInOffHand(null);
        }

        if (savedBotAxe != null && !savedBotAxe.getType().isAir()) world.dropItemNaturally(loc, savedBotAxe.clone());
        if (savedBotKirka != null && !savedBotKirka.getType().isAir()) world.dropItemNaturally(loc, savedBotKirka.clone());

        if (data != null) {
            if (data.storedChestplate != null && !data.storedChestplate.getType().isAir()) {
                world.dropItemNaturally(loc, data.storedChestplate.clone());
            }
            if (data.storedElytra != null && !data.storedElytra.getType().isAir()) {
                world.dropItemNaturally(loc, data.storedElytra.clone());
            }
            if (data.role == NullRole.MACERS || data.role == NullRole.ME) {
                ItemStack maceItem = data.getMaceItem();
                if (maceItem != null && !maceItem.getType().isAir()) {
                    world.dropItemNaturally(loc, maceItem.clone());
                }
            }
            if (data.role == NullRole.SE) {
                ItemStack spearItem = data.getSpearItem();
                if (spearItem != null && !spearItem.getType().isAir()) {
                    world.dropItemNaturally(loc, spearItem.clone());
                }
            }
            dropMaterialStacks(world, loc, Material.TOTEM_OF_UNDYING, data.totems);
            dropMaterialStacks(world, loc, Material.BOW, data.bows);
            dropMaterialStacks(world, loc, Material.ARROW, data.arrows);
            dropMaterialStacks(world, loc, Material.GOLDEN_APPLE, data.goldenApples);
            dropMaterialStacks(world, loc, Material.COBWEB, data.cobwebs);
            dropMaterialStacks(world, loc, Material.EXPERIENCE_BOTTLE, data.xpBottles);
            dropMaterialStacks(world, loc, Material.END_STONE, data.endStones);
            dropMaterialStacks(world, loc, Material.ENDER_PEARL, data.enderPearls);
            dropMaterialStacks(world, loc, Material.WIND_CHARGE, data.windCharges);
            dropMaterialStacks(world, loc, Material.FIREWORK_ROCKET, data.fireworks);
            for (Map.Entry<Material, Integer> entry : data.backpack.entrySet()) {
                if (entry.getValue() != null && entry.getValue() > 0) {
                    dropMaterialStacks(world, loc, entry.getKey(), entry.getValue());
                }
            }
            data.backpack.clear();
        }
    }

    private void dropMaterialStacks(World world, Location loc, Material material, int amount) {
        int left = Math.max(0, amount);
        while (left > 0) {
            int stackSize = Math.min(64, left);
            world.dropItemNaturally(loc, new ItemStack(material, stackSize));
            left -= stackSize;
        }
    }

    private void clearBotEquipmentSilently(Zombie bot) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return;
        eq.setHelmet(null);
        eq.setChestplate(null);
        eq.setLeggings(null);
        eq.setBoots(null);
        eq.setItemInMainHand(null);
        eq.setItemInOffHand(null);
    }

    private ItemStack createNullTotem() {
        ItemStack totem = new ItemStack(Material.TOTEM_OF_UNDYING, 1);
        ItemMeta meta = totem.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Totem of NULL", NamedTextColor.DARK_PURPLE)
                    .decoration(TextDecoration.ITALIC, false)
                    .decoration(TextDecoration.BOLD, true));
            meta.lore(List.of(
                    Component.text("Символ связи фракции NULL", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("Если собьют — все в списке NULL умрут", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false)
            ));
            meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
            meta.getPersistentDataContainer().set(nullTotemKey, PersistentDataType.BYTE, (byte) 1);
            totem.setItemMeta(meta);
        }
        return totem;
    }

    private ItemStack createBoostFirework() {
        ItemStack rocket = new ItemStack(Material.FIREWORK_ROCKET, 1);
        ItemMeta meta = rocket.getItemMeta();
        if (meta instanceof FireworkMeta fwMeta) {
            fwMeta.setPower(1);
            fwMeta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BURST)
                    .withColor(org.bukkit.Color.PURPLE)
                    .build());
            rocket.setItemMeta(meta);
        }
        return rocket;
    }

    private boolean isNullTotem(ItemStack item) {
        if (item == null || item.getType() != Material.TOTEM_OF_UNDYING) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(nullTotemKey, PersistentDataType.BYTE);
    }

    private LivingEntity extractAttackerLiving(Entity rawDamager) {
        Entity damager = rawDamager;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof LivingEntity shooter) {
            damager = shooter;
        }
        return damager instanceof LivingEntity living ? living : null;
    }

    private boolean isSwordMaterial(Material material) {
        if (material == null) return false;
        return switch (material) {
            case WOODEN_SWORD, STONE_SWORD, IRON_SWORD, GOLDEN_SWORD, DIAMOND_SWORD, NETHERITE_SWORD -> true;
            default -> false;
        };
    }

    private boolean isAttackedWithSword(LivingEntity attacker) {
        if (attacker == null) return false;
        if (attacker instanceof Player p) {
            Material hand = p.getInventory().getItemInMainHand().getType();
            if (isSwordMaterial(hand)) return true;
        }
        if (attacker.getEquipment() != null) {
            Material eqHand = attacker.getEquipment().getItemInMainHand().getType();
            if (isSwordMaterial(eqHand)) return true;
        }
        return false;
    }

    private void holdItemForAction(Zombie bot, NullBot data, ItemStack itemToHold, long durationMs, long now) {
        if (bot.getEquipment() == null || itemToHold == null || itemToHold.getType().isAir()) return;
        if (!data.holdingTemporaryItem) {
            data.savedBeforeActionItem = cloneOrNull(bot.getEquipment().getItemInMainHand());
            data.holdingTemporaryItem = true;
        }
        ItemStack copy = itemToHold.clone();
        copy.setAmount(1);
        bot.getEquipment().setItemInMainHand(copy);
        data.holdRevertAtMs = now + Math.max(300L, durationMs);
    }

    private void holdMaterialForAction(Zombie bot, NullBot data, Material mat, long durationMs, long now) {
        if (mat == null || mat.isAir()) return;
        holdItemForAction(bot, data, new ItemStack(mat, 1), durationMs, now);
    }

    private void holdBestToolForMaterial(Zombie bot, NullBot data, Material targetBlockMat, long durationMs, long now) {
        ItemStack tool = resolveBestToolForBlock(targetBlockMat);
        if (tool != null && !tool.getType().isAir()) {
            holdItemForAction(bot, data, tool, durationMs, now);
        }
    }

    private ItemStack resolveBestToolForBlock(Material blockMat) {
        if (blockMat != null && (Tag.LOGS.isTagged(blockMat) || Tag.PLANKS.isTagged(blockMat))) {
            if (savedBotAxe != null && !savedBotAxe.getType().isAir()) return savedBotAxe;
            return new ItemStack(Material.IRON_AXE, 1);
        }
        if (savedBotKirka != null && !savedBotKirka.getType().isAir()) return savedBotKirka;
        return new ItemStack(Material.IRON_PICKAXE, 1);
    }

    private void tickHeldActionItemExpiry(Zombie bot, NullBot data, long now) {
        if (!data.holdingTemporaryItem || data.eatingApple || data.chargingBow) return;
        if (now >= data.holdRevertAtMs) {
            releaseHeldActionItem(bot, data);
        }
    }

    private void releaseHeldActionItem(Zombie bot, NullBot data) {
        if (!data.holdingTemporaryItem) return;
        data.holdingTemporaryItem = false;
        data.holdRevertAtMs = 0L;
        if (bot.getEquipment() != null && !data.eatingApple && !data.chargingBow) {
            if (data.savedBeforeActionItem != null && !data.savedBeforeActionItem.getType().isAir()) {
                bot.getEquipment().setItemInMainHand(data.savedBeforeActionItem.clone());
            } else {
                bot.getEquipment().setItemInMainHand(cloneOrNull(data.getPrimaryWeapon()));
            }
        }
        data.savedBeforeActionItem = null;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerListPing(ServerListPingEvent event) {
        int botCount = activeBots.size();
        if (botCount <= 0) return;
        try {
            Method setNumPlayers = event.getClass().getMethod("setNumPlayers", int.class);
            setNumPlayers.invoke(event, event.getNumPlayers() + botCount);
        } catch (Throwable ignored) {
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onNullRodUse(PlayerInteractEvent event) {
        if (!rodEnabled) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        if (hand == null) return;
        ItemStack used = hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        if (!isNullRod(used)) return;
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        long until = rodCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (until > now) {
            sendBotDirect(player, "<red>NULL Rod перезаряжается: <white>" + Math.max(1L, (until - now + 999L) / 1000L) + " сек.");
            return;
        }
        consumeNullRod(player, hand);
        rodCooldowns.put(player.getUniqueId(), now + rodCooldownMs);
        startNullArrival(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String lower = player.getName().toLowerCase(Locale.ROOT);
        if (isStrictLeaderPlayer(player)) {
            commanderSystem.onLeaderReturned(player);
            Bukkit.getScheduler().runTaskLater(this, () -> nullGovernanceSystem.sendPendingTo(player), 40L);
        }
        if (!nullMembers.contains(lower)) return;

        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!player.isOnline()) return;
            syncPlayerInvisibility(player);

            if (isCompletelyEmpty(player)) {
                String assignedGroup = userGroups.get(lower);
                ItemStack toGive = null;
                String usedGroup = null;
                if (assignedGroup != null && groupShulkers.containsKey(assignedGroup)) {
                    toGive = groupShulkers.get(assignedGroup);
                    usedGroup = assignedGroup;
                } else if (savedStarterShulker != null) {
                    toGive = savedStarterShulker;
                }
                if (toGive != null) {
                    ItemStack copy = toGive.clone();
                    copy.setAmount(1);
                    player.getInventory().addItem(copy);
                    if (usedGroup != null) {
                        sendMsg(player, "shulker-given-on-join-group", "{group}", usedGroup);
                    } else {
                        sendMsg(player, "shulker-given-on-join");
                    }
                }
            }
        }, 5L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (isStrictLeaderPlayer(player)) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (player.isOnline()) commanderSystem.onLeaderReturned(player);
            }, 5L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!hasLeader() || !player.getName().equalsIgnoreCase(leaderName)) return;

        EquipmentSlot hand = event.getHand();
        ItemStack usedItem = hand == EquipmentSlot.HAND
                ? player.getInventory().getItemInMainHand()
                : hand == EquipmentSlot.OFF_HAND ? player.getInventory().getItemInOffHand() : null;
        if (!isNullTotem(usedItem)) return;

        int killedCount = 0;
        for (String memberLower : nullMembers) {
            Player member = Bukkit.getPlayerExact(memberLower);
            if (member != null && member.isOnline() && !member.isDead() && !member.getUniqueId().equals(player.getUniqueId())) {
                sendMsg(member, "totem-triggered-victim", "{leader}", player.getName());
                member.setHealth(0.0);
                killedCount++;
            }
        }

        int killedBots = killBots(getBotsByOwner(player.getUniqueId()));
        if (killedBots > 0) {
            sendMsg(player, "bot-totem-killed", "{count}", String.valueOf(killedBots));
        }
        sendMsg(player, "totem-triggered-leader", "{count}", String.valueOf(killedCount));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player deadPlayer = event.getPlayer();
        if (isStrictLeaderPlayer(deadPlayer)) {
            commanderSystem.onLeaderDied(deadPlayer);
            if (rulesSystem.getBoolean("combat_auto_target", false)) {
                hardcoreMode.activate(deadPlayer, System.currentTimeMillis());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatTriggers(EntityDamageByEntityEvent event) {
        LivingEntity attacker = extractAttackerLiving(event.getDamager());
        if (!(event.getEntity() instanceof LivingEntity victim)) return;

        boolean maceAttack = isMaceAttack(event, attacker);
        String weaponName = (attacker != null && attacker.getEquipment() != null && attacker.getEquipment().getItemInMainHand() != null)
                ? attacker.getEquipment().getItemInMainHand().getType().name()
                : "UNKNOWN";

        if (attacker instanceof Player pAttacker && isStrictLeaderPlayer(pAttacker)) {
            if (canBotAttackEntity(victim, pAttacker.getUniqueId())) {
                battlefieldMemory.recordEnemySeen(victim, weaponName, maceAttack, System.currentTimeMillis());
                assignTargetToActiveLeaderBots(pAttacker.getUniqueId(), victim, false);
            }
            return;
        }
        if (attacker instanceof Player pAttacker && isNullMember(pAttacker)) return;

        if (victim instanceof Player pVictim && isStrictLeaderPlayer(pVictim)) {
            UUID ownerId = pVictim.getUniqueId();
            if (attacker != null && canBotAttackEntity(attacker, ownerId)) {
                // Защита лидера не зависит от типа оружия: учитываем любой
                // фактически нанесённый урон от живого существа (моб, игрок,
                // приручённое животное или стрелок снаряда).
                double finalDamage = event.getFinalDamage();
                if (finalDamage > 0.0
                        && (rulesSystem.getBoolean("leader_attack_priority", true)
                        || rulesSystem.getBoolean("leader_combat_protection", true))) {
                    long now = System.currentTimeMillis();
                    battlefieldMemory.recordEnemySeen(attacker, weaponName, maceAttack, now);
                    battlefieldMemory.recordDangerSpot(pVictim.getLocation(),
                            "Атака на лидера от " + attacker.getName(), now);
                    assignTargetToActiveLeaderBots(ownerId, attacker, maceAttack);
                    commanderSystem.announceDefenseOrder(ownerId, attacker);
                }
            }
            return;
        }
        if (victim instanceof Player allyPlayer && isNullMember(allyPlayer)) {
            UUID ownerId = resolveOwnerForAlly();
            if (ownerId != null && attacker != null && canBotAttackEntity(attacker, ownerId)) {
                battlefieldMemory.recordAllyDanger(allyPlayer.getLocation(), System.currentTimeMillis());
                if (event.getFinalDamage() > 0.0
                        && rulesSystem.getBoolean("bots_protect_allies", true)
                        && rulesSystem.getBoolean("combat_assist_bots", true)) {
                    assignTargetToActiveLeaderBots(ownerId, attacker, maceAttack);
                }
            }
            return;
        }

        NullBot victimBot = activeBots.get(victim.getUniqueId());
        if (victimBot != null && !victimBot.isStopped() && attacker != null && canBotAttackEntity(attacker, victimBot.ownerId)) {
            long combatNow = System.currentTimeMillis();
            victimBot.lastDamageTakenMs = combatNow;
            victimBot.lastMaceThreatMs = maceAttack ? combatNow : victimBot.lastMaceThreatMs;
            battlefieldMemory.recordAllyDanger(victim.getLocation(), System.currentTimeMillis());
            if (event.getFinalDamage() > 0.0
                    && rulesSystem.getBoolean("combat_assist_bots", true)) {
                assignTargetToActiveLeaderBots(victimBot.ownerId, attacker, maceAttack);
            }
        }
    }

    private boolean isMaceAttack(EntityDamageByEntityEvent event, LivingEntity attacker) {
        if (attacker == null) return false;
        if (attacker.getEquipment() != null && attacker.getEquipment().getItemInMainHand().getType() == Material.MACE) {
            return true;
        }
        if (attacker instanceof Player p && p.getInventory().getItemInMainHand().getType() == Material.MACE) {
            return true;
        }
        return !attacker.isOnGround() && attacker.getFallDistance() > 1.5f && event.getFinalDamage() >= 9.0;
    }

    private LivingEntity findCounterattackTarget(Zombie bot, NullBot data) {
        if (bot == null || data == null) return null;
        Vector facing = bot.getLocation().getDirection().setY(0);
        if (facing.lengthSquared() < 0.001) facing = new Vector(0, 0, 1);
        facing.normalize();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : bot.getNearbyEntities(8.0, 4.0, 8.0)) {
            if (!(entity instanceof LivingEntity candidate) || !canBotAttackEntity(candidate, data.ownerId)) continue;
            Vector toward = candidate.getLocation().toVector().subtract(bot.getLocation().toVector()).setY(0);
            double distance = toward.lengthSquared();
            if (distance < 0.01 || distance > 64.0) continue;
            double dot = facing.dot(toward.normalize());
            if (dot < -0.20) continue;
            double score = distance - Math.max(0.0, dot) * 2.0;
            if (score < bestScore) { bestScore = score; best = candidate; }
        }
        return best;
    }

    private LivingEntity findFallingMaceThreat(Zombie bot, NullBot data) {
        if (bot == null || data == null) return null;
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : bot.getNearbyEntities(7.0, 9.0, 7.0)) {
            if (!(entity instanceof LivingEntity candidate) || !canBotAttackEntity(candidate, data.ownerId)) continue;
            if (candidate.isOnGround() || candidate.getVelocity().getY() >= -0.12) continue;
            boolean mace = candidate.getEquipment() != null
                    && candidate.getEquipment().getItemInMainHand().getType() == Material.MACE;
            if (!mace || candidate.getLocation().getY() <= bot.getLocation().getY() + 0.8) continue;
            Vector toBot = bot.getLocation().toVector().subtract(candidate.getLocation().toVector());
            if (toBot.lengthSquared() > 64.0) continue;
            double score = candidate.getLocation().distanceSquared(bot.getLocation())
                    + Math.max(0.0, candidate.getLocation().getY() - bot.getLocation().getY()) * 0.5;
            if (score < bestScore) { bestScore = score; best = candidate; }
        }
        return best;
    }

    private UUID resolveOwnerForAlly() {
        if (hasLeader()) {
            Player leader = Bukkit.getPlayerExact(leaderName);
            if (leader != null) return leader.getUniqueId();
        }
        return activeBots.values().stream().map(b -> b.ownerId).findFirst().orElse(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotTarget(EntityTargetEvent event) {
        if (activeBots.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
            event.setTarget(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotFriendlyFire(EntityDamageByEntityEvent event) {
        NullBot damagerBot = activeBots.get(event.getDamager().getUniqueId());
        if (damagerBot != null && event.getEntity() instanceof LivingEntity victim) {
            if (isPartOfNullSide(victim, damagerBot.ownerId) && !rulesSystem.getBoolean("combat_friendly_fire", false)) {
                event.setCancelled(true);
            }
        }
    }

    // NULL-бойцы получают 75% сопротивления урону от взрывов независимо от брони.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBotExplosionResistance(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
                && event.getCause() != EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) return;
        if (!activeBots.containsKey(event.getEntity().getUniqueId())) return;
        event.setDamage(event.getDamage() * 0.25);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        NullBot botData = activeBots.get(event.getEntity().getUniqueId());
        if (botData != null && (botData.role == NullRole.MACERS || botData.role == NullRole.ME || botData.role == NullRole.SE)) {
            if (botData.windLeapProtectedUntilMs > System.currentTimeMillis()) {
                event.setCancelled(true);
            } else {
                event.setDamage(event.getDamage() * 0.25);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotToggleGlide(EntityToggleGlideEvent event) {
        NullBot data = activeBots.get(event.getEntity().getUniqueId());
        if (data == null) return;
        if (event.isGliding() && (data.isStopped() || data.retreatActive || (data.state != BotBehaviorState.COMBAT && data.flightMode == null))) {
            event.setCancelled(true);
            if (event.getEntity() instanceof Zombie z) {
                z.setGliding(false);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBotLethalDamageTotem(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Zombie bot)) return;
        NullBot data = activeBots.get(bot.getUniqueId());
        if (data == null) return;
        if (!data.hasCombatTotems()) return;

        double remainingHealth = bot.getHealth() - event.getFinalDamage();
        if (remainingHealth > 0.5) return;

        event.setCancelled(true);
        data.totems--;
        double maxHp = resolveMaxHealth(bot);
        bot.setHealth(Math.min(maxHp, Math.max(8.0, maxHp * 0.5)));
        bot.clearActivePotionEffects();
        bot.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 900, 1, false, false, false));
        bot.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1, false, false, false));
        bot.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 800, 0, false, false, false));
        bot.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false, false));
        if (hardcoreMode.isActive()) {
            bot.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, hardcoreStrengthAmplifier, false, false, false));
        }

        Location loc = bot.getLocation().add(0, 1.0, 0);
        bot.getWorld().playSound(loc, Sound.ITEM_TOTEM_USE, 1.0f, 1.0f);
        bot.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 35, 0.4, 0.5, 0.4, 0.12);
        data.recordAction("Сработал тотем (осталось: " + data.totems + ")");
    }

    @EventHandler
    public void onBotDeath(EntityDeathEvent event) {
        NullBot data = activeBots.remove(event.getEntity().getUniqueId());
        if (data != null) {
            if (event.getEntity() instanceof Zombie killedBot) {
                Player killer = killedBot.getKiller();
                long reward = Math.max(0L, getConfig().getLong("economy.rewards.bot-kill", 2L));
                if (killer != null && reward > 0L) {
                    awardBalance(killer.getUniqueId(), reward, "Уничтожен бот NULL: " + getBotNick(killedBot));
                }
            }
            if (data.botId.equals(commanderSystem.getCommanderBotId())) {
                commanderSystem.onCommanderDied(data, System.currentTimeMillis());
            }
            cleanupExpiredCobweb(data, Long.MAX_VALUE);
            event.getDrops().clear();
            event.setDroppedExp(0);
            if (event.getEntity() instanceof Zombie zombie) {
                EntityDamageEvent lastDmg = zombie.getLastDamageCause();
                battlefieldMemory.recordBotDeath(zombie.getLocation(), getBotNick(zombie),
                        lastDmg != null && lastDmg.getCause() != null ? lastDmg.getCause().name() : "UNKNOWN",
                        System.currentTimeMillis());
                dropBotCombatLoot(zombie, data);
                broadcastBotGenuineDeath(zombie, data, lastDmg);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBotDamaged(EntityDamageEvent event) {
        UUID botId = event.getEntity().getUniqueId();
        NullBot botData = activeBots.get(botId);
        if (botData != null && event.getEntity() instanceof Zombie botLiving) {
            botData.lastDamageTakenMs = System.currentTimeMillis();
            botData.recordAction("Получен урон (" + String.format(Locale.ROOT, "%.1f", event.getFinalDamage()) + ")");
            if (event instanceof EntityDamageByEntityEvent byEntity) {
                LivingEntity atk = extractAttackerLiving(byEntity.getDamager());
                if (isMaceAttack(byEntity, atk)) {
                    botData.lastMaceThreatMs = System.currentTimeMillis();
                }
            }
            if (botData.isStopped()) {
                haltBot(botLiving);
            }
            botLiving.getWorld().spawnParticle(
                    Particle.DAMAGE_INDICATOR,
                    botLiving.getLocation().add(0, 1.0, 0),
                    5, 0.2, 0.25, 0.2, 0.05
            );
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        if (activeBots.isEmpty()) return;
        Player speaker = event.getPlayer();
        if (!isStrictLeaderPlayer(speaker)) return;
        String message = event.getMessage();
        if (message == null || message.isBlank()) return;
        String lower = message.toLowerCase(Locale.ROOT).replace('ё', 'е');
        if (lower.contains("принять") || lower.contains("принять план") || lower.contains("одобряю")
                || lower.contains("отказать") || lower.contains("отклоняю") || lower.contains("отклонить")) {
            Bukkit.getScheduler().runTask(this, () -> {
                if (nullCitySystem.handleLeaderDecision(speaker, lower)) return;
                leaderCommandProcessor.processLeaderChat(speaker, message);
            });
            return;
        }
        if ((lower.contains("город") || lower.contains("поселение") || lower.contains("городок"))
                && (lower.contains("постро") || lower.contains("стро") || lower.contains("созда") || lower.contains("начина"))) {
            Bukkit.getScheduler().runTask(this, () -> nullCitySystem.start(speaker));
            return;
        }
        Bukkit.getScheduler().runTask(this, () -> {
            String commandText = message.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
            if (commandText.contains("сделайте стену из щитов") || commandText.contains("стену из щитов")) {
                startTacticalFormation(speaker, TacticalFormationMode.SHIELD_WALL);
                return;
            }
            if (commandText.contains("постройтесь черепахой") || commandText.contains("стройтесь черепахой")
                    || commandText.contains("черепаший строй")) {
                startTacticalFormation(speaker, TacticalFormationMode.TURTLE);
                return;
            }
            if (commandText.equals("нулл перестаньте") || commandText.equals("нулл в строй")
                    || commandText.contains("нулл перестаньте") || commandText.contains("нулл в строй")) {
                stopTacticalFormation(speaker);
                return;
            }
            leaderCommandProcessor.processLeaderChat(speaker, message);
        });
    }

    private void startTacticalFormation(Player leader, TacticalFormationMode mode) {
        if (leader == null || !leader.isOnline()) return;
        List<NullBot> squad = getBotsByOwner(leader.getUniqueId()).stream()
                .filter(b -> !b.isStopped())
                .sorted(Comparator.comparingInt(b -> b.spawnOrder))
                .toList();
        if (squad.isEmpty()) {
            sendBotDirect(leader, "<red>Нет доступных Нуллов для построения.");
            return;
        }

        Location origin = leader.getLocation().clone();
        Vector forward = leader.getLocation().getDirection().setY(0);
        if (forward.lengthSquared() < 0.001) forward = new Vector(0, 0, 1);
        forward.normalize();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        int count = squad.size();
        int columns = Math.max(1, (int) Math.ceil(Math.sqrt(count)));
        int rows = (int) Math.ceil(count / (double) columns);
        double spacing = 1.55;

        for (int i = 0; i < count; i++) {
            NullBot data = squad.get(i);
            Entity raw = Bukkit.getEntity(data.botId);
            if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) continue;

            Location slot;
            float yaw;
            float pitch = 0.0f;
            if (mode == TacticalFormationMode.SHIELD_WALL) {
                double offset = (i - (count - 1) / 2.0) * spacing;
                slot = origin.clone().add(forward.clone().multiply(2.6)).add(right.clone().multiply(offset));
                yaw = origin.getYaw();
            } else {
                int row = i / columns;
                int col = i % columns;
                double x = (col - (columns - 1) / 2.0) * spacing;
                double z = (row - (rows - 1) / 2.0) * spacing;
                slot = origin.clone().add(right.clone().multiply(x)).subtract(forward.clone().multiply(z));
                boolean front = row == 0;
                boolean back = row == rows - 1;
                boolean left = col == 0;
                boolean rightEdge = col == columns - 1;
                if (front) yaw = origin.getYaw();
                else if (back) yaw = origin.getYaw() + 180.0f;
                else if (left) yaw = origin.getYaw() - 90.0f;
                else if (rightEdge) yaw = origin.getYaw() + 90.0f;
                else { yaw = origin.getYaw(); pitch = -85.0f; }
            }
            slot.setY(origin.getY());
            data.tacticalFormation = mode;
            data.tacticalPosition = slot.clone();
            data.tacticalYaw = yaw;
            data.tacticalPitch = pitch;
            data.tacticalLastPathMs = 0L;
            data.tacticalLastProgressMs = System.currentTimeMillis();
            data.tacticalLastLocation = bot.getLocation().clone();
            data.currentTargetId = null;
            data.retreatActive = false;
            data.chargingBow = false;
            cancelAppleEating(bot, data);
            releaseHeldActionItem(bot, data);
            data.state = BotBehaviorState.MANUAL_STOP;
            bot.setTarget(null);
            bot.setAI(true);
        }
        String label = mode == TacticalFormationMode.SHIELD_WALL ? "стену из щитов" : "черепаший строй";
        sendBotDirect(leader, "<green>Нуллы получили приказ: <white>" + label + "<green>. Для отмены: <white>Нулл перестаньте<green>.");
    }

    private void stopTacticalFormation(Player leader) {
        if (leader == null) return;
        int resumed = 0;
        for (NullBot data : getBotsByOwner(leader.getUniqueId())) {
            if (data.tacticalFormation == TacticalFormationMode.NONE) continue;
            Entity raw = Bukkit.getEntity(data.botId);
            data.tacticalFormation = TacticalFormationMode.NONE;
            data.tacticalPosition = null;
            data.tacticalLastLocation = null;
            data.tacticalLastPathMs = 0L;
            data.currentTargetId = null;
            if (raw instanceof Zombie bot && bot.isValid() && !bot.isDead()) {
                bot.setAI(true);
                bot.getPathfinder().stopPathfinding();
                bot.clearActiveItem();
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
            }
            resumed++;
        }
        sendBotDirect(leader, resumed > 0
                ? "<green>Специальный строй отменён. Нуллы возвращаются к обычному поведению."
                : "<yellow>Сейчас специальный строй не активен.");
    }

    private boolean tickTacticalFormation(Zombie bot, NullBot data, long now) {
        if (data.tacticalFormation == TacticalFormationMode.NONE || data.tacticalPosition == null) return false;
        if (data.tacticalPosition.getWorld() == null || !data.tacticalPosition.getWorld().equals(bot.getWorld())) {
            // Не телепортируем бота между мирами и не сбрасываем приказ: повторно
            // попробуем построиться, когда лидер/бот окажутся в одном мире.
            return true;
        }
        bot.setTarget(null);
        data.currentTargetId = null;
        data.retreatActive = false;
        Location here = bot.getLocation();
        double distance = here.distanceSquared(data.tacticalPosition);
        if (distance > 1.7 * 1.7) {
            bot.setAI(true);
            if (now - data.tacticalLastPathMs >= 1200L) {
                data.tacticalLastPathMs = now;
                bot.getPathfinder().moveTo(data.tacticalPosition, 1.05);
            }
            if (data.tacticalLastLocation == null || here.distanceSquared(data.tacticalLastLocation) > 0.20) {
                data.tacticalLastLocation = here.clone();
                data.tacticalLastProgressMs = now;
            } else if (now - data.tacticalLastProgressMs > 12000L && now - data.lastEmergencyRecoveryMs > 8000L) {
                // Локальное аварийное восстановление: приказ и позиция сохраняются.
                data.lastEmergencyRecoveryMs = now;
                bot.getPathfinder().stopPathfinding();
                data.tacticalLastPathMs = 0L;
                data.tacticalLastProgressMs = now;
                bot.setAI(true);
            }
        } else {
            bot.setAI(false);
            bot.getPathfinder().stopPathfinding();
            haltBot(bot);
            bot.setRotation(data.tacticalYaw, data.tacticalPitch);
            if (bot.getEquipment() != null) {
                ItemStack offhand = bot.getEquipment().getItemInOffHand();
                if (offhand == null || offhand.getType() != Material.SHIELD) {
                    ItemStack configured = cloneShieldOrNull(savedBotShield);
                    if (configured == null) configured = new ItemStack(Material.SHIELD, 1);
                    bot.getEquipment().setItemInOffHand(configured);
                }
            }
            // Paper API: начинаем реальное использование щита из второй руки.
            // Урон от удара мейсера всё равно может обходить обычное блокирование.
            if (!bot.hasActiveItem() && bot.getEquipment() != null
                    && bot.getEquipment().getItemInOffHand().getType() == Material.SHIELD) {
                bot.startUsingItem(EquipmentSlot.OFF_HAND);
            }
        }
        return true;
    }

    private Integer extractRequestedRows(String clause) {
        Matcher matcher = ROWS_PATTERN.matcher(clause);
        if (!matcher.find()) return null;
        String token = matcher.group(1).toLowerCase(Locale.ROOT);
        return switch (token) {
            case "1", "один", "одна" -> 1;
            case "2", "два", "две", "дві" -> 2;
            case "3", "три" -> 3;
            case "4", "четыре", "чотири" -> 4;
            case "5", "пять", "п'ять" -> 5;
            default -> {
                try {
                    yield Math.max(1, Math.min(20, Integer.parseInt(token)));
                } catch (NumberFormatException ex) {
                    yield null;
                }
            }
        };
    }

    private boolean isSecondTeamPhrase(String lower) {
        return SECOND_TEAM_PATTERN.matcher(lower).find()
                || containsAny(lower, "вторая команда", "вторую команду", "2 команда", "2-я команда",
                "друга команда", "другу команду", "друга група", "другу групу", "второй отряд", "вторую группу");
    }

    private String encodeLeaderWordsToDigits(String rawMessage, Integer rows) {
        StringBuilder sb = new StringBuilder();
        String lower = rawMessage.toLowerCase(Locale.ROOT);
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isDigit(c)) {
                sb.append(c);
            }
        }
        if (rows != null) {
            sb.append('9').append(rows);
        }
        for (String word : lower.split("[^a-zа-яіїєґ0-9_'-]+")) {
            if (word.isBlank()) continue;
            int code = Math.abs(word.hashCode()) % 9 + 1;
            sb.append(code);
            if (sb.length() >= 12) break;
        }
        return sb.toString();
    }

    /** Ищет только целые слова и фразы: «постройте» не считается словом «строй». */
    private boolean containsAny(String text, String... tokens) {
        String padded = " " + text.toLowerCase(Locale.ROOT).replace('ё', 'е')
                .replaceAll("[^\\p{L}\\p{N}'-]+", " ").trim() + " ";
        for (String token : tokens) {
            if (padded.contains(" " + token.replace('ё', 'е') + " ")) return true;
        }
        return false;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        try {
            return executeChaosNullCommand(sender, args);
        } catch (Throwable t) {
            getLogger().severe("Ошибка при выполнении /chaosnull: " + t.getMessage());
            t.printStackTrace();
            sendBotDirect(sender, "<red>Произошла ошибка при выполнении команды.");
            return true;
        }
    }

    private boolean executeChaosNullCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (!canUseGeneralCommands(sender)) {
                sendMsg(sender, "no-permission");
            } else {
                sendMsg(sender, "usage");
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("bot")) {
            if (!isStrictLeaderPlayer(sender)) {
                sendMsg(sender, "leader-only");
                return true;
            }
            return handleBotCommand((Player) sender, args);
        }

        if (sub.equals("raid")) {
            if (!isStrictLeaderPlayer(sender)) {
                sendMsg(sender, "leader-only");
                return true;
            }
            return handleRaidCommand((Player) sender, args);
        }
        if (sub.equals("build")) {
            if (!isStrictLeaderPlayer(sender)) {
                sendMsg(sender, "leader-only");
                return true;
            }
            Player leader = (Player) sender;
            if (args.length < 2) {
                sendBotDirect(leader, "Использование: <white>/chaosnull build base");
                return true;
            }
            if (args[1].equalsIgnoreCase("base")) {
                nullCitySystem.start(leader);
            } else if (args[1].equalsIgnoreCase("approve")) {
                nullCitySystem.handleLeaderDecision(leader, "принять");
            } else if (args[1].equalsIgnoreCase("decline")) {
                nullCitySystem.handleLeaderDecision(leader, "отклонить");
            } else if (args[1].equalsIgnoreCase("cancel")) {
                nullCitySystem.cancelPlanning(leader);
            } else {
                sendBotDirect(leader, "Использование: <white>/chaosnull build base");
            }
            return true;
        }
        if (sub.equals("council")) {
            if (args.length < 2) {
                sendBotDirect(sender, "Использование: /chaosnull council <election|status|accept|reject|later>");
                return true;
            }
            String action = args[1].toLowerCase(Locale.ROOT);
            if (action.equals("election")) {
                if (!isStrictLeaderPlayer(sender)) { sendMsg(sender, "leader-only"); return true; }
                nullGovernanceSystem.runElection((Player) sender);
            } else if (action.equals("status")) {
                nullGovernanceSystem.sendStatus(sender);
            } else if (action.equals("accept") || action.equals("reject") || action.equals("later")) {
                if (!(sender instanceof Player player) || !isStrictLeaderPlayer(player)) {
                    sendMsg(sender, "leader-only"); return true;
                }
                nullGovernanceSystem.decide(player, action);
            } else {
                sendBotDirect(sender, "Использование: /chaosnull council <election|status|accept|reject|later>");
            }
            return true;
        }
        if (sub.equals("village")) {
            return villageLifeSystem.handleCommand(sender, args);
        }
        if (sub.equals("town")) {
            return nullTownOperationsSystem.handleCommand(sender, args);
        }
        if (sub.equals("info")) {
            sendFactionInfo(sender);
            return true;
        }
        if (sub.equals("report")) {
            if (!isStrictLeaderPlayer(sender)) {
                sendMsg(sender, "leader-only");
                return true;
            }
            sendLeaderReport((Player) sender, args.length > 1 && args[1].equalsIgnoreCase("history"));
            return true;
        }
        if (sub.equals("balance") || sub.equals("bal")) {
            sendBalance(sender, args.length >= 2 ? args[1] : null);
            return true;
        }
        if (sub.equals("economy")) {
            return handleEconomyCommand(sender, args);
        }
        if (sub.equals("admin")) {
            if (!isAdminSender(sender)) {
                sendMsg(sender, "no-permission");
                return true;
            }
            return handleAdminCommand(sender, args);
        }
        if (sub.equals("rod")) {
            if (!(sender instanceof Player player) || !isAdminSender(sender)) {
                sendMsg(sender, "leader-only");
                return true;
            }
            giveNullRod(player);
            return true;
        }

        if (sub.equals("shulker")) {
            if (!isStrictLeaderPlayer(sender)) {
                sendMsg(sender, "leader-only");
                return true;
            }
            Player leaderPlayer = (Player) sender;
            if (args.length < 2) {
                sendMsg(leaderPlayer, "shulker-usage");
                return true;
            }
            String action = args[1].toLowerCase(Locale.ROOT);
            String targetGroup = args.length >= 3 ? normalizeGroupName(args[2]) : null;
            if (targetGroup != null && !targetGroup.isEmpty() && !definedGroups.contains(targetGroup)) {
                sendMsg(leaderPlayer, "group-not-found", "{group}", targetGroup);
                return true;
            }
            String bufferKey = (targetGroup == null || targetGroup.isEmpty()) ? DEFAULT_STAGED_KEY : targetGroup;

            switch (action) {
                case "add" -> {
                    ItemStack inHand = leaderPlayer.getInventory().getItemInMainHand();
                    if (!isShulkerBox(inHand)) {
                        sendMsg(leaderPlayer, "shulker-hold-required");
                        return true;
                    }
                    ItemStack copy = inHand.clone();
                    copy.setAmount(1);
                    stagedShulkers.computeIfAbsent(leaderPlayer.getUniqueId(), k -> new HashMap<>()).put(bufferKey, copy);
                    if (DEFAULT_STAGED_KEY.equals(bufferKey)) {
                        sendMsg(leaderPlayer, "shulker-staged");
                    } else {
                        sendMsg(leaderPlayer, "shulker-staged-group", "{group}", bufferKey);
                    }
                }
                case "safe", "save" -> {
                    Map<String, ItemStack> playerBuffer = stagedShulkers.get(leaderPlayer.getUniqueId());
                    ItemStack staged = playerBuffer != null ? playerBuffer.remove(bufferKey) : null;
                    if (staged == null || !isShulkerBox(staged)) {
                        if (DEFAULT_STAGED_KEY.equals(bufferKey)) {
                            sendMsg(leaderPlayer, "shulker-nothing-to-save");
                        } else {
                            sendMsg(leaderPlayer, "shulker-nothing-to-save-group", "{group}", bufferKey);
                        }
                        return true;
                    }
                    ItemStack ready = staged.clone();
                    ready.setAmount(1);
                    if (DEFAULT_STAGED_KEY.equals(bufferKey)) {
                        savedStarterShulker = ready;
                        saveData();
                        sendMsg(leaderPlayer, "shulker-saved");
                    } else {
                        groupShulkers.put(bufferKey, ready);
                        saveData();
                        sendMsg(leaderPlayer, "shulker-saved-group", "{group}", bufferKey);
                    }
                }
                case "clear" -> {
                    Map<String, ItemStack> playerBuffer = stagedShulkers.get(leaderPlayer.getUniqueId());
                    if (playerBuffer != null) playerBuffer.remove(bufferKey);
                    if (DEFAULT_STAGED_KEY.equals(bufferKey)) {
                        savedStarterShulker = null;
                        getConfig().set("starter-shulker", null);
                        saveConfig();
                        sendMsg(leaderPlayer, "shulker-cleared");
                    } else {
                        groupShulkers.remove(bufferKey);
                        getConfig().set("groups." + bufferKey + ".shulker", null);
                        saveConfig();
                        sendMsg(leaderPlayer, "shulker-cleared-group", "{group}", bufferKey);
                    }
                }
                default -> sendMsg(leaderPlayer, "shulker-usage");
            }
            return true;
        }

        if (!canUseGeneralCommands(sender)) {
            sendMsg(sender, "no-permission");
            return true;
        }

        if (sub.equals("leader")) {
            if (!canManageLeader(sender)) {
                sendMsg(sender, "leader-locked");
                return true;
            }
            if (args.length < 2) {
                sendMsg(sender, "usage");
                return true;
            }
            Player oldLeaderPlayer = hasLeader() ? Bukkit.getPlayerExact(leaderName) : null;
            String newLeader = args[1].trim();
            if (newLeader.equalsIgnoreCase("clear") || newLeader.equalsIgnoreCase("none")) {
                leaderName = "";
                saveData();
                if (oldLeaderPlayer != null && oldLeaderPlayer.isOnline()) {
                    syncPlayerInvisibility(oldLeaderPlayer);
                }
                sendMsg(sender, "leader-cleared");
                return true;
            }
            leaderName = newLeader;
            saveData();
            if (oldLeaderPlayer != null && oldLeaderPlayer.isOnline()) {
                syncPlayerInvisibility(oldLeaderPlayer);
            }
            Player newLeaderPlayer = Bukkit.getPlayerExact(leaderName);
            if (newLeaderPlayer != null && newLeaderPlayer.isOnline()) {
                syncPlayerInvisibility(newLeaderPlayer);
                commanderSystem.onLeaderReturned(newLeaderPlayer);
            }
            sendMsg(sender, "leader-set", "{leader}", leaderName);
            return true;
        }

        switch (sub) {
            case "creategroup" -> {
                if (args.length < 2) {
                    sendMsg(sender, "group-create-usage");
                    return true;
                }
                String groupName = normalizeGroupName(args[1]);
                if (groupName.isEmpty()) {
                    sendMsg(sender, "group-create-usage");
                    return true;
                }
                if (!definedGroups.add(groupName)) {
                    sendMsg(sender, "group-already-exists", "{group}", groupName);
                    return true;
                }
                groupInvisibility.putIfAbsent(groupName, true);
                saveData();
                sendMsg(sender, "group-created", "{group}", groupName);
            }
            case "deletegroup" -> {
                if (args.length < 2) {
                    sendMsg(sender, "group-delete-usage");
                    return true;
                }
                String groupName = normalizeGroupName(args[1]);
                if (!definedGroups.remove(groupName)) {
                    sendMsg(sender, "group-not-found", "{group}", groupName);
                    return true;
                }
                groupShulkers.remove(groupName);
                groupInvisibility.remove(groupName);
                userGroups.entrySet().removeIf(entry -> entry.getValue().equals(groupName));
                getConfig().set("groups." + groupName, null);
                for (Map.Entry<String, String> entry : userGroups.entrySet()) {
                    getConfig().set("user-groups." + entry.getKey(), entry.getValue());
                }
                saveConfig();
                sendMsg(sender, "group-deleted", "{group}", groupName);
            }
            case "group" -> {
                if (args.length < 2) {
                    sendMsg(sender, "group-user-usage");
                    return true;
                }
                String action = args[1].toLowerCase(Locale.ROOT);
                if (action.equals("inv")) {
                    if (args.length < 4) {
                        sendBotDirect(sender, "Использование: <white>/chaosnull group inv <off|on> <группа>");
                        return true;
                    }
                    String mode = args[2].toLowerCase(Locale.ROOT);
                    boolean enableInv;
                    if (mode.equals("on") || mode.equals("true") || mode.equals("1")) {
                        enableInv = true;
                    } else if (mode.equals("off") || mode.equals("false") || mode.equals("0")) {
                        enableInv = false;
                    } else {
                        sendBotDirect(sender, "Использование: <white>/chaosnull group inv <off|on> <группа>");
                        return true;
                    }
                    String groupName = normalizeGroupName(args[3]);
                    if (!definedGroups.contains(groupName)) {
                        sendMsg(sender, "group-not-found", "{group}", groupName);
                        return true;
                    }
                    applyGroupInvisibilityState(groupName, enableInv);
                    saveData();
                    if (enableInv) {
                        sendMsg(sender, "group-inv-on", "{group}", groupName);
                    } else {
                        sendMsg(sender, "group-inv-off", "{group}", groupName);
                    }
                    return true;
                }

                if (!action.equals("user") || args.length < 3) {
                    sendMsg(sender, "group-user-usage");
                    return true;
                }
                String targetName = args[2].trim();
                String targetLower = targetName.toLowerCase(Locale.ROOT);
                if (args.length == 3) {
                    sendMsg(sender, "group-user-info", "{player}", targetName, "{group}", userGroups.getOrDefault(targetLower, "не назначена"));
                    return true;
                }
                String groupName = normalizeGroupName(args[3]);
                if (!definedGroups.contains(groupName)) {
                    sendMsg(sender, "group-not-found", "{group}", groupName);
                    return true;
                }
                nullMembers.add(targetLower);
                userGroups.put(targetLower, groupName);
                saveData();
                Player onlineTarget = Bukkit.getPlayerExact(targetName);
                if (onlineTarget != null) syncPlayerInvisibility(onlineTarget);
                sendMsg(sender, "group-user-set", "{player}", targetName, "{group}", groupName);
            }
            case "add" -> {
                if (args.length < 2) {
                    sendMsg(sender, "usage");
                    return true;
                }
                String targetName = args[1];
                String lower = targetName.toLowerCase(Locale.ROOT);
                if (!nullMembers.add(lower)) {
                    sendMsg(sender, "already-in", "{player}", targetName);
                    return true;
                }
                saveData();
                Player onlineTarget = Bukkit.getPlayerExact(targetName);
                if (onlineTarget != null) syncPlayerInvisibility(onlineTarget);
                sendMsg(sender, "added", "{player}", targetName);
            }
            case "off" -> {
                if (args.length < 2) {
                    sendMsg(sender, "usage");
                    return true;
                }
                String targetName = args[1];
                String lower = targetName.toLowerCase(Locale.ROOT);
                if (!nullMembers.remove(lower)) {
                    sendMsg(sender, "not-in", "{player}", targetName);
                    return true;
                }
                userGroups.remove(lower);
                getConfig().set("user-groups." + lower, null);
                saveData();
                Player onlineTarget = Bukkit.getPlayerExact(targetName);
                if (onlineTarget != null) clearInvisibility(onlineTarget);
                sendMsg(sender, "removed", "{player}", targetName);
            }
            case "tp" -> {
                String targetName = args.length >= 2 ? args[1] : sender.getName();
                Player anchor = Bukkit.getPlayerExact(targetName);
                if (anchor == null || !anchor.isOnline()) {
                    sendMsg(sender, "tp-target-offline", "{target}", targetName);
                    return true;
                }
                Location dest = anchor.getLocation();
                int count = 0;
                for (String memberLower : nullMembers) {
                    Player member = Bukkit.getPlayerExact(memberLower);
                    if (member != null && member.isOnline() && !member.getUniqueId().equals(anchor.getUniqueId())) {
                        member.teleport(dest);
                        sendMsg(member, "tp-summoned", "{target}", anchor.getName());
                        count++;
                    }
                }
                sendMsg(sender, "tp-success", "{target}", anchor.getName(), "{count}", String.valueOf(count));
            }
            case "totem" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Эту команду может выполнить только игрок.");
                    return true;
                }
                ItemStack totem = createNullTotem();
                var overflow = player.getInventory().addItem(totem);
                if (!overflow.isEmpty()) {
                    overflow.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
                }
                sendMsg(player, "totem-given");
            }
            case "list" -> {
                if (nullMembers.isEmpty()) {
                    sendMsg(sender, "list-empty");
                    return true;
                }
                String joined = nullMembers.stream()
                        .sorted()
                        .map(name -> {
                            Player p = Bukkit.getPlayerExact(name);
                            String groupTag = userGroups.containsKey(name) ? " <gray>[" + userGroups.get(name) + "]" : "";
                            if (p != null && p.isOnline()) return "<green>" + p.getName() + groupTag + "<white>";
                            return "<gray>" + name + groupTag + "<white>";
                        })
                        .collect(Collectors.joining(", "));
                sendMsg(sender, "list-header", "{count}", String.valueOf(nullMembers.size()), "{members}", joined);
            }
            default -> sendMsg(sender, "usage");
        }
        return true;
    }


    private boolean isAdminSender(CommandSender sender) {
        return !(sender instanceof Player player) || player.isOp() || isLeader(player);
    }

    private long getBalance(UUID playerId) {
        return Math.max(0L, nullBalances.getOrDefault(playerId, getConfig().getLong("economy.starting-balance", 0L)));
    }

    private void recordEconomy(UUID playerId, String entry) {
        Deque<String> history = economyHistory.computeIfAbsent(playerId, ignored -> new ArrayDeque<>());
        history.addLast("[" + System.currentTimeMillis() + "] " + entry);
        while (history.size() > 20) history.removeFirst();
    }

    private boolean changeBalance(UUID playerId, long delta, String reason) {
        if (playerId == null || delta == 0L) return false;
        long max = Math.max(1L, getConfig().getLong("economy.max-balance", 2_000_000_000L));
        long current = getBalance(playerId);
        if (delta < 0L && current < -delta) return false;
        long next;
        try {
            next = Math.addExact(current, delta);
        } catch (ArithmeticException ex) {
            next = delta > 0 ? max : 0L;
        }
        next = Math.max(0L, Math.min(max, next));
        if (next == current) return false;
        nullBalances.put(playerId, next);
        String sign = next >= current ? "+" : "";
        recordEconomy(playerId, sign + (next - current) + " | " + reason + " | баланс: " + next);
        return true;
    }

    private void awardBalance(UUID playerId, long amount, String reason) {
        if (amount <= 0L) return;
        if (changeBalance(playerId, amount, reason)) {
            if (economySaveTask == null || economySaveTask.isCancelled()) {
                economySaveTask = Bukkit.getScheduler().runTaskLater(this, () -> {
                    economySaveTask = null;
                    saveData();
                }, 40L);
            }
            Player online = Bukkit.getPlayer(playerId);
            if (online != null && online.isOnline()) {
                sendBotDirect(online, "<gold>+" + amount + " Null Essence <gray>(" + reason + ")");
            }
        }
    }

    private void sendBalance(CommandSender sender, String targetName) {
        if (targetName == null || targetName.isBlank()) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Использование: /chaosnull balance <ник>", NamedTextColor.RED));
                return;
            }
            sender.sendMessage(Component.text("Ваш баланс: " + getBalance(player.getUniqueId()) + " Null Essence", NamedTextColor.GOLD));
            return;
        }
        if (!isAdminSender(sender)) {
            sendMsg(sender, "no-permission");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);
        sender.sendMessage(Component.text("Баланс " + targetName + ": " + getBalance(target.getUniqueId()) + " Null Essence", NamedTextColor.GOLD));
    }

    private boolean handleEconomyCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Использование: /chaosnull economy <top|history|give|take>", NamedTextColor.YELLOW));
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "top" -> {
                List<Map.Entry<UUID, Long>> top = nullBalances.entrySet().stream()
                        .filter(e -> e.getValue() > 0L)
                        .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                        .limit(10).toList();
                sender.sendMessage(Component.text("Топ NULL — Null Essence", NamedTextColor.DARK_PURPLE));
                if (top.isEmpty()) {
                    sender.sendMessage(Component.text("Пока нет игроков с балансом.", NamedTextColor.GRAY));
                    return true;
                }
                int rank = 1;
                for (Map.Entry<UUID, Long> entry : top) {
                    OfflinePlayer offline = Bukkit.getOfflinePlayer(entry.getKey());
                    String name = offline.getName() == null ? entry.getKey().toString().substring(0, 8) : offline.getName();
                    sender.sendMessage(Component.text(rank++ + ". " + name + " — " + entry.getValue(), NamedTextColor.GOLD));
                }
            }
            case "history" -> {
                if (!(sender instanceof Player player) && args.length < 3) {
                    sender.sendMessage(Component.text("Использование: /chaosnull economy history <ник>", NamedTextColor.RED));
                    return true;
                }
                if (args.length >= 3 && !isAdminSender(sender)) {
                    sendMsg(sender, "no-permission");
                    return true;
                }
                UUID id = args.length >= 3 ? Bukkit.getOfflinePlayer(args[2]).getUniqueId() : ((Player) sender).getUniqueId();
                Deque<String> history = economyHistory.get(id);
                sender.sendMessage(Component.text("История Null Essence:", NamedTextColor.GOLD));
                if (history == null || history.isEmpty()) {
                    sender.sendMessage(Component.text("История пуста.", NamedTextColor.GRAY));
                } else {
                    for (String row : history) sender.sendMessage(Component.text(row, NamedTextColor.GRAY));
                }
            }
            case "give", "take" -> {
                if (!isAdminSender(sender)) {
                    sendMsg(sender, "no-permission");
                    return true;
                }
                if (args.length < 4) {
                    sender.sendMessage(Component.text("Использование: /chaosnull economy " + action + " <ник> <количество>", NamedTextColor.YELLOW));
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                long amount;
                try {
                    amount = Long.parseLong(args[3]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(Component.text("Количество должно быть целым числом.", NamedTextColor.RED));
                    return true;
                }
                if (amount <= 0L || amount > 2_000_000_000L) {
                    sender.sendMessage(Component.text("Количество должно быть от 1 до 2000000000.", NamedTextColor.RED));
                    return true;
                }
                long delta = action.equals("give") ? amount : -amount;
                if (!changeBalance(target.getUniqueId(), delta, "Администратор " + sender.getName() + ": " + action)) {
                    sender.sendMessage(Component.text("Операция невозможна: баланс не изменён (недостаточно средств или достигнут лимит).", NamedTextColor.RED));
                    return true;
                }
                saveData();
                sender.sendMessage(Component.text("Баланс " + args[2] + " обновлён: " + getBalance(target.getUniqueId()) + " Null Essence.", NamedTextColor.GREEN));
                Player online = target.getPlayer();
                if (online != null) sendBotDirect(online, "<gold>Ваш баланс изменён администратором. Теперь: <white>" + getBalance(target.getUniqueId()));
            }
            default -> sender.sendMessage(Component.text("Подкоманды: top, history, give, take.", NamedTextColor.YELLOW));
        }
        return true;
    }

    private void sendFactionInfo(CommandSender sender) {
        int onlineMembers = 0;
        for (String member : nullMembers) {
            Player player = Bukkit.getPlayerExact(member);
            if (player != null && player.isOnline()) onlineMembers++;
        }
        long totalEssence = 0L;
        for (long value : nullBalances.values()) {
            long safeValue = Math.max(0L, value);
            totalEssence = Long.MAX_VALUE - totalEssence < safeValue ? Long.MAX_VALUE : totalEssence + safeValue;
        }
        long soldiers = activeBots.values().stream().filter(b -> b.role == NullRole.SOLDIER).count();
        long special = activeBots.size() - soldiers;
        UUID commanderId = commanderSystem.getCommanderBotId();
        String commanderName = "не назначен";
        if (commanderId != null) {
            NullBot commander = activeBots.get(commanderId);
            if (commander != null) commanderName = commander.personaName;
        }
        sender.sendMessage(Component.text("========== NULL FACTION ==========", NamedTextColor.DARK_PURPLE));
        sender.sendMessage(Component.text("Лидер: " + (hasLeader() ? leaderName : "не назначен"), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Участники: " + nullMembers.size() + " | онлайн: " + onlineMembers, NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Боты: " + activeBots.size() + " | солдаты: " + soldiers + " | особые: " + special, NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Командир: " + commanderName, NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Остановленные боты: " + activeBots.values().stream().filter(NullBot::isStopped).count(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Общий баланс игроков: " + totalEssence + " Null Essence", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("Режим ботов: " + (freeModeDefault ? "свободный" : "по приказам лидера"), NamedTextColor.GRAY));
    }

    private boolean handleAdminCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Использование: /chaosnull admin <reload|save|stats|backup|debug|faction>", NamedTextColor.YELLOW));
            return true;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                reloadConfig();
                loadData();
                sender.sendMessage(Component.text("Конфигурация ChaosNull перезагружена.", NamedTextColor.GREEN));
            }
            case "save" -> {
                saveData();
                sender.sendMessage(Component.text("Данные ChaosNull сохранены.", NamedTextColor.GREEN));
            }
            case "stats" -> {
                sender.sendMessage(Component.text("ChaosNull — статистика", NamedTextColor.DARK_PURPLE));
                sender.sendMessage(Component.text("Активные боты: " + activeBots.size() + "/" + maxTotalBots, NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Участники: " + nullMembers.size() + ", онлайн: " +
                        nullMembers.stream().filter(n -> Bukkit.getPlayerExact(n) != null).count(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Группы: " + definedGroups.size() + ", игроков с балансом: " + nullBalances.size(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("AI task: " + (botAiTask != null && !botAiTask.isCancelled() ? "работает" : "остановлен"), NamedTextColor.GRAY));
            }
            case "debug" -> {
                sender.sendMessage(Component.text("DEBUG: leader=" + leaderName + ", bots=" + activeBots.size()
                        + ", worlds=" + Bukkit.getWorlds().size() + ", rodEnabled=" + rodEnabled, NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Economy entries=" + nullBalances.size() + ", history entries=" + economyHistory.size(), NamedTextColor.GRAY));
            }
            case "backup" -> {
                try {
                    Path source = getDataFolder().toPath().resolve("config.yml");
                    if (!Files.exists(source)) saveConfig();
                    Path dir = getDataFolder().toPath().resolve("backups");
                    Files.createDirectories(dir);
                    String stamp = java.time.LocalDateTime.now().toString().replace(':', '-');
                    Path target = dir.resolve("config-" + stamp + ".yml");
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
                    sender.sendMessage(Component.text("Резервная копия создана: " + target.getFileName(), NamedTextColor.GREEN));
                } catch (Exception ex) {
                    getLogger().warning("Не удалось создать backup config.yml: " + ex.getMessage());
                    sender.sendMessage(Component.text("Ошибка создания резервной копии. Подробности в консоли.", NamedTextColor.RED));
                }
            }
            case "faction" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Использование: /chaosnull admin faction <add|remove|list|leader> [ник]", NamedTextColor.YELLOW));
                    return true;
                }
                String action = args[2].toLowerCase(Locale.ROOT);
                if (action.equals("list")) {
                    sender.sendMessage(Component.text("Участники фракции NULL (" + nullMembers.size() + "):", NamedTextColor.DARK_PURPLE));
                    if (nullMembers.isEmpty()) {
                        sender.sendMessage(Component.text("Список пуст.", NamedTextColor.GRAY));
                    } else {
                        for (String memberName : new TreeSet<>(nullMembers)) {
                            Player online = Bukkit.getPlayerExact(memberName);
                            String group = userGroups.containsKey(memberName) ? " [" + userGroups.get(memberName) + "]" : "";
                            sender.sendMessage(Component.text((online != null ? "● " : "○ ") + memberName + group,
                                    online != null ? NamedTextColor.GREEN : NamedTextColor.GRAY));
                        }
                    }
                } else if (action.equals("add") || action.equals("remove")) {
                    if (args.length < 4 || args[3].isBlank()) {
                        sender.sendMessage(Component.text("Укажите ник игрока.", NamedTextColor.RED));
                        return true;
                    }
                    String name = args[3].toLowerCase(Locale.ROOT);
                    if (action.equals("add")) {
                        if (!nullMembers.add(name)) {
                            sender.sendMessage(Component.text("Игрок уже состоит во фракции NULL.", NamedTextColor.YELLOW));
                        } else {
                            saveData();
                            Player online = Bukkit.getPlayerExact(args[3]);
                            if (online != null) syncPlayerInvisibility(online);
                            sender.sendMessage(Component.text(args[3] + " добавлен во фракцию NULL.", NamedTextColor.GREEN));
                        }
                    } else {
                        if (!nullMembers.remove(name)) {
                            sender.sendMessage(Component.text("Игрок не найден во фракции NULL.", NamedTextColor.YELLOW));
                        } else {
                            userGroups.remove(name);
                            getConfig().set("user-groups." + name, null);
                            saveData();
                            Player online = Bukkit.getPlayerExact(args[3]);
                            if (online != null) clearInvisibility(online);
                            sender.sendMessage(Component.text(args[3] + " удалён из фракции NULL.", NamedTextColor.GREEN));
                        }
                    }
                } else if (action.equals("leader")) {
                    if (args.length < 4) {
                        sender.sendMessage(Component.text("Использование: /chaosnull admin faction leader <ник|clear>", NamedTextColor.YELLOW));
                        return true;
                    }
                    Player oldLeader = hasLeader() ? Bukkit.getPlayerExact(leaderName) : null;
                    leaderName = args[3].equalsIgnoreCase("clear") ? "" : args[3].trim();
                    saveData();
                    if (oldLeader != null && oldLeader.isOnline()) syncPlayerInvisibility(oldLeader);
                    Player newLeader = hasLeader() ? Bukkit.getPlayerExact(leaderName) : null;
                    if (newLeader != null && newLeader.isOnline()) {
                        syncPlayerInvisibility(newLeader);
                        commanderSystem.onLeaderReturned(newLeader);
                    }
                    sender.sendMessage(Component.text("Лидер NULL: " + (hasLeader() ? leaderName : "не назначен"), NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text("Доступно: add, remove, list, leader.", NamedTextColor.YELLOW));
                }
            }
            default -> sender.sendMessage(Component.text("Доступно: reload, save, stats, backup, debug, faction.", NamedTextColor.YELLOW));
        }
        return true;
    }

    private ItemStack createNullRod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD, 1);
        ItemMeta meta = rod.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("NULL Rod", NamedTextColor.DARK_PURPLE)
                    .decoration(TextDecoration.BOLD, true).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Правый клик — призыв фракции NULL", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("Одноразовый артефакт", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(nullRodKey, PersistentDataType.BYTE, (byte) 1);
            if (meta instanceof Damageable damageable) {
                int maxDamage = Math.max(2, rod.getType().getMaxDurability());
                damageable.setDamage(maxDamage - 1);
            }
            rod.setItemMeta(meta);
        }
        return rod;
    }

    private boolean isNullRod(ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(nullRodKey, PersistentDataType.BYTE);
    }

    private void giveNullRod(Player player) {
        ItemStack rod = createNullRod();
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(rod);
        overflow.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        sendBotDirect(player, "<light_purple>Вы получили одноразовый артефакт <white>NULL Rod<light_purple>.");
    }

    private void consumeNullRod(Player player, EquipmentSlot hand) {
        if (hand == EquipmentSlot.OFF_HAND) player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
        else player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
    }

    private void startNullArrival(Player leader) {
        World world = leader.getWorld();
        Location center = leader.getLocation().clone();
        boolean previousStorm = world.hasStorm();
        boolean previousThunder = world.isThundering();
        world.setStorm(true);
        world.setThundering(true);
        world.setWeatherDuration(rodWeatherDurationTicks);
        Bukkit.broadcast(Component.text("NULL IS COMING", NamedTextColor.BLACK));

        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (Bukkit.getWorld(world.getUID()) != null) {
                world.setStorm(previousStorm);
                world.setThundering(previousThunder);
            }
        }, rodWeatherDurationTicks);

        final int[] pearlsLeft = {rodPearlCount};
        BukkitTask pearlTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!leader.isOnline() || leader.getWorld() != world) {
                // Эффект не отменяется при отходе лидера: используем исходную точку.
            }
            int amount = Math.min(3, pearlsLeft[0]);
            for (int i = 0; i < amount; i++) {
                double dx = ThreadLocalRandom.current().nextDouble(-12.0, 12.0);
                double dz = ThreadLocalRandom.current().nextDouble(-12.0, 12.0);
                int y = Math.min(world.getMaxHeight() - 2, Math.max(center.getBlockY() + 24, world.getMaxHeight() - 32));
                Location dropAt = new Location(world, center.getX() + dx, y, center.getZ() + dz);
                Item pearl = world.dropItem(dropAt, new ItemStack(Material.ENDER_PEARL));
                pearl.setPickupDelay(40);
                pearl.setVelocity(new Vector(dx * 0.015, -0.85, dz * 0.015));
            }
            pearlsLeft[0] -= amount;
        }, 0L, 2L);

        Bukkit.getScheduler().runTaskLater(this, () -> {
            pearlTask.cancel();
            if (!leader.isOnline()) return;
            int requested = Math.min(rodBotCount, maxBotsPerSpawn);
            final int[] remaining = {requested};
            BukkitTask[] spawnTask = new BukkitTask[1];
            spawnTask[0] = Bukkit.getScheduler().runTaskTimer(this, () -> {
                if (!leader.isOnline() || remaining[0] <= 0 || activeBots.size() >= maxTotalBots) {
                    spawnTask[0].cancel();
                    return;
                }
                int batch = Math.min(rodSpawnBatchSize, remaining[0]);
                int spawned = spawnBotsAllAtOnce(leader, batch, null);
                remaining[0] -= spawned;
                if (spawned <= 0 || remaining[0] <= 0) {
                    spawnTask[0].cancel();
                    sendBotDirect(leader, "<dark_purple>Призыв NULL завершён. Создано ботов: <white>" + (requested - remaining[0]));
                }
            }, 0L, rodSpawnBatchDelayTicks);
        }, Math.max(2L, (rodPearlCount / 3L) * 2L + 2L));
    }

    private boolean handleRaidCommand(Player leader, String[] args) {
        if (args.length < 2) {
            sendBotDirect(leader, "Использование: <white>/chaosnull raid <start|stop>");
            return true;
        }
        String mode = args[1].toLowerCase(Locale.ROOT);
        List<NullBot> owned = getBotsByOwner(leader.getUniqueId());
        if (mode.equals("start")) {
            int started = 0;
            for (NullBot data : owned) {
                if (data.isStopped()) continue;
                Entity entity = Bukkit.getEntity(data.botId);
                if (!(entity instanceof Zombie bot) || !bot.isValid() || bot.isDead()) continue;
                data.stayInBase = false;
                data.freeMode = false;
                data.retreatActive = false;
                data.activeCivilTask = new CivilTask(CivilTaskKind.RAID_GRIEF, true, false, null,
                        Integer.MAX_VALUE, new ArrayList<>());
                data.lastLeaderDigits = encodeLeaderWordsToDigits("Начать рейд: поиск целей, добыча и зачистка", null);
                data.state = BotBehaviorState.FREE;
                data.recordAction("Получен цифровой приказ: RAID START");
                bot.setAI(true);
                started++;
            }
            raidOwners.add(leader.getUniqueId());
            sendBotDirect(leader, "<red><bold>NULL RAID</bold></red> <gray>» <green>Рейд запущен. Активных рейдеров: <white>" + started
                    + "<green>. Они ищут доступные блоки и добычу, а при угрозе вступают в бой.");
            return true;
        }
        if (mode.equals("stop")) {
            int stopped = 0;
            for (NullBot data : owned) {
                if (data.activeCivilTask != null && isRaidTask(data.activeCivilTask.kind)) {
                    data.activeCivilTask = null;
                    data.currentTargetId = null;
                    data.retreatActive = false;
                    data.state = data.stayInBase ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                    data.recordAction("Получен цифровой приказ: RAID STOP");
                    stopped++;
                }
            }
            raidOwners.remove(leader.getUniqueId());
            sendBotDirect(leader, "<red><bold>NULL RAID</bold></red> <gray>» <yellow>Рейд остановлен. Отрядов: <white>" + stopped);
            return true;
        }
        sendBotDirect(leader, "Использование: <white>/chaosnull raid <start|stop>");
        return true;
    }

    private boolean handleBotCommand(Player leader, String[] args) {
        if (args.length < 2) {
            sendMsg(leader, "bot-usage");
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        UUID uuid = leader.getUniqueId();

        if (action.equals("rule")) {
            return rulesSystem.handleRuleCommand(leader, args);
        }

        switch (action) {
            case "commander" -> {
                return handleCommanderKitCommand(leader, args);
            }
            case "macers" -> {
                return handleRoleKitOrSpawnCommand(leader, NullRole.MACERS, args);
            }
            case "se" -> {
                return handleRoleKitOrSpawnCommand(leader, NullRole.SE, args);
            }
            case "me" -> {
                return handleRoleKitOrSpawnCommand(leader, NullRole.ME, args);
            }
            case "hardcore" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot hardcore <on|off>");
                    return true;
                }
                String modeArg = args[2].toLowerCase(Locale.ROOT);
                if (modeArg.equals("on") || modeArg.equals("true") || modeArg.equals("1")) {
                    hardcoreMode.activate(leader, System.currentTimeMillis());
                    sendBotDirect(leader, "<red>Хардкор-мод включён (<white>on<red>)!");
                } else if (modeArg.equals("off") || modeArg.equals("false") || modeArg.equals("0")) {
                    hardcoreMode.deactivate();
                    sendBotDirect(leader, "<green>Хардкор-мод выключен (<white>off<green>)!");
                } else {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot hardcore <on|off>");
                }
            }
            case "free" -> {
                if (args.length < 3) {
                    leaderCommandProcessor.setFreeMode(leader, true);
                    return true;
                }
                String modeArg = args[2].toLowerCase(Locale.ROOT);
                if (modeArg.equals("on") || modeArg.equals("true") || modeArg.equals("1")) {
                    leaderCommandProcessor.setFreeMode(leader, true);
                } else if (modeArg.equals("off") || modeArg.equals("false") || modeArg.equals("0")) {
                    leaderCommandProcessor.setFreeMode(leader, false);
                } else {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot free [on|off]");
                }
            }
            case "stopinbase" -> {
                int count = 0;
                for (NullBot botData : getBotsByOwner(uuid)) {
                    if (botData.isStopped()) continue;
                    Entity raw = Bukkit.getEntity(botData.botId);
                    if (!(raw instanceof Zombie z) || !z.isValid() || z.isDead()) continue;
                    botData.stayInBase = true;
                    botData.freeMode = true;
                    botData.activeCivilTask = null;
                    botData.cityBuildQueue.clear();
                    botData.currentTargetId = null;
                    botData.retreatActive = false;
                    botData.state = BotBehaviorState.FREE;
                    if (nullCitySystem.getBaseCenter(uuid) != null) {
                        botData.baseAnchor = nullCitySystem.getBaseCenter(uuid).clone();
                    } else {
                        botData.baseAnchor = z.getLocation().clone();
                    }
                    botData.recordAction("Приказ: остаться на базе и выполнять распорядок");
                    count++;
                }
                sendBotDirect(leader, "<green>Режим базы включён для <white>" + count + "<green> ботов. Они не будут возвращаться к вам и продолжат автономные дела.");
                return true;
            }
            case "stops" -> {
                List<NullBot> activeUnstopped = getActiveUnstoppedBotsByOwner(uuid);
                if (activeUnstopped.isEmpty()) {
                    Set<Integer> groups = getStoppedGroupNumbers(uuid);
                    if (groups.isEmpty()) {
                        sendBotDirect(leader, "<red>Нет активных ботов, которых можно остановить.");
                    } else {
                        sendBotDirect(leader, "<yellow>Все боты уже остановлены. Группы на стопе: <white>" + groups);
                    }
                    return true;
                }
                int groupId = allocateNextStopGroupNumber(uuid);
                for (NullBot botData : activeUnstopped) {
                    botData.stopGroupId = groupId;
                    botData.currentTargetId = null;
                    botData.diggingToBase = false;
                    botData.retreatActive = false;
                    botData.chargingBow = false;
                    botData.flightMode = null;
                    botData.state = BotBehaviorState.MANUAL_STOP;
                    Entity e = Bukkit.getEntity(botData.botId);
                    if (e instanceof Zombie z) {
                        z.setGliding(false);
                        cancelAppleEating(z, botData);
                        releaseHeldActionItem(z, botData);
                        haltBot(z);
                        z.setCollidable(false);
                        z.setVelocity(new Vector(0, 0, 0));
                        lookDirectlyAtOwner(z, leader);
                    }
                }
                sendBotDirect(leader, "<yellow>Остановлено ботов (<white>" + activeUnstopped.size()
                        + "<yellow>) как <light_purple>Группа #" + groupId
                        + "<yellow>. Запуск: <white>/chaosnull bot starts " + groupId);
            }
            case "starts" -> {
                Set<Integer> availableGroups = getStoppedGroupNumbers(uuid);
                if (availableGroups.isEmpty()) {
                    sendBotDirect(leader, "<red>Нет ни одной остановленной группы ботов.");
                    return true;
                }
                if (args.length < 3) {
                    sendBotDirect(leader, "Укажите номер группы (<white>" + availableGroups + "<gray>) или <white>all<gray>: <white>/chaosnull bot starts <1|2|3|all>");
                    return true;
                }
                if (args[2].equalsIgnoreCase("all")) {
                    int resumed = 0;
                    for (NullBot botData : getBotsByOwner(uuid)) {
                        if (botData.isStopped()) {
                            botData.stopGroupId = null;
                            botData.retreatActive = false;
                            botData.state = botData.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                            resumed++;
                        }
                    }
                    sendBotDirect(leader, "<green>Все остановленные группы (<white>" + resumed + " ботов<green>) снова в строю!");
                    return true;
                }
                int targetGroupId;
                try {
                    targetGroupId = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Укажите номер группы (<white>" + availableGroups + "<red>) или <white>all<red>.");
                    return true;
                }
                int resumed = 0;
                for (NullBot botData : getBotsByOwner(uuid)) {
                    if (botData.stopGroupId != null && botData.stopGroupId == targetGroupId) {
                        botData.stopGroupId = null;
                        botData.retreatActive = false;
                        botData.state = botData.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                        resumed++;
                    }
                }
                if (resumed == 0) {
                    sendBotDirect(leader, "<red>Группа <white>#" + targetGroupId + " <red>не найдена. Доступные группы: <white>" + availableGroups);
                } else {
                    sendBotDirect(leader, "<green>Группа <light_purple>#" + targetGroupId + " <green>(<white>" + resumed + " ботов<green>) снова идёт за вами!");
                }
            }
            case "add" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot add <0..10000> [macers|se|me|soldier]");
                    return true;
                }
                int count;
                try {
                    count = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Укажите целое число ботов от <white>0 <red>до <white>10000<red>.");
                    return true;
                }
                int effectiveMax = Math.min(maxBotsPerSpawn, ABSOLUTE_MAX_BOTS);
                if (count < MIN_BOTS || count > effectiveMax) {
                    sendBotDirect(leader, "<red>Количество должно быть от <white>" + MIN_BOTS + " <red>до <white>" + effectiveMax);
                    return true;
                }
                if (count == 0) {
                    int removed = removeBots(getBotsByOwner(uuid));
                    nextStopGroupNumber.remove(uuid);
                    sendMsg(leader, "bot-cleared", "{count}", String.valueOf(removed));
                    return true;
                }
                NullRole explicitRole = args.length >= 4 ? NullRole.fromToken(args[3]) : null;
                if (args.length >= 4 && explicitRole == null) {
                    sendBotDirect(leader, "<red>Неизвестный тип нулла. Доступно: <white>macers, se, me, soldier");
                    return true;
                }
                int spawned = spawnBotsAllAtOnce(leader, count, explicitRole);
                sendBotDirect(leader, "<green>Заспавнено ботов NULL: <white>" + spawned
                        + (explicitRole != null ? " <gray>(тип: <light_purple>" + explicitRole.displayName + "<gray>)" : " <gray>(боевые группы + солдаты)"));
            }
            case "armor" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot armor <add|clear|safe>");
                    return true;
                }
                switch (args[2].toLowerCase(Locale.ROOT)) {
                    case "add" -> {
                        PlayerInventory inv = leader.getInventory();
                        ItemStack[] worn = new ItemStack[]{
                                cloneOrNull(inv.getHelmet()), cloneOrNull(inv.getChestplate()),
                                cloneOrNull(inv.getLeggings()), cloneOrNull(inv.getBoots())
                        };
                        if (worn[0] == null && worn[1] == null && worn[2] == null && worn[3] == null) {
                            sendBotDirect(leader, "<red>На вас не надета броня.");
                            return true;
                        }
                        stagedBotArmor.put(uuid, worn);
                        savedBotArmor = copyArmorArray(worn);
                        sendMsg(leader, "bot-armor-staged");
                    }
                    case "safe", "save" -> {
                        ItemStack[] staged = stagedBotArmor.remove(uuid);
                        if (staged != null) savedBotArmor = copyArmorArray(staged);
                        saveData();
                        sendMsg(leader, "bot-armor-saved");
                    }
                    case "clear" -> {
                        stagedBotArmor.remove(uuid);
                        savedBotArmor = new ItemStack[4];
                        saveData();
                        sendMsg(leader, "bot-armor-cleared");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot armor <add|clear|safe>");
                }
            }
            case "sword" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot sword <add|clear|safe>");
                    return true;
                }
                switch (args[2].toLowerCase(Locale.ROOT)) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType().isAir()) {
                            sendBotDirect(leader, "<red>Возьмите меч в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        stagedBotSword.put(uuid, copy);
                        savedBotSword = copy.clone();
                        sendMsg(leader, "bot-sword-staged");
                    }
                    case "safe", "save" -> {
                        ItemStack staged = stagedBotSword.remove(uuid);
                        if (staged != null) savedBotSword = staged.clone();
                        saveData();
                        sendMsg(leader, "bot-sword-saved");
                    }
                    case "clear" -> {
                        stagedBotSword.remove(uuid);
                        savedBotSword = null;
                        saveData();
                        sendMsg(leader, "bot-sword-cleared");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot sword <add|clear|safe>");
                }
            }
            case "axe" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot axe <add|clear|safe>");
                    return true;
                }
                switch (args[2].toLowerCase(Locale.ROOT)) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType().isAir() || !hand.getType().name().endsWith("_AXE")) {
                            sendBotDirect(leader, "<red>Возьмите топор в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        stagedBotAxe.put(uuid, copy);
                        savedBotAxe = copy.clone();
                        sendBotDirect(leader, "<green>Топор из руки считан! Введите <white>/chaosnull bot axe safe<green>.");
                    }
                    case "safe", "save" -> {
                        ItemStack staged = stagedBotAxe.remove(uuid);
                        if (staged != null) savedBotAxe = staged.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Топор ботов NULL сохранён в конфиг!");
                    }
                    case "clear" -> {
                        stagedBotAxe.remove(uuid);
                        savedBotAxe = null;
                        saveData();
                        sendBotDirect(leader, "Топор ботов NULL очищён.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot axe <add|clear|safe>");
                }
            }
            case "kirka" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot kirka <add|clear|safe>");
                    return true;
                }
                switch (args[2].toLowerCase(Locale.ROOT)) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType().isAir() || !hand.getType().name().endsWith("_PICKAXE")) {
                            sendBotDirect(leader, "<red>Возьмите кирку в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        stagedBotKirka.put(uuid, copy);
                        savedBotKirka = copy.clone();
                        sendBotDirect(leader, "<green>Кирка из руки считана! Введите <white>/chaosnull bot kirka safe<green>.");
                    }
                    case "safe", "save" -> {
                        ItemStack staged = stagedBotKirka.remove(uuid);
                        if (staged != null) savedBotKirka = staged.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Кирка ботов NULL сохранён в конфиг!");
                    }
                    case "clear" -> {
                        stagedBotKirka.remove(uuid);
                        savedBotKirka = null;
                        saveData();
                        sendBotDirect(leader, "Кирка ботов NULL очищена.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot kirka <add|clear|safe>");
                }
            }
            case "shield" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot shield <add|clear|safe>");
                    return true;
                }
                switch (args[2].toLowerCase(Locale.ROOT)) {
                    case "add" -> {
                        ItemStack mainHand = leader.getInventory().getItemInMainHand();
                        ItemStack offHand = leader.getInventory().getItemInOffHand();
                        ItemStack shieldItem = mainHand.getType() == Material.SHIELD ? mainHand
                                : offHand.getType() == Material.SHIELD ? offHand : null;
                        if (shieldItem == null) {
                            sendBotDirect(leader, "<red>Возьмите щит в руку.");
                            return true;
                        }
                        ItemStack copy = shieldItem.clone();
                        copy.setAmount(1);
                        stagedBotShield.put(uuid, copy);
                        savedBotShield = copy.clone();
                        sendBotDirect(leader, "Щит из руки считан! Введите <white>/chaosnull bot shield safe<gray>, чтобы сохранить его.");
                    }
                    case "safe", "save" -> {
                        ItemStack staged = stagedBotShield.remove(uuid);
                        if (staged != null) savedBotShield = staged.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Щит ботов NULL сохранён в конфиг!");
                    }
                    case "clear" -> {
                        stagedBotShield.remove(uuid);
                        savedBotShield = null;
                        saveData();
                        sendBotDirect(leader, "Щит ботов NULL очищён.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot shield <add|clear|safe>");
                }
            }
            case "clear" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot clear <количество|all>");
                    return true;
                }
                List<NullBot> owned = getBotsByOwner(uuid);
                if (owned.isEmpty()) {
                    sendMsg(leader, "bot-none-active");
                    return true;
                }
                if (args[2].equalsIgnoreCase("all")) {
                    int removed = removeBots(owned);
                    nextStopGroupNumber.remove(uuid);
                    sendMsg(leader, "bot-cleared", "{count}", String.valueOf(removed));
                    return true;
                }
                int count;
                try {
                    count = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Укажите число или <white>all<red>.");
                    return true;
                }
                if (count < 1) {
                    sendBotDirect(leader, "<red>Количество должно быть больше нуля.");
                    return true;
                }
                int limit = Math.min(count, owned.size());
                int removed = removeBots(new ArrayList<>(owned.subList(0, limit)));
                if (getBotsByOwner(uuid).isEmpty()) nextStopGroupNumber.remove(uuid);
                sendMsg(leader, "bot-cleared", "{count}", String.valueOf(removed));
            }
            default -> sendMsg(leader, "bot-usage");
        }
        return true;
    }

    private boolean handleCommanderKitCommand(Player leader, String[] args) {
        if (args.length < 4) {
            sendBotDirect(leader, "Использование: <white>/chaosnull bot commander <armor|sword|mace|elytra> <add|safe|clear>");
            return true;
        }

        String slot = args[2].toLowerCase(Locale.ROOT);
        String op = args[3].toLowerCase(Locale.ROOT);
        UUID uuid = leader.getUniqueId();

        if (savedCommanderPreset == null) {
            savedCommanderPreset = new RoleKitPreset();
            savedCommanderPreset.ensureDefaults(NullRole.ME);
        }

        RoleKitPreset staged = stagedCommanderPresets.computeIfAbsent(uuid, k -> savedCommanderPreset.copy());

        switch (slot) {
            case "armor" -> {
                switch (op) {
                    case "add" -> {
                        PlayerInventory inv = leader.getInventory();
                        ItemStack[] worn = new ItemStack[]{
                                cloneOrNull(inv.getHelmet()), cloneOrNull(inv.getChestplate()),
                                cloneOrNull(inv.getLeggings()), cloneOrNull(inv.getBoots())
                        };
                        if (worn[0] == null && worn[1] == null && worn[2] == null && worn[3] == null) {
                            sendBotDirect(leader, "<red>На вас не надета броня.");
                            return true;
                        }
                        staged.armor = copyArmorArray(worn);
                        savedCommanderPreset.armor = copyArmorArray(worn);
                        commanderSystem.applyCommanderKitToLiveBot();
                        sendBotDirect(leader, "<green>Броня командира считана! Введите <white>/chaosnull bot commander armor safe<green> для сохранения.");
                    }
                    case "safe", "save" -> {
                        savedCommanderPreset.armor = copyArmorArray(staged.armor);
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<green>Броня командира сохранена в конфиг!");
                    }
                    case "clear" -> {
                        staged.armor = new ItemStack[4];
                        savedCommanderPreset.armor = new ItemStack[4];
                        savedCommanderPreset.ensureDefaults(NullRole.ME);
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<yellow>Броня командира сброшена на стандартную.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot commander armor <add|safe|clear>");
                }
            }
            case "sword" -> {
                switch (op) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType().isAir()) {
                            sendBotDirect(leader, "<red>Возьмите меч в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        staged.sword = copy.clone();
                        savedCommanderPreset.sword = copy.clone();
                        commanderSystem.applyCommanderKitToLiveBot();
                        sendBotDirect(leader, "<green>Меч командира считан! Введите <white>/chaosnull bot commander sword safe<green> для сохранения.");
                    }
                    case "safe", "save" -> {
                        if (staged.sword != null) savedCommanderPreset.sword = staged.sword.clone();
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<green>Меч командира сохранён в конфиг!");
                    }
                    case "clear" -> {
                        staged.sword = null;
                        savedCommanderPreset.sword = null;
                        savedCommanderPreset.ensureDefaults(NullRole.ME);
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<yellow>Меч командира сброшен на стандартный.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot commander sword <add|safe|clear>");
                }
            }
            case "mace" -> {
                switch (op) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType() != Material.MACE) {
                            sendBotDirect(leader, "<red>Возьмите булаву (Mace) в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        staged.mace = copy.clone();
                        savedCommanderPreset.mace = copy.clone();
                        commanderSystem.applyCommanderKitToLiveBot();
                        sendBotDirect(leader, "<green>Мейс командира считан! Введите <white>/chaosnull bot commander mace safe<green> для сохранения.");
                    }
                    case "safe", "save" -> {
                        if (staged.mace != null) savedCommanderPreset.mace = staged.mace.clone();
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<green>Мейс командира сохранён в конфиг!");
                    }
                    case "clear" -> {
                        staged.mace = null;
                        savedCommanderPreset.mace = null;
                        savedCommanderPreset.ensureDefaults(NullRole.ME);
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<yellow>Мейс командира сброшен на стандартный.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot commander mace <add|safe|clear>");
                }
            }
            case "elytra" -> {
                switch (op) {
                    case "add" -> {
                        ItemStack mainHand = leader.getInventory().getItemInMainHand();
                        ItemStack chest = leader.getInventory().getChestplate();
                        ItemStack source = mainHand.getType() == Material.ELYTRA ? mainHand
                                : (chest != null && chest.getType() == Material.ELYTRA ? chest : null);
                        if (source == null) {
                            sendBotDirect(leader, "<red>Возьмите элитры в руку или наденьте их в слот нагрудника.");
                            return true;
                        }
                        ItemStack copy = source.clone();
                        copy.setAmount(1);
                        staged.elytra = copy.clone();
                        savedCommanderPreset.elytra = copy.clone();
                        commanderSystem.applyCommanderKitToLiveBot();
                        sendBotDirect(leader, "<green>Элитры командира считаны! Введите <white>/chaosnull bot commander elytra safe<green> для сохранения.");
                    }
                    case "safe", "save" -> {
                        if (staged.elytra != null) savedCommanderPreset.elytra = staged.elytra.clone();
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<green>Элитры командира сохранены в конфиг!");
                    }
                    case "clear" -> {
                        staged.elytra = null;
                        savedCommanderPreset.elytra = null;
                        savedCommanderPreset.ensureDefaults(NullRole.ME);
                        commanderSystem.applyCommanderKitToLiveBot();
                        saveData();
                        sendBotDirect(leader, "<yellow>Элитры командира сброшены на стандартные.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot commander elytra <add|safe|clear>");
                }
            }
            default -> sendBotDirect(leader, "Доступные слоты командира: <white>armor|sword|mace|elytra");
        }
        return true;
    }

    private boolean handleRoleKitOrSpawnCommand(Player leader, NullRole role, String[] args) {
        if (args.length < 3) {
            sendBotDirect(leader, "Использование: <white>/chaosnull bot " + role.configKey + " <" + role.allowedSlotsHint() + "|add> <add|safe|clear|количество>");
            return true;
        }
        String slotOrAction = args[2].toLowerCase(Locale.ROOT);
        UUID uuid = leader.getUniqueId();

        if (slotOrAction.equals("add") && args.length >= 4) {
            try {
                int count = Integer.parseInt(args[3]);
                int effectiveMax = Math.min(maxBotsPerSpawn, ABSOLUTE_MAX_BOTS);
                if (count < 1 || count > effectiveMax) {
                    sendBotDirect(leader, "<red>Количество должно быть от <white>1 <red>до <white>" + effectiveMax);
                    return true;
                }
                int spawned = spawnBotsAllAtOnce(leader, count, role);
                sendBotDirect(leader, "<green>Заспавнено <light_purple>" + role.displayName + "<green>: <white>" + spawned);
                return true;
            } catch (NumberFormatException ignored) {
                sendBotDirect(leader, "<red>Укажите число для спавна: <white>/chaosnull bot " + role.configKey + " add <количество>");
                return true;
            }
        }

        if (args.length < 4) {
            sendBotDirect(leader, "Использование: <white>/chaosnull bot " + role.configKey + " <" + role.allowedSlotsHint() + "> <add|safe|clear>");
            return true;
        }

        String op = args[3].toLowerCase(Locale.ROOT);
        RoleKitPreset saved = savedRolePresets.computeIfAbsent(role, k -> {
            RoleKitPreset p = new RoleKitPreset();
            p.ensureDefaults(role);
            return p;
        });
        RoleKitPreset staged = stagedRolePresets
                .computeIfAbsent(uuid, k -> new EnumMap<>(NullRole.class))
                .computeIfAbsent(role, k -> saved.copy());

        switch (slotOrAction) {
            case "armor" -> {
                switch (op) {
                    case "add" -> {
                        PlayerInventory inv = leader.getInventory();
                        ItemStack[] worn = new ItemStack[]{
                                cloneOrNull(inv.getHelmet()), cloneOrNull(inv.getChestplate()),
                                cloneOrNull(inv.getLeggings()), cloneOrNull(inv.getBoots())
                        };
                        if (worn[0] == null && worn[1] == null && worn[2] == null && worn[3] == null) {
                            sendBotDirect(leader, "<red>На вас не надета броня.");
                            return true;
                        }
                        staged.armor = copyArmorArray(worn);
                        saved.armor = copyArmorArray(worn);
                        sendBotDirect(leader, "<green>Броня для <light_purple>" + role.displayName + " <green>считана! Введите <white>/chaosnull bot " + role.configKey + " armor safe");
                    }
                    case "safe", "save" -> {
                        saved.armor = copyArmorArray(staged.armor);
                        saveData();
                        sendBotDirect(leader, "<green>Броня для <light_purple>" + role.displayName + " <green>сохранена в конфиг!");
                    }
                    case "clear" -> {
                        staged.armor = new ItemStack[4];
                        saved.armor = new ItemStack[4];
                        saved.ensureDefaults(role);
                        saveData();
                        sendBotDirect(leader, "<yellow>Броня для <light_purple>" + role.displayName + " <yellow>сброшена на стандартную.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot " + role.configKey + " armor <add|safe|clear>");
                }
            }
            case "mace" -> {
                if (role != NullRole.MACERS && role != NullRole.ME) {
                    sendBotDirect(leader, "<red>Слот <white>mace <red>доступен только для <white>macers <red>и <white>me<red>.");
                    return true;
                }
                switch (op) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType() != Material.MACE) {
                            sendBotDirect(leader, "<red>Возьмите булаву (Mace) в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        staged.mace = copy.clone();
                        saved.mace = copy.clone();
                        sendBotDirect(leader, "<green>Мейс для <light_purple>" + role.displayName + " <green>считан! Введите <white>/chaosnull bot " + role.configKey + " mace safe");
                    }
                    case "safe", "save" -> {
                        if (staged.mace != null) saved.mace = staged.mace.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Мейс для <light_purple>" + role.displayName + " <green>сохранён!");
                    }
                    case "clear" -> {
                        staged.mace = null;
                        saved.mace = null;
                        saved.ensureDefaults(role);
                        saveData();
                        sendBotDirect(leader, "<yellow>Мейс для <light_purple>" + role.displayName + " <yellow>сброшен на стандартный.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot " + role.configKey + " mace <add|safe|clear>");
                }
            }
            case "sword" -> {
                switch (op) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType().isAir()) {
                            sendBotDirect(leader, "<red>Возьмите меч в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        staged.sword = copy.clone();
                        saved.sword = copy.clone();
                        sendBotDirect(leader, "<green>Меч для <light_purple>" + role.displayName + " <green>считан! Введите <white>/chaosnull bot " + role.configKey + " sword safe");
                    }
                    case "safe", "save" -> {
                        if (staged.sword != null) saved.sword = staged.sword.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Меч для <light_purple>" + role.displayName + " <green>сохранён!");
                    }
                    case "clear" -> {
                        staged.sword = null;
                        saved.sword = null;
                        saved.ensureDefaults(role);
                        saveData();
                        sendBotDirect(leader, "<yellow>Меч для <light_purple>" + role.displayName + " <yellow>сброшен на стандартный.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot " + role.configKey + " sword <add|safe|clear>");
                }
            }
            case "spear" -> {
                if (role != NullRole.SE) {
                    sendBotDirect(leader, "<red>Слот <white>spear <red>доступен только для <white>se<red>.");
                    return true;
                }
                switch (op) {
                    case "add" -> {
                        ItemStack hand = leader.getInventory().getItemInMainHand();
                        if (hand.getType().isAir()) {
                            sendBotDirect(leader, "<red>Возьмите копьё в главную руку.");
                            return true;
                        }
                        ItemStack copy = hand.clone();
                        copy.setAmount(1);
                        staged.spear = copy.clone();
                        saved.spear = copy.clone();
                        sendBotDirect(leader, "<green>Копьё для <light_purple>" + role.displayName + " <green>считано! Введите <white>/chaosnull bot se spear safe");
                    }
                    case "safe", "save" -> {
                        if (staged.spear != null) saved.spear = staged.spear.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Копьё для <light_purple>" + role.displayName + " <green>сохранено!");
                    }
                    case "clear" -> {
                        staged.spear = null;
                        saved.spear = null;
                        saved.ensureDefaults(role);
                        saveData();
                        sendBotDirect(leader, "<yellow>Копьё для <light_purple>" + role.displayName + " <yellow>сброшено на стандартное.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot se spear <add|safe|clear>");
                }
            }
            case "elytra" -> {
                if (role != NullRole.SE && role != NullRole.ME) {
                    sendBotDirect(leader, "<red>Слот <white>elytra <red>доступен только для <white>se <red>и <white>me<red>.");
                    return true;
                }
                switch (op) {
                    case "add" -> {
                        ItemStack mainHand = leader.getInventory().getItemInMainHand();
                        ItemStack chest = leader.getInventory().getChestplate();
                        ItemStack source = mainHand.getType() == Material.ELYTRA ? mainHand
                                : (chest != null && chest.getType() == Material.ELYTRA ? chest : null);
                        if (source == null) {
                            sendBotDirect(leader, "<red>Возьмите элитры в руку или наденьте их в слот нагрудника.");
                            return true;
                        }
                        ItemStack copy = source.clone();
                        copy.setAmount(1);
                        staged.elytra = copy.clone();
                        saved.elytra = copy.clone();
                        sendBotDirect(leader, "<green>Элитры для <light_purple>" + role.displayName + " <green>считаны! Введите <white>/chaosnull bot " + role.configKey + " elytra safe");
                    }
                    case "safe", "save" -> {
                        if (staged.elytra != null) saved.elytra = staged.elytra.clone();
                        saveData();
                        sendBotDirect(leader, "<green>Элитры для <light_purple>" + role.displayName + " <green>сохранены!");
                    }
                    case "clear" -> {
                        staged.elytra = null;
                        saved.elytra = null;
                        saved.ensureDefaults(role);
                        saveData();
                        sendBotDirect(leader, "<yellow>Элитры для <light_purple>" + role.displayName + " <yellow>сброшены на стандартные.");
                    }
                    default -> sendBotDirect(leader, "Использование: <white>/chaosnull bot " + role.configKey + " elytra <add|safe|clear>");
                }
            }
            default -> sendBotDirect(leader, "Доступные слоты для <white>" + role.configKey + "<gray>: <white>" + role.allowedSlotsHint());
        }
        return true;
    }

    private int allocateNextStopGroupNumber(UUID ownerId) {
        Set<Integer> used = getStoppedGroupNumbers(ownerId);
        int candidate = 1;
        while (used.contains(candidate)) candidate++;
        nextStopGroupNumber.put(ownerId, candidate + 1);
        return candidate;
    }

    private Set<Integer> getStoppedGroupNumbers(UUID ownerId) {
        Set<Integer> groups = new TreeSet<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && b.stopGroupId != null) {
                groups.add(b.stopGroupId);
            }
        }
        return groups;
    }

    private List<NullBot> getActiveUnstoppedBotsByOwner(UUID ownerId) {
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped()) {
                list.add(b);
            }
        }
        list.sort(Comparator.comparing(b -> b.botId));
        return list;
    }

    private Vector getCardinalForward(float yaw) {
        int sector = Math.round(yaw / 90.0f) & 3;
        return switch (sector) {
            case 0 -> new Vector(0, 0, 1);
            case 1 -> new Vector(-1, 0, 0);
            case 2 -> new Vector(0, 0, -1);
            default -> new Vector(1, 0, 0);
        };
    }

    private double resolveGroundY(World world, double x, double z, double referenceY) {
        int bx = Location.locToBlock(x);
        int bz = Location.locToBlock(z);
        int startY = Math.min(world.getMaxHeight() - 1, Math.max(world.getMinHeight(), Location.locToBlock(referenceY) + 2));
        int minY = Math.max(world.getMinHeight(), startY - 24);
        for (int y = startY; y >= minY; y--) {
            Block block = world.getBlockAt(bx, y, bz);
            if (!block.isPassable() && !block.isLiquid()) {
                return y + 1.0;
            }
        }
        return world.getHighestBlockYAt(bx, bz) + 1.0;
    }

    private NullRole resolveSpawnRoleForBatch(UUID ownerId, int batchIndex, int batchTotal, NullRole explicitRole) {
        if (explicitRole != null) return explicitRole;
        // Спецроли ограничены двумя бойцами каждого типа на владельца.
        // Остальные NPC становятся обычными солдатами, чтобы основная масса
        // армии участвовала в обычном ближнем/дальнем бою.
        if (batchTotal < 6) return NullRole.SOLDIER;

        if (countOwnerRole(ownerId, NullRole.MACERS) < 2) return NullRole.MACERS;
        if (countOwnerRole(ownerId, NullRole.ME) < 2) return NullRole.ME;
        if (countOwnerRole(ownerId, NullRole.SE) < 2) return NullRole.SE;
        return NullRole.SOLDIER;
    }

    private int countOwnerRole(UUID ownerId, NullRole role) {
        int c = 0;
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && b.role == role) c++;
        }
        return c;
    }

    private int spawnBotsAllAtOnce(Player leader, int count, NullRole explicitRole) {
        Location center = leader.getLocation();
        World world = center.getWorld();
        if (world == null) return 0;

        int existingCount = getActiveUnstoppedBotsByOwner(leader.getUniqueId()).size();
        int spawnedCount = 0;

        // Жёсткий лимит спецролей действует и при ручном выборе роли.
        if (explicitRole == NullRole.MACERS || explicitRole == NullRole.ME || explicitRole == NullRole.SE) {
            int remainingRoleSlots = Math.max(0, 2 - countOwnerRole(leader.getUniqueId(), explicitRole));
            if (count > remainingRoleSlots) {
                sendBotDirect(leader, "<yellow>Для роли <white>" + explicitRole.displayName
                        + " <yellow>доступно ещё только <white>" + remainingRoleSlots + " <yellow>мест(а). Лимит: 2.");
                count = remainingRoleSlots;
            }
            if (count <= 0) return 0;
        }

        // Общий лимит защищает сервер от перегрузки
        int freeSlots = Math.max(0, maxTotalBots - activeBots.size());
        if (count > freeSlots) {
            sendBotDirect(leader, "<yellow>Общий лимит ботов: <white>" + maxTotalBots
                    + "<yellow>. Свободных мест: <white>" + freeSlots);
            count = freeSlots;
        }

        for (int i = 0; i < count; i++) {
            NullRole role = resolveSpawnRoleForBatch(leader.getUniqueId(), i, count, explicitRole);
            Zombie bot = spawnBotBody(world, center, leader.getUniqueId(), role);
            if (bot != null) {
                lookDirectlyAtOwner(bot, leader);
                Profession assignedProf = (role == NullRole.SOLDIER)
                        ? workWeb.chooseProfession(existingCount + i)
                        : Profession.FIGHTERS;
                int totemsForBot = role.supportsTotems() ? combatRoleTotems : 0;
                NullBot data = new NullBot(
                        bot.getUniqueId(),
                        leader.getUniqueId(),
                        getBotNick(bot),
                        role,
                        assignedProf,
                        freeModeDefault,
                        goldenApplesPerBot,
                        cobwebsPerBot,
                        xpBottlesPerBot,
                        endStonesPerBot,
                        enderPearlsPerBot,
                        arrowsPerBot,
                        windChargesPerBot,
                        fireworksPerBot,
                        1,
                        totemsForBot,
                        existingCount + i
                );
                data.strengthPotions = strengthPotionsPerBot;
                data.speedPotions = speedPotionsPerBot;
                data.fireResistancePotions = fireResistancePotionsPerBot;
                applyRoleKitToBot(bot, data);
                seedStarterCivilizationResources(data);
                activeBots.put(bot.getUniqueId(), data);
                commanderSystem.ensureCommanderExists(leader.getUniqueId());
                if (hardcoreMode.isActive()) {
                    hardcoreMode.applyToBot(bot, data);
                }
                broadcastBotJoined(bot);
                spawnedCount++;
            }
        }

        List<NullBot> squad = getActiveFormationBotsByOwner(leader.getUniqueId(), false);
        Map<UUID, Location> slots = formationLayoutEngine.computeFormationSlots(center, squad, null);
        for (NullBot b : squad) {
            Entity e = Bukkit.getEntity(b.botId);
            Location slot = slots.get(b.botId);
            if (e instanceof Zombie z && slot != null) {
                z.teleport(slot);
                lookDirectlyAtOwner(z, leader);
            }
        }

        if (spawnedCount > 0) {
            try {
                world.playSound(center, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 0.9f);
            } catch (Throwable ignored) {
            }
        }
        return spawnedCount;
    }

    private void applyRoleKitToBot(Zombie bot, NullBot data) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return;

        if (data.role == NullRole.SOLDIER) {
            eq.setHelmet(cloneOrNull(savedBotArmor[0]));
            eq.setChestplate(cloneOrNull(savedBotArmor[1]));
            eq.setLeggings(cloneOrNull(savedBotArmor[2]));
            eq.setBoots(cloneOrNull(savedBotArmor[3]));
            eq.setItemInMainHand(cloneOrNull(savedBotSword));
            eq.setItemInOffHand(cloneShieldOrNull(savedBotShield));
            return;
        }

        RoleKitPreset preset = savedRolePresets.get(data.role);
        if (preset == null) {
            preset = new RoleKitPreset();
            preset.ensureDefaults(data.role);
        }
        data.roleKit = preset.copy();
        data.storedChestplate = cloneOrNull(preset.armor[1]);
        data.storedElytra = cloneOrNull(preset.elytra);

        eq.setHelmet(cloneOrNull(preset.armor[0]));
        eq.setLeggings(cloneOrNull(preset.armor[2]));
        eq.setBoots(cloneOrNull(preset.armor[3]));

        if (data.role == NullRole.SE && data.storedElytra != null) {
            eq.setChestplate(data.storedElytra.clone());
            data.wearingElytra = true;
        } else {
            eq.setChestplate(cloneOrNull(preset.armor[1]));
            data.wearingElytra = false;
        }

        ItemStack primaryWeapon = data.getPrimaryWeapon();
        eq.setItemInMainHand(cloneOrNull(primaryWeapon));
        if (data.role.supportsTotems() && data.totems > 0) {
            eq.setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING, 1));
        } else {
            eq.setItemInOffHand(cloneShieldOrNull(savedBotShield));
        }
    }

    private void seedStarterCivilizationResources(NullBot data) {
        data.addBackpackItem(Material.COBBLESTONE, 48);
        data.addBackpackItem(Material.OAK_PLANKS, 32);
        data.addBackpackItem(Material.OAK_LOG, 16);
        data.addBackpackItem(Material.RAW_IRON, 12);
        data.addBackpackItem(Material.IRON_INGOT, 8);
        data.addBackpackItem(Material.COAL, 16);
        data.addBackpackItem(Material.BREAD, 16);
        if (data.primaryProfession == Profession.RAIDERS) {
            data.addBackpackItem(Material.FLINT_AND_STEEL, 1);
            data.addBackpackItem(Material.TNT, 6);
        }
    }

    private Zombie spawnBotBody(World world, Location loc, UUID ownerId, NullRole role) {
        try {
            return world.spawn(loc, Zombie.class, bot -> setupBotEntity(bot, ownerId, role));
        } catch (Throwable t) {
            getLogger().warning("Не удалось заспавнить тело бота: " + t.getMessage());
            return null;
        }
    }

    private void setupBotEntity(Zombie bot, UUID ownerId, NullRole role) {
        try {
            bot.customName(Component.text(generateRandomBotNick()));
            bot.setCustomNameVisible(false);
        } catch (Throwable ignored) {
        }
        try {
            bot.setSilent(true);
            bot.setAdult();
            bot.setShouldBurnInDay(false);
            bot.setCanPickupItems(false);
            bot.setRemoveWhenFarAway(false);
            bot.setPersistent(false);
            bot.setInvulnerable(false);
            bot.setAI(true);
            bot.setAware(true);
            bot.setCollidable(false);
        } catch (Throwable ignored) {
        }
        try {
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                double baseHp = BOT_NORMAL_HP;
                maxHp.setBaseValue(baseHp);
                bot.setHealth(baseHp);
            }
        } catch (Throwable ignored) {
        }
        try {
            AttributeInstance speed = bot.getAttribute(Attribute.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.36);
        } catch (Throwable ignored) {
        }
        // Убираем ванильное поведение зомби: ботом управляет только плагин
        Bukkit.getMobGoals().removeAllGoals(bot);
        bot.getPathfinder().setCanOpenDoors(true);
        bot.getPathfinder().setCanFloat(true);
        AttributeInstance reinforcements = bot.getAttribute(Attribute.SPAWN_REINFORCEMENTS);
        if (reinforcements != null) reinforcements.setBaseValue(0.0);
        try {
            bot.getPersistentDataContainer().set(botOwnerKey, PersistentDataType.STRING, ownerId.toString());
        } catch (Throwable ignored) {
        }
        try {
            bot.addPotionEffect(new PotionEffect(
                    PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false, false
            ));
        } catch (Throwable ignored) {
        }
        try {
            EntityEquipment eq = bot.getEquipment();
            if (eq != null) {
                eq.setHelmetDropChance(0f);
                eq.setChestplateDropChance(0f);
                eq.setLeggingsDropChance(0f);
                eq.setBootsDropChance(0f);
                eq.setItemInMainHandDropChance(0f);
                eq.setItemInOffHandDropChance(0f);
            }
        } catch (Throwable ignored) {
        }
    }

    private String generateRandomBotNick() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        int len = ThreadLocalRandom.current().nextInt(8, 13);
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        }
        return sb.toString();
    }

    /** Удаляет зомби с меткой бота, которыми плагин больше не управляет. */
    private void removeOrphanBots(Collection<? extends Entity> entities) {
        for (Entity entity : entities) {
            if (entity instanceof Zombie zombie
                    && !activeBots.containsKey(zombie.getUniqueId())
                    && zombie.getPersistentDataContainer().has(botOwnerKey, PersistentDataType.STRING)) {
                zombie.remove();
            }
        }
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        removeOrphanBots(event.getEntities());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotTransform(EntityTransformEvent event) {
        if (activeBots.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    private void clearTemporaryBucketBlocks() {
        for (NullBot data : activeBots.values()) {
            if (data.temporaryWaterBlock != null) {
                Block block = data.temporaryWaterBlock.getBlock();
                if (block.getType() == Material.WATER) block.setType(Material.AIR, false);
                data.temporaryWaterBlock = null;
                data.waterBuckets = Math.min(3, data.waterBuckets + 1);
            }
            if (data.temporaryLavaBlock != null) {
                Block block = data.temporaryLavaBlock.getBlock();
                if (block.getType() == Material.LAVA) block.setType(Material.AIR, false);
                data.temporaryLavaBlock = null;
                data.lavaBuckets = Math.min(3, data.lavaBuckets + 1);
            }
        }
    }

    private boolean isRaidTask(CivilTaskKind kind) {
        return kind == CivilTaskKind.RAID_GRIEF || kind == CivilTaskKind.RAID_TNT
                || kind == CivilTaskKind.RAID_BREAK || kind == CivilTaskKind.RAID_BURN
                || kind == CivilTaskKind.RAID_DIG || kind == CivilTaskKind.RAID_LOOT;
    }

    /** Water clutch, fire protection, temporary lava bucket use and cleanup. */
    private void tickBucketMechanics(Zombie bot, NullBot data, long now) {
        if (data.temporaryWaterBlock != null && (bot.isOnGround() && now >= data.temporaryWaterCleanupAtMs
                || now >= data.temporaryWaterCleanupAtMs + 3_000L)) {
            Block placed = data.temporaryWaterBlock.getBlock();
            if (placed.getType() == Material.WATER) placed.setType(Material.AIR, false);
            data.temporaryWaterBlock = null;
            data.temporaryWaterCleanupAtMs = 0L;
            data.waterBuckets = Math.min(3, data.waterBuckets + 1);
        }
        if (data.temporaryLavaBlock != null && now >= data.temporaryLavaCleanupAtMs) {
            Block placed = data.temporaryLavaBlock.getBlock();
            if (placed.getType() == Material.LAVA) placed.setType(Material.AIR, false);
            data.temporaryLavaBlock = null;
            data.temporaryLavaCleanupAtMs = 0L;
            data.temporaryLavaTargetId = null;
            data.lavaBuckets = Math.min(3, data.lavaBuckets + 1);
        }

        // Если горит, бот сначала спасает себя водой, затем запрашивает её у союзника.
        if (bot.getFireTicks() > 0 && data.waterBuckets <= 0) requestWaterFromAlly(bot, data, now);
        if (bot.getFireTicks() > 0 && data.waterBuckets > 0 && data.temporaryWaterBlock == null) {
            placeTemporaryWater(bot, data, now, false);
        }

        // При падении с высоты более 7 блоков используем воду.
        // При меньшем падении бросаем жемчуг вниз под себя, чтобы сократить урон.
        if (!bot.isOnGround() && bot.getVelocity().getY() < -0.35
                && data.temporaryWaterBlock == null
                && now - data.lastWaterClutchMs >= 1_200L) {
            if (bot.getFallDistance() >= 7.0f && data.waterBuckets > 0) {
                placeTemporaryWater(bot, data, now, true);
            } else if (bot.getFallDistance() >= 2.5f && bot.getFallDistance() < 7.0f
                    && data.enderPearls > 0 && now - data.lastFallPearlMs >= 2_500L) {
                throwFallPearl(bot, data, now);
            }
        }
    }

    private void throwFallPearl(Zombie bot, NullBot data, long now) {
        if (data.enderPearls <= 0) return;
        data.enderPearls--;
        data.lastFallPearlMs = now;
        data.lastWaterClutchMs = now;
        holdMaterialForAction(bot, data, Material.ENDER_PEARL, 500L, now);
        Location eye = bot.getEyeLocation();
        EnderPearl pearl = bot.getWorld().spawn(eye, EnderPearl.class);
        pearl.setShooter(bot);
        pearl.setVelocity(new Vector(0.0, -1.35, 0.0));
        bot.getWorld().playSound(eye, Sound.ENTITY_ENDER_PEARL_THROW, 0.8f, 1.15f);
        data.recordAction("Использовал жемчуг Эндера вниз при падении");
    }

    private void placeTemporaryWater(Zombie bot, NullBot data, long now, boolean clutch) {
        Block feet = bot.getLocation().getBlock();
        Block support = feet.getRelative(0, -1, 0);
        if (!feet.isEmpty() || !support.getType().isSolid() || support.isLiquid()) return;
        holdItemForAction(bot, data, new ItemStack(Material.WATER_BUCKET, 1), 900L, now);
        feet.setType(Material.WATER, false);
        data.waterBuckets--;
        data.temporaryWaterBlock = feet.getLocation();
        data.temporaryWaterCleanupAtMs = now + (clutch ? 1_000L : 1_200L);
        if (clutch) data.lastWaterClutchMs = now;
        bot.setFireTicks(0);
        bot.getWorld().playSound(bot.getLocation(), Sound.ITEM_BUCKET_EMPTY, 0.7f, 1.25f);
        data.recordAction(clutch ? "Выполнил water-drop и вернул воду в ведро" : "Потушил себя водой");
    }

    private void requestWaterFromAlly(Zombie requesterEntity, NullBot requester, long now) {
        if (now - requester.lastWaterRequestMs < 5_000L) return;
        requester.lastWaterRequestMs = now;
        for (NullBot ally : getBotsByOwner(requester.ownerId)) {
            if (ally == requester || ally.waterBuckets <= 1) continue;
            Entity raw = Bukkit.getEntity(ally.botId);
            if (!(raw instanceof Zombie supplier) || !supplier.isValid() || supplier.isDead()) continue;
            if (!supplier.getWorld().equals(requesterEntity.getWorld())
                    || supplier.getLocation().distanceSquared(requesterEntity.getLocation()) > 12.0 * 12.0) continue;
            ally.waterBuckets--;
            requester.waterBuckets++;
            ally.recordAction("Передал союзнику ведро воды по цифровому запросу");
            requester.recordAction("Получил воду от союзника по цифровому запросу");
            sendLeaderFeed(requester, "[WATER-HELP] " + requester.personaName + " запросил воду; " + ally.personaName + " передал ведро.", now);
            return;
        }
        sendLeaderFeed(requester, "[WATER-HELP] " + requester.personaName + " запросил воду, но рядом нет свободного ведра.", now);
    }

    private boolean tryRaidLavaBucket(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (target == null || data.lavaBuckets <= 0 || now - data.lastLavaUseMs < 4_500L
                || !target.getWorld().equals(bot.getWorld()) || target.isDead()) return false;
        if (bot.getLocation().distanceSquared(target.getLocation()) > 5.0 * 5.0) return false;
        Block feet = target.getLocation().getBlock();
        Block support = feet.getRelative(0, -1, 0);
        if (!feet.isEmpty() || !support.getType().isSolid() || support.isLiquid()) return false;

        feet.setType(Material.LAVA, false);
        data.lavaBuckets--;
        data.lastLavaUseMs = now;
        data.temporaryLavaBlock = feet.getLocation();
        data.temporaryLavaCleanupAtMs = now + 900L;
        data.temporaryLavaTargetId = target.getUniqueId();
        target.setFireTicks(Math.max(target.getFireTicks(), 80));
        holdItemForAction(bot, data, new ItemStack(Material.LAVA_BUCKET, 1), 1_000L, now);
        bot.swingMainHand();
        data.recordAction("Рейд: применил лавовое ведро");
        return true;
    }

    private void tickBots() {
        if (activeBots.isEmpty()) return;
        long now = System.currentTimeMillis();
        hardcoreMode.tick(now);
        commanderSystem.tickCommander(now);

        for (UUID botId : new ArrayList<>(activeBots.keySet())) {
            NullBot data = activeBots.get(botId);
            if (data == null) {
                activeBots.remove(botId);
                continue;
            }
            Entity raw = Bukkit.getEntity(botId);
            if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) {
                cleanupExpiredCobweb(data, Long.MAX_VALUE);
                if (botId.equals(commanderSystem.getCommanderBotId())) {
                    commanderSystem.clearCommanderReference();
                }
                activeBots.remove(botId);
                if (raw != null && !raw.isDead()) raw.remove();
                continue;
            }

            try {
                if (!bot.isOnGround()) {
                    bot.getPathfinder().stopPathfinding();
                }
                if (bot.isInWater() && !bot.isGliding()) {
                    Vector swim = bot.getVelocity();
                    bot.setVelocity(swim.setY(Math.max(swim.getY(), 0.12)));
                }
                cleanupExpiredCobweb(data, now);
                tickHeldActionItemExpiry(bot, data, now);
                tickBucketMechanics(bot, data, now);
                bot.setSilent(true);
                bot.setInvulnerable(false);
                bot.setCollidable(false);
                if (!bot.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                    bot.addPotionEffect(new PotionEffect(
                            PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false, false
                    ));
                }

                if (hardcoreMode.isActive()) {
                    hardcoreMode.ensureBotBuffs(bot, data);
                } else {
                    hardcoreMode.restoreNormalHealthIfNeeded(bot, data);
                }

                Player owner = Bukkit.getPlayer(data.ownerId);
                if (tickTacticalFormation(bot, data, now)) continue;
                if (nullCitySystem.tickBot(bot, data, now)) continue;
                if (villageLifeSystem.tickBot(bot, data, now)) continue;
                nullBotBrain.tickBot(bot, owner, data, now);
            } catch (Throwable t) {
                getLogger().warning("Ошибка в tickBots для бота " + botId + ": " + t.getMessage());
            }
        }

        if (rulesSystem.getBoolean("bots_share_information", true) && now - lastSocialBanterMs >= socialBanterIntervalMs) {
            lastSocialBanterMs = now;
            digitalCommunication.triggerAmbientCivilizationExchange(now);
        }

        long volleyCooldown = hardcoreMode.isActive() ? VOLLEY_HARDCORE_COOLDOWN_MS : VOLLEY_NORMAL_COOLDOWN_MS;
        if (now - lastCrowdVolleyMs >= volleyCooldown) {
            nullBotBrain.tryInitiateCrowdBowVolley(now);
        }
    }

    private void stepDirectedCivilTask(Zombie bot, Player owner, NullBot data, long now) {
        CivilTask task = data.activeCivilTask;
        if (task == null) {
            followOwnerInNeatRows(bot, owner, data, now);
            return;
        }
        if (task.kind == CivilTaskKind.RECON_AREA) {
            reconSystem.stepRecon(bot, owner, data, task, now);
            return;
        }
        if (task.leaderDirected && data.cityBuildNotBeforeMs > now) {
            stopHorizontalVelocity(bot);
            return;
        }
        if (task.deliverToLeader && task.isComplete()) {
            boolean delivered = resourceTransfer.deliverTaskItemsToLeader(bot, data, owner, task.focusMaterial, now);
            if (delivered) {
                awardBalance(owner.getUniqueId(), Math.max(0L, getConfig().getLong("economy.rewards.task-complete", 5L)),
                        "Ресурсы доставлены лидеру ботом " + data.personaName);
                releaseHeldActionItem(bot, data);
                data.activeCivilTask = null;
                data.recordAction("Доставил ресурсы лидеру");
                followOwnerInNeatRows(bot, owner, data, now);
                return;
            }
        }
        boolean acted = switch (task.kind) {
            case BUILD_BRIDGE, BUILD_PASSAGE, BUILD_SHELTER, REPAIR_STRUCTURE -> builderAI.stepBuild(bot, owner, data, task, now);
            case RAID_GRIEF, RAID_TNT, RAID_BREAK, RAID_BURN, RAID_DIG, RAID_LOOT -> raiderAI.stepRaid(bot, owner, data, task, now);
            case GATHER_IRON, GATHER_WOOD, GATHER_COAL, GATHER_FOOD, GATHER_CROPS, GATHER_MOBS -> gathererAI.stepGather(bot, owner, data, task, now);
            case GUARD_LEADER, RECON_AREA -> {
                followOwnerInNeatRows(bot, owner, data, now);
                yield true;
            }
        };
        if (task.isComplete()) {
            long reward = Math.max(0L, getConfig().getLong("economy.rewards.task-complete", 5L));
            if (reward > 0L) {
                awardBalance(owner.getUniqueId(), reward, "Задание NULL выполнено ботом " + data.personaName);
            }
        }
        if (!acted) {
            releaseHeldActionItem(bot, data);
            data.activeCivilTask = null;
            if (!data.cityBuildQueue.isEmpty()) {
                data.activeCivilTask = data.cityBuildQueue.pollFirst();
                data.cityBuildNotBeforeMs = now + 1_500L;
                data.recordAction("Получил следующий этап цифрового макета базы");
                return;
            }
            data.cityBuildNotBeforeMs = 0L;
            if (data.stayInBase) {
                data.freeMode = true;
                data.state = BotBehaviorState.FREE;
                data.recordAction("Завершил строительные этапы; перешёл на ежедневный маршрут базы");
                stepDailyBaseRoutine(bot, data, now);
            } else {
                followOwnerInNeatRows(bot, owner, data, now);
            }
        }
    }

    private void stepCivilizationAutonomous(Zombie bot, Player owner, NullBot data, long now) {
        if (data.stayInBase && data.baseAnchor != null && !data.dailyRoute.isEmpty()
                && stepDailyBaseRoutine(bot, data, now)) {
            return;
        }
        if (!rulesSystem.getBoolean("bots_autonomous", true)) {
            if (data.stayInBase) wanderNaturallyNearAnchor(bot, owner, data, now);
            else followOwnerInNeatRows(bot, owner, data, now);
            return;
        }
        itemPickup.stepPickup(bot, data, now);
        nullBotBrain.autonomousTrading.stepAutonomousTrade(bot, data, now);

        boolean acted = switch (data.getEffectiveProfession()) {
            case BUILDERS -> builderAI.stepAutonomous(bot, owner, data, now);
            case RAIDERS -> raiderAI.stepAutonomous(bot, owner, data, now);
            case GATHERERS -> gathererAI.stepAutonomous(bot, owner, data, now);
            case FIGHTERS -> fighterAI.stepPatrol(bot, owner, data, now);
        };

        if (!acted) {
            wanderNaturallyNearAnchor(bot, owner, data, now);
        }
    }

    private boolean stepDailyBaseRoutine(Zombie bot, NullBot data, long now) {
        if (data.dailyRoute.isEmpty()) return false;
        if (!data.pendingWorkstations.isEmpty()) {
            Map.Entry<Location, Material> pending = data.pendingWorkstations.entrySet().iterator().next();
            Location station = pending.getKey();
            Material stationMaterial = pending.getValue();
            if (data.getItemCount(stationMaterial) > 0 && station.getWorld() != null
                    && station.getWorld().equals(bot.getWorld())) {
                if (bot.getLocation().distanceSquared(station) > 2.5 * 2.5) {
                    moveBotToward(bot, station, 0.23);
                    return true;
                }
                Block stationBlock = station.getBlock();
                if (!stationBlock.getType().isAir() && !stationBlock.isLiquid()
                        && botMayChange(bot, stationBlock, Material.AIR)) {
                    botHarvest(bot, data, stationBlock, stationBlock.getType());
                    data.recordAction("Расчистил место для рабочего блока " + stationMaterial.name());
                    return true;
                }
                if ((stationBlock.getType().isAir() || stationBlock.isLiquid())
                        && botMayChange(bot, stationBlock, stationMaterial)
                        && data.removeItem(stationMaterial, 1)) {
                    stationBlock.setType(stationMaterial, false);
                    data.recordAction("Установил рабочий блок " + stationMaterial.name());
                }
                data.pendingWorkstations.remove(station);
                return true;
            }
        }
        if (now < data.nextDailyRouteAtMs) return true;
        if (data.dailyRouteIndex >= data.dailyRoute.size()) data.dailyRouteIndex = 0;
        Location stop = data.dailyRoute.get(data.dailyRouteIndex);
        if (stop.getWorld() == null || !stop.getWorld().equals(bot.getWorld())) return true;
        if (bot.getLocation().distanceSquared(stop) > 3.0 * 3.0) {
            bot.setAI(true);
            moveBotToward(bot, stop, 0.23);
            return true;
        }
        stopHorizontalVelocity(bot);
        if (now - data.lastWorkStepMs > 8_000L) {
            data.lastWorkStepMs = now;
            String[] jobs = {"Проверил шахту и запасы руды", "Проверил магазин и склад", "Работал у кузницы", "Проверил место ремонта снаряжения"};
            data.recordAction(jobs[Math.floorMod(data.dailyRouteIndex, jobs.length)]);
            data.dailyRouteIndex = (data.dailyRouteIndex + 1) % data.dailyRoute.size();
            data.nextDailyRouteAtMs = now + 1_000L;
        }
        return true;
    }

    private void wanderNaturallyNearAnchor(Zombie bot, Player owner, NullBot data, long now) {
        World world = bot.getWorld();
        if (!data.stayInBase && owner != null && owner.isOnline() && owner.getWorld().equals(world)) {
            if (bot.getLocation().distanceSquared(owner.getLocation()) > 28.0 * 28.0) {
                bot.setAI(true);
                moveBotToward(bot, owner.getLocation(), 0.28);
                return;
            }
        }
        if (data.wanderTarget == null || !data.wanderTarget.getWorld().equals(world)
                || bot.getLocation().distanceSquared(data.wanderTarget) < 2.25
                || now > data.wanderDeadlineMs) {
            double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
            double radius = 3.0 + ThreadLocalRandom.current().nextDouble() * 7.0;
            Location base = (owner != null && owner.isOnline() && owner.getWorld().equals(world))
                    ? owner.getLocation() : bot.getLocation();
            double tx = base.getX() + Math.cos(angle) * radius;
            double tz = base.getZ() + Math.sin(angle) * radius;
            double ty = resolveGroundY(world, tx, tz, base.getY());
            data.wanderTarget = new Location(world, tx, ty, tz);
            data.wanderDeadlineMs = now + 5_000L;
        }
        bot.setAI(true);
        moveBotToward(bot, data.wanderTarget, 0.22);
    }

    private boolean hasLowDurabilityArmor(Zombie bot) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return false;
        for (ItemStack piece : new ItemStack[]{eq.getHelmet(), eq.getChestplate(), eq.getLeggings(), eq.getBoots()}) {
            if (piece == null || piece.getType().isAir() || piece.getType() == Material.ELYTRA) continue;
            int maxDur = piece.getType().getMaxDurability();
            if (maxDur <= 0) continue;
            ItemMeta meta = piece.getItemMeta();
            if (meta instanceof Damageable damageable) {
                int remaining = Math.max(0, maxDur - damageable.getDamage());
                if ((double) remaining / (double) maxDur <= ARMOR_LOW_DURABILITY_RATIO) return true;
            }
        }
        return false;
    }

    private void throwXpBottleUnderBot(Zombie bot, NullBot data, long now) {
        if (data.xpBottles <= 0) return;
        data.xpBottles--;
        data.lastXpBottleMs = now;
        holdMaterialForAction(bot, data, Material.EXPERIENCE_BOTTLE, 900L, now);
        Location loc = bot.getLocation().add(0, 1.3, 0);
        World world = loc.getWorld();
        if (world == null) return;
        ThrownExpBottle bottle = world.spawn(loc, ThrownExpBottle.class);
        bottle.setShooter(bot);
        bottle.setVelocity(new Vector(0, -0.25, 0));
        world.playSound(loc, Sound.ENTITY_EXPERIENCE_BOTTLE_THROW, 0.8f, 1.0f);
    }

    /**
     * У зомби-ботов нет полноценного интерфейса питья зелий, поэтому эффект
     * применяется как завершённое использование зелья, а запас уменьшается.
     */
    private void useCombatPotions(Zombie bot, NullBot data, long now) {
        if (data.lastPotionUseMs > 0L && now - data.lastPotionUseMs < 1_500L) return;

        boolean used = false;
        if (data.strengthPotions > 0 && !bot.hasPotionEffect(PotionEffectType.STRENGTH)) {
            bot.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 3_600, 1, false, true, true));
            data.strengthPotions--;
            used = true;
        }
        if (data.speedPotions > 0 && !bot.hasPotionEffect(PotionEffectType.SPEED)) {
            bot.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 3_600, 1, false, true, true));
            data.speedPotions--;
            used = true;
        }
        if (data.fireResistancePotions > 0 && !bot.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE)) {
            bot.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 3_600, 0, false, true, true));
            data.fireResistancePotions--;
            used = true;
        }
        if (used) {
            data.lastPotionUseMs = now;
            bot.getWorld().playSound(bot.getLocation(), Sound.ENTITY_GENERIC_DRINK, 0.55f, 1.15f);
            bot.getWorld().spawnParticle(Particle.INSTANT_EFFECT, bot.getLocation().add(0, 1.0, 0),
                    8, 0.25, 0.35, 0.25, 0.02);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNullBotXpBottleHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof ThrownExpBottle bottle)) return;
        if (!(bottle.getShooter() instanceof Zombie bot)) return;
        NullBot data = activeBots.get(bot.getUniqueId());
        if (data == null || !bot.isValid() || bot.isDead()) return;

        EntityEquipment equipment = bot.getEquipment();
        if (equipment == null) return;
        ItemStack[] armor = {equipment.getHelmet(), equipment.getChestplate(),
                equipment.getLeggings(), equipment.getBoots()};
        ItemStack mostDamaged = null;
        int highestDamage = 0;
        for (ItemStack piece : armor) {
            if (piece == null || piece.getType().isAir() || piece.getType() == Material.ELYTRA) continue;
            ItemMeta meta = piece.getItemMeta();
            if (!(meta instanceof Damageable damageable)) continue;
            int damage = damageable.getDamage();
            if (damage > highestDamage) {
                highestDamage = damage;
                mostDamaged = piece;
            }
        }
        if (mostDamaged == null) return;
        ItemMeta meta = mostDamaged.getItemMeta();
        if (!(meta instanceof Damageable damageable)) return;
        damageable.setDamage(Math.max(0, damageable.getDamage() - 14));
        mostDamaged.setItemMeta(meta);
        bot.getWorld().playSound(bot.getLocation(), Sound.BLOCK_ANVIL_USE, 0.35f, 1.7f);
        bot.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, bot.getLocation().add(0, 1.0, 0),
                5, 0.25, 0.3, 0.25, 0.01);
    }

    /** Другие плагины (защита территорий и т.п.) могут отменить изменение блока ботом. */
    private boolean botMayChange(Entity bot, Block block, Material newType) {
        return new EntityChangeBlockEvent(bot, block, newType.createBlockData()).callEvent();
    }

    /** Ломает блок без дюпа: ресурс получает либо бот, либо он падает в мир. */
    private boolean botHarvest(Zombie bot, NullBot data, Block block, Material reward) {
        if (!botMayChange(bot, block, Material.AIR)) return false;
        if (block.getState() instanceof Container) {
            block.breakNaturally(resolveBestToolForBlock(block.getType()));
        } else {
            block.getWorld().playEffect(block.getLocation(), Effect.STEP_SOUND, block.getType());
            block.setType(Material.AIR);
            data.addBackpackItem(reward, 1);
        }
        return true;
    }

    private void processDiggingToBase(Zombie bot, NullBot data, long now) {
        if (now - data.lastDigMs < DIG_COOLDOWN_MS) return;
        data.lastDigMs = now;
        World world = bot.getWorld();
        Block below = bot.getLocation().clone().add(0, -1, 0).getBlock();
        holdBestToolForMaterial(bot, data, below.getType(), 900L, now);
        if (below.getType() == Material.BEDROCK || below.getY() <= world.getMinHeight()) {
            data.diggingToBase = false;
            data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
            releaseHeldActionItem(bot, data);
            return;
        }
        if (!below.isPassable() && below.getType() != Material.BEDROCK) {
            if (below.getState() instanceof Container || !botMayChange(bot, below, Material.AIR)) {
                data.diggingToBase = false;
                releaseHeldActionItem(bot, data);
                return;
            }
            bot.swingMainHand();
            below.breakNaturally(resolveBestToolForBlock(below.getType()));
            bot.teleport(bot.getLocation().add(0, -0.5, 0));
        }
    }

    private void processAppleEating(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (!rulesSystem.getBoolean("combat_eat_golden_apples", true) || data.goldenApples <= 0) {
            cancelAppleEating(bot, data);
            return;
        }
        double maxHp = resolveMaxHealth(bot);
        double safeHealTarget = maxHp * (hardcoreMode.isActive() ? 0.85 : 0.75);

        if (!data.eatingApple) {
            data.eatingApple = true;
            data.appleEatStartMs = now;
            data.lastAppleEffectMs = 0L;
            data.previousMainHand = cloneOrNull(bot.getEquipment() != null ? bot.getEquipment().getItemInMainHand() : null);
        }
        if (bot.getEquipment() != null) {
            bot.getEquipment().setItemInMainHand(new ItemStack(Material.GOLDEN_APPLE, 1));
        }
        if (target != null && target.getWorld().equals(bot.getWorld())) {
            double distSq = bot.getLocation().distanceSquared(target.getLocation());
            Vector away = bot.getLocation().toVector().subtract(target.getLocation().toVector());
            away.setY(0);
            if (away.lengthSquared() > 0.001 && distSq < 36.0) {
                bot.setAI(true);
                Vector step = away.normalize().multiply(0.26);
                bot.setVelocity(new Vector(step.getX(), Math.max(bot.getVelocity().getY(), 0.0), step.getZ()));
            }
            Vector toTarget = target.getEyeLocation().toVector().subtract(bot.getLocation().add(0, 1.6, 0).toVector());
            if (toTarget.lengthSquared() > 0.001) {
                Location lookAt = bot.getLocation().clone().setDirection(toTarget);
                bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
            }
        }
        if (now - data.lastAppleEffectMs >= APPLE_TICK_EFFECT_MS) {
            data.lastAppleEffectMs = now;
            bot.swingMainHand();
            Location mouthLoc = bot.getLocation().add(0, 1.35, 0);
            bot.getWorld().playSound(mouthLoc, Sound.ENTITY_GENERIC_EAT, 0.9f, 1.0f);
            bot.getWorld().spawnParticle(Particle.ITEM, mouthLoc, 6, 0.18, 0.18, 0.18, 0.02, new ItemStack(Material.GOLDEN_APPLE));
        }
        if (now - data.appleEatStartMs >= APPLE_EAT_DURATION_MS) {
            data.goldenApples--;
            data.eatingApple = false;
            data.lastAppleAteMs = now;
            bot.setHealth(Math.min(maxHp, Math.min(safeHealTarget, bot.getHealth() + 4.0)));
            bot.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1, false, false, false));
            bot.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 1200, 0, false, false, false));
            bot.getWorld().playSound(bot.getLocation().add(0, 1.3, 0), Sound.ENTITY_PLAYER_BURP, 0.7f, 1.0f);
            restoreSwordToHand(bot, data);
        }
    }

    private void cancelAppleEating(Zombie bot, NullBot data) {
        if (data.eatingApple) {
            data.eatingApple = false;
            restoreSwordToHand(bot, data);
        }
    }

    private void restoreSwordToHand(Zombie bot, NullBot data) {
        if (bot.getEquipment() == null) return;
        if (data.previousMainHand != null && !data.previousMainHand.getType().isAir()) {
            bot.getEquipment().setItemInMainHand(data.previousMainHand.clone());
        } else {
            bot.getEquipment().setItemInMainHand(cloneOrNull(data.getPrimaryWeapon()));
        }
        data.previousMainHand = null;
        data.holdingTemporaryItem = false;
        data.savedBeforeActionItem = null;
    }

    private LivingEntity resolveValidTarget(LivingEntity bot, NullBot data) {
        if (data.currentTargetId == null) return null;
        Entity targetEntity = Bukkit.getEntity(data.currentTargetId);
        if (!(targetEntity instanceof LivingEntity living) || !canBotAttackEntity(living, data.ownerId)) return null;
        if (!living.getWorld().equals(bot.getWorld())) return null;
        if (living.getLocation().distanceSquared(bot.getLocation()) > AGGRO_RANGE_SQ) return null;
        return living;
    }

    private void placeEndStoneUnderBotToStepUp(Zombie bot, NullBot data, long now) {
        if (data.endStones <= 0) return;
        Block currentBlock = bot.getLocation().getBlock();
        if (currentBlock.getType().isAir() && botMayChange(bot, currentBlock, Material.END_STONE)) {
            data.endStones--;
            data.lastEndStoneMs = now;
            holdMaterialForAction(bot, data, Material.END_STONE, 800L, now);
            currentBlock.setType(Material.END_STONE, false);
            bot.swingMainHand();
            bot.teleport(bot.getLocation().add(0, 1.05, 0));
            bot.getWorld().playSound(currentBlock.getLocation(), Sound.BLOCK_STONE_PLACE, 0.9f, 1.0f);
        }
    }

    private Location predictNextEnemySpot(Zombie bot, LivingEntity target, double lookaheadSec) {
        World world = bot.getWorld();
        Location cur = target.getLocation();
        if (!rulesSystem.getBoolean("target_prediction", true)) {
            return cur.getBlock().getLocation();
        }
        Vector vel = target.getVelocity().clone().setY(0);

        if (vel.lengthSquared() < 0.0025) {
            Vector dir = cur.toVector().subtract(bot.getLocation().toVector()).setY(0);
            if (dir.lengthSquared() > 0.001) {
                vel = dir.normalize().multiply(0.16);
            }
        }

        double stepScale = lookaheadSec * 20.0;
        double predX = cur.getX() + vel.getX() * stepScale;
        double predZ = cur.getZ() + vel.getZ() * stepScale;
        double predY = resolveGroundY(world, predX, predZ, cur.getY());
        return new Location(world, predX, predY, predZ).getBlock().getLocation();
    }

    private boolean isValidCobwebSpot(World world, Location blockLoc) {
        if (world == null || blockLoc == null) return false;
        if (!world.equals(blockLoc.getWorld())) return false;
        int y = blockLoc.getBlockY();
        if (y <= world.getMinHeight() + 1 || y >= world.getMaxHeight() - 2) return false;

        Block targetBlock = world.getBlockAt(blockLoc);
        Material type = targetBlock.getType();
        if (type == Material.COBWEB || type == Material.BEDROCK || targetBlock.isLiquid()) {
            return false;
        }
        return targetBlock.isPassable()
                || type == Material.SHORT_GRASS
                || type == Material.TALL_GRASS
                || type == Material.FERN;
    }

    private void cleanupExpiredCobweb(NullBot data, long now) {
        if (data.placedCobwebLoc != null && now >= data.cobwebExpireMs) {
            World world = data.placedCobwebLoc.getWorld();
            if (world != null) {
                Block block = world.getBlockAt(data.placedCobwebLoc);
                if (block.getType() == Material.COBWEB) block.setType(Material.AIR);
            }
            data.placedCobwebLoc = null;
        }
    }

    private double calculateWeaponDamage(ItemStack weapon, double fallbackDamage) {
        double dmg = fallbackDamage;
        if (weapon != null && !weapon.getType().isAir()) {
            String typeName = weapon.getType().name();
            if (weapon.getType() == Material.MACE) dmg = 10.0;
            else if (typeName.contains("NETHERITE")) dmg = 10.0;
            else if (typeName.contains("DIAMOND")) dmg = 9.0;
            else if (typeName.contains("IRON")) dmg = 8.0;
            else if (weapon.getType() == Material.TRIDENT) dmg = 9.0;
            int sharpness = weapon.getEnchantmentLevel(Enchantment.SHARPNESS);
            if (sharpness > 0) dmg += 0.5 * sharpness + 0.5;
            int impaling = weapon.getEnchantmentLevel(Enchantment.IMPALING);
            if (impaling > 0) dmg += 0.5 * impaling;
        }
        return Math.max(1.0, dmg);
    }

    private void lookDirectlyAtOwner(Zombie bot, Player owner) {
        Vector toOwner = owner.getEyeLocation().toVector().subtract(bot.getLocation().add(0.0, 1.3, 0.0).toVector());
        if (toOwner.lengthSquared() > 0.001) {
            Location lookAt = bot.getLocation().clone().setDirection(toOwner);
            bot.setRotation(lookAt.getYaw(), 0.0f);
        } else {
            bot.setRotation(owner.getLocation().getYaw(), 0.0f);
        }
    }

    private boolean isLeaderWatchingSquad(Player owner, Zombie bot, NullBot data) {
        if (data != null && (data.state == BotBehaviorState.COMBAT || data.currentTargetId != null)
                && !rulesSystem.getBoolean("leader_looking_on_pvp", true)) {
            return false;
        }
        if (owner == null || !owner.isOnline() || bot == null || !bot.isValid()) return false;
        if (!owner.getWorld().equals(bot.getWorld())) return false;

        Location eye = owner.getEyeLocation();
        Vector toBot = bot.getLocation().add(0.0, 1.0, 0.0).toVector().subtract(eye.toVector());
        double distSq = toBot.lengthSquared();
        if (distSq < 0.04 || distSq > 40.0 * 40.0) return false;

        Vector lookDir = eye.getDirection().setY(0);
        Vector horizToBot = toBot.clone().setY(0);
        if (lookDir.lengthSquared() < 0.0001 || horizToBot.lengthSquared() < 0.0001) return false;

        double dot = lookDir.normalize().dot(horizToBot.normalize());
        return dot >= 0.45;
    }

    private void holdPositionAndWatchOwner(Zombie bot, Player owner, NullBot data) {
        haltBot(bot);
        lookDirectlyAtOwner(bot, owner);
        data.state = BotBehaviorState.WATCH_STOP;
    }

    private void followOwnerInNeatRows(Zombie bot, Player owner, NullBot data, long now) {
        if (data.state == BotBehaviorState.COMBAT || data.currentTargetId != null) {
            return;
        }
        if (rulesSystem.getBoolean("bots_hold_position", false)) {
            haltBot(bot);
            return;
        }

        Location leaderLoc = owner.getLocation();
        if (!bot.getWorld().equals(leaderLoc.getWorld())) {
            if (rulesSystem.getBoolean("leader_teleport_recovery", false)) {
                bot.teleport(leaderLoc);
                lookDirectlyAtOwner(bot, owner);
                data.state = BotBehaviorState.FOLLOW;
            }
            return;
        }

        if (isLeaderWatchingSquad(owner, bot, data)) {
            holdPositionAndWatchOwner(bot, owner, data);
            return;
        }

        if (data.flightMode == FlightMode.FORMATION && data.wearingElytra && data.fireworks > 0
                && bot.getLocation().distanceSquared(leaderLoc) > 14.0 * 14.0) {
            tryLaunchFireworkBoost(bot, data, leaderLoc.toVector().subtract(bot.getLocation().toVector()), FlightMode.FORMATION, now);
        } else if (data.wearingElytra && data.storedChestplate != null && bot.getEquipment() != null) {
            bot.setGliding(false);
            bot.getEquipment().setChestplate(data.storedChestplate.clone());
            data.wearingElytra = false;
            data.flightMode = null;
        }

        data.state = BotBehaviorState.FOLLOW;
        List<NullBot> squad = getActiveFormationBotsByOwner(data.ownerId, data.secondTeam);
        Map<UUID, Location> slotMap = formationLayoutEngine.computeFormationSlots(leaderLoc, squad, data.desiredFormationRows);
        Location squarePos = slotMap.get(data.botId);
        if (squarePos == null) return;

        if (data.secondTeam) {
            Vector forward = getCardinalForward(leaderLoc.getYaw());
            Vector right = new Vector(-forward.getZ(), 0, forward.getX());
            squarePos.add(right.multiply(Math.max(4.5, formationColSpacing * 4.0)));
        }

        squarePos = formationMemory.adjustSafeSlot(bot, data, squarePos, now);

        double distSq = bot.getLocation().distanceSquared(squarePos);
        if (distSq > 900.0 && rulesSystem.getBoolean("leader_teleport_recovery", false)) {
            bot.teleport(squarePos);
            lookDirectlyAtOwner(bot, owner);
        } else if (distSq > 0.25) {
            if (rulesSystem.getBoolean("formation_enabled", true)) {
                moveFormationBotIntelligently(bot, data, squarePos, leaderLoc, now);
            } else {
                Vector step = squarePos.toVector().subtract(bot.getLocation().toVector());
                double len = step.length();
                if (len > 0.001) {
                    moveBotToward(bot, squarePos, 0.30);
                }
            }
        } else {
            haltBot(bot);
            lookDirectlyAtOwner(bot, owner);
        }
    }

    private void moveFormationBotIntelligently(Zombie bot, NullBot data, Location targetSlot, Location leaderLoc, long now) {
        double speedMult = Math.max(0.4, Math.min(2.0, rulesSystem.getDouble("formation_follow_speed", 1.0)));
        double distSq = bot.getLocation().distanceSquared(targetSlot);
        moveBotToward(bot, targetSlot, (distSq > 49.0 ? 0.37 : 0.30) * speedMult);
        formationMemory.trackMovement(bot, data, now);
    }

    private boolean tryLaunchFireworkBoost(Zombie bot, NullBot data, Vector direction, FlightMode mode, long now) {
        if (!data.wearingElytra || data.fireworks <= 0) return false;
        if (now - data.lastFireworkMs < FIREWORK_COOLDOWN_MS) return false;

        int reserve = data.getSurvivalOrTaskReserve(Material.FIREWORK_ROCKET);
        if (data.fireworks <= reserve && mode == FlightMode.FORMATION) return false;

        double speedSq = bot.getVelocity().lengthSquared();
        if (mode == FlightMode.NORMAL && speedSq > 0.45 && bot.getLocation().getY() > 80) return false;

        data.fireworks--;
        data.lastFireworkMs = now;
        data.flightMode = mode;
        holdMaterialForAction(bot, data, Material.FIREWORK_ROCKET, 500L, now);

        Vector dir = direction.clone();
        if (dir.lengthSquared() < 0.001) dir = bot.getLocation().getDirection();
        dir.normalize();

        double boostSpeed = switch (mode) {
            case CHASE -> 1.35;
            case FORMATION -> 1.15;
            case NORMAL -> 0.95;
        };
        bot.setGliding(true);
        bot.setVelocity(dir.multiply(boostSpeed));

        World world = bot.getWorld();
        Firework fw = world.spawn(bot.getLocation().add(0, 0.6, 0), Firework.class, entity -> {
            FireworkMeta meta = entity.getFireworkMeta();
            meta.addEffect(createBoostFirework().getItemMeta() instanceof FireworkMeta fm && !fm.getEffects().isEmpty()
                    ? fm.getEffects().get(0)
                    : FireworkEffect.builder().with(FireworkEffect.Type.BURST).withColor(org.bukkit.Color.PURPLE).build());
            meta.setPower(1);
            entity.setFireworkMeta(meta);
            entity.setShotAtAngle(true);
        });
        fw.setVelocity(dir.multiply(0.5));
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (fw.isValid()) fw.detonate();
        }, 4L);
        world.playSound(bot.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.85f, 1.05f);
        data.recordAction("Запуск ракеты [" + mode.name() + "] (осталось: " + data.fireworks + ")");
        return true;
    }

    private List<NullBot> getActiveFormationBotsByOwner(UUID ownerId, boolean secondTeam) {
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped() && !b.freeMode && b.secondTeam == secondTeam
                    && (b.activeCivilTask == null || !b.activeCivilTask.leaderDirected)) {
                list.add(b);
            }
        }
        list.sort(Comparator.comparingInt((NullBot b) -> b.spawnOrder).thenComparing(b -> b.botId));
        return list;
    }

    private void moveBotToward(LivingEntity bot, Location destination, double speed) {
        Location current = bot.getLocation();
        if (destination.getWorld() == null || !destination.getWorld().equals(current.getWorld())) return;
        Vector delta = destination.toVector().subtract(current.toVector());
        if (delta.getX() * delta.getX() + delta.getZ() * delta.getZ() < 0.04 && Math.abs(delta.getY()) < 1.0) {
            haltBot(bot);
            return;
        }

        // На земле идём по пути, построенному Paper: бот обходит стены и ямы
        if (bot instanceof Mob mob && (mob.isOnGround() || mob.isInWater())) {
            NullBot data = activeBots.get(mob.getUniqueId());
            long now = System.currentTimeMillis();
            boolean found;
            if (data != null && now - data.lastPathMs < PATH_REFRESH_MS) {
                found = data.pathFound;
            } else {
                double multiplier = Math.max(0.7, Math.min(1.25, speed / 0.30));
                found = mob.getPathfinder().moveTo(destination, multiplier);
                if (data != null) {
                    data.lastPathMs = now;
                    data.pathFound = found;
                }
            }
            if (found) return;
            // Пути нет: напрямую идём только на пару блоков, чтобы не лезть в лаву или обрыв
            if (delta.lengthSquared() > 9.0) return;
        }

        // Запасной вариант (в воздухе или путь не найден): прямое движение
        Vector dir = delta.setY(0.0);
        if (dir.lengthSquared() < 0.0001) return;
        dir.normalize().multiply(Math.min(speed, 0.42));
        double currentVy = bot.getVelocity().getY();
        if (destination.getY() - current.getY() > 0.45 && bot.isOnGround()) currentVy = 0.42;
        bot.setVelocity(new Vector(dir.getX(), currentVy, dir.getZ()));
    }

    private void haltBot(LivingEntity bot) {
        if (bot instanceof Mob mob) {
            mob.getPathfinder().stopPathfinding();
            NullBot data = activeBots.get(mob.getUniqueId());
            if (data != null) data.lastPathMs = 0L;
        }
        Vector vel = bot.getVelocity();
        bot.setVelocity(new Vector(0.0, vel.getY(), 0.0));
    }

    private void stopHorizontalVelocity(LivingEntity bot) {
        haltBot(bot);
    }

    /** Удар возможен только если цель видно (не через стену). */
    private boolean canSee(LivingEntity bot, LivingEntity target) {
        return bot.hasLineOfSight(target);
    }

    private void assignTargetToActiveLeaderBots(UUID leaderId, LivingEntity target, boolean maceThreat) {
        if (!canBotAttackEntity(target, leaderId)) return;
        long now = System.currentTimeMillis();
        List<NullBot> candidates = getActiveUnstoppedBotsByOwner(leaderId);
        if (candidates.isEmpty()) return;

        for (NullBot botData : candidates) {
            if (botData.tacticalFormation != TacticalFormationMode.NONE) continue;
            boolean isNewTarget = !target.getUniqueId().equals(botData.currentTargetId);
            botData.currentTargetId = target.getUniqueId();
            if (isNewTarget) {
                botData.targetAcquiredAtMs = now;
                long baseDelay = rulesSystem.getLong("reaction_delay", 350L);
                long randDelay = rulesSystem.getLong("reaction_randomness", 150L);
                botData.reactionDelayMs = Math.max(50L, baseDelay + (randDelay > 0 ? ThreadLocalRandom.current().nextLong(0, randDelay + 1L) : 0L));
            }
            botData.diggingToBase = false;
            botData.retreatActive = false;
            botData.state = BotBehaviorState.COMBAT;
            if (maceThreat) botData.lastMaceThreatMs = now;
            botData.recordAction("Цель назначена: " + target.getName());
        }
    }

    private List<NullBot> getBotsByOwner(UUID ownerId) {
        List<NullBot> result = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId)) result.add(b);
        }
        result.sort(Comparator.comparingInt((NullBot b) -> b.spawnOrder).thenComparing(b -> b.botId));
        return result;
    }

    private int removeBots(List<NullBot> list) {
        int removed = 0;
        for (NullBot data : list) {
            if (data.botId.equals(commanderSystem.getCommanderBotId())) {
                commanderSystem.clearCommanderReference();
            }
            cleanupExpiredCobweb(data, Long.MAX_VALUE);
            activeBots.remove(data.botId);
            Entity e = Bukkit.getEntity(data.botId);
            if (e != null && e.isValid()) {
                if (e instanceof Zombie zombie) {
                    zombie.setGliding(false);
                    clearBotEquipmentSilently(zombie);
                    broadcastBotRemovedWithoutDeath(zombie);
                }
                if (list.size() <= 128) {
                    e.getWorld().spawnParticle(Particle.POOF, e.getLocation().add(0, 1.0, 0), 8, 0.2, 0.25, 0.2, 0.03);
                }
                e.remove();
                removed++;
            }
        }
        return removed;
    }

    private int killBots(List<NullBot> list) {
        int killed = 0;
        for (NullBot data : list) {
            if (data.botId.equals(commanderSystem.getCommanderBotId())) {
                commanderSystem.clearCommanderReference();
            }
            cleanupExpiredCobweb(data, Long.MAX_VALUE);
            data.totems = 0;
            activeBots.remove(data.botId);
            Entity e = Bukkit.getEntity(data.botId);
            if (e instanceof LivingEntity living && living.isValid() && !living.isDead()) {
                if (living instanceof Zombie zombie) {
                    zombie.setGliding(false);
                    dropBotCombatLoot(zombie, data);
                    broadcastBotGenuineDeath(zombie, data, zombie.getLastDamageCause());
                }
                if (list.size() <= 128) {
                    living.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, living.getLocation().add(0, 1.0, 0), 14, 0.25, 0.4, 0.25, 0.04);
                }
                living.setInvulnerable(false);
                living.setHealth(0.0);
                killed++;
            }
        }
        if (killed > 0) {
            list.stream().map(d -> Bukkit.getEntity(d.botId)).filter(e -> e != null).findFirst()
                    .ifPresent(e -> e.getWorld().playSound(e.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.5f, 1.2f));
        }
        return killed;
    }

    private static ItemStack cloneOrNull(ItemStack item) {
        return (item == null || item.getType().isAir()) ? null : item.clone();
    }

    private static ItemStack cloneShieldOrNull(ItemStack item) {
        if (item == null || item.getType() != Material.SHIELD) return null;
        ItemStack copy = item.clone();
        copy.setAmount(1);
        return copy;
    }

    private static ItemStack[] copyArmorArray(ItemStack[] src) {
        ItemStack[] copy = new ItemStack[4];
        for (int i = 0; i < 4; i++) copy[i] = cloneOrNull(src[i]);
        return copy;
    }

    private static Material resolveSpearFallbackMaterial() {
        Material m = Material.matchMaterial("SPEAR");
        if (m != null) return m;
        m = Material.matchMaterial("IRON_SPEAR");
        if (m != null) return m;
        return Material.TRIDENT;
    }

    private enum NullRole {
        SOLDIER("Обычный солдат", "SOLDIER", "soldier"),
        MACERS("Null Macer", "MACER", "macers"),
        ME("Null ME (Mace Elytra)", "ME", "me"),
        SE("Null SE (Spear Elytra)", "SE", "se");

        final String displayName;
        final String shortTag;
        final String configKey;

        NullRole(String displayName, String shortTag, String configKey) {
            this.displayName = displayName;
            this.shortTag = shortTag;
            this.configKey = configKey;
        }

        boolean supportsTotems() {
            return this == MACERS || this == ME || this == SE;
        }

        String allowedSlotsHint() {
            return switch (this) {
                case MACERS -> "armor|mace|sword";
                case SE -> "armor|sword|spear|elytra";
                case ME -> "mace|sword|armor|elytra";
                case SOLDIER -> "armor|sword|axe|kirka|shield";
            };
        }

        static NullRole fromToken(String token) {
            if (token == null) return null;
            return switch (token.toLowerCase(Locale.ROOT)) {
                case "soldier", "soldiers", "default" -> SOLDIER;
                case "macer", "macers" -> MACERS;
                case "se", "spearelytra" -> SE;
                case "me", "maceelytra" -> ME;
                default -> null;
            };
        }
    }

    private static final class RoleKitPreset {
        ItemStack[] armor = new ItemStack[4];
        ItemStack mace;
        ItemStack sword;
        ItemStack spear;
        ItemStack elytra;

        void ensureDefaults(NullRole role) {
            if (armor[0] == null) armor[0] = enchanted(Material.NETHERITE_HELMET, Enchantment.PROTECTION, 4);
            if (armor[1] == null) armor[1] = enchanted(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 4);
            if (armor[2] == null) armor[2] = enchanted(Material.NETHERITE_LEGGINGS, Enchantment.PROTECTION, 4);
            if (armor[3] == null) armor[3] = enchanted(Material.NETHERITE_BOOTS, Enchantment.PROTECTION, 4);
            if (sword == null) sword = enchanted(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 5);

            if ((role == NullRole.MACERS || role == NullRole.ME) && mace == null) {
                ItemStack m = new ItemStack(Material.MACE, 1);
                ItemMeta meta = m.getItemMeta();
                if (meta != null) {
                    meta.addEnchant(Enchantment.DENSITY, 5, true);
                    meta.addEnchant(Enchantment.WIND_BURST, 2, true);
                    m.setItemMeta(meta);
                }
                mace = m;
            }
            if (role == NullRole.SE && spear == null) {
                Material spearMat = resolveSpearFallbackMaterial();
                ItemStack s = new ItemStack(spearMat, 1);
                ItemMeta meta = s.getItemMeta();
                if (meta != null) {
                    if (spearMat == Material.TRIDENT) {
                        meta.addEnchant(Enchantment.IMPALING, 5, true);
                    } else {
                        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
                    }
                    s.setItemMeta(meta);
                }
                spear = s;
            }
            if ((role == NullRole.SE || role == NullRole.ME) && elytra == null) {
                elytra = enchanted(Material.ELYTRA, Enchantment.UNBREAKING, 3);
            }
        }

        RoleKitPreset copy() {
            RoleKitPreset c = new RoleKitPreset();
            c.armor = copyArmorArray(this.armor);
            c.mace = cloneOrNull(this.mace);
            c.sword = cloneOrNull(this.sword);
            c.spear = cloneOrNull(this.spear);
            c.elytra = cloneOrNull(this.elytra);
            return c;
        }

        private static ItemStack enchanted(Material mat, Enchantment ench, int lvl) {
            ItemStack item = new ItemStack(mat, 1);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.addEnchant(ench, lvl, true);
                item.setItemMeta(meta);
            }
            return item;
        }
    }

    private enum BotBehaviorState { FOLLOW, WATCH_STOP, MANUAL_STOP, COMBAT, DIGGING, FREE, RETREAT, RECON }

    private enum TacticalFormationMode { NONE, SHIELD_WALL, TURTLE }

    private enum FlightMode { NORMAL, CHASE, FORMATION }

    private enum Profession {
        BUILDERS("Билдеры"), RAIDERS("Рейдеры"), GATHERERS("Добыватели"), FIGHTERS("Бойцы");
        final String russianLabel;
        Profession(String russianLabel) { this.russianLabel = russianLabel; }
    }

    private enum CivilTaskKind {
        BUILD_BRIDGE, BUILD_PASSAGE, BUILD_SHELTER, REPAIR_STRUCTURE,
        RAID_GRIEF, RAID_TNT, RAID_BREAK, RAID_BURN, RAID_DIG, RAID_LOOT,
        GATHER_IRON, GATHER_WOOD, GATHER_COAL, GATHER_FOOD, GATHER_CROPS, GATHER_MOBS, GUARD_LEADER,
        RECON_AREA
    }

    private enum MessageIntent {
        RESOURCE_REQUEST, RESOURCE_GRANT, RESOURCE_DENY, TRADE_OFFER, TRADE_ACCEPT, TRADE_DECLINE,
        COUNTER_OFFER, LEADER_COMMAND, RETREAT_COMMAND, CROWD_VOLLEY, CLARIFY_NEEDED, SOCIAL_BANTER, RECON_REPORT
    }

    private enum PearlDecision {
        TELEPORT_FORWARD, TELEPORT_SIDEWAYS, TELEPORT_TO_ALLY, TELEPORT_TO_LEADER,
        TELEPORT_BACKWARD, NO_TELEPORT
    }

    private enum ExchangeKind {
        ITEM_FOR_ITEM, MULTI_FOR_ONE, RESOURCE_FOR_FOOD, RESOURCE_FOR_GEAR,
        MUTUAL_AID, TEMPORARY_TASK_SUPPLY
    }

    private record ArcherUnit(Zombie bot, NullBot data) {}

    private record DigitalPacket(
            String numericCipher, MessageIntent intent, String senderName, String receiverName,
            Profession targetProfession, CivilTaskKind taskKind, Material material, int amount,
            String reason, int priority, String summaryText
    ) {}

    private record TradeProposal(
            UUID proposerBotId, UUID targetBotId, ExchangeKind kind,
            Map<Material, Integer> offeredItems, Map<Material, Integer> requestedItems,
            boolean temporaryLoan, boolean counterProposal
    ) {}

    private record PearlEvaluation(
            PearlDecision decision, Location destination, String reason
    ) {}

    private static final class CivilTask {
        final CivilTaskKind kind;
        final boolean leaderDirected;
        final boolean deliverToLeader;
        final Material focusMaterial;
        final int targetAmount;
        final List<Location> plannedSpots;
        final Map<Location, Material> plannedMaterials = new HashMap<>();
        // BlockData is stored as a stable namespaced string so doors, beds and crops
        // keep their orientation/half/age when the builder places them.
        final Map<Location, String> plannedBlockData = new HashMap<>();
        int completedCount;
        int cursorIndex;

        Location reconStart;
        Location reconDestination;
        UUID reconReporterBotId;
        boolean reconDone;
        boolean reconReported;
        final List<String> reconFindings = new ArrayList<>();
        int reconHostileCount;
        int reconNeutralCount;
        int reconPlayerCount;
        int reconHazardCount;
        int reconResourceCount;

        CivilTask(CivilTaskKind kind, boolean leaderDirected, boolean deliverToLeader,
                  Material focusMaterial, int targetAmount, List<Location> plannedSpots) {
            this.kind = kind;
            this.leaderDirected = leaderDirected;
            this.deliverToLeader = deliverToLeader;
            this.focusMaterial = focusMaterial;
            this.targetAmount = Math.max(1, targetAmount);
            this.plannedSpots = plannedSpots != null ? plannedSpots : new ArrayList<>();
        }

        boolean isComplete() { return completedCount >= targetAmount; }
    }

    private static final class NullBot {
        final UUID botId;
        final UUID ownerId;
        final String personaName;
        final NullRole role;
        final int spawnOrder;
        final Profession primaryProfession;
        final EnumMap<Material, Integer> backpack = new EnumMap<>(Material.class);
        final EnumMap<Material, Integer> loanedItems = new EnumMap<>(Material.class);
        final Set<Material> deniedMaterialsThisCycle = new HashSet<>();
        final Deque<String> actionHistory = new ArrayDeque<>(12);
        final List<String> wishlist = new ArrayList<>(List.of("Стрелы", "Золотые яблоки", "Заряды ветра", "Ракеты", "Еда"));
        long lastPathMs;
        boolean pathFound;

        RoleKitPreset roleKit;
        ItemStack storedChestplate;
        ItemStack storedElytra;
        boolean wearingElytra;
        FlightMode flightMode;
        boolean diveMaceCommitted;
        double peakAirY;
        long lastWindChargeMs;
        long lastFireworkMs;
        long windLeapProtectedUntilMs;
        long lastSpecialStrikeMs;

        int goldenApples;
        int cobwebs;
        int xpBottles;
        int strengthPotions;
        int speedPotions;
        int fireResistancePotions;
        int endStones;
        int enderPearls;
        int arrows;
        int windCharges;
        int fireworks;
        int bows;
        int totems;
        int waterBuckets = 3;
        int lavaBuckets = 3;
        long lastWaterClutchMs;
        long lastWaterRequestMs;
        long lastLavaUseMs;
        Location temporaryWaterBlock;
        long temporaryWaterCleanupAtMs;
        Location temporaryLavaBlock;
        long temporaryLavaCleanupAtMs;
        UUID temporaryLavaTargetId;

        boolean freeMode;
        boolean stayInBase;
        Location baseAnchor;
        final List<Location> dailyRoute = new ArrayList<>();
        final Map<Location, Material> pendingWorkstations = new LinkedHashMap<>();
        int dailyRouteIndex;
        long nextDailyRouteAtMs;
        String blueprintCipher = "";
        String identityCipher = "";
        int memoryCapacity = 12;
        boolean secondTeam;
        boolean retreatActive;
        Location retreatDestination;
        String lastLeaderDigits = "";
        Integer stopGroupId;
        Integer desiredFormationRows;
        boolean diggingToBase;
        long forcedFollowTickUntilMs;

        Location lastTrackedLoc;
        long stuckSinceMs = 0L;

        boolean eatingApple;
        long appleEatStartMs;
        long lastAppleEffectMs;
        long lastAppleAteMs;
        ItemStack previousMainHand;

        boolean chargingBow;
        long bowChargeStartMs;
        UUID bowTargetId;
        boolean crowdVolleyActive;

        boolean holdingTemporaryItem;
        ItemStack savedBeforeActionItem;
        long holdRevertAtMs;

        long targetAcquiredAtMs;
        long reactionDelayMs = COBWEB_MIN_REACTION_DELAY_MS;
        long lastCobwebMs;
        long cobwebExpireMs;
        Location placedCobwebLoc;

        long lastXpBottleMs;
        long lastPotionUseMs;
        long lastEndStoneMs;
        long lastPearlMs;
        long lastFallPearlMs;
        long lastDigMs;
        long lastWorkStepMs;
        long cityBuildNotBeforeMs;
        long lastRequestMs;
        long lastTradeMs;
        long lastLeaderChatMs;
        long lastSocialChatMs;
        long lastMaceThreatMs;
        long lastBowShotMs;

        UUID currentTargetId;
        long lastAttackMs;
        int comboHitCount;
        BotBehaviorState state;
        Profession temporaryProfession;
        CivilTask activeCivilTask;
        final Deque<CivilTask> cityBuildQueue = new ArrayDeque<>();
        Location wanderTarget;
        long wanderDeadlineMs;
        String lastBattleMemory = "Последняя стычка прошла в напряжении";
        boolean hardcoreApplied;
        TacticalFormationMode tacticalFormation = TacticalFormationMode.NONE;
        Location tacticalPosition;
        float tacticalYaw;
        float tacticalPitch;
        long tacticalLastPathMs;
        long tacticalLastProgressMs;
        Location tacticalLastLocation;
        long lastEmergencyRecoveryMs;
        long lastDamageTakenMs;
        Location emergencyWatchLocation;
        long emergencyWatchSinceMs;

        NullBot(UUID botId, UUID ownerId, String personaName, NullRole role, Profession primaryProfession,
                boolean freeMode, int goldenApples, int cobwebs, int xpBottles, int endStones,
                int enderPearls, int arrows, int windCharges, int fireworks, int bows, int totems, int spawnOrder) {
            this.botId = botId;
            this.ownerId = ownerId;
            this.personaName = personaName;
            this.role = role != null ? role : NullRole.SOLDIER;
            this.primaryProfession = primaryProfession;
            this.freeMode = freeMode;
            this.state = freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
            this.goldenApples = goldenApples;
            this.cobwebs = cobwebs;
            this.xpBottles = xpBottles;
            this.endStones = endStones;
            this.enderPearls = enderPearls;
            this.arrows = arrows;
            this.windCharges = windCharges;
            this.fireworks = fireworks;
            this.bows = bows;
            this.totems = this.role.supportsTotems() ? Math.max(0, totems) : 0;
            this.spawnOrder = spawnOrder;
        }

        boolean hasCombatTotems() {
            return role.supportsTotems() && totems > 0;
        }

        ItemStack getPrimaryWeapon() {
            if (role == NullRole.SOLDIER) return null;
            if (roleKit == null) return null;
            return switch (role) {
                case MACERS, ME -> roleKit.sword != null ? roleKit.sword : roleKit.mace;
                case SE -> roleKit.spear != null ? roleKit.spear : roleKit.sword;
                case SOLDIER -> null;
            };
        }

        ItemStack getMaceItem() {
            return roleKit != null && roleKit.mace != null ? roleKit.mace : new ItemStack(Material.MACE, 1);
        }

        ItemStack getSwordItem() {
            return roleKit != null && roleKit.sword != null ? roleKit.sword : new ItemStack(Material.NETHERITE_SWORD, 1);
        }

        ItemStack getSpearItem() {
            return roleKit != null && roleKit.spear != null ? roleKit.spear : new ItemStack(resolveSpearFallbackMaterial(), 1);
        }

        boolean isStopped() { return stopGroupId != null; }

        Profession getEffectiveProfession() { return temporaryProfession != null ? temporaryProfession : primaryProfession; }

        void recordAction(String entry) {
            if (entry == null || entry.isBlank()) return;
            while (actionHistory.size() >= Math.max(12, memoryCapacity)) actionHistory.pollFirst();
            actionHistory.addLast(entry);
        }

        int getItemCount(Material material) {
            if (material == null) return 0;
            return switch (material) {
                case GOLDEN_APPLE -> goldenApples;
                case COBWEB -> cobwebs;
                case EXPERIENCE_BOTTLE -> xpBottles;
                case END_STONE -> endStones;
                case ENDER_PEARL -> enderPearls;
                case ARROW -> arrows;
                case BOW -> bows;
                case WIND_CHARGE -> windCharges;
                case FIREWORK_ROCKET -> fireworks;
                case TOTEM_OF_UNDYING -> totems;
                default -> backpack.getOrDefault(material, 0);
            };
        }

        int getSurvivalOrTaskReserve(Material material) {
            int count = getItemCount(material);
            if (count <= 0) return 0;
            int minKeep = switch (material) {
                case GOLDEN_APPLE -> 6;
                case COBWEB -> 3;
                case ENDER_PEARL -> 2;
                case WIND_CHARGE -> 6;
                case FIREWORK_ROCKET -> 4;
                case ARROW -> 8;
                case BOW -> 1;
                case TOTEM_OF_UNDYING -> 2;
                case BREAD -> 4;
                default -> 4;
            };
            if (activeCivilTask != null && activeCivilTask.focusMaterial == material) {
                minKeep = Math.max(minKeep, Math.min(count, 8));
            }
            return Math.min(count, Math.max(minKeep, count / 4));
        }

        int getAvailableToShare(Material material) {
            return Math.max(0, getItemCount(material) - getSurvivalOrTaskReserve(material));
        }

        int usedBackpackStacks() {
            int stacks = 0;
            for (int count : backpack.values()) {
                if (count > 0) stacks += (int) Math.ceil(count / 64.0);
            }
            return stacks;
        }

        boolean addBackpackItem(Material material, int amount) {
            if (material == null || material.isAir() || amount <= 0) return false;
            switch (material) {
                case GOLDEN_APPLE -> goldenApples += amount;
                case COBWEB -> cobwebs += amount;
                case EXPERIENCE_BOTTLE -> xpBottles += amount;
                case END_STONE -> endStones += amount;
                case ENDER_PEARL -> enderPearls += amount;
                case ARROW -> arrows += amount;
                case BOW -> bows += amount;
                case WIND_CHARGE -> windCharges += amount;
                case FIREWORK_ROCKET -> fireworks += amount;
                case TOTEM_OF_UNDYING -> {
                    if (role.supportsTotems()) totems += amount;
                    else backpack.put(material, backpack.getOrDefault(material, 0) + amount);
                }
                default -> backpack.put(material, backpack.getOrDefault(material, 0) + amount);
            }
            return true;
        }

        boolean removeItem(Material material, int amount) {
            if (material == null || amount <= 0) return false;
            switch (material) {
                case GOLDEN_APPLE -> { if (goldenApples < amount) return false; goldenApples -= amount; return true; }
                case COBWEB -> { if (cobwebs < amount) return false; cobwebs -= amount; return true; }
                case EXPERIENCE_BOTTLE -> { if (xpBottles < amount) return false; xpBottles -= amount; return true; }
                case END_STONE -> { if (endStones < amount) return false; endStones -= amount; return true; }
                case ENDER_PEARL -> { if (enderPearls < amount) return false; enderPearls -= amount; return true; }
                case ARROW -> { if (arrows < amount) return false; arrows -= amount; return true; }
                case BOW -> { if (bows < amount) return false; bows -= amount; return true; }
                case WIND_CHARGE -> { if (windCharges < amount) return false; windCharges -= amount; return true; }
                case FIREWORK_ROCKET -> { if (fireworks < amount) return false; fireworks -= amount; return true; }
                case TOTEM_OF_UNDYING -> { if (totems < amount) return false; totems -= amount; return true; }
                default -> {
                    int current = backpack.getOrDefault(material, 0);
                    if (current < amount) return false;
                    int next = current - amount;
                    if (next <= 0) backpack.remove(material); else backpack.put(material, next);
                    return true;
                }
            }
        }
    }

    private final class RulesSystem {
        private final Map<String, Object> defaults = new LinkedHashMap<>();
        private final Map<String, String> descriptions = new LinkedHashMap<>();
        private final Map<String, Object> current = new LinkedHashMap<>();

        RulesSystem() {
            defBool("leader_looking_on_pvp", false, "Останавливать ли ботов от взгляда лидера во время PvP");
            defBool("leader_nearby_bots_follow", true, "Следуют ли боты поблизу за лидером");
            defBool("leader_combat_protection", true, "Защита лидера при атаке");
            defBool("leader_attack_priority", true, "Приоритет целей, атакующих лидера");
            defBool("leader_teleport_recovery", false, "Разрешена ли телепортация для возврата к лидеру");
            defBool("leader_formation", true, "Поддерживать формацию с лидером");
            defBool("leader_formation_combat", false, "Поддерживать строгую формацию во время боя");

            defBool("combat_auto_target", false, "Автопоиск враждебных целей");
            defBool("combat_assist_bots", true, "Помощь союзным ботам в бою");
            defBool("combat_friendly_fire", false, "Урон по своим");
            defBool("combat_retreat", true, "Разрешить отступление");
            defBool("combat_chase", true, "Преследование целей");
            defBool("combat_finish_target", true, "Добивание целей");
            defBool("combat_eat_golden_apples", true, "Поедание золотых яблок в бою");
            defBool("combat_use_pearls", true, "Использование эндер-перлов в бою");
            defBool("combat_use_wind_charges", true, "Использование зарядов ветра в бою");
            defBool("combat_use_webs", true, "Использование паутины в бою");

            defLong("reaction_delay", 900L, 0L, 10000L, "Базовая задержка реакции (мс)");
            defLong("reaction_randomness", 450L, 0L, 10000L, "Случайная добавка к реакции (мс)");
            defLong("web_cooldown", 12L, 1L, 300L, "Перезарядка паутины (сек)");
            defBool("web_only_in_combat", true, "Ставить паутину только в бою");
            defLong("pearl_reaction_delay", 1500L, 0L, 10000L, "Задержка реакции на перл (мс)");
            defBool("target_prediction", true, "Предсказание движения цели");
            defBool("perfect_tracking", false, "Идеальное трекинг-наведение без погрешностей");

            defBool("formation_enabled", true, "Включена ли система формации");
            defBool("formation_rebuild", true, "Перестраивать формацию при отставании");
            defDouble("formation_spacing", 2.5, 1.0, 15.0, "Дистанция между ботами в формации");
            defDouble("formation_follow_speed", 1.0, 0.2, 3.0, "Множитель скорости следования в формации");
            defBool("formation_combat_rebuild", false, "Перестраивать формацию во время боя");
            defBool("soldiers_guard_leader", true, "Охрана лидера солдатами");
            defBool("bots_hold_position", false, "Удерживать текущую позицию без движения");

            defBool("bots_autonomous", true, "Автономные действия ботов");
            defBool("bots_remember_enemies", true, "Запоминать врагов");
            defBool("bots_remember_leader_orders", true, "Запоминать приказы лидера");
            defBool("bots_share_information", true, "Обмен информацией между ботами");
            defBool("bots_cooperate", true, "Кооперация между ботами");
            defBool("bots_adapt_combat", true, "Адаптация тактики в бою");
            defBool("bots_protect_allies", true, "Защита союзников");
        }

        private void defBool(String key, boolean val, String desc) {
            defaults.put(key, val);
            current.put(key, val);
            descriptions.put(key, desc);
        }

        private void defLong(String key, long val, long min, long max, String desc) {
            defaults.put(key, val);
            current.put(key, val);
            descriptions.put(key, desc + " [" + min + ".." + max + "]");
        }

        private void defDouble(String key, double val, double min, double max, String desc) {
            defaults.put(key, val);
            current.put(key, val);
            descriptions.put(key, desc + " [" + min + ".." + max + "]");
        }

        void registerDefaultsIfMissing(org.bukkit.configuration.file.FileConfiguration cfg) {
            for (Map.Entry<String, Object> e : defaults.entrySet()) {
                String path = "rules." + e.getKey();
                if (!cfg.isSet(path)) {
                    cfg.set(path, e.getValue());
                }
            }
        }

        void loadFromConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            for (Map.Entry<String, Object> e : defaults.entrySet()) {
                String key = e.getKey();
                Object def = e.getValue();
                String path = "rules." + key;
                if (!cfg.isSet(path)) {
                    current.put(key, def);
                    continue;
                }
                // Миграция старых значений: ранее боты реагировали почти мгновенно.
                // Обновляем только стандартные старые значения, не трогая ручные настройки владельца.
                if (key.equals("reaction_delay") && cfg.getLong(path, -1L) == 350L) {
                    cfg.set(path, 900L);
                } else if (key.equals("reaction_randomness") && cfg.getLong(path, -1L) == 150L) {
                    cfg.set(path, 450L);
                } else if (key.equals("pearl_reaction_delay") && cfg.getLong(path, -1L) == 700L) {
                    cfg.set(path, 1500L);
                }
                if (def instanceof Boolean) {
                    current.put(key, cfg.getBoolean(path, (Boolean) def));
                } else if (def instanceof Long) {
                    current.put(key, cfg.getLong(path, (Long) def));
                } else if (def instanceof Double) {
                    current.put(key, cfg.getDouble(path, (Double) def));
                }
            }
        }

        void saveToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            for (Map.Entry<String, Object> e : current.entrySet()) {
                cfg.set("rules." + e.getKey(), e.getValue());
            }
        }

        boolean getBoolean(String key, boolean fallback) {
            Object v = current.get(key);
            return v instanceof Boolean b ? b : fallback;
        }

        long getLong(String key, long fallback) {
            Object v = current.get(key);
            if (v instanceof Long l) return l;
            if (v instanceof Integer i) return i.longValue();
            return fallback;
        }

        double getDouble(String key, double fallback) {
            Object v = current.get(key);
            if (v instanceof Double d) return d;
            if (v instanceof Integer i) return i.doubleValue();
            if (v instanceof Long l) return l.doubleValue();
            return fallback;
        }

        boolean handleRuleCommand(Player leader, String[] args) {
            if (args.length < 3) {
                sendBotDirect(leader, "Использование: <white>/chaosnull bot rule <list|reset|<name>> [value]");
                return true;
            }
            String sub = args[2].toLowerCase(Locale.ROOT);
            if (sub.equals("list")) {
                String summary = current.entrySet().stream()
                        .map(e -> "<white>" + e.getKey() + "<gray>=<aqua>" + e.getValue())
                        .collect(Collectors.joining("<gray>, "));
                sendBotDirect(leader, "Правила (" + current.size() + "): " + summary);
                return true;
            }
            if (sub.equals("reset")) {
                current.clear();
                current.putAll(defaults);
                saveData();
                sendBotDirect(leader, "<green>Все правила сброшены к значениям по умолчанию.");
                return true;
            }
            if (!defaults.containsKey(sub)) {
                sendBotDirect(leader, "<red>Неизвестное правило: <white>" + sub);
                return true;
            }
            if (args.length == 3) {
                sendBotDirect(leader, "<white>" + sub + " <gray>= <aqua>" + current.get(sub)
                        + " <gray>| По умолчанию: <white>" + defaults.get(sub)
                        + " <gray>| " + descriptions.getOrDefault(sub, ""));
                return true;
            }
            String rawVal = args[3];
            Object defVal = defaults.get(sub);
            if (defVal instanceof Boolean) {
                if (rawVal.equalsIgnoreCase("true") || rawVal.equalsIgnoreCase("on") || rawVal.equals("1")) {
                    current.put(sub, true);
                } else if (rawVal.equalsIgnoreCase("false") || rawVal.equalsIgnoreCase("off") || rawVal.equals("0")) {
                    current.put(sub, false);
                } else {
                    sendBotDirect(leader, "<red>Ожидается булево значение (<white>true/false<red>).");
                    return true;
                }
            } else if (defVal instanceof Long) {
                try {
                    long parsed = Long.parseLong(rawVal);
                    long max = sub.equals("web_cooldown") ? 300L : 10000L;
                    long min = sub.equals("web_cooldown") ? 1L : 0L;
                    if (parsed < min || parsed > max) {
                        sendBotDirect(leader, "<red>Значение должно быть в диапазоне <white>" + min + ".." + max);
                        return true;
                    }
                    current.put(sub, parsed);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Ожидается целое число.");
                    return true;
                }
            } else if (defVal instanceof Double) {
                try {
                    double parsed = Double.parseDouble(rawVal.replace(',', '.'));
                    double min = sub.equals("formation_follow_speed") ? 0.2 : 1.0;
                    double max = sub.equals("formation_follow_speed") ? 3.0 : 15.0;
                    if (parsed < min || parsed > max) {
                        sendBotDirect(leader, "<red>Значение должно быть в диапазоне <white>" + min + ".." + max);
                        return true;
                    }
                    current.put(sub, parsed);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Ожидается дробное число.");
                    return true;
                }
            }
            saveData();
            sendBotDirect(leader, "<green>Правило <white>" + sub + " <green>установлено в <aqua>" + current.get(sub));
            return true;
        }

        List<String> tabCompleteRule(String[] args) {
            if (args.length == 3) {
                String p = args[2].toLowerCase(Locale.ROOT);
                List<String> opts = new ArrayList<>(List.of("list", "reset"));
                opts.addAll(defaults.keySet());
                return opts.stream().filter(s -> s.startsWith(p)).sorted().toList();
            }
            if (args.length == 4) {
                String ruleName = args[2].toLowerCase(Locale.ROOT);
                String p = args[3].toLowerCase(Locale.ROOT);
                if (defaults.get(ruleName) instanceof Boolean) {
                    return List.of("true", "false").stream().filter(s -> s.startsWith(p)).toList();
                }
            }
            return Collections.emptyList();
        }
    }

    private final class FormationMemory {
        private final List<String> recordedStuckOrHazards = new ArrayList<>();

        void loadFromConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            recordedStuckOrHazards.clear();
            recordedStuckOrHazards.addAll(cfg.getStringList("memory.formation-hazards"));
        }

        void saveToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("memory.formation-hazards", recordedStuckOrHazards);
        }

        boolean isHazardNearby(World world, Location loc) {
            if (world == null || loc == null) return false;
            for (String entry : recordedStuckOrHazards) {
                String[] parts = entry.split(":");
                if (parts.length >= 4 && parts[0].equals(world.getName())) {
                    try {
                        int x = Integer.parseInt(parts[1]);
                        int y = Integer.parseInt(parts[2]);
                        int z = Integer.parseInt(parts[3]);
                        if (Math.abs(x - loc.getBlockX()) <= 2 && Math.abs(y - loc.getBlockY()) <= 2 && Math.abs(z - loc.getBlockZ()) <= 2) {
                            return true;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return false;
        }

        Location adjustSafeSlot(Zombie bot, NullBot data, Location slot, long now) {
            if (slot == null || slot.getWorld() == null) return slot;
            if (!isHazardNearby(slot.getWorld(), slot)) return slot;
            Vector offset = new Vector(2.0, 0, 2.0);
            Location alt = slot.clone().add(offset);
            alt.setY(resolveGroundY(slot.getWorld(), alt.getX(), alt.getZ(), slot.getY()));
            return alt;
        }

        void trackMovement(Zombie bot, NullBot data, long now) {
            Location cur = bot.getLocation();
            if (data.lastTrackedLoc == null || !data.lastTrackedLoc.getWorld().equals(cur.getWorld())) {
                data.lastTrackedLoc = cur.clone();
                data.stuckSinceMs = now;
                return;
            }
            if (data.lastTrackedLoc.distanceSquared(cur) > 0.25) {
                data.lastTrackedLoc = cur.clone();
                data.stuckSinceMs = now;
            } else if (now - data.stuckSinceMs > 3_500L) {
                String entry = cur.getWorld().getName() + ":" + cur.getBlockX() + ":" + cur.getBlockY() + ":" + cur.getBlockZ();
                if (!recordedStuckOrHazards.contains(entry) && recordedStuckOrHazards.size() < 200) {
                    recordedStuckOrHazards.add(entry);
                }
                data.stuckSinceMs = now;
            }
        }
    }

    private final class BattlefieldMemory {
        private final List<String> enemyRecords = new ArrayList<>();
        private final List<String> dangerSpots = new ArrayList<>();
        private final List<String> deathRecords = new ArrayList<>();

        void loadFromConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            enemyRecords.clear();
            enemyRecords.addAll(cfg.getStringList("memory.battlefield.enemies"));
            dangerSpots.clear();
            dangerSpots.addAll(cfg.getStringList("memory.battlefield.dangers"));
            deathRecords.clear();
            deathRecords.addAll(cfg.getStringList("memory.battlefield.deaths"));
        }

        void saveToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("memory.battlefield.enemies", enemyRecords);
            cfg.set("memory.battlefield.dangers", dangerSpots);
            cfg.set("memory.battlefield.deaths", deathRecords);
        }

        void recordEnemySeen(LivingEntity enemy, String weapon, boolean mace, long now) {
            if (!rulesSystem.getBoolean("bots_remember_enemies", true) || enemy == null) return;
            String rec = enemy.getName() + " (" + enemy.getType().name() + ", оружие=" + weapon + ", mace=" + mace + ") @ "
                    + enemy.getLocation().getBlockX() + "," + enemy.getLocation().getBlockY() + "," + enemy.getLocation().getBlockZ();
            if (!enemyRecords.contains(rec) && enemyRecords.size() < 150) {
                enemyRecords.add(rec);
            }
        }

        void recordDangerSpot(Location loc, String reason, long now) {
            if (loc == null || loc.getWorld() == null) return;
            String rec = reason + " @ " + loc.getWorld().getName() + ":" + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
            if (!dangerSpots.contains(rec) && dangerSpots.size() < 150) {
                dangerSpots.add(rec);
            }
        }

        void recordAllyDanger(Location loc, long now) {
            recordDangerSpot(loc, "Угроза союзнику", now);
        }

        void recordBotDeath(Location loc, String nick, String cause, long now) {
            String rec = nick + " погиб (" + cause + ") @ " + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
            if (deathRecords.size() < 150) {
                deathRecords.add(rec);
            }
        }

        boolean hasRecentDangerNear(Location loc) {
            if (loc == null || loc.getWorld() == null) return false;
            for (String entry : dangerSpots) {
                int idx = entry.indexOf("@ ");
                if (idx < 0) continue;
                String[] p = entry.substring(idx + 2).split(":");
                if (p.length == 2 && p[0].equals(loc.getWorld().getName())) {
                    String[] xyz = p[1].split(",");
                    if (xyz.length == 3) {
                        try {
                            double dx = Double.parseDouble(xyz[0]) - loc.getX();
                            double dy = Double.parseDouble(xyz[1]) - loc.getY();
                            double dz = Double.parseDouble(xyz[2]) - loc.getZ();
                            if (dx * dx + dy * dy + dz * dz < 10.0 * 10.0) return true;
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
            return false;
        }
    }

    private final class CommanderSystem {
        private UUID commanderBotId = null;
        private boolean leaderDead = false;
        private long lastPhraseMs = 0L;
        private int phraseCursor = 0;

        UUID getCommanderBotId() {
            if (commanderBotId != null && activeBots.containsKey(commanderBotId)) {
                return commanderBotId;
            }
            return null;
        }

        void clearCommanderReference() {
            commanderBotId = null;
        }

        void ensureCommanderExists(UUID ownerId) {
            if (getCommanderBotId() != null) return;
            for (NullBot bot : getBotsByOwner(ownerId)) {
                if (!bot.isStopped()) {
                    commanderBotId = bot.botId;
                    applyCommanderKitToLiveBot();
                    bot.recordAction("Назначен единым NPC-командиром");
                    return;
                }
            }
        }

        void applyCommanderKitToLiveBot() {
            UUID commId = getCommanderBotId();
            if (commId == null) return;
            NullBot commData = activeBots.get(commId);
            Entity raw = Bukkit.getEntity(commId);
            if (commData == null || !(raw instanceof Zombie commBot) || !commBot.isValid() || commBot.isDead()) {
                return;
            }
            RoleKitPreset preset = (savedCommanderPreset != null ? savedCommanderPreset : new RoleKitPreset()).copy();
            preset.ensureDefaults(NullRole.ME);
            commData.roleKit = preset;
            commData.storedChestplate = cloneOrNull(preset.armor[1]);
            commData.storedElytra = cloneOrNull(preset.elytra);

            EntityEquipment eq = commBot.getEquipment();
            if (eq != null) {
                eq.setHelmet(cloneOrNull(preset.armor[0]));
                eq.setChestplate(cloneOrNull(preset.armor[1]));
                eq.setLeggings(cloneOrNull(preset.armor[2]));
                eq.setBoots(cloneOrNull(preset.armor[3]));
                ItemStack weapon = preset.sword != null ? preset.sword : preset.mace;
                if (weapon != null && !weapon.getType().isAir()) {
                    eq.setItemInMainHand(weapon.clone());
                }
            }
        }

        void onCommanderDied(NullBot deadCommander, long now) {
            commanderBotId = null;
            for (NullBot candidate : getBotsByOwner(deadCommander.ownerId)) {
                if (!candidate.botId.equals(deadCommander.botId) && !candidate.isStopped()) {
                    commanderBotId = candidate.botId;
                    applyCommanderKitToLiveBot();
                    candidate.recordAction("Принял командование после гибели предыдущего командира");
                    sendLeaderFeed(candidate, "перенимает командование отрядом. Продолжаю координацию.", now);
                    return;
                }
            }
        }

        void onLeaderDied(Player deadLeader) {
            leaderDead = true;
            ensureCommanderExists(deadLeader.getUniqueId());
            UUID commId = getCommanderBotId();
            if (commId != null) {
                NullBot comm = activeBots.get(commId);
                if (comm != null) {
                    comm.freeMode = false;
                    comm.state = BotBehaviorState.FOLLOW;
                    speakCommanderPhrase(comm, System.currentTimeMillis());
                    sendLeaderFeed(comm, "Лидер пал. Командир перебирает управление и организует защиту!", System.currentTimeMillis());
                }
            }
        }

        void onLeaderReturned(Player leader) {
            leaderDead = false;
            ensureCommanderExists(leader.getUniqueId());
            UUID commId = getCommanderBotId();
            if (commId != null) {
                NullBot comm = activeBots.get(commId);
                if (comm != null) {
                    comm.freeMode = freeModeDefault;
                    comm.retreatActive = false;
                    comm.state = freeModeDefault ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                    sendLeaderFeed(comm, "Лидер снова в строю. Главное командование возвращено вам.", System.currentTimeMillis());
                }
            }
        }

        void announceDefenseOrder(UUID ownerId, LivingEntity threat) {
            ensureCommanderExists(ownerId);
            UUID commId = getCommanderBotId();
            if (commId == null) return;
            NullBot comm = activeBots.get(commId);
            if (comm != null) {
                speakCommanderPhrase(comm, System.currentTimeMillis());
            }
        }

        void speakCommanderPhrase(NullBot comm, long now) {
            if (now - lastPhraseMs < 8_000L) return;
            lastPhraseMs = now;
            String phrase = COMMANDER_PHRASES.get(phraseCursor % COMMANDER_PHRASES.size());
            phraseCursor++;
            sendLeaderFeed(comm, phrase, now);
        }

        void tickCommander(long now) {
            if (leaderDead && hasLeader()) {
                Player leader = Bukkit.getPlayerExact(leaderName);
                if (leader != null && leader.isOnline() && !leader.isDead()) {
                    onLeaderReturned(leader);
                }
            }
            UUID commId = getCommanderBotId();
            if (commId == null) return;
            NullBot comm = activeBots.get(commId);
            if (comm == null || comm.isStopped()) return;

            Entity raw = Bukkit.getEntity(comm.botId);
            if (!(raw instanceof Zombie commBot) || !commBot.isValid() || commBot.isDead()) return;

            if (leaderDead) {
                for (NullBot bot : getBotsByOwner(comm.ownerId)) {
                    if (!bot.botId.equals(comm.botId) && !bot.isStopped() && bot.currentTargetId == null) {
                        Entity e = Bukkit.getEntity(bot.botId);
                        if (e instanceof Zombie z && z.isValid()) {
                            moveBotToward(z, commBot.getLocation(), 0.30);
                        }
                    }
                }
            }
        }
    }

    private final class ReconSystem {
        boolean isReconCommand(String lower) {
            return containsAny(lower,
                    "разведайте", "разведай", "разведка", "исследуйте", "исследуй",
                    "проверьте", "проверь", "найдите врагов", "найди врагов",
                    "розвідайте", "розвідай", "розвідка", "дослідіть", "досліди", "перевірте",
                    "розвідуйте", "розвідуй", "розслідуйте", "розслідуй",
                    "scout", "explore");
        }

        void startReconFromLeaderChat(Player leader, String rawMessage, List<NullBot> ownedBots) {
            List<NullBot> scouts = new ArrayList<>();
            for (NullBot b : ownedBots) {
                if (!b.isStopped() && b.activeCivilTask == null) {
                    scouts.add(b);
                    if (scouts.size() >= Math.max(1, Math.min(4, ownedBots.size()))) break;
                }
            }
            if (scouts.isEmpty()) {
                sendBotDirect(leader, "<yellow>Нет свободных ботов для разведки.");
                return;
            }

            Location origin = leader.getLocation();
            Vector dir = origin.getDirection().setY(0);
            String lower = rawMessage.toLowerCase(Locale.ROOT);
            if (containsAny(lower, "север", "північ", "north")) dir = new Vector(0, 0, -1);
            else if (containsAny(lower, "юг", "південь", "south")) dir = new Vector(0, 0, 1);
            else if (containsAny(lower, "восток", "схід", "east")) dir = new Vector(1, 0, 0);
            else if (containsAny(lower, "запад", "захід", "west")) dir = new Vector(-1, 0, 0);
            else if (dir.lengthSquared() < 0.01) dir = getCardinalForward(origin.getYaw());
            else dir.normalize();

            Location dest = origin.clone().add(dir.clone().multiply(24.0));
            if (dest.getWorld() != null) {
                dest.setY(resolveGroundY(dest.getWorld(), dest.getX(), dest.getZ(), origin.getY()));
            }

            UUID reporterId = scouts.get(0).botId;
            for (int i = 0; i < scouts.size(); i++) {
                NullBot scout = scouts.get(i);
                CivilTask task = new CivilTask(CivilTaskKind.RECON_AREA, true, false, null, 1, List.of(dest.clone()));
                task.reconStart = origin.clone();
                Vector spread = new Vector(-dir.getZ(), 0, dir.getX()).multiply((i - (scouts.size() - 1) / 2.0) * 2.5);
                task.reconDestination = dest.clone().add(spread);
                task.reconReporterBotId = reporterId;
                scout.activeCivilTask = task;
                scout.freeMode = false;
                scout.state = BotBehaviorState.RECON;
            }

            DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.GATHERERS, CivilTaskKind.RECON_AREA, null, scouts.size(), "Разведка");
            sendBotDirect(leader, "<light_purple>[" + pkt.numericCipher() + "] Разведгруппа (" + scouts.size() + " разведчиков) выдвинулась. Доложит " + scouts.get(0).personaName + ".");
        }

        void stepRecon(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.reconDestination == null || !bot.getWorld().equals(task.reconDestination.getWorld())) {
                task.reconDone = true;
            }

            if (!task.reconDone) {
                double distSq = bot.getLocation().distanceSquared(task.reconDestination);
                if (distSq > 12.0) {
                    bot.setAI(true);
                    moveBotToward(bot, task.reconDestination, 0.28);
                    return;
                }
                scanArea(bot, task);
                task.reconDone = true;
            }

            if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                double backDistSq = bot.getLocation().distanceSquared(owner.getLocation());
                if (backDistSq > 16.0) {
                    bot.setAI(true);
                    moveBotToward(bot, owner.getLocation(), 0.30);
                    return;
                }
                stopHorizontalVelocity(bot);
                haltBot(bot);
                if (!task.reconReported && data.botId.equals(task.reconReporterBotId)) {
                    task.reconReported = true;
                    deliverReconReport(owner, data, task);
                    awardBalance(owner.getUniqueId(), Math.max(0L, getConfig().getLong("economy.rewards.task-complete", 5L)),
                            "Разведка завершена ботом " + data.personaName);
                }
            } else if (!task.reconReported && data.botId.equals(task.reconReporterBotId) && owner != null && owner.isOnline()) {
                task.reconReported = true;
                deliverReconReport(owner, data, task);
                awardBalance(owner.getUniqueId(), Math.max(0L, getConfig().getLong("economy.rewards.task-complete", 5L)),
                        "Разведка завершена ботом " + data.personaName);
            }
            data.activeCivilTask = null;
            data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
        }

        private void scanArea(Zombie bot, CivilTask task) {
            World world = bot.getWorld();
            Location loc = bot.getLocation();
            int hostiles = 0;
            int neutrals = 0;
            int players = 0;
            int resources = 0;
            int hazards = 0;

            for (Entity e : world.getNearbyEntities(loc, 14.0, 8.0, 14.0)) {
                if (e instanceof Player p && !p.getUniqueId().equals(bot.getUniqueId())) {
                    players++;
                    task.reconFindings.add("Игрок " + p.getName() + " на дистанции ~" + (int) p.getLocation().distance(loc) + "м");
                } else if (e instanceof Monster) {
                    hostiles++;
                } else if (e instanceof LivingEntity && !(e instanceof Zombie)) {
                    neutrals++;
                } else if (e instanceof Item) {
                    resources++;
                }
            }

            Block below = loc.clone().add(0, -1, 0).getBlock();
            if (below.isLiquid() || below.getType() == Material.MAGMA_BLOCK || battlefieldMemory.hasRecentDangerNear(loc)) {
                hazards++;
            }

            task.reconHostileCount += hostiles;
            task.reconNeutralCount += neutrals;
            task.reconPlayerCount += players;
            task.reconResourceCount += resources;
            task.reconHazardCount += hazards;
        }

        private void deliverReconReport(Player leader, NullBot reporter, CivilTask task) {
            String probLabel;
            String probHint;
            if (task.reconHostileCount >= 4 || task.reconHazardCount > 0) {
                probLabel = "высокая";
                probHint = "Рекомендую выдвигаться осторожно, держать строй и подготовить защиту.";
            } else if (task.reconHostileCount > 0 || task.reconPlayerCount > 0) {
                probLabel = "средняя";
                probHint = "Рекомендую следить за флангами и не терять дистанцию в строю.";
            } else {
                probLabel = "низкая";
                probHint = "Путь в целом безопасен, можно двигаться в обычном порядке.";
            }

            String summary = "Отчёт разведчика " + reporter.personaName + " ["
                    + task.reconDestination.getBlockX() + ", " + task.reconDestination.getBlockY() + ", " + task.reconDestination.getBlockZ()
                    + "]: враждебных мобов ~" + task.reconHostileCount
                    + ", нейтральных ~" + task.reconNeutralCount
                    + ", игроков: " + task.reconPlayerCount
                    + ", опасностей: " + task.reconHazardCount
                    + ", ресурсов/дропа: " + task.reconResourceCount
                    + ". Вероятность столкновения: " + probLabel + ". " + probHint;

            leader.sendMessage(Component.text("[NULL-RECON] ", NamedTextColor.LIGHT_PURPLE)
                    .append(Component.text(summary, NamedTextColor.GRAY)));
        }
    }

    private final class MacerCombatController {
        void stepMacerCombat(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();
            double dist = botLoc.distance(targetLoc);
            double dy = targetLoc.getY() - botLoc.getY();
            double hpRatio = bot.getHealth() / Math.max(1.0, resolveMaxHealth(bot));

            boolean hasCeilingAbove = isCeilingBlocked(botLoc, 6);
            boolean windReady = rulesSystem.getBoolean("combat_use_wind_charges", true)
                    && data.windCharges > 0
                    && (now - data.lastWindChargeMs >= WIND_CHARGE_COOLDOWN_MS);
            boolean optimalWindRange = dist >= 2.8 && dist <= 13.5 && Math.abs(dy) <= 7.0 && !hasCeilingAbove && hpRatio >= 0.35;

            if (!bot.isOnGround() && bot.getVelocity().getY() < -0.08 && dist <= 4.3) {
                ItemStack mace = data.getMaceItem();
                if (bot.getEquipment() != null) {
                    bot.getEquipment().setItemInMainHand(mace.clone());
                }
                Vector pullToTarget = targetLoc.toVector().subtract(botLoc.toVector()).setY(0);
                if (pullToTarget.lengthSquared() > 0.01) {
                    Vector horiz = pullToTarget.normalize().multiply(0.45);
                    bot.setVelocity(new Vector(horiz.getX(), bot.getVelocity().getY(), horiz.getZ()));
                }
                if (canSee(bot, target) && now - data.lastSpecialStrikeMs >= MACE_STRIKE_COOLDOWN_MS) {
                    data.lastSpecialStrikeMs = now;
                    double fallBlocks = Math.max(1.5, data.peakAirY - botLoc.getY());
                    double smashDamage = calculateMaceSmashDamage(mace, fallBlocks);
                    bot.swingMainHand();
                    target.damage(smashDamage, bot);
                    bot.getWorld().playSound(targetLoc, Sound.ITEM_MACE_SMASH_GROUND, 1.0f, 1.0f);
                    bot.getWorld().spawnParticle(Particle.CLOUD, targetLoc.clone().add(0, 0.3, 0), 14, 0.4, 0.1, 0.4, 0.08);
                    data.recordAction("Цифровая мысль: мейс-удар с высоты " + String.format(Locale.ROOT, "%.1f", fallBlocks) + "м");
                }
                return;
            }

            if (!bot.isOnGround()) {
                data.peakAirY = Math.max(data.peakAirY, botLoc.getY());
                Vector airGuide = targetLoc.toVector().subtract(botLoc.toVector()).setY(0);
                if (airGuide.lengthSquared() > 0.01) {
                    Vector step = airGuide.normalize().multiply(0.42);
                    bot.setVelocity(new Vector(step.getX(), bot.getVelocity().getY(), step.getZ()));
                }
                return;
            }

            data.peakAirY = botLoc.getY();

            if (windReady && optimalWindRange && canSee(bot, target)) {
                data.windCharges--;
                data.lastWindChargeMs = now;
                data.windLeapProtectedUntilMs = now + 4_500L;
                data.peakAirY = botLoc.getY();

                holdMaterialForAction(bot, data, Material.WIND_CHARGE, 450L, now);
                WindCharge wc = bot.getWorld().spawn(botLoc.clone().add(0, 0.4, 0), WindCharge.class);
                wc.setShooter(bot);
                wc.setVelocity(new Vector(0, -0.9, 0));

                Vector forwardLeap = targetLoc.toVector().subtract(botLoc.toVector()).setY(0);
                Vector leapDir = forwardLeap.lengthSquared() > 0.01 ? forwardLeap.normalize().multiply(0.55) : new Vector(0, 0, 0);
                bot.setVelocity(new Vector(leapDir.getX(), 1.18, leapDir.getZ()));
                bot.getWorld().playSound(botLoc, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.0f, 1.0f);

                if (bot.getEquipment() != null) {
                    bot.getEquipment().setItemInMainHand(data.getMaceItem().clone());
                }
                data.recordAction("Цифровая мысль: дистанция " + String.format(Locale.ROOT, "%.1f", dist) + "м выгодна -> заряд ветра + мейс");
                return;
            }

            if (dist > 14.0 && rulesSystem.getBoolean("combat_use_pearls", true) && data.enderPearls > 0 && (now - data.lastPearlMs >= PEARL_COOLDOWN_MS)) {
                nullBotBrain.enderPearlDecisionEngine.tryExecutePearl(bot, owner, target, data, now);
                return;
            }

            if (bot.getEquipment() != null && !data.holdingTemporaryItem) {
                bot.getEquipment().setItemInMainHand(data.getSwordItem().clone());
            }

            if (dist > 2.7 || !canSee(bot, target)) {
                if (rulesSystem.getBoolean("combat_chase", true)) {
                    moveBotToward(bot, targetLoc, 0.37);
                }
            } else {
                stopHorizontalVelocity(bot);
                if (now - data.lastAttackMs >= 650L) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    target.damage(calculateWeaponDamage(data.getSwordItem(), 7.0), bot);
                }
            }
        }

        private boolean isCeilingBlocked(Location origin, int height) {
            World w = origin.getWorld();
            if (w == null) return false;
            for (int y = 2; y <= height; y++) {
                if (!w.getBlockAt(origin.getBlockX(), origin.getBlockY() + y, origin.getBlockZ()).isPassable()) {
                    return true;
                }
            }
            return false;
        }

        private double calculateMaceSmashDamage(ItemStack mace, double fallBlocks) {
            double effectiveFall = Math.min(18.0, Math.max(1.5, fallBlocks));
            double base = 6.0 + effectiveFall * 1.45;
            if (mace != null) {
                int density = mace.getEnchantmentLevel(Enchantment.DENSITY);
                if (density > 0) base += effectiveFall * 0.45 * density;
            }
            return Math.min(28.0, base);
        }
    }

    private final class SpearElytraController {
        void stepSpearElytraCombat(Zombie bot, LivingEntity target, NullBot data, long now) {
            World world = bot.getWorld();
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();

            ensureElytraEquipped(bot, data);
            if (bot.getEquipment() != null && !data.holdingTemporaryItem) {
                bot.getEquipment().setItemInMainHand(data.getSpearItem().clone());
            }

            double heightDiff = botLoc.getY() - targetLoc.getY();
            double horizDist = Math.hypot(targetLoc.getX() - botLoc.getX(), targetLoc.getZ() - botLoc.getZ());

            if (bot.isOnGround() || heightDiff < 2.2) {
                if (rulesSystem.getBoolean("combat_use_wind_charges", true) && data.windCharges > 0 && (now - data.lastWindChargeMs >= WIND_CHARGE_COOLDOWN_MS)) {
                    data.windCharges--;
                    data.lastWindChargeMs = now;
                    data.windLeapProtectedUntilMs = now + 6_000L;
                    WindCharge wc = world.spawn(botLoc.clone().add(0, 0.3, 0), WindCharge.class);
                    wc.setShooter(bot);
                    wc.setVelocity(new Vector(0, -0.9, 0));
                    bot.setVelocity(new Vector(0, 1.25, 0));
                    world.playSound(botLoc, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 0.9f, 1.15f);
                } else {
                    bot.setVelocity(new Vector(bot.getVelocity().getX(), 0.72, bot.getVelocity().getZ()));
                }
                bot.setGliding(true);
                data.flightMode = FlightMode.CHASE;
                return;
            }

            bot.setGliding(true);
            data.flightMode = FlightMode.CHASE;
            data.windLeapProtectedUntilMs = now + 2_000L;

            Vector targetVel = target.getVelocity().clone().setY(0);
            Location intercept = targetLoc.clone().add(0, 1.1, 0).add(targetVel.multiply(6.0));
            if (horizDist > 7.0) {
                intercept.add(0, 2.4, 0);
            }

            Vector desiredDir = intercept.toVector().subtract(botLoc.toVector());
            if (desiredDir.lengthSquared() < 0.001) desiredDir = botLoc.getDirection();
            desiredDir.normalize();

            RayTraceResult obstacle = world.rayTraceBlocks(
                    botLoc.clone().add(0, 0.8, 0),
                    desiredDir,
                    4.2,
                    FluidCollisionMode.NEVER,
                    true
            );
            if (obstacle != null && obstacle.getHitBlock() != null) {
                Vector right = new Vector(-desiredDir.getZ(), 0, desiredDir.getX());
                desiredDir = desiredDir.multiply(0.35).add(new Vector(0, 0.85, 0)).add(right.multiply(0.45)).normalize();
            }

            if (horizDist > 9.0 && bot.getVelocity().lengthSquared() < 0.65) {
                tryLaunchFireworkBoost(bot, data, desiredDir, FlightMode.CHASE, now);
            }

            double flightSpeed = horizDist > 12.0 ? 0.92 : 0.76;
            bot.setVelocity(desiredDir.multiply(flightSpeed));
            Location lookLoc = botLoc.clone().setDirection(desiredDir);
            bot.setRotation(lookLoc.getYaw(), lookLoc.getPitch());

            if (botLoc.distanceSquared(targetLoc) <= 3.6 * 3.6 && canSee(bot, target) && (now - data.lastSpecialStrikeMs >= SPEAR_STRIKE_COOLDOWN_MS)) {
                data.lastSpecialStrikeMs = now;
                bot.swingMainHand();
                double speedBonus = Math.min(4.5, bot.getVelocity().length() * 3.2);
                double spearDmg = calculateWeaponDamage(data.getSpearItem(), 7.5) + speedBonus;
                target.damage(spearDmg, bot);
                world.playSound(targetLoc, Sound.ITEM_TRIDENT_HIT, 0.9f, 1.1f);
                bot.setVelocity(desiredDir.setY(0).normalize().multiply(0.55).add(new Vector(0, 0.65, 0)));
            }
        }
    }

    private final class MaceElytraController {
        void stepMaceElytraCombat(Zombie bot, LivingEntity target, NullBot data, long now) {
            World world = bot.getWorld();
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();
            double horizDist = Math.hypot(targetLoc.getX() - botLoc.getX(), targetLoc.getZ() - botLoc.getZ());
            double heightAboveTarget = botLoc.getY() - targetLoc.getY();

            if (data.diveMaceCommitted && !bot.isOnGround()) {
                bot.setGliding(false);
                data.flightMode = null;
                if (bot.getEquipment() != null) {
                    bot.getEquipment().setItemInMainHand(data.getMaceItem().clone());
                }
                Vector guide = targetLoc.toVector().subtract(botLoc.toVector()).setY(0);
                if (guide.lengthSquared() > 0.01) {
                    Vector horiz = guide.normalize().multiply(0.36);
                    bot.setVelocity(new Vector(horiz.getX(), Math.min(bot.getVelocity().getY(), -0.55), horiz.getZ()));
                }
                if (botLoc.distanceSquared(targetLoc) <= 4.3 * 4.3 && canSee(bot, target) && (now - data.lastSpecialStrikeMs >= MACE_STRIKE_COOLDOWN_MS)) {
                    data.lastSpecialStrikeMs = now;
                    double fallBlocks = Math.max(2.0, data.peakAirY - botLoc.getY());
                    double dmg = macerCombatController.calculateMaceSmashDamage(data.getMaceItem(), fallBlocks);
                    bot.swingMainHand();
                    target.damage(dmg, bot);
                    world.playSound(targetLoc, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.0f, 1.0f);
                    world.spawnParticle(Particle.EXPLOSION, targetLoc.clone().add(0, 0.4, 0), 2, 0.2, 0.1, 0.2, 0.0);
                    data.diveMaceCommitted = false;
                }
                return;
            }

            if (bot.isOnGround()) {
                data.diveMaceCommitted = false;
                data.flightMode = null;
                ensureChestplateEquipped(bot, data);
            }

            if (bot.isOnGround() || (heightAboveTarget < 4.5 && !data.diveMaceCommitted)) {
                ensureElytraEquipped(bot, data);
                if (rulesSystem.getBoolean("combat_use_wind_charges", true) && data.windCharges > 0 && (now - data.lastWindChargeMs >= WIND_CHARGE_COOLDOWN_MS)) {
                    data.windCharges--;
                    data.lastWindChargeMs = now;
                    data.windLeapProtectedUntilMs = now + 7_000L;
                    holdMaterialForAction(bot, data, Material.WIND_CHARGE, 400L, now);
                    WindCharge wc = world.spawn(botLoc.clone().add(0, 0.3, 0), WindCharge.class);
                    wc.setShooter(bot);
                    wc.setVelocity(new Vector(0, -0.95, 0));
                    bot.setVelocity(new Vector(0, 1.48, 0));
                    bot.setGliding(true);
                    data.flightMode = FlightMode.CHASE;
                    world.playSound(botLoc, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.0f, 0.95f);
                    return;
                }
                if (!bot.isOnGround()) {
                    bot.setGliding(true);
                    data.flightMode = FlightMode.CHASE;
                    bot.setVelocity(new Vector(bot.getVelocity().getX(), 0.75, bot.getVelocity().getZ()));
                    return;
                }
                if (bot.getEquipment() != null && !data.holdingTemporaryItem) {
                    bot.getEquipment().setItemInMainHand(data.getSwordItem().clone());
                }
                if (botLoc.distanceSquared(targetLoc) > 2.95 * 2.95 || !canSee(bot, target)) {
                    moveBotToward(bot, targetLoc, 0.36);
                } else if (now - data.lastAttackMs >= 650L) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    target.damage(calculateWeaponDamage(data.getSwordItem(), 7.0), bot);
                }
                return;
            }

            ensureElytraEquipped(bot, data);
            bot.setGliding(true);
            data.flightMode = FlightMode.CHASE;
            data.windLeapProtectedUntilMs = now + 3_000L;
            data.peakAirY = Math.max(data.peakAirY, botLoc.getY());

            Location diveEntry = targetLoc.clone().add(0, 4.2, 0);
            Vector toEntry = diveEntry.toVector().subtract(botLoc.toVector());
            if (toEntry.lengthSquared() < 0.001) toEntry = new Vector(0, -1, 0);
            Vector dir = toEntry.normalize();

            if (horizDist > 8.0 && bot.getVelocity().lengthSquared() < 0.65) {
                tryLaunchFireworkBoost(bot, data, dir, FlightMode.CHASE, now);
            }

            RayTraceResult obstacle = world.rayTraceBlocks(
                    botLoc.clone().add(0, 0.8, 0),
                    dir,
                    3.8,
                    FluidCollisionMode.NEVER,
                    true
            );
            if (obstacle != null && obstacle.getHitBlock() != null) {
                dir = dir.multiply(0.3).add(new Vector(0, 0.9, 0)).normalize();
            }

            bot.setVelocity(dir.multiply(0.95));
            Location look = botLoc.clone().setDirection(dir);
            bot.setRotation(look.getYaw(), look.getPitch());

            if (horizDist <= 3.6 && heightAboveTarget >= 2.2) {
                bot.setGliding(false);
                data.flightMode = null;
                ensureChestplateEquipped(bot, data);
                if (bot.getEquipment() != null) {
                    bot.getEquipment().setItemInMainHand(data.getMaceItem().clone());
                }
                data.diveMaceCommitted = true;
                data.peakAirY = botLoc.getY();
                Vector dropVec = targetLoc.toVector().subtract(botLoc.toVector()).setY(0);
                Vector horiz = dropVec.lengthSquared() > 0.01 ? dropVec.normalize().multiply(0.32) : new Vector(0, 0, 0);
                bot.setVelocity(new Vector(horiz.getX(), -0.78, horiz.getZ()));
            }
        }
    }

    private void ensureElytraEquipped(Zombie bot, NullBot data) {
        if (data.wearingElytra || bot.getEquipment() == null || data.storedElytra == null) return;
        bot.getEquipment().setChestplate(data.storedElytra.clone());
        data.wearingElytra = true;
    }

    private void ensureChestplateEquipped(Zombie bot, NullBot data) {
        if (!data.wearingElytra || bot.getEquipment() == null) return;
        bot.getEquipment().setChestplate(cloneOrNull(data.storedChestplate));
        data.wearingElytra = false;
    }

    private final class CobwebTacticsEngine {
        boolean tryFairCombatCobweb(Zombie bot, LivingEntity target, NullBot data, long now) {
            if (!rulesSystem.getBoolean("combat_use_webs", true)) return false;
            if (rulesSystem.getBoolean("web_only_in_combat", true) && data.state != BotBehaviorState.COMBAT) return false;
            if (data.cobwebs <= 0 || target == null || !target.isValid() || target.isDead()) return false;

            if (now - data.targetAcquiredAtMs < data.reactionDelayMs) {
                return false;
            }

            long webCdMs = rulesSystem.getLong("web_cooldown", 12L) * 1000L;
            if (now - data.lastCobwebMs < Math.max(COBWEB_BOT_COOLDOWN_MS, webCdMs)) {
                return false;
            }
            long graceUntil = targetCobwebGraceUntilMs.getOrDefault(target.getUniqueId(), 0L);
            if (now < graceUntil) {
                return false;
            }

            double dist = bot.getLocation().distance(target.getLocation());
            if (dist < 2.4 || dist > 5.8) {
                return false;
            }

            Block feetBlock = target.getLocation().getBlock();
            Block headBlock = target.getEyeLocation().getBlock();
            if (feetBlock.getType() == Material.COBWEB || headBlock.getType() == Material.COBWEB) {
                return false;
            }
            double horizSpeedSq = target.getVelocity().clone().setY(0).lengthSquared();
            if (horizSpeedSq < 0.004 && target.isOnGround()) {
                return false;
            }

            if (ThreadLocalRandom.current().nextInt(100) >= 18) {
                data.lastCobwebMs = now - (COBWEB_BOT_COOLDOWN_MS - 1_200L);
                return false;
            }

            Location predicted = predictNextEnemySpot(bot, target, 0.32);
            if (!isValidCobwebSpot(bot.getWorld(), predicted)) {
                return false;
            }
            if (target.getLocation().distanceSquared(predicted.clone().add(0.5, 0.0, 0.5)) > 2.4 * 2.4) {
                return false;
            }

            if (!botMayChange(bot, bot.getWorld().getBlockAt(predicted), Material.COBWEB)) return false;
            if (!data.removeItem(Material.COBWEB, 1)) return false;

            data.lastCobwebMs = now;
            targetCobwebGraceUntilMs.put(target.getUniqueId(), now + COBWEB_TARGET_GRACE_MS);

            holdMaterialForAction(bot, data, Material.COBWEB, 750L, now);
            Block webBlock = bot.getWorld().getBlockAt(predicted);
            webBlock.setType(Material.COBWEB);
            bot.swingMainHand();
            data.placedCobwebLoc = webBlock.getLocation();
            data.cobwebExpireMs = now + 2_600L;
            bot.getWorld().playSound(webBlock.getLocation(), Sound.BLOCK_COBWEB_PLACE, 0.85f, 1.0f);
            return true;
        }
    }

    private final class FormationLayoutEngine {
        Map<UUID, Location> computeFormationSlots(Location leaderLoc, List<NullBot> squad, Integer explicitRows) {
            Map<UUID, Location> slots = new HashMap<>();
            if (squad == null || squad.isEmpty() || leaderLoc.getWorld() == null) return slots;

            World world = leaderLoc.getWorld();
            Vector forward = getCardinalForward(leaderLoc.getYaw());
            Vector back = forward.clone().multiply(-1.0);
            Vector right = new Vector(-forward.getZ(), 0, forward.getX());

            double ruleSpacing = Math.max(1.2, rulesSystem.getDouble("formation_spacing", 2.5));
            double rowGap = Math.max(formationRowSpacing, ruleSpacing * 0.72);
            double colGap = Math.max(formationColSpacing, ruleSpacing * 0.72);

            List<NullBot> macers = new ArrayList<>();
            List<NullBot> meBots = new ArrayList<>();
            List<NullBot> seBots = new ArrayList<>();
            List<NullBot> soldiers = new ArrayList<>();

            for (NullBot b : squad) {
                switch (b.role) {
                    case MACERS -> macers.add(b);
                    case ME -> meBots.add(b);
                    case SE -> seBots.add(b);
                    case SOLDIER -> soldiers.add(b);
                }
            }

            int totalCount = squad.size();
            int baseCols;
            if (explicitRows != null && explicitRows >= 1) {
                baseCols = Math.max(1, (int) Math.ceil((double) totalCount / explicitRows));
            } else if (totalCount >= 80) {
                baseCols = 8;
            } else if (totalCount >= 35) {
                baseCols = 4;
            } else {
                baseCols = Math.min(COMBAT_GROUP_UNIT_SIZE, Math.max(1, totalCount));
            }

            double currentBackOffset = Math.max(formationBackDistance, ruleSpacing);

            List<List<NullBot>> combatGroups = List.of(macers, meBots, seBots);
            for (List<NullBot> group : combatGroups) {
                if (group.isEmpty()) continue;
                int groupCols = Math.min(COMBAT_GROUP_UNIT_SIZE, Math.max(1, Math.min(baseCols, group.size())));
                int groupRows = (int) Math.ceil((double) group.size() / groupCols);

                for (int i = 0; i < group.size(); i++) {
                    int r = i / groupCols;
                    int c = i % groupCols;
                    int rowSize = Math.min(groupCols, group.size() - r * groupCols);
                    double centeredCol = c - (rowSize - 1) / 2.0;

                    Location pos = leaderLoc.clone()
                            .add(back.clone().multiply(currentBackOffset + r * rowGap))
                            .add(right.clone().multiply(centeredCol * colGap));
                    pos.setY(resolveGroundY(world, pos.getX(), pos.getZ(), leaderLoc.getY()));
                    slots.put(group.get(i).botId, pos);
                }
                currentBackOffset += groupRows * rowGap + 1.2;
            }

            if (!soldiers.isEmpty()) {
                int soldierCols;
                if (totalCount >= 80) soldierCols = 8;
                else if (totalCount >= 35) soldierCols = 4;
                else soldierCols = Math.max(1, Math.min(4, soldiers.size()));

                int soldierRows = (int) Math.ceil((double) soldiers.size() / soldierCols);
                for (int i = 0; i < soldiers.size(); i++) {
                    int r = i / soldierCols;
                    int c = i % soldierCols;
                    int rowSize = Math.min(soldierCols, soldiers.size() - r * soldierCols);
                    double centeredCol = c - (rowSize - 1) / 2.0;

                    Location pos = leaderLoc.clone()
                            .add(back.clone().multiply(currentBackOffset + r * rowGap))
                            .add(right.clone().multiply(centeredCol * colGap));
                    pos.setY(resolveGroundY(world, pos.getX(), pos.getZ(), leaderLoc.getY()));
                    slots.put(soldiers.get(i).botId, pos);
                }
            }

            return slots;
        }
    }

    private final class NullBotBrain {
        final TradeDecisionEngine tradeDecisionEngine = new TradeDecisionEngine();
        final ResourceExchange resourceExchange = new ResourceExchange();
        final AutonomousTrading autonomousTrading = new AutonomousTrading(tradeDecisionEngine, resourceExchange);
        final BattleResourceTransfer battleResourceTransfer = new BattleResourceTransfer(tradeDecisionEngine, resourceExchange);

        final PositionEvaluator positionEvaluator = new PositionEvaluator();
        final CombatMovementPlanner combatMovementPlanner = new CombatMovementPlanner(positionEvaluator);
        final EnderPearlDecisionEngine enderPearlDecisionEngine = new EnderPearlDecisionEngine(positionEvaluator);
        final CombatDiscipline combatDiscipline = new CombatDiscipline(enderPearlDecisionEngine, combatMovementPlanner);
        final RetreatCommandProcessor retreatCommandProcessor = new RetreatCommandProcessor();

        private void emergencyCombatRecovery(Zombie bot, NullBot data, long now) {
            if (data.tacticalFormation != TacticalFormationMode.NONE || data.isStopped()
                    || data.state != BotBehaviorState.COMBAT || data.currentTargetId == null) {
                data.emergencyWatchLocation = bot.getLocation().clone();
                data.emergencyWatchSinceMs = now;
                return;
            }
            Location current = bot.getLocation();
            if (data.emergencyWatchLocation == null
                    || !data.emergencyWatchLocation.getWorld().equals(current.getWorld())
                    || data.emergencyWatchLocation.distanceSquared(current) > 0.36) {
                data.emergencyWatchLocation = current.clone();
                data.emergencyWatchSinceMs = now;
                return;
            }
            if (data.emergencyWatchSinceMs == 0L) data.emergencyWatchSinceMs = now;
            if (now - data.emergencyWatchSinceMs < 6500L || now - data.lastEmergencyRecoveryMs < 8000L) return;
            Entity targetEntity = Bukkit.getEntity(data.currentTargetId);
            if (!(targetEntity instanceof LivingEntity target) || !canBotAttackEntity(target, data.ownerId)) {
                data.currentTargetId = null;
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                data.emergencyWatchSinceMs = now;
                return;
            }
            // Снимаем только зависший путь/локальную AI-активацию. Цель, экипировка,
            // здоровье, приказ лидера и прочие состояния не сбрасываются.
            bot.getPathfinder().stopPathfinding();
            bot.setAI(true);
            bot.setTarget(null);
            data.targetAcquiredAtMs = Math.min(data.targetAcquiredAtMs, now - data.reactionDelayMs);
            data.lastAttackMs = 0L;
            data.lastPathMs = 0L;
            data.lastEmergencyRecoveryMs = now;
            data.emergencyWatchSinceMs = now;
            data.recordAction("Аварийное восстановление боевого AI без сброса приказа");
        }

        void tickBot(Zombie bot, Player owner, NullBot data, long now) {
            emergencyCombatRecovery(bot, data, now);
            if (data.chargingBow) {
                if (stepBowChargeAndShoot(bot, data, now)) {
                    return;
                }
            }

            if (data.isStopped() || rulesSystem.getBoolean("bots_hold_position", false)) {
                bot.setGliding(false);
                data.flightMode = null;
                cancelAppleEating(bot, data);
                releaseHeldActionItem(bot, data);
                data.currentTargetId = null;
                data.diggingToBase = false;
                data.retreatActive = false;
                data.state = data.isStopped() ? BotBehaviorState.MANUAL_STOP : data.state;
                haltBot(bot);
                bot.setTarget(null);
                if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                    lookDirectlyAtOwner(bot, owner);
                }
                return;
            }

            if (data.retreatActive && rulesSystem.getBoolean("combat_retreat", true)) {
                bot.setGliding(false);
                data.flightMode = null;
                combatDiscipline.stepRetreat(bot, owner, data, now);
                return;
            }

            if (hasLowDurabilityArmor(bot) && data.xpBottles > 0 && (now - data.lastXpBottleMs >= XP_BOTTLE_COOLDOWN_MS)) {
                throwXpBottleUnderBot(bot, data, now);
            }
            useCombatPotions(bot, data, now);

            if (data.diggingToBase) {
                processDiggingToBase(bot, data, now);
                return;
            }

            // В режиме боевой готовности заранее замечаем падающего сверху противника
            // с мейсером. Это лишь ранняя реакция/выбор цели, а не гарантия блокировки удара.
            LivingEntity fallingMaceThreat = findFallingMaceThreat(bot, data);
            if (fallingMaceThreat != null && data.tacticalFormation == TacticalFormationMode.NONE) {
                data.lastMaceThreatMs = now;
                if (data.currentTargetId == null) {
                    data.currentTargetId = fallingMaceThreat.getUniqueId();
                    data.targetAcquiredAtMs = now;
                    data.reactionDelayMs = hardcoreMode.isActive() ? 80L : 140L;
                    data.state = BotBehaviorState.COMBAT;
                    data.recordAction("Обнаружена угроза мейсера сверху");
                }
            }

            LivingEntity target = resolveValidTarget(bot, data);
            if (target == null && data.lastDamageTakenMs > 0L && now - data.lastDamageTakenMs <= 4500L
                    && data.tacticalFormation == TacticalFormationMode.NONE) {
                target = findCounterattackTarget(bot, data);
                if (target != null) {
                    data.currentTargetId = target.getUniqueId();
                    data.targetAcquiredAtMs = now;
                    data.reactionDelayMs = hardcoreMode.isActive() ? 80L : 120L;
                    data.state = BotBehaviorState.COMBAT;
                    data.recordAction("Контратака: обнаружен противник впереди или сбоку");
                }
            }
            if (target == null && (hardcoreMode.isActive() || rulesSystem.getBoolean("combat_auto_target", false))) {
                target = fighterAI.findHostileTarget(bot, data);
                if (target != null) {
                    data.targetAcquiredAtMs = now;
                    long baseDelay = hardcoreMode.isActive() ? 90L : rulesSystem.getLong("reaction_delay", 350L);
                    long randDelay = hardcoreMode.isActive() ? 35L : rulesSystem.getLong("reaction_randomness", 150L);
                    data.reactionDelayMs = Math.max(50L, baseDelay + (randDelay > 0 ? ThreadLocalRandom.current().nextLong(0, randDelay + 1L) : 0L));
                }
            }

            if (target != null && rulesSystem.getBoolean("bots_cooperate", true)) {
                battleResourceTransfer.stepBattleExchange(bot, target, data, now);
            }

            double maxHp = resolveMaxHealth(bot);
            double healRatio = hardcoreMode.isActive() ? 0.55 : 0.42;
            double healLimit = maxHp * healRatio;
            double criticalHp = maxHp * 0.25;
            boolean cooldownReady = (now - data.lastAppleAteMs) >= APPLE_REUSE_COOLDOWN_MS;
            boolean shouldEatApple = rulesSystem.getBoolean("combat_eat_golden_apples", true)
                    && data.goldenApples > 0
                    && (data.eatingApple || (bot.getHealth() < healLimit && (cooldownReady || bot.getHealth() <= criticalHp)));

            if (shouldEatApple && bot.isOnGround()) {
                processAppleEating(bot, target, data, now);
                return;
            } else {
                cancelAppleEating(bot, data);
            }

            if (target != null && canBotAttackEntity(target, data.ownerId)) {
                data.currentTargetId = target.getUniqueId();
                data.state = BotBehaviorState.COMBAT;
                bot.setAI(true);
                combatDiscipline.stepDisciplinedCombat(bot, owner, target, data, now);
                return;
            } else {
                data.currentTargetId = null;
                data.diveMaceCommitted = false;
                if (bot.isGliding() && data.flightMode != FlightMode.FORMATION) {
                    bot.setGliding(false);
                    data.flightMode = null;
                }
                if (data.state == BotBehaviorState.COMBAT) {
                    releaseHeldActionItem(bot, data);
                    data.recordAction("Завершил бой и возвращается в строй");
                    data.state = BotBehaviorState.FOLLOW;
                    if (owner != null && owner.isOnline()) {
                        followOwnerInNeatRows(bot, owner, data, now);
                        return;
                    }
                }
            }

            if (owner == null || !owner.isOnline() || owner.isDead()) {
                if (data.freeMode || hardcoreMode.isActive()) {
                    stepCivilizationAutonomous(bot, null, data, now);
                } else {
                    releaseHeldActionItem(bot, data);
                    haltBot(bot);
                }
                return;
            }

            if (data.freeMode) {
                // В свободном режиме бот автономен: присутствие лидера рядом
                // не превращает его в сопровождающего и не останавливает работу.
                data.state = BotBehaviorState.FREE;
                stepCivilizationAutonomous(bot, owner, data, now);
            } else {
                if (data.activeCivilTask != null && data.activeCivilTask.leaderDirected) {
                    stepDirectedCivilTask(bot, owner, data, now);
                } else if (data.stayInBase) {
                    data.freeMode = true;
                    data.state = BotBehaviorState.FREE;
                    stepCivilizationAutonomous(bot, owner, data, now);
                } else {
                    releaseHeldActionItem(bot, data);
                    followOwnerInNeatRows(bot, owner, data, now);
                }
            }
        }

        void tryInitiateCrowdBowVolley(long now) {
            List<ArcherUnit> shooters = new ArrayList<>();
            LivingEntity commonTarget = null;
            boolean isHardcore = hardcoreMode.isActive();
            long minBowCooldown = isHardcore ? BOW_HARDCORE_COOLDOWN_MS : BOW_NORMAL_COOLDOWN_MS;

            for (NullBot b : activeBots.values()) {
                if (b.isStopped() || b.retreatActive || b.arrows <= 0 || b.role != NullRole.SOLDIER) continue;
                if (now - b.lastBowShotMs < minBowCooldown) continue;
                Entity e = Bukkit.getEntity(b.botId);
                if (!(e instanceof Zombie z) || !z.isValid() || z.isDead()) continue;
                LivingEntity t = resolveValidTarget(z, b);
                if (t == null && isHardcore) {
                    t = fighterAI.findHostileTarget(z, b);
                }
                if (t != null && canBotAttackEntity(t, b.ownerId)
                        && z.hasLineOfSight(t)
                        && z.getLocation().distanceSquared(t.getLocation()) <= 24.0 * 24.0) {
                    shooters.add(new ArcherUnit(z, b));
                    if (commonTarget == null) commonTarget = t;
                }
            }
            if (shooters.size() < 2 || commonTarget == null || ThreadLocalRandom.current().nextInt(100) >= 25) return;

            lastCrowdVolleyMs = now;
            NullBot leaderBot = shooters.get(0).data();
            String cipher = digitalEncoder.encodeCrowdVolley(leaderBot, shooters.size());
            sendLeaderFeed(leaderBot, "[" + cipher + "] СТРЕЛЯЕМ ТОЛПОЙ по " + commonTarget.getName() + "!", now);

            for (ArcherUnit unit : shooters) {
                beginBowCharge(unit.bot(), unit.data(), commonTarget, true, now);
            }
        }

        void beginBowCharge(Zombie bot, NullBot data, LivingEntity target, boolean crowdVolley, long now) {
            if (data.arrows <= 0 || target == null || !canBotAttackEntity(target, data.ownerId)) return;
            data.chargingBow = true;
            data.bowChargeStartMs = now;
            data.bowTargetId = target.getUniqueId();
            data.crowdVolleyActive = crowdVolley;
            holdItemForAction(bot, data, new ItemStack(Material.BOW, 1), BOW_CHARGE_DURATION_MS + 600L, now);
            Vector dir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
            if (dir.lengthSquared() > 0.001) {
                Location lookAt = bot.getLocation().clone().setDirection(dir);
                bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
            }
            bot.swingMainHand();
        }

        boolean stepBowChargeAndShoot(Zombie bot, NullBot data, long now) {
            Entity rawTarget = data.bowTargetId != null ? Bukkit.getEntity(data.bowTargetId) : null;
            if (!(rawTarget instanceof LivingEntity target)
                    || !canBotAttackEntity(target, data.ownerId)
                    || !target.getWorld().equals(bot.getWorld())
                    || !bot.hasLineOfSight(target)
                    || data.arrows <= 0) {
                data.chargingBow = false;
                data.crowdVolleyActive = false;
                releaseHeldActionItem(bot, data);
                return false;
            }

            Vector dir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
            if (dir.lengthSquared() > 0.001) {
                Location lookAt = bot.getLocation().clone().setDirection(dir);
                bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
            }

            long elapsed = now - data.bowChargeStartMs;
            if (elapsed < BOW_CHARGE_DURATION_MS) {
                return true;
            }

            data.arrows--;
            data.lastBowShotMs = now;
            data.chargingBow = false;
            data.crowdVolleyActive = false;

            Location eye = bot.getEyeLocation();
            Vector aim = target.getEyeLocation().toVector().subtract(eye.toVector());
            if (aim.lengthSquared() < 0.0001) {
                releaseHeldActionItem(bot, data);
                return false;
            }
            double horizDist = Math.hypot(aim.getX(), aim.getZ());
            Vector vel = aim.normalize().add(new Vector(0, horizDist * 0.015, 0)).normalize().multiply(2.4);
            Location lookAt = bot.getLocation().clone().setDirection(vel);
            bot.setRotation(lookAt.getYaw(), lookAt.getPitch());

            Arrow arrow = bot.launchProjectile(Arrow.class, vel);
            arrow.setShooter(bot);
            arrow.setDamage(hardcoreMode.isActive() ? 4.5 : 2.5);
            arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
            bot.swingMainHand();
            bot.getWorld().playSound(eye, Sound.ENTITY_ARROW_SHOOT, 0.9f, 1.05f);
            releaseHeldActionItem(bot, data);
            return false;
        }
    }

    private final class TradeDecisionEngine {
        double itemValueForProfession(NullBot bot, Material mat) {
            if (mat == null) return 1.0;
            Profession prof = bot.getEffectiveProfession();
            double base = switch (mat) {
                case GOLDEN_APPLE -> 9.0;
                case ENDER_PEARL -> 7.5;
                case WIND_CHARGE -> 7.5;
                case FIREWORK_ROCKET -> 7.0;
                case COBWEB -> 6.5;
                case ARROW -> 5.5;
                case BOW -> 6.0;
                case BREAD -> 5.0;
                case IRON_INGOT, RAW_IRON -> 5.5;
                case COBBLESTONE, END_STONE -> 3.5;
                case OAK_PLANKS, OAK_LOG -> 3.5;
                case COAL -> 3.0;
                case TNT, FLINT_AND_STEEL -> 6.0;
                case EXPERIENCE_BOTTLE -> 4.5;
                case TOTEM_OF_UNDYING -> 10.0;
                default -> 2.5;
            };
            double mult = switch (prof) {
                case BUILDERS -> (mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS || mat == Material.OAK_LOG || mat == Material.END_STONE) ? 1.8 : 0.85;
                case GATHERERS -> (mat == Material.BREAD || mat == Material.COAL || mat == Material.RAW_IRON) ? 1.7 : 1.0;
                case FIGHTERS -> (mat == Material.ARROW || mat == Material.BOW || mat == Material.GOLDEN_APPLE || mat == Material.WIND_CHARGE || mat == Material.FIREWORK_ROCKET || mat == Material.ENDER_PEARL || mat == Material.TOTEM_OF_UNDYING) ? 1.85 : 0.8;
                case RAIDERS -> (mat == Material.TNT || mat == Material.FLINT_AND_STEEL || mat == Material.COBBLESTONE) ? 1.75 : 0.9;
            };
            int current = bot.getItemCount(mat);
            double scarcityFactor = current <= 2 ? 1.65 : (current <= 8 ? 1.25 : (current >= 32 ? 0.55 : 1.0));
            return base * mult * scarcityFactor;
        }

        List<Material> detectUrgentNeeds(NullBot bot) {
            List<Material> needs = new ArrayList<>();
            if (bot.goldenApples <= 6) needs.add(Material.GOLDEN_APPLE);
            if ((bot.role == NullRole.MACERS || bot.role == NullRole.ME || bot.role == NullRole.SE) && bot.windCharges <= 6) {
                needs.add(Material.WIND_CHARGE);
            }
            if ((bot.role == NullRole.ME || bot.role == NullRole.SE) && bot.fireworks <= 5) {
                needs.add(Material.FIREWORK_ROCKET);
            }
            if (bot.getItemCount(Material.BREAD) <= 4) needs.add(Material.BREAD);
            if (bot.enderPearls <= 2) needs.add(Material.ENDER_PEARL);
            if (bot.cobwebs <= 3) needs.add(Material.COBWEB);
            if (bot.role == NullRole.SOLDIER && bot.arrows <= 8) needs.add(Material.ARROW);

            switch (bot.getEffectiveProfession()) {
                case BUILDERS -> {
                    if (bot.getItemCount(Material.COBBLESTONE) < 16) needs.add(Material.COBBLESTONE);
                    if (bot.getItemCount(Material.OAK_PLANKS) < 16) needs.add(Material.OAK_PLANKS);
                }
                case RAIDERS -> {
                    if (bot.getItemCount(Material.TNT) < 2) needs.add(Material.TNT);
                    if (bot.getItemCount(Material.FLINT_AND_STEEL) < 1) needs.add(Material.FLINT_AND_STEEL);
                }
                case GATHERERS -> {
                    if (bot.getItemCount(Material.COAL) < 8) needs.add(Material.COAL);
                    if (bot.getItemCount(Material.RAW_IRON) < 6) needs.add(Material.RAW_IRON);
                }
                case FIGHTERS -> {
                    if (bot.arrows <= 10) needs.add(Material.ARROW);
                }
            }
            return needs;
        }

        TradeProposal buildProposal(NullBot requester, NullBot supplier, Material desiredMat, boolean inCombat) {
            int desiredAmt = Math.min(8, Math.max(1, desiredMat == Material.GOLDEN_APPLE || desiredMat == Material.ENDER_PEARL ? 2 : 4));
            Map<Material, Integer> offered = new LinkedHashMap<>();
            Map<Material, Integer> requested = Map.of(desiredMat, desiredAmt);
            ExchangeKind kind = ExchangeKind.MUTUAL_AID;

            if (requester.activeCivilTask != null && requester.activeCivilTask.leaderDirected && !inCombat) {
                kind = ExchangeKind.TEMPORARY_TASK_SUPPLY;
                return new TradeProposal(requester.botId, supplier.botId, kind, offered, requested, true, false);
            }

            List<Material> candidates = new ArrayList<>();
            for (Material m : TRADEABLE_POOL) {
                if (m != desiredMat && requester.getAvailableToShare(m) > 0) {
                    candidates.add(m);
                }
            }
            candidates.sort(Comparator.comparingDouble(m -> itemValueForProfession(requester, m)));

            if (candidates.isEmpty()) {
                return new TradeProposal(requester.botId, supplier.botId, ExchangeKind.MUTUAL_AID, offered, requested, false, false);
            }

            Material bestOfferMat = candidates.get(0);
            int availableOffer = requester.getAvailableToShare(bestOfferMat);
            double unitReqVal = itemValueForProfession(supplier, desiredMat) * desiredAmt;
            double unitOfferVal = Math.max(0.5, itemValueForProfession(supplier, bestOfferMat));
            int offerAmt = Math.min(availableOffer, Math.max(1, (int) Math.ceil(unitReqVal / unitOfferVal)));

            offered.put(bestOfferMat, offerAmt);
            if (bestOfferMat == Material.BREAD) kind = ExchangeKind.RESOURCE_FOR_FOOD;
            else if (bestOfferMat == Material.ARROW || bestOfferMat == Material.BOW || bestOfferMat == Material.GOLDEN_APPLE) kind = ExchangeKind.RESOURCE_FOR_GEAR;
            else kind = ExchangeKind.ITEM_FOR_ITEM;

            return new TradeProposal(requester.botId, supplier.botId, kind, offered, requested, false, false);
        }

        boolean evaluateProposal(NullBot responder, TradeProposal proposal, boolean inCombat) {
            if (inCombat && proposal.kind == ExchangeKind.TEMPORARY_TASK_SUPPLY) {
                return responder.getAvailableToShare(proposal.requestedItems().keySet().iterator().next()) > 0;
            }
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                if (responder.getAvailableToShare(req.getKey()) < req.getValue()) {
                    return false;
                }
            }
            if (proposal.offeredItems().isEmpty()) {
                return !inCombat && responder.getItemCount(Material.BREAD) >= 6;
            }
            double reqScore = 0.0;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                reqScore += itemValueForProfession(responder, req.getKey()) * req.getValue();
            }
            double offerScore = 0.0;
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                offerScore += itemValueForProfession(responder, off.getKey()) * off.getValue();
            }
            double threshold = inCombat ? 0.55 : 0.75;
            return offerScore >= reqScore * threshold;
        }
    }

    private final class ResourceExchange {
        boolean executeTrade(Zombie proposerEntity, NullBot proposer, Zombie targetEntity, NullBot target, TradeProposal proposal, long now) {
            if (!nullBotBrain.tradeDecisionEngine.evaluateProposal(target, proposal, false)) {
                return false;
            }
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                if (!target.removeItem(req.getKey(), req.getValue())) return false;
            }
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                if (!proposer.removeItem(off.getKey(), off.getValue())) {
                    reqRollback(target, proposal.requestedItems());
                    return false;
                }
            }
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                proposer.addBackpackItem(req.getKey(), req.getValue());
                if (proposal.temporaryLoan) {
                    proposer.loanedItems.put(req.getKey(), proposer.loanedItems.getOrDefault(req.getKey(), 0) + req.getValue());
                }
            }
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                target.addBackpackItem(off.getKey(), off.getValue());
            }

            if (proposerEntity != null && targetEntity != null) {
                proposerEntity.swingMainHand();
                targetEntity.swingMainHand();
                proposerEntity.getWorld().playSound(proposerEntity.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.7f, 1.15f);
            }

            String reqSummary = formatItemsMap(proposal.requestedItems());
            String offSummary = proposal.offeredItems().isEmpty() ? "взаимопомощь" : formatItemsMap(proposal.offeredItems());
            DigitalPacket offerPkt = digitalEncoder.encodeTradeOffer(proposer, target, proposal);
            DigitalPacket acceptPkt = digitalEncoder.encodeTradeAccept(target, proposer, proposal);
            sendLeaderFeed(proposer, "[" + offerPkt.numericCipher() + "] предлагает " + target.personaName + ": отдаёт " + offSummary + " за " + reqSummary + ".", now);
            sendLeaderFeed(target, "[" + acceptPkt.numericCipher() + "] принял обмен с " + proposer.personaName + " (" + proposal.kind.name() + ").", now);
            return true;
        }

        private void reqRollback(NullBot target, Map<Material, Integer> taken) {
            for (Map.Entry<Material, Integer> e : taken.entrySet()) {
                target.addBackpackItem(e.getKey(), e.getValue());
            }
        }

        private String formatItemsMap(Map<Material, Integer> items) {
            if (items.isEmpty()) return "ничего";
            return items.entrySet().stream()
                    .map(e -> e.getValue() + "x " + e.getKey().name().toLowerCase(Locale.ROOT).replace('_', ' '))
                    .collect(Collectors.joining(", "));
        }
    }

    private final class AutonomousTrading {
        private final TradeDecisionEngine decisionEngine;
        private final ResourceExchange exchange;

        AutonomousTrading(TradeDecisionEngine decisionEngine, ResourceExchange exchange) {
            this.decisionEngine = decisionEngine;
            this.exchange = exchange;
        }

        void stepAutonomousTrade(Zombie bot, NullBot data, long now) {
            if (!rulesSystem.getBoolean("bots_cooperate", true)) return;
            if (now - data.lastTradeMs < TRADE_COOLDOWN_MS) return;

            List<Material> needs = decisionEngine.detectUrgentNeeds(data);
            if (needs.isEmpty()) return;

            for (NullBot peerData : activeBots.values()) {
                if (peerData.botId.equals(data.botId) || peerData.isStopped()) continue;
                Entity rawPeer = Bukkit.getEntity(peerData.botId);
                if (!(rawPeer instanceof Zombie peerBot) || !peerBot.isValid() || peerBot.isDead()) continue;
                if (!peerBot.getWorld().equals(bot.getWorld())) continue;
                if (bot.getLocation().distanceSquared(peerBot.getLocation()) > 8.0 * 8.0) continue;

                for (Material need : needs) {
                    if (data.deniedMaterialsThisCycle.contains(need)) continue;
                    if (peerData.getAvailableToShare(need) >= 2) {
                        data.lastTradeMs = now;
                        peerData.lastTradeMs = now;
                        TradeProposal proposal = decisionEngine.buildProposal(data, peerData, need, false);
                        boolean ok = exchange.executeTrade(bot, data, peerBot, peerData, proposal, now);
                        if (!ok) {
                            data.deniedMaterialsThisCycle.add(need);
                            DigitalPacket denyPkt = digitalEncoder.encodeDeny(peerData, data, need, "нехватка запаса");
                            sendLeaderFeed(peerData, "[" + denyPkt.numericCipher() + "] отказал " + data.personaName + " по " + need.name().toLowerCase(Locale.ROOT) + ".", now);
                        }
                        return;
                    }
                }
            }
        }
    }

    private final class BattleResourceTransfer {
        private final TradeDecisionEngine decisionEngine;
        private final ResourceExchange exchange;

        BattleResourceTransfer(TradeDecisionEngine decisionEngine, ResourceExchange exchange) {
            this.decisionEngine = decisionEngine;
            this.exchange = exchange;
        }

        void stepBattleExchange(Zombie bot, LivingEntity target, NullBot data, long now) {
            if (now - data.lastRequestMs < REQUEST_COOLDOWN_MS) return;

            Material urgentBattleMat = null;
            if (data.goldenApples <= 2) urgentBattleMat = Material.GOLDEN_APPLE;
            else if ((data.role == NullRole.MACERS || data.role == NullRole.ME || data.role == NullRole.SE) && data.windCharges <= 2) urgentBattleMat = Material.WIND_CHARGE;
            else if ((data.role == NullRole.ME || data.role == NullRole.SE) && data.fireworks <= 2) urgentBattleMat = Material.FIREWORK_ROCKET;
            else if (data.cobwebs <= 1) urgentBattleMat = Material.COBWEB;
            else if (data.enderPearls <= 1) urgentBattleMat = Material.ENDER_PEARL;
            else if (data.role == NullRole.SOLDIER && data.arrows <= 4) urgentBattleMat = Material.ARROW;

            if (urgentBattleMat == null || data.deniedMaterialsThisCycle.contains(urgentBattleMat)) return;

            for (NullBot allyData : activeBots.values()) {
                if (allyData.botId.equals(data.botId) || allyData.isStopped()) continue;
                if (allyData.getAvailableToShare(urgentBattleMat) < 2) continue;
                Entity rawAlly = Bukkit.getEntity(allyData.botId);
                if (!(rawAlly instanceof Zombie allyBot) || !allyBot.isValid() || allyBot.isDead()) continue;
                if (!allyBot.getWorld().equals(bot.getWorld())) continue;

                double distSq = bot.getLocation().distanceSquared(allyBot.getLocation());
                if (distSq > 9.0 * 9.0) {
                    if (allyData.currentTargetId == null && !allyData.isStopped()) {
                        allyBot.setAI(true);
                        moveBotToward(allyBot, bot.getLocation(), 0.36);
                    }
                    continue;
                }

                data.lastRequestMs = now;
                allyData.lastTradeMs = now;
                TradeProposal proposal = decisionEngine.buildProposal(data, allyData, urgentBattleMat, true);
                boolean transferred = exchange.executeTrade(allyBot, allyData, bot, data, proposal, now);
                if (!transferred) {
                    data.deniedMaterialsThisCycle.add(urgentBattleMat);
                }
                return;
            }
        }
    }

    private final class ResourceTransfer {
        boolean deliverTaskItemsToLeader(Zombie bot, NullBot data, Player owner, Material focusMaterial, long now) {
            if (owner == null || !owner.isOnline() || owner.isDead() || !owner.getWorld().equals(bot.getWorld())) {
                return false;
            }
            double distSq = bot.getLocation().distanceSquared(owner.getLocation());
            if (distSq > 3.5 * 3.5) {
                bot.setAI(true);
                moveBotToward(bot, owner.getLocation(), 0.34);
                return false;
            }
            stopHorizontalVelocity(bot);
            int transferredTotal = 0;
            if (focusMaterial != null && data.getItemCount(focusMaterial) > 0) {
                int amt = data.getItemCount(focusMaterial);
                if (data.removeItem(focusMaterial, amt)) {
                    giveItemsToPlayer(owner, focusMaterial, amt);
                    transferredTotal += amt;
                }
            }
            for (Map.Entry<Material, Integer> loan : new ArrayList<>(data.loanedItems.entrySet())) {
                int amt = Math.min(data.getItemCount(loan.getKey()), loan.getValue());
                if (amt > 0 && data.removeItem(loan.getKey(), amt)) {
                    giveItemsToPlayer(owner, loan.getKey(), amt);
                    transferredTotal += amt;
                }
            }
            data.loanedItems.clear();
            if (transferredTotal > 0) {
                bot.swingMainHand();
                owner.playSound(owner.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.1f);
            }
            return true;
        }

        private void giveItemsToPlayer(Player player, Material mat, int amount) {
            int left = amount;
            while (left > 0) {
                int stack = Math.min(mat.getMaxStackSize(), left);
                var overflow = player.getInventory().addItem(new ItemStack(mat, stack));
                if (!overflow.isEmpty()) {
                    overflow.values().forEach(rem -> player.getWorld().dropItemNaturally(player.getLocation(), rem));
                }
                left -= stack;
            }
        }
    }

    private final class ItemPickup {
        void stepPickup(Zombie bot, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 350L) return;
            World world = bot.getWorld();
            for (Entity e : world.getNearbyEntities(bot.getLocation(), 5.0, 3.0, 5.0)) {
                if (!(e instanceof Item itemEntity) || !itemEntity.isValid() || itemEntity.isDead()) continue;
                ItemStack stack = itemEntity.getItemStack();
                Material mat = stack.getType();
                if (!isUsefulPickupMaterial(data, mat)) continue;

                double dSq = bot.getLocation().distanceSquared(itemEntity.getLocation());
                if (dSq > 1.8 * 1.8) {
                    bot.setAI(true);
                    moveBotToward(bot, itemEntity.getLocation(), 0.32);
                    return;
                }
                int amt = stack.getAmount();
                if (data.addBackpackItem(mat, amt)) {
                    itemEntity.remove();
                    bot.swingMainHand();
                    world.playSound(bot.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.2f);
                    data.recordAction("Подобрал " + amt + "x " + mat.name().toLowerCase(Locale.ROOT));
                    return;
                }
            }
        }

        private boolean isUsefulPickupMaterial(NullBot data, Material mat) {
            if (mat == null || mat.isAir() || isShulkerBox(new ItemStack(mat, 1))) return false;
            return switch (mat) {
                case GOLDEN_APPLE, COBWEB, EXPERIENCE_BOTTLE, END_STONE, ENDER_PEARL,
                     ARROW, BOW, WIND_CHARGE, FIREWORK_ROCKET, TOTEM_OF_UNDYING,
                     BREAD, COOKED_BEEF, COOKED_PORKCHOP, APPLE, CARROT, POTATO,
                     COBBLESTONE, OAK_PLANKS, OAK_LOG, SPRUCE_LOG, BIRCH_LOG,
                     RAW_IRON, IRON_INGOT, COAL, RAW_GOLD, GOLD_INGOT, DIAMOND,
                     TNT, FLINT_AND_STEEL, WHEAT, WHEAT_SEEDS, STRING, FEATHER, BONE -> true;
                default -> data.getEffectiveProfession() == Profession.GATHERERS && mat.isBlock();
            };
        }
    }

    private final class WorkWeb {
        private final EnumMap<Profession, Integer> weights = new EnumMap<>(Profession.class);

        WorkWeb() {
            weights.put(Profession.BUILDERS, 2);
            weights.put(Profession.RAIDERS, 2);
            weights.put(Profession.GATHERERS, 4);
            weights.put(Profession.FIGHTERS, 4);
        }

        void loadWeightsFromConfig(ConfigurationSection sec) {
            if (sec == null) return;
            weights.put(Profession.BUILDERS, Math.max(0, sec.getInt("builders", 2)));
            weights.put(Profession.RAIDERS, Math.max(0, sec.getInt("raiders", 2)));
            weights.put(Profession.GATHERERS, Math.max(0, sec.getInt("gatherers", 4)));
            weights.put(Profession.FIGHTERS, Math.max(0, sec.getInt("fighters", 4)));
        }

        void saveWeightsToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("work-web.professions.builders", weights.getOrDefault(Profession.BUILDERS, 2));
            cfg.set("work-web.professions.raiders", weights.getOrDefault(Profession.RAIDERS, 2));
            cfg.set("work-web.professions.gatherers", weights.getOrDefault(Profession.GATHERERS, 4));
            cfg.set("work-web.professions.fighters", weights.getOrDefault(Profession.FIGHTERS, 4));
        }

        Profession chooseProfession(int index) {
            int b = weights.getOrDefault(Profession.BUILDERS, 2);
            int r = weights.getOrDefault(Profession.RAIDERS, 2);
            int g = weights.getOrDefault(Profession.GATHERERS, 4);
            int f = weights.getOrDefault(Profession.FIGHTERS, 4);
            int total = b + r + g + f;
            if (total <= 0) return Profession.FIGHTERS;
            int slot = Math.floorMod(index, total);
            if (slot < b) return Profession.BUILDERS;
            if (slot < b + r) return Profession.RAIDERS;
            if (slot < b + r + g) return Profession.GATHERERS;
            return Profession.FIGHTERS;
        }
    }

    /**
     * Координация строительства города. Каждый бот обследует отдельную точку,
     * формирует собственное предложение; после общего обсуждения план показывается лидеру.
     * Строительство начинается только после явного одобрения лидера.
     */
    /**
     * Lightweight village governance. This is a deterministic NPC simulation,
     * not a language model: decisions are selected from bounded proposals and
     * always require the real leader's approval for consequential changes.
     */
    /**
     * Persistent village operations: rotating gate guards, a diamond shop backed by
     * a real virtual warehouse, miner revenue sharing, and scheduled social meetings.
     * NPC decisions are bounded and cannot override the real server leader.
     */
    private final class VillageLifeSystem {
        private final Map<Material, Integer> warehouse = new EnumMap<>(Material.class);
        private final Map<UUID, Long> botWages = new HashMap<>();
        private final Map<Material, Integer> prices = new EnumMap<>(Material.class);
        private final Map<UUID, Long> lastDeposit = new HashMap<>();
        private final Set<UUID> meetingParticipants = new HashSet<>();
        private UUID guardA;
        private UUID guardB;
        private UUID activeGuard;
        private long nextGuardSwap;
        private long nextMeetingAt;
        private long meetingEndsAt;
        private long nextDepositAt;
        private long villageTreasuryDiamonds;
        private int wagePercent = 25;
        private long socialCycle;
        private Location meetingCenter;

        void loadFromConfig(ConfigurationSection ignored) {
            warehouse.clear(); botWages.clear(); prices.clear();
            ConfigurationSection stock = getConfig().getConfigurationSection("village.economy.stock");
            if (stock != null) for (String key : stock.getKeys(false)) {
                Material m = Material.matchMaterial(key);
                if (m != null && m.isItem()) warehouse.put(m, Math.max(0, stock.getInt(key)));
            }
            ConfigurationSection wages = getConfig().getConfigurationSection("village.economy.bot-wages");
            if (wages != null) for (String key : wages.getKeys(false)) {
                try { botWages.put(UUID.fromString(key), Math.max(0L, wages.getLong(key))); } catch (IllegalArgumentException ignoredId) { }
            }
            ConfigurationSection priceSection = getConfig().getConfigurationSection("village.economy.prices");
            if (priceSection != null) for (String key : priceSection.getKeys(false)) {
                Material m = Material.matchMaterial(key);
                if (m != null && m.isItem()) prices.put(m, Math.max(1, priceSection.getInt(key)));
            }
            setDefaultPrice(Material.BREAD, 1); setDefaultPrice(Material.OAK_PLANKS, 2);
            setDefaultPrice(Material.COBBLESTONE, 1); setDefaultPrice(Material.STONE_BRICKS, 3);
            setDefaultPrice(Material.IRON_INGOT, 8); setDefaultPrice(Material.COAL, 2);
            setDefaultPrice(Material.WHEAT, 1); setDefaultPrice(Material.CARROT, 2);
            setDefaultPrice(Material.POTATO, 2); setDefaultPrice(Material.TORCH, 1);
            villageTreasuryDiamonds = Math.max(0L, getConfig().getLong("village.economy.treasury-diamonds", 0L));
            wagePercent = getConfig().getInt("village.economy.miner-wage-percent", 25);
            if (wagePercent != 25 && wagePercent != 50) wagePercent = 25;
            guardA = readVillageUuid("village.guard-a"); guardB = readVillageUuid("village.guard-b");
            activeGuard = readVillageUuid("village.active-guard");
            nextGuardSwap = getConfig().getLong("village.next-guard-swap", 0L);
            nextMeetingAt = getConfig().getLong("village.next-meeting-at", 0L);
            nextDepositAt = getConfig().getLong("village.next-deposit-at", 0L);
        }

        private UUID readVillageUuid(String path) {
            String raw = getConfig().getString(path, "");
            try { return raw == null || raw.isBlank() ? null : UUID.fromString(raw); }
            catch (IllegalArgumentException ex) { return null; }
        }

        private void setDefaultPrice(Material m, int price) { prices.putIfAbsent(m, price); }

        void saveToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("village.economy.stock", null);
            for (Map.Entry<Material,Integer> e : warehouse.entrySet()) cfg.set("village.economy.stock." + e.getKey().name(), e.getValue());
            cfg.set("village.economy.bot-wages", null);
            for (Map.Entry<UUID,Long> e : botWages.entrySet()) cfg.set("village.economy.bot-wages." + e.getKey(), e.getValue());
            cfg.set("village.economy.prices", null);
            for (Map.Entry<Material,Integer> e : prices.entrySet()) cfg.set("village.economy.prices." + e.getKey().name(), e.getValue());
            cfg.set("village.economy.treasury-diamonds", villageTreasuryDiamonds);
            cfg.set("village.economy.miner-wage-percent", wagePercent);
            cfg.set("village.guard-a", guardA == null ? null : guardA.toString());
            cfg.set("village.guard-b", guardB == null ? null : guardB.toString());
            cfg.set("village.active-guard", activeGuard == null ? null : activeGuard.toString());
            cfg.set("village.next-guard-swap", nextGuardSwap);
            cfg.set("village.next-meeting-at", nextMeetingAt);
            cfg.set("village.next-deposit-at", nextDepositAt);
        }

        void tick() {
            if (activeBots.isEmpty()) return;
            long now = System.currentTimeMillis();
            ensureGuardRoster();
            if (now >= nextGuardSwap) rotateGuard(now);
            if (now >= nextDepositAt) {
                processMinerDeliveries(now);
                harvestMatureVillageCrops();
                nextDepositAt = now + 30_000L;
                saveData();
            }
            if (meetingEndsAt > 0L && now >= meetingEndsAt) finishMeeting();
            if (nextMeetingAt == 0L) nextMeetingAt = now + 8L * 60_000L;
            if (now >= nextMeetingAt && meetingEndsAt == 0L) startMeeting(now);
        }

        private void ensureGuardRoster() {
            List<NullBot> eligible = activeBots.values().stream()
                    .filter(b -> { Entity e = Bukkit.getEntity(b.botId); return e instanceof Zombie z && z.isValid() && !z.isDead(); })
                    .sorted(Comparator.comparingInt(b -> b.spawnOrder)).toList();
            if (eligible.size() < 2) return;
            if (guardA == null || !activeBots.containsKey(guardA)) guardA = eligible.get(0).botId;
            if (guardB == null || !activeBots.containsKey(guardB) || guardB.equals(guardA)) guardB = eligible.get(1).botId;
        }

        private Location baseCenter() {
            Location c = null;
            if (nullCitySystem.center != null) c = nullCitySystem.center.clone();
            if (c == null && guardA != null) {
                Entity e = Bukkit.getEntity(guardA); if (e != null) c = e.getLocation().clone();
            }
            if (c == null && nullGovernanceSystem.mayor != null) {
                Entity e = Bukkit.getEntity(nullGovernanceSystem.mayor); if (e != null) c = e.getLocation().clone();
            }
            return c;
        }

        private void rotateGuard(long now) {
            ensureGuardRoster();
            if (guardA == null || guardB == null) return;
            activeGuard = guardA.equals(activeGuard) ? guardB : guardA;
            nextGuardSwap = now + 5L * 60_000L;
            NullBot onDuty = activeBots.get(activeGuard);
            NullBot offDuty = activeBots.get(guardA.equals(activeGuard) ? guardB : guardA);
            if (onDuty != null) onDuty.recordAction("Заступив на зміну охорони воріт");
            if (offDuty != null) offDuty.recordAction("Змінився на посту охорони");
        }

        boolean tickBot(Zombie bot, NullBot data, long now) {
            if (data.botId.equals(guardA) || data.botId.equals(guardB)) {
                if (meetingEndsAt > 0L && meetingParticipants.contains(data.botId)) return moveToMeeting(bot, data);
                if (data.botId.equals(activeGuard)) {
                    Location c = baseCenter();
                    if (c != null && c.getWorld().equals(bot.getWorld())) {
                        double angle = data.botId.equals(guardA) ? 0.0 : Math.PI;
                        Location post = c.clone().add(Math.cos(angle) * 18.0, 0, Math.sin(angle) * 18.0);
                        post.setY(resolveGroundY(c.getWorld(), post.getX(), post.getZ(), c.getY()));
                        if (bot.getLocation().distanceSquared(post) > 3.0 * 3.0) {
                            bot.setAI(true); moveBotToward(bot, post, 0.27);
                        } else { stopHorizontalVelocity(bot); bot.setAI(false); bot.lookAt(c.clone().add(0, 1.5, 0)); }
                        return true;
                    }
                }
            }
            if (meetingEndsAt > 0L && meetingParticipants.contains(data.botId)) return moveToMeeting(bot, data);
            return false;
        }

        private boolean moveToMeeting(Zombie bot, NullBot data) {
            if (meetingCenter == null || !meetingCenter.getWorld().equals(bot.getWorld())) return false;
            Location seat = meetingCenter.clone().add(((data.spawnOrder % 5) - 2) * 1.4, 0, ((data.spawnOrder / 5) % 3) * 1.3);
            seat.setY(resolveGroundY(seat.getWorld(), seat.getX(), seat.getZ(), meetingCenter.getY()));
            if (bot.getLocation().distanceSquared(seat) > 2.4 * 2.4) { bot.setAI(true); moveBotToward(bot, seat, 0.24); }
            else { stopHorizontalVelocity(bot); bot.setAI(false); bot.lookAt(meetingCenter.clone().add(0, 1, 0)); }
            return true;
        }

        private void startMeeting(long now) {
            Location c = baseCenter();
            if (c == null || c.getWorld() == null) { nextMeetingAt = now + 5L * 60_000L; return; }
            meetingCenter = c.clone().add(0, 0, 0);
            meetingParticipants.clear();
            for (NullBot data : activeBots.values()) {
                if (data.botId.equals(guardA) || data.botId.equals(guardB)) continue;
                Entity e = Bukkit.getEntity(data.botId);
                if (e instanceof Zombie z && z.isValid() && z.getWorld().equals(c.getWorld())) meetingParticipants.add(data.botId);
            }
            if (meetingParticipants.isEmpty()) { nextMeetingAt = now + 8L * 60_000L; return; }
            meetingEndsAt = now + 45_000L;
            socialCycle++;
            String[] topics = {"Обговорюють запаси їжі та врожай.", "Будівельники розповідають про нові будинки.", "Староста звіряє чергування та плани на завтра.", "Працівники обговорюють стан шахти та складу.", "Жителі діляться новинами з околиць."};
            String topic = topics[(int)(socialCycle % topics.length)];
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getWorld().equals(c.getWorld()) && p.getLocation().distanceSquared(c) <= 96 * 96)
                p.sendMessage(Component.text("[Село NULL] Жителі зібралися на площі. " + topic, NamedTextColor.GRAY));
            for (UUID id : meetingParticipants) { NullBot b = activeBots.get(id); if (b != null) b.recordAction("Прийшов на збори села: " + topic); }
            nextMeetingAt = now + 8L * 60_000L;
        }

        private void finishMeeting() {
            for (UUID id : meetingParticipants) {
                NullBot b = activeBots.get(id); if (b != null) b.recordAction("Завершив збори та повернувся до роботи");
            }
            meetingParticipants.clear(); meetingEndsAt = 0L; meetingCenter = null;
        }

        /**
         * Harvests only mature crops growing on farmland near the established NULL town.
         * The crop is replanted immediately, and the produce is deposited into the virtual warehouse.
         */
        private void harvestMatureVillageCrops() {
            Location center = nullCitySystem.center;
            if (center == null || center.getWorld() == null) return;
            World world = center.getWorld();
            int cx = center.getBlockX();
            int cy = center.getBlockY();
            int cz = center.getBlockZ();
            int harvestedBlocks = 0;
            final int maxBlocksPerCycle = 48;
            Entity harvestActor = null;
            for (NullBot candidate : activeBots.values()) {
                Entity entity = Bukkit.getEntity(candidate.botId);
                if (entity instanceof Zombie zombie && zombie.isValid() && !zombie.isDead()
                        && zombie.getWorld().equals(world)) {
                    harvestActor = zombie;
                    break;
                }
            }
            if (harvestActor == null) return;

            for (int x = cx - 48; x <= cx + 48 && harvestedBlocks < maxBlocksPerCycle; x++) {
                for (int z = cz - 48; z <= cz + 48 && harvestedBlocks < maxBlocksPerCycle; z++) {
                    for (int y = Math.max(world.getMinHeight() + 1, cy - 4);
                         y <= Math.min(world.getMaxHeight() - 2, cy + 8) && harvestedBlocks < maxBlocksPerCycle; y++) {
                        Block cropBlock = world.getBlockAt(x, y, z);
                        Material crop = cropBlock.getType();
                        if (crop != Material.WHEAT && crop != Material.CARROTS && crop != Material.POTATOES) continue;
                        Block soil = cropBlock.getRelative(0, -1, 0);
                        if (soil.getType() != Material.FARMLAND) continue;
                        if (!(cropBlock.getBlockData() instanceof org.bukkit.block.data.Ageable ageable)) continue;
                        if (ageable.getAge() < ageable.getMaximumAge()) continue;
                        if (!botMayChange(harvestActor, cropBlock, Material.AIR)) continue;

                        int amount;
                        Material produce;
                        if (crop == Material.WHEAT) {
                            produce = Material.WHEAT;
                            amount = 1 + ThreadLocalRandom.current().nextInt(2);
                            warehouse.merge(Material.WHEAT_SEEDS, 1 + ThreadLocalRandom.current().nextInt(3), Integer::sum);
                        } else if (crop == Material.CARROTS) {
                            produce = Material.CARROT;
                            amount = 2 + ThreadLocalRandom.current().nextInt(3);
                        } else {
                            produce = Material.POTATO;
                            amount = 2 + ThreadLocalRandom.current().nextInt(3);
                        }
                        warehouse.merge(produce, amount, Integer::sum);
                        ageable.setAge(0);
                        cropBlock.setBlockData(ageable, false);
                        harvestedBlocks++;
                    }
                }
            }
            if (harvestedBlocks > 0) {
                getLogger().info("[NULL VILLAGE] Собрано и заново посажено зрелых культур: " + harvestedBlocks);
            }
        }

        private void processMinerDeliveries(long now) {
            for (NullBot bot : activeBots.values()) {
                if (bot.primaryProfession != Profession.GATHERERS || bot.backpack.isEmpty()) continue;
                long last = lastDeposit.getOrDefault(bot.botId, 0L);
                if (now - last < 25_000L) continue;
                int totalValue = 0;
                List<Material> keys = new ArrayList<>(bot.backpack.keySet());
                for (Material material : keys) {
                    int amount = bot.backpack.getOrDefault(material, 0);
                    if (amount <= 0 || !isVillageTradeGood(material)) continue;
                    int price = prices.getOrDefault(material, 1);
                    int value = (int)Math.min(1_000_000_000L, (long)amount * price);
                    totalValue += value;
                    warehouse.merge(material, amount, Integer::sum);
                    bot.backpack.remove(material);
                }
                if (totalValue > 0) {
                    long wage = Math.max(1L, (long)Math.floor(totalValue * (wagePercent / 100.0)));
                    long paid = Math.min(wage, villageTreasuryDiamonds);
                    botWages.merge(bot.botId, paid, Long::sum);
                    villageTreasuryDiamonds -= paid;
                    bot.recordAction("Передал добычу управляющему складу; начислена зарплата " + paid + " алмазов");
                    NullBot manager = activeBots.get(nullGovernanceSystem.mayor);
                    if (manager != null) manager.recordAction("Как управляющий складом принял поставку от " + bot.personaName + "; стоимость " + totalValue + ", выплата " + paid + " алмазов");
                    lastDeposit.put(bot.botId, now);
                }
            }
        }

        private boolean isVillageTradeGood(Material m) {
            return m == Material.RAW_IRON || m == Material.IRON_INGOT || m == Material.COAL
                    || m == Material.COBBLESTONE || m == Material.STONE || m == Material.OAK_LOG
                    || m == Material.SPRUCE_LOG || m == Material.BIRCH_LOG || m == Material.OAK_PLANKS
                    || m == Material.BREAD || m == Material.WHEAT || m == Material.CARROT || m == Material.POTATO;
        }

        boolean handleCommand(CommandSender sender, String[] args) {
            if (args.length < 2 || args[1].equalsIgnoreCase("status")) { sendStatus(sender); return true; }
            String action = args[1].toLowerCase(Locale.ROOT);
            if (action.equals("shop")) { sendShop(sender); return true; }
            if (action.equals("buy")) {
                if (!(sender instanceof Player player)) { sender.sendMessage("Только игрок может покупать товары."); return true; }
                if (args.length < 3) { player.sendMessage(Component.text("Использование: /chaosnull village buy <material> [amount]", NamedTextColor.RED)); return true; }
                Material material = Material.matchMaterial(args[2].toUpperCase(Locale.ROOT));
                int amount = 1;
                if (args.length >= 4) try { amount = Integer.parseInt(args[3]); } catch (NumberFormatException ex) { amount = -1; }
                buy(player, material, amount); return true;
            }
            if (action.equals("deposit")) {
                if (!(sender instanceof Player player) || !isStrictLeaderPlayer(player)) { sendMsg(sender, "leader-only"); return true; }
                if (args.length < 3) { player.sendMessage(Component.text("Использование: /chaosnull village deposit <diamonds>", NamedTextColor.RED)); return true; }
                int amount;
                try { amount = Integer.parseInt(args[2]); } catch (NumberFormatException ex) { amount = -1; }
                if (amount < 1 || amount > 4096 || !player.getInventory().containsAtLeast(new ItemStack(Material.DIAMOND), amount)) {
                    player.sendMessage(Component.text("Вкажи кількість 1–4096 і перевір наявність алмазів.", NamedTextColor.RED)); return true;
                }
                player.getInventory().removeItem(new ItemStack(Material.DIAMOND, amount));
                villageTreasuryDiamonds = Math.addExact(villageTreasuryDiamonds, amount);
                player.sendMessage(Component.text("До казни села внесено " + amount + " алмазів.", NamedTextColor.GREEN));
                saveData(); return true;
            }
            if (action.equals("wage")) {
                if (!isStrictLeaderPlayer(sender)) { sendMsg(sender, "leader-only"); return true; }
                if (args.length < 3 || (!args[2].equals("25") && !args[2].equals("50"))) {
                    sender.sendMessage(Component.text("Использование: /chaosnull village wage <25|50>", NamedTextColor.RED)); return true;
                }
                wagePercent = Integer.parseInt(args[2]); saveData();
                sender.sendMessage(Component.text("Долю зарплаты установлено: " + wagePercent + "%. Выплата идёт из алмазной казны.", NamedTextColor.GREEN)); return true;
            }
            if (action.equals("wages")) {
                sender.sendMessage(Component.text("Выплаты NULL:", NamedTextColor.GOLD));
                for (Map.Entry<UUID,Long> e : botWages.entrySet()) sender.sendMessage(Component.text(botDisplayName(e.getKey()) + ": " + e.getValue() + " алмазов", NamedTextColor.GRAY));
                return true;
            }
            sender.sendMessage(Component.text("Команды: village status|shop|buy <material> [amount]|deposit <diamonds>|wage <25|50>|wages", NamedTextColor.YELLOW));
            return true;
        }

        private String botDisplayName(UUID id) {
            NullBot d = activeBots.get(id); return d == null ? id.toString().substring(0, 8) : d.personaName;
        }

        private void sendStatus(CommandSender sender) {
            sender.sendMessage(Component.text("=== СЕЛО NULL ===", NamedTextColor.GOLD));
            sender.sendMessage(Component.text("Староста: " + (nullGovernanceSystem.mayor == null ? "не обраний" : botDisplayName(nullGovernanceSystem.mayor)), NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("Охорона: " + botDisplayName(activeGuard) + " на посту; зміна кожні 5 хвилин", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Склад: " + warehouse.size() + " видів товарів; казна: " + villageTreasuryDiamonds + " алмазів", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Зарплата шахтарів: " + wagePercent + "% від оціночної вартості поставки; виплати: /chaosnull village wages", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Збори: кожні 8 хвилин, тривалість 45 секунд", NamedTextColor.GRAY));
        }

        private void sendShop(CommandSender sender) {
            sender.sendMessage(Component.text("=== МАГАЗИН СЕЛА NULL ===", NamedTextColor.GOLD));
            if (warehouse.isEmpty()) { sender.sendMessage(Component.text("Склад поки порожній. Дочекайся поставок добувачів.", NamedTextColor.GRAY)); return; }
            for (Map.Entry<Material,Integer> e : warehouse.entrySet()) {
                int price = prices.getOrDefault(e.getKey(), 1);
                sender.sendMessage(Component.text(e.getKey().name().toLowerCase(Locale.ROOT) + " x" + e.getValue() + " — " + price + " алмаз(а) за предмет. Команда: /chaosnull village buy " + e.getKey().name().toLowerCase(Locale.ROOT), NamedTextColor.AQUA));
            }
        }

        private void buy(Player player, Material material, int amount) {
            if (material == null || !material.isItem() || amount < 1 || amount > 64) {
                player.sendMessage(Component.text("Невірний товар або кількість. Дозволено 1–64.", NamedTextColor.RED)); return;
            }
            int stock = warehouse.getOrDefault(material, 0);
            if (stock < amount) { player.sendMessage(Component.text("На складі недостатньо товару.", NamedTextColor.RED)); return; }
            long cost = (long)prices.getOrDefault(material, 1) * amount;
            if (player.getInventory().containsAtLeast(new ItemStack(Material.DIAMOND), (int)Math.min(Integer.MAX_VALUE, cost)) == false) {
                player.sendMessage(Component.text("Потрібно алмазів: " + cost, NamedTextColor.RED)); return;
            }
            ItemStack purchased = new ItemStack(material, amount);
            if (!player.getInventory().addItem(purchased).isEmpty()) { player.sendMessage(Component.text("Звільни місце в інвентарі.", NamedTextColor.RED)); return; }
            player.getInventory().removeItem(new ItemStack(Material.DIAMOND, (int)cost));
            warehouse.put(material, stock - amount);
            if (warehouse.get(material) <= 0) warehouse.remove(material);
            villageTreasuryDiamonds += cost;
            player.sendMessage(Component.text("Куплено " + amount + " × " + material.name() + " за " + cost + " алмазів.", NamedTextColor.GREEN));
            saveData();
        }
    }

    /**
     * Persistent town operations layer. This coordinates work shifts, household/community
     * groups, vacancies and daily civic events without replacing the combat AI or the
     * existing four core professions. Job labels are assignments, not fake Bukkit entities.
     */
    private final class NullTownOperationsSystem {
        private final Map<UUID, String> jobAssignments = new LinkedHashMap<>();
        private final Map<UUID, String> householdAssignments = new LinkedHashMap<>();
        private final Map<String, Long> lastJobNotice = new HashMap<>();
        private final Deque<String> townNews = new ArrayDeque<>();
        private long nextDailyCycleAt;
        private long nextCivicEventAt;
        private long dayNumber;
        private String currentShift = "DAY";
        private String currentEvent = "Немає запланованої події";

        void loadFromConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            jobAssignments.clear();
            householdAssignments.clear();
            ConfigurationSection jobs = cfg.getConfigurationSection("town.operations.jobs");
            if (jobs != null) for (String key : jobs.getKeys(false)) {
                try { jobAssignments.put(UUID.fromString(key), jobs.getString(key, "")); }
                catch (IllegalArgumentException ignored) { }
            }
            ConfigurationSection homes = cfg.getConfigurationSection("town.operations.households");
            if (homes != null) for (String key : homes.getKeys(false)) {
                try { householdAssignments.put(UUID.fromString(key), homes.getString(key, "")); }
                catch (IllegalArgumentException ignored) { }
            }
            nextDailyCycleAt = cfg.getLong("town.operations.next-day", 0L);
            nextCivicEventAt = cfg.getLong("town.operations.next-event", 0L);
            dayNumber = Math.max(0L, cfg.getLong("town.operations.day-number", 0L));
            currentShift = cfg.getString("town.operations.shift", "DAY");
            currentEvent = cfg.getString("town.operations.current-event", "Немає запланованої події");
            for (String line : cfg.getStringList("town.operations.news")) townNews.addLast(line);
            while (townNews.size() > 12) townNews.removeFirst();
        }

        void saveToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("town.operations.jobs", null);
            for (Map.Entry<UUID, String> e : jobAssignments.entrySet()) cfg.set("town.operations.jobs." + e.getKey(), e.getValue());
            cfg.set("town.operations.households", null);
            for (Map.Entry<UUID, String> e : householdAssignments.entrySet()) cfg.set("town.operations.households." + e.getKey(), e.getValue());
            cfg.set("town.operations.next-day", nextDailyCycleAt);
            cfg.set("town.operations.next-event", nextCivicEventAt);
            cfg.set("town.operations.day-number", dayNumber);
            cfg.set("town.operations.shift", currentShift);
            cfg.set("town.operations.current-event", currentEvent);
            cfg.set("town.operations.news", new ArrayList<>(townNews));
        }

        void tick() {
            if (activeBots.isEmpty()) return;
            long now = System.currentTimeMillis();
            if (nextDailyCycleAt == 0L) nextDailyCycleAt = now + 24L * 60L * 60L * 1000L;
            if (nextCivicEventAt == 0L) nextCivicEventAt = now + 15L * 60L * 1000L;
            long elapsed = Math.floorMod(now, 24L * 60L * 60L * 1000L);
            String shift = elapsed < 6L * 60L * 60L * 1000L ? "NIGHT"
                    : elapsed < 12L * 60L * 60L * 1000L ? "MORNING"
                    : elapsed < 19L * 60L * 60L * 1000L ? "DAY" : "EVENING";
            if (!shift.equals(currentShift)) {
                currentShift = shift;
                addNews("Зміна розпорядку: " + shiftName(shift) + ".");
            }
            if (now >= nextDailyCycleAt) {
                dayNumber++;
                nextDailyCycleAt = now + 24L * 60L * 60L * 1000L;
                rotateAssignments();
                addNews("Розпочався робочий день №" + dayNumber + ". Керівники перевірили потреби міста.");
                saveData();
            }
            if (now >= nextCivicEventAt) {
                scheduleCivicEvent();
                nextCivicEventAt = now + 90L * 60L * 1000L;
                saveData();
            }
            ensureAssignments();
        }

        private void ensureAssignments() {
            for (Map.Entry<UUID, NullBot> e : activeBots.entrySet()) {
                UUID id = e.getKey();
                NullBot bot = e.getValue();
                if (bot == null) continue;
                jobAssignments.putIfAbsent(id, defaultJob(bot));
                householdAssignments.putIfAbsent(id, "Громада " + (Math.floorMod(bot.spawnOrder, 4) + 1));
            }
            jobAssignments.keySet().removeIf(id -> !activeBots.containsKey(id));
            householdAssignments.keySet().removeIf(id -> !activeBots.containsKey(id));
        }

        private String defaultJob(NullBot bot) {
            return switch (bot.getEffectiveProfession()) {
                case BUILDERS -> "Будівельник";
                case RAIDERS -> "Розвідник";
                case GATHERERS -> "Постачальник ресурсів";
                case FIGHTERS -> "Охоронець";
            };
        }

        private void rotateAssignments() {
            ensureAssignments();
            // Daily review: scarce food shifts some gatherers to farm duty; builders remain builders.
            int food = villageLifeSystem.warehouse.getOrDefault(Material.BREAD, 0)
                    + villageLifeSystem.warehouse.getOrDefault(Material.WHEAT, 0);
            for (Map.Entry<UUID, NullBot> e : activeBots.entrySet()) {
                NullBot bot = e.getValue();
                if (bot == null) continue;
                if (bot.getEffectiveProfession() == Profession.GATHERERS) {
                    jobAssignments.put(e.getKey(), food < 48 ? "Фермер і постачальник їжі" : "Шахтар і збирач ресурсів");
                } else if (bot.getEffectiveProfession() == Profession.BUILDERS) {
                    jobAssignments.put(e.getKey(), "Будівельник та ремонтник");
                } else if (bot.getEffectiveProfession() == Profession.FIGHTERS) {
                    jobAssignments.put(e.getKey(), "Охоронець міста");
                } else {
                    jobAssignments.put(e.getKey(), "Розвідник та експедиційний боєць");
                }
            }
        }

        private void scheduleCivicEvent() {
            String[] events = {
                    "Збори працівників складу та облік запасів",
                    "Ярмарок: торговці обговорюють ціни та попит",
                    "Засідання керівників районів",
                    "Громадська зустріч сусідів біля площі",
                    "Планування будівельних робіт на наступний день",
                    "Вечірня розмова мешканців біля ратуші"
            };
            currentEvent = events[(int)Math.floorMod(dayNumber + System.currentTimeMillis() / (90L * 60L * 1000L), events.length)];
            addNews("Міська подія: " + currentEvent + ".");
            for (Map.Entry<UUID, NullBot> e : activeBots.entrySet()) {
                NullBot bot = e.getValue();
                if (bot != null) bot.recordAction("Міська подія: " + currentEvent);
            }
        }

        private void addNews(String line) {
            townNews.addLast("[День " + dayNumber + "] " + line);
            while (townNews.size() > 12) townNews.removeFirst();
        }

        private String shiftName(String shift) {
            return switch (shift) {
                case "NIGHT" -> "ніч";
                case "MORNING" -> "ранок";
                case "EVENING" -> "вечір";
                default -> "денна зміна";
            };
        }

        boolean handleCommand(CommandSender sender, String[] args) {
            String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "status";
            if (action.equals("status")) {
                sender.sendMessage(Component.text("=== ОПЕРАЦІЇ МІСТА NULL ===", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("День: " + dayNumber + " | Зміна: " + shiftName(currentShift), NamedTextColor.YELLOW));
                sender.sendMessage(Component.text("Подія: " + currentEvent, NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Призначено робіт: " + jobAssignments.size() + " | громад: " + new HashSet<>(householdAssignments.values()).size(), NamedTextColor.GRAY));
                return true;
            }
            if (action.equals("jobs")) {
                sender.sendMessage(Component.text("=== РОБОЧІ МІСЦЯ ===", NamedTextColor.GOLD));
                for (Map.Entry<UUID, String> e : jobAssignments.entrySet()) sender.sendMessage(Component.text(botName(e.getKey()) + " — " + e.getValue(), NamedTextColor.GRAY));
                return true;
            }
            if (action.equals("communities")) {
                sender.sendMessage(Component.text("=== СУСІДСЬКІ ГРОМАДИ ===", NamedTextColor.GOLD));
                Map<String, List<String>> groups = new LinkedHashMap<>();
                for (Map.Entry<UUID, String> e : householdAssignments.entrySet()) groups.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(botName(e.getKey()));
                for (Map.Entry<String, List<String>> e : groups.entrySet()) sender.sendMessage(Component.text(e.getKey() + ": " + String.join(", ", e.getValue()), NamedTextColor.GRAY));
                return true;
            }
            if (action.equals("vacancies")) {
                sender.sendMessage(Component.text("=== ВАКАНСІЇ МІСТА ===", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Фермер — потрібен, якщо запас хліба та пшениці менший за 48.", NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Шахтар — потрібен для поповнення каменю, вугілля та заліза.", NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Комірник — потрібен для фізичного сортування складу (ще не автоматизовано).", NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Незер-добувач — вакансія зарезервована до реалізації безпечної експедиційної логіки.", NamedTextColor.GRAY));
                return true;
            }
            if (action.equals("news")) {
                sender.sendMessage(Component.text("=== МІСЬКІ НОВИНИ ===", NamedTextColor.GOLD));
                if (townNews.isEmpty()) sender.sendMessage(Component.text("Новин поки немає.", NamedTextColor.GRAY));
                for (String line : townNews) sender.sendMessage(Component.text(line, NamedTextColor.GRAY));
                return true;
            }
            sender.sendMessage(Component.text("Команди: /chaosnull town status|jobs|communities|vacancies|news", NamedTextColor.YELLOW));
            return true;
        }

        private String botName(UUID id) {
            NullBot bot = activeBots.get(id);
            return bot == null ? id.toString().substring(0, 8) : bot.personaName;
        }
    }

    private final class NullGovernanceSystem {
        private UUID mayor;
        private UUID assistant;
        private UUID deputy;
        private String pendingTitle = "";
        private String pendingReason = "";
        private String pendingRisk = "";
        private String pendingPlan = "";
        private long pendingCreatedAt;
        private long nextProposalAt;
        private long leaderAbsentSince;
        private int proposalCursor;
        private final Map<UUID, Integer> lastElectionVotes = new LinkedHashMap<>();
        private final List<String> agenda = new ArrayList<>();

        void loadFromConfig(ConfigurationSection ignored) {
            mayor = readUuid("village.governance.mayor");
            assistant = readUuid("village.governance.assistant");
            deputy = readUuid("village.governance.deputy");
            pendingTitle = getConfig().getString("village.governance.pending.title", "");
            pendingReason = getConfig().getString("village.governance.pending.reason", "");
            pendingRisk = getConfig().getString("village.governance.pending.risks", "");
            pendingPlan = getConfig().getString("village.governance.pending.plan", "");
            pendingCreatedAt = getConfig().getLong("village.governance.pending.created-at", 0L);
            nextProposalAt = getConfig().getLong("village.governance.next-proposal-at", 0L);
            agenda.clear();
            agenda.addAll(getConfig().getStringList("village.governance.agenda"));
        }

        private UUID readUuid(String path) {
            String raw = getConfig().getString(path, "");
            if (raw == null || raw.isBlank()) return null;
            try { return UUID.fromString(raw); } catch (IllegalArgumentException ex) { return null; }
        }

        void saveToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("village.governance.mayor", mayor == null ? null : mayor.toString());
            cfg.set("village.governance.assistant", assistant == null ? null : assistant.toString());
            cfg.set("village.governance.deputy", deputy == null ? null : deputy.toString());
            cfg.set("village.governance.pending.title", pendingTitle);
            cfg.set("village.governance.pending.reason", pendingReason);
            cfg.set("village.governance.pending.risks", pendingRisk);
            cfg.set("village.governance.pending.plan", pendingPlan);
            cfg.set("village.governance.pending.created-at", pendingCreatedAt);
            cfg.set("village.governance.next-proposal-at", nextProposalAt);
            cfg.set("village.governance.agenda", new ArrayList<>(agenda));
        }

        void tick() {
            if (activeBots.isEmpty()) return;
            Player leader = leaderName.isBlank() ? null : Bukkit.getPlayerExact(leaderName);
            if (leader != null && leader.isOnline()) {
                leaderAbsentSince = 0L;
                return;
            }
            long now = System.currentTimeMillis();
            if (leaderAbsentSince == 0L) leaderAbsentSince = now;
            if (activeBots.size() >= 3 && (mayor == null || !activeBots.containsKey(mayor)
                    || assistant == null || !activeBots.containsKey(assistant)
                    || deputy == null || !activeBots.containsKey(deputy))) electWithoutPlayer();
            if (pendingTitle.isEmpty() && now - leaderAbsentSince >= 5L * 60_000L
                    && (nextProposalAt == 0L || now >= nextProposalAt)) {
                createNextProposal();
            }
        }

        void runElection(Player leader) {
            if (activeBots.size() < 3) {
                leader.sendMessage(Component.text("Для выборов нужны минимум три активных нулла.", NamedTextColor.RED));
                return;
            }
            electWithoutPlayer();
            leader.sendMessage(Component.text("Выборы завершены. Каждый активный нулл отдал один игровой голос; роли распределены по результатам подсчёта.", NamedTextColor.GREEN));
            sendStatus(leader);
            saveData();
        }

        private void electWithoutPlayer() {
            List<UUID> candidates = new ArrayList<>();
            for (UUID id : activeBots.keySet()) {
                Entity e = Bukkit.getEntity(id);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) candidates.add(id);
            }
            if (candidates.isEmpty()) return;
            candidates.sort(Comparator.comparing(UUID::toString));
            // Simulated NPC ballot: every active bot casts one deterministic vote.
            // This is a game mechanic, not evidence of genuine language-model reasoning.
            Map<UUID, Integer> votes = new LinkedHashMap<>();
            for (UUID candidate : candidates) votes.put(candidate, 0);
            for (UUID voter : candidates) {
                int ballot = Math.floorMod(voter.hashCode() ^ 0x4E554C4C, candidates.size());
                UUID choice = candidates.get(ballot);
                votes.put(choice, votes.getOrDefault(choice, 0) + 1);
            }
            candidates.sort(Comparator.<UUID>comparingInt(id -> votes.getOrDefault(id, 0)).reversed()
                    .thenComparing(UUID::toString));
            lastElectionVotes.clear();
            lastElectionVotes.putAll(votes);
            mayor = candidates.get(0);
            assistant = candidates.size() > 1 ? candidates.get(1) : null;
            deputy = candidates.size() > 2 ? candidates.get(2) : null;
            saveData();
        }

        private String botName(UUID id) {
            if (id == null) return "не назначен";
            Entity e = Bukkit.getEntity(id);
            if (e == null) return "не в сети/не загружен";
            Component n = e.customName();
            String plain = n == null ? "" : PlainTextComponentSerializer.plainText().serialize(n);
            return plain.isBlank() ? "NULL-" + id.toString().substring(0, 6) : plain;
        }

        void sendPendingTo(Player player) {
            if (isStrictLeaderPlayer(player) && !pendingTitle.isEmpty()) sendProposal(player);
        }

        void sendStatus(CommandSender sender) {
            sender.sendMessage(Component.text("=== УПРАВЛЕНИЕ ПОСЕЛЕНИЕМ NULL ===", NamedTextColor.GOLD));
            sender.sendMessage(Component.text("Староста: " + botName(mayor), NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("Помощник: " + botName(assistant), NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Заместитель: " + botName(deputy), NamedTextColor.GRAY));
            if (!lastElectionVotes.isEmpty()) {
                sender.sendMessage(Component.text("Результаты последнего игрового голосования:", NamedTextColor.AQUA));
                lastElectionVotes.entrySet().stream().sorted(Map.Entry.<UUID,Integer>comparingByValue().reversed())
                        .limit(5).forEach(e -> sender.sendMessage(Component.text("• " + botName(e.getKey()) + " — " + e.getValue() + " голосов", NamedTextColor.GRAY)));
            }
            sender.sendMessage(Component.text("Окончательное право решения важных вопросов остаётся у тебя.", NamedTextColor.GREEN));
            if (!pendingTitle.isEmpty()) sender.sendMessage(Component.text("Ожидает решения: " + pendingTitle, NamedTextColor.AQUA));
            if (!agenda.isEmpty()) sender.sendMessage(Component.text("Планов в очереди: " + agenda.size(), NamedTextColor.GRAY));
        }

        private void createNextProposal() {
            String[][] ideas = {
                {"Расширить жилой квартал", "Свободных участков для новых домов становится мало.", "Риск: стройка займёт территорию рядом с дорогами.", "Староста предлагает выделить новый жилой участок и согласовать его с рабочими."},
                {"Организовать общественный огород", "Запасы еды нужно поддерживать независимо от присутствия лидера.", "Риск: грядки требуют воды, света и регулярного ухода.", "Помощник предлагает выделить участок под огород и распределить дежурства."},
                {"Открыть торговую лавку", "Жителям нужен единый пункт обмена и учёта ресурсов.", "Риск: цены и запасы нельзя менять без проверки склада.", "Совет предлагает сначала составить перечень товаров и безопасные цены."},
                {"Улучшить оборону ворот", "Внешний периметр нуждается в постоянном наблюдении.", "Риск: дополнительные постройки могут перекрыть дорогу.", "Заместитель предлагает проверить проходы и назначить смены охраны."},
                {"Построить место встреч", "У нуллов нет отдельного общественного места для собраний.", "Риск: площадь не должна перекрывать основные маршруты.", "Совет предлагает выбрать участок под площадь и небольшое кафе."}
            };
            String[] idea = ideas[Math.floorMod(proposalCursor++, ideas.length)];
            pendingTitle = idea[0]; pendingReason = idea[1]; pendingRisk = idea[2]; pendingPlan = idea[3];
            pendingCreatedAt = System.currentTimeMillis();
            nextProposalAt = pendingCreatedAt + 60L * 60_000L;
            saveData();
            Player leader = leaderName.isBlank() ? null : Bukkit.getPlayerExact(leaderName);
            if (leader != null && leader.isOnline()) sendProposal(leader);
        }

        private void sendProposal(Player leader) {
            if (pendingTitle.isEmpty()) return;
            leader.sendMessage(Component.text("========== ЗАПРОС СОВЕТА NULL =========", NamedTextColor.GOLD));
            leader.sendMessage(Component.text("Инициатор: староста " + botName(mayor), NamedTextColor.YELLOW));
            leader.sendMessage(Component.text("Предложение: " + pendingTitle, NamedTextColor.WHITE));
            leader.sendMessage(Component.text("Причина: " + pendingReason, NamedTextColor.GRAY));
            leader.sendMessage(Component.text("Анализ трудностей: " + pendingRisk, NamedTextColor.RED));
            leader.sendMessage(Component.text("План: " + pendingPlan, NamedTextColor.AQUA));
            leader.sendMessage(Component.text("Принять", NamedTextColor.GREEN).clickEvent(ClickEvent.runCommand("/chaosnull council accept"))
                    .append(Component.text("   ", NamedTextColor.GRAY))
                    .append(Component.text("Отклонить", NamedTextColor.RED).clickEvent(ClickEvent.runCommand("/chaosnull council reject")))
                    .append(Component.text("   ", NamedTextColor.GRAY))
                    .append(Component.text("Оставить на потом", NamedTextColor.YELLOW).clickEvent(ClickEvent.runCommand("/chaosnull council later"))));
        }

        void decide(Player player, String action) {
            if (pendingTitle.isEmpty()) {
                player.sendMessage(Component.text("Сейчас нет предложения на рассмотрении.", NamedTextColor.GRAY)); return;
            }
            if (action.equals("later")) {
                nextProposalAt = System.currentTimeMillis() + 30L * 60_000L;
                player.sendMessage(Component.text("Решение отложено на 30 минут. Совет вернётся к вопросу позже.", NamedTextColor.YELLOW));
                saveData(); return;
            }
            if (action.equals("accept")) {
                String accepted = pendingTitle + " — " + pendingPlan;
                agenda.add(accepted);
                if (agenda.size() > 30) agenda.remove(0);
                player.sendMessage(Component.text("Предложение принято. Оно сохранено в плане старосты. Совет будет учитывать его при распределении ежедневных работ.", NamedTextColor.GREEN));
            } else {
                nextProposalAt = System.currentTimeMillis() + 2L * 60L * 60_000L;
                player.sendMessage(Component.text("Предложение отклонено. Совет пересмотрит приоритеты и вернётся с другим вопросом позже.", NamedTextColor.RED));
            }
            pendingTitle = ""; pendingReason = ""; pendingRisk = ""; pendingPlan = ""; pendingCreatedAt = 0L;
            saveData();
        }
    }

    private final class NullCitySystem {
        private enum Phase { IDLE, SURVEY, DISCUSSION, WAITING_APPROVAL, BUILDING }
        private Phase phase = Phase.IDLE;
        private Location center;
        private UUID leaderId;
        private long startedAt;
        private long phaseEndsAt;
        private final Map<UUID, Location> surveyPoints = new LinkedHashMap<>();
        private final Map<UUID, String> proposals = new LinkedHashMap<>();
        private final Set<UUID> arrived = new HashSet<>();
        private final Map<UUID, String> assignments = new LinkedHashMap<>();
        private boolean reportSent;
        private int terrainAttempts;

        Location getBaseCenter(UUID ownerId) {
            return leaderId != null && leaderId.equals(ownerId) && center != null ? center.clone() : null;
        }

        void cancelPlanning(Player player) {
            if (leaderId == null || !leaderId.equals(player.getUniqueId()) || phase == Phase.IDLE) {
                player.sendMessage(Component.text("[NULL CITY] Сейчас нечего отменять.", NamedTextColor.RED));
                return;
            }
            clearAssignments();
            phase = Phase.IDLE;
            center = null;
            player.sendMessage(Component.text("[NULL CITY] Формирование остановлено. Новые участки автоматически искаться не будут.", NamedTextColor.RED));
        }

        void start(Player leader) {
            if (!isStrictLeaderPlayer(leader)) {
                leader.sendMessage(Component.text("Только лидер NULL может начать планирование города.", NamedTextColor.RED));
                return;
            }
            if (activeBots.isEmpty()) {
                leader.sendMessage(Component.text("Нет активных нуллов для строительства города.", NamedTextColor.RED));
                return;
            }
            if (phase != Phase.IDLE && phase != Phase.BUILDING) {
                leader.sendMessage(Component.text("Планирование города уже выполняется.", NamedTextColor.YELLOW));
                return;
            }
            terrainAttempts = 0;
            startAt(leader, leader.getLocation().getBlock().getLocation().add(0.5, 0, 0.5));
        }

        private void startAt(Player leader, Location requestedCenter) {
            center = requestedCenter.getBlock().getLocation().add(0.5, 0, 0.5);
            leaderId = leader.getUniqueId();
            startedAt = System.currentTimeMillis();
            phaseEndsAt = startedAt + 45_000L;
            surveyPoints.clear(); proposals.clear(); arrived.clear(); assignments.clear();
            reportSent = false;
            phase = Phase.SURVEY;

            int index = 0;
            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                NullBot data = entry.getValue();
                Entity raw = Bukkit.getEntity(entry.getKey());
                if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) continue;
                // Распределяем всех ботов по кольцам, а не собираем в одной точке.
                double angle = (Math.PI * 2.0 * index) / Math.max(1, activeBots.size()) + (index % 3) * 0.19;
                double radius = 14.0 + (index % 4) * 7.0;
                double x = center.getX() + Math.cos(angle) * radius;
                double z = center.getZ() + Math.sin(angle) * radius;
                double y = resolveGroundY(center.getWorld(), x, z, center.getY());
                Location point = new Location(center.getWorld(), x, y, z);
                surveyPoints.put(entry.getKey(), point);
                data.activeCivilTask = null;
                data.freeMode = false;
                data.wanderTarget = point.clone();
                data.wanderDeadlineMs = phaseEndsAt + 30_000L;
                bot.setAI(true);
                index++;
            }
            leader.sendMessage(Component.text("[NULL CITY] Разведка началась. Все нулловцы разошлись по отдельным секторам и готовят собственные варианты города.", NamedTextColor.GOLD));
            leader.sendMessage(Component.text("Этап 1/3: обследование территории. Этап 2/3: обсуждение планов. После этого я отправлю общий проект на утверждение.", NamedTextColor.GRAY));
        }

        boolean tickBot(Zombie bot, NullBot data, long now) {
            if (phase == Phase.IDLE || phase == Phase.BUILDING || center == null || !center.getWorld().equals(bot.getWorld())) return false;
            Location point = surveyPoints.get(data.botId);
            if (point == null) return false;
            if (phase == Phase.SURVEY) {
                if (bot.getLocation().distanceSquared(point) > 4.0) {
                    bot.setAI(true);
                    moveBotToward(bot, point, 0.25);
                } else {
                    arrived.add(data.botId);
                    if (!proposals.containsKey(data.botId)) {
                        proposals.put(data.botId, createProposal(data, point));
                        data.recordAction("Обследовал сектор для города NULL");
                    }
                    // Бот остается на своей отдельной точке и не возвращается к лидеру.
                    stopHorizontalVelocity(bot);
                }
                if (now >= phaseEndsAt || arrived.size() >= surveyPoints.size()) beginDiscussion(now);
                return true;
            }
            if (phase == Phase.DISCUSSION || phase == Phase.WAITING_APPROVAL) {
                stopHorizontalVelocity(bot);
                if (phase == Phase.DISCUSSION && now >= phaseEndsAt) publishPlan();
                return true;
            }
            return false;
        }

        private String createProposal(NullBot data, Location point) {
            String[] ideas = {
                    "центральная площадь и ратуша в центре, жилье кольцом вокруг",
                    "защитные стены с четырьмя воротами и казармы у периметра",
                    "торговая улица, склады и мастерские рядом с центральной дорогой",
                    "жилые кварталы небольшими группами с внутренними дворами",
                    "фермы и ресурсная зона за жилыми кварталами",
                    "широкие дороги с освещением и отдельная площадь собраний"
            };
            int pick = Math.floorMod(data.spawnOrder * 7 + data.personaName.hashCode(), ideas.length);
            return ideas[pick] + " (сектор X=" + point.getBlockX() + ", Z=" + point.getBlockZ() + ")";
        }

        private void beginDiscussion(long now) {
            if (phase != Phase.SURVEY) return;
            phase = Phase.DISCUSSION;
            phaseEndsAt = now + 18_000L;
            Player leader = Bukkit.getPlayer(leaderId);
            if (leader != null) leader.sendMessage(Component.text("[NULL CITY] Разведка завершена: " + proposals.size() + "/" + surveyPoints.size() + " нулловцев представили свои варианты. Началось внутреннее обсуждение.", NamedTextColor.LIGHT_PURPLE));
        }

        private void publishPlan() {
            if (phase != Phase.DISCUSSION || reportSent) return;
            reportSent = true;
            phase = Phase.WAITING_APPROVAL;
            Player leader = Bukkit.getPlayer(leaderId);
            if (leader == null || !leader.isOnline()) return;
            leader.sendMessage(Component.text("========== NULL CITY: ОБЩИЙ ПРОЕКТ ==========", NamedTextColor.GOLD));
            leader.sendMessage(Component.text("Участников: " + proposals.size() + " | Секторов: " + surveyPoints.size(), NamedTextColor.GRAY));
            leader.sendMessage(Component.text("Индивидуальные предложения нулловцев:", NamedTextColor.YELLOW));
            for (Map.Entry<UUID, String> proposal : proposals.entrySet()) {
                NullBot botData = activeBots.get(proposal.getKey());
                String botName = botData != null ? botData.personaName : "NULL";
                leader.sendMessage(Component.text("• " + botName + ": " + proposal.getValue(), NamedTextColor.GRAY));
            }
            leader.sendMessage(Component.text("После обсуждения они сформировали общий проект:", NamedTextColor.YELLOW));
            leader.sendMessage(Component.text("1. Центральная площадь и ратуша", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("2. Жилые кварталы, разделенные дорогами", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("3. Мастерские и складской район", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("4. Фермы и ресурсная зона за жильем", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("5. Внешняя стена, ворота и оборонительные позиции", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("6. Освещенные дороги и общая площадь", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("Сводка обсуждения:", NamedTextColor.AQUA));
            String[] themes = {"центральная площадь", "защитные стены", "торговая улица", "жилые кварталы", "фермы", "широкие дороги"};
            for (String theme : themes) {
                long votes = proposals.values().stream().filter(value -> value.startsWith(theme)).count();
                leader.sendMessage(Component.text("• " + theme + ": " + votes + " предложений", NamedTextColor.GRAY));
            }
            leader.sendMessage(Component.text("7. Рабочие зоны: шахта, магазин/склад, кузница и мастерская ремонта.", NamedTextColor.WHITE));
            leader.sendMessage(Component.text("Макет: компактная база NULL с центральной площадью, короткими дорогами, домами и отдельными рабочими помещениями.", NamedTextColor.GRAY));
            leader.sendMessage(Component.text("Оценка ресурсов: камень/булыжник 6-10 стаков, доски 4-7 стаков, брёвна 2-4 стака, стекло 16-32, факелы 24-40, железо 16-24. Это предварительная оценка, фактический расход зависит от числа ботов и доступных материалов.", NamedTextColor.GRAY));
            leader.sendMessage(Component.text("Оценка времени: примерно " + Math.max(5, (surveyPoints.size() * 3)) + "-" + Math.max(10, (surveyPoints.size() * 6)) + " минут игрового времени при наличии ресурсов.", NamedTextColor.GRAY));
            leader.sendMessage(Component.text("Боты получат цифровые инструкции с порядком работ: расчистка деревьев/лишних блоков, выравнивание безопасных участков, фундамент, стены, крыши, дороги и рабочие помещения. Макет будет визуальным ориентиром, а не требованием идеального строительства.", NamedTextColor.AQUA));
            Component actions = Component.text("[ ПРИНЯТЬ ]", NamedTextColor.GREEN, TextDecoration.BOLD)
                    .clickEvent(ClickEvent.runCommand("/chaosnull build approve"))
                    .append(Component.text("   "))
                    .append(Component.text("[ ОТКЛОНИТЬ ]", NamedTextColor.RED, TextDecoration.BOLD)
                            .clickEvent(ClickEvent.runCommand("/chaosnull build decline")))
                    .append(Component.text("   "))
                    .append(Component.text("[ ПЕРЕСТАТЬ ФОРМИРОВАТЬ ]", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                            .clickEvent(ClickEvent.runCommand("/chaosnull build cancel")));
            leader.sendMessage(Component.text("Решение:", NamedTextColor.YELLOW).append(actions));
        }

        boolean handleLeaderDecision(Player player, String lower) {
            if (!player.getUniqueId().equals(leaderId) || phase != Phase.WAITING_APPROVAL) return false;
            if (lower.contains("отказать") || lower.contains("отклоняю") || lower.contains("отклонить")) {
                clearAssignments();
                terrainAttempts++;
                if (terrainAttempts > 4) {
                    phase = Phase.IDLE;
                    center = null;
                    player.sendMessage(Component.text("[NULL CITY] Уже проверено 4 варианта. Автопоиск остановлен; перемести отряд и запусти /chaosnull build base снова.", NamedTextColor.RED));
                } else {
                    Location oldCenter = center == null ? player.getLocation() : center.clone();
                    double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
                    double radius = 24.0 + terrainAttempts * 18.0;
                    Location alternate = oldCenter.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                    alternate.setY(resolveGroundY(alternate.getWorld(), alternate.getX(), alternate.getZ(), oldCenter.getY()));
                    startAt(player, alternate);
                    player.sendMessage(Component.text("[NULL CITY] Вариант отклонен. Ищу другой рельеф (попытка " + terrainAttempts + "/4).", NamedTextColor.YELLOW));
                }
                return true;
            }
            if (lower.contains("принять") || lower.contains("одобряю")) {
                approvePlan(player);
                return true;
            }
            return false;
        }

        private void approvePlan(Player leader) {
            phase = Phase.BUILDING;
            int assigned = 0;
            int index = 0;
            List<NullBot> cityWorkers = new ArrayList<>();
            List<Zombie> cityWorkerEntities = new ArrayList<>();
            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                NullBot data = entry.getValue();
                Entity raw = Bukkit.getEntity(entry.getKey());
                if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) continue;
                String zone = switch (index % 10) {
                    case 0 -> "центральная площадь";
                    case 1 -> "жилой квартал";
                    case 2 -> "дороги";
                    case 3 -> "магазин и склад";
                    case 4 -> "ферма";
                    case 5 -> "шахта";
                    case 6 -> "дополнительный магазин";
                    case 7 -> "кузница";
                    case 8 -> "мастерская ремонта";
                    default -> "оборонительный периметр";
                };
                assignments.put(data.botId, zone);
                data.temporaryProfession = Profession.BUILDERS;
                data.baseAnchor = center.clone();
                data.stayInBase = true;
                data.freeMode = false;
                data.memoryCapacity = 32;
                DigitalPacket blueprint = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.BUILDERS,
                        CivilTaskKind.BUILD_SHELTER, Material.COBBLESTONE, 1,
                        "BASE_BLUEPRINT|" + zone + "|CLEAR_TERRAIN|LEVEL_GROUND|FOUNDATION|WALLS|ROOF|ROAD|WORKSHOPS");
                data.blueprintCipher = encodeLeaderWordsToDigits(
                        "макет расчистить деревья выровнять рельеф фундамент стены крыша дорога шахта магазин кузница ремонт " + zone, null);
                data.identityCipher = encodeLeaderWordsToDigits(
                        "личность " + data.personaName + " роль " + data.getEffectiveProfession().name(), null);
                data.lastLeaderDigits = data.blueprintCipher + data.identityCipher;
                data.dailyRoute.clear();
                for (int stationIndex : new int[]{5, 6, 7, 8}) {
                    double stationAngle = stationIndex * 2.399963229728653;
                    double stationRadius = 12.0 + Math.sqrt(stationIndex) * 7.0;
                    Location station = center.clone().add(Math.cos(stationAngle) * stationRadius, 0,
                            Math.sin(stationAngle) * stationRadius);
                    station.setY(resolveGroundY(center.getWorld(), station.getX(), station.getZ(), center.getY()));
                    data.dailyRoute.add(station);
                }
                data.dailyRouteIndex = Math.floorMod(index, data.dailyRoute.size());
                // Не стартуем всем составом в один тик: каждый получает своё окно начала работ.
                data.cityBuildNotBeforeMs = System.currentTimeMillis() + (index * 7_000L);
                data.cityBuildQueue.clear();
                data.activeCivilTask = createCityTask(bot, data, index, zone);
                cityWorkers.add(data);
                cityWorkerEntities.add(bot);
                data.recordAction("Получил отдельный городской проект: " + zone);
                bot.setAI(true);
                leader.sendMessage(Component.text("• " + data.personaName + " — участок «" + zone + "», старт через " + (index * 7) + " сек.", NamedTextColor.GRAY));
                assigned++;
                index++;
            }
            // Даже небольшой отряд строит полный набор базы: шахту, магазин, кузницу и ремонтную мастерскую.
            if (!cityWorkers.isEmpty()) {
                for (int feature = cityWorkers.size(); feature < 15; feature++) {
                    int workerIndex = feature % cityWorkers.size();
                    NullBot worker = cityWorkers.get(workerIndex);
                    Zombie workerEntity = cityWorkerEntities.get(workerIndex);
                    String extraZone = feature >= 11 ? "дополнительный жилой квартал" : switch (feature % 11) {
                        case 0 -> "центральная площадь";
                        case 1 -> "жилой квартал";
                        case 2 -> "дороги";
                        case 3, 6 -> "магазин и кафе";
                        case 4 -> "ферма";
                        case 5 -> "шахта";
                        case 7 -> "кузница";
                        case 8 -> "мастерская ремонта";
                        case 9 -> "большой центральный склад";
                        default -> "большая внешняя стена и башни";
                    };
                    worker.cityBuildQueue.addLast(createCityTask(workerEntity, worker, feature, extraZone));
                }
            }
            leader.sendMessage(Component.text("[NULL CITY] Проект утвержден. " + assigned + " нулловцев получили участки; полный набор из 15 строительных этапов, включая дополнительные жилые дома, распределен между ними.", NamedTextColor.GREEN));
            leader.sendMessage(Component.text("Городские макеты строятся системным строительным резервом; личные инвентари ботов не расходуются.", NamedTextColor.AQUA));
        }

        private CivilTask createCityTask(Zombie bot, NullBot data, int index, String zone) {
            List<Location> spots = new ArrayList<>();
            World world = center.getWorld();
            double angle = index * 2.399963229728653;
            // Town hall (0) and perimeter wall (10) are centered. Other buildings
            // occupy a wider ring so large footprints cannot overlap in the plaza.
            double radius = (index == 0 || index == 10) ? 0.0
                    : 48.0 + (index / 11) * 28.0;
            Location origin = center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            int type = index >= 11 ? (index % 2 == 1 ? 1 : 2) : Math.floorMod(index, 11);
            Location existingPortal = type == 8 ? findNearestNetherPortal(center, 128) : null;
            if (existingPortal != null) {
                // If a portal already exists, the portal team is sent to the nearest one
                // and builds access infrastructure there instead of duplicating it.
                origin = existingPortal.clone();
            }
            int ox = origin.getBlockX();
            int oz = origin.getBlockZ();
            int baseY = (int) Math.floor(resolveGroundY(world, ox, oz, existingPortal != null ? existingPortal.getY() : center.getY()));
            Map<Location, Material> materials = new LinkedHashMap<>();
            Map<Location, String> states = new LinkedHashMap<>();

            switch (type) {
                case 0 -> { // Main city hall: central chamber, side offices and corridors
                    cityFloor(spots, materials, world, ox, oz, baseY, 17, 13, Material.STONE_BRICKS);
                    cityRoomWalls(spots, materials, states, world, ox, oz, baseY, 17, 13, 5,
                            Material.SPRUCE_PLANKS, Material.SPRUCE_LOG, true);
                    // Internal partitions create a real corridor and separate offices.
                    for (int z = -5; z <= 5; z++) {
                        if (z != 0) cityAdd(spots, materials, world, ox - 3, oz + z, baseY + 1, Material.SPRUCE_PLANKS);
                        if (z != 0) cityAdd(spots, materials, world, ox + 3, oz + z, baseY + 1, Material.SPRUCE_PLANKS);
                    }
                    for (int x = -7; x <= 7; x++) {
                        if (Math.abs(x) > 1) cityAdd(spots, materials, world, ox + x, oz - 2, baseY + 1, Material.SPRUCE_PLANKS);
                    }
                    cityWindows(spots, materials, world, ox, oz, baseY, 17, 13);
                    cityDoor(spots, materials, states, world, ox, oz + 6, baseY + 1, Material.SPRUCE_DOOR, "south");
                    cityGableRoof(spots, materials, world, ox, oz, baseY + 5, 17, 13, Material.SPRUCE_STAIRS, Material.SPRUCE_PLANKS);
                    // Council table and seats in the main chamber; desks and archive in side rooms.
                    for (int x = -2; x <= 2; x++) {
                        cityAdd(spots, materials, world, ox + x, oz - 1, baseY + 1, Material.DARK_OAK_PLANKS);
                        cityAdd(spots, materials, world, ox + x, oz - 3, baseY + 1, Material.SPRUCE_STAIRS);
                        cityAdd(spots, materials, world, ox + x, oz + 1, baseY + 1, Material.SPRUCE_STAIRS);
                    }
                    cityAdd(spots, materials, world, ox - 6, oz - 4, baseY + 1, Material.BOOKSHELF);
                    cityAdd(spots, materials, world, ox - 5, oz - 4, baseY + 1, Material.BOOKSHELF);
                    cityAdd(spots, materials, world, ox + 5, oz - 4, baseY + 1, Material.CHEST);
                    cityAdd(spots, materials, world, ox + 6, oz - 4, baseY + 1, Material.BARREL);
                    cityAdd(spots, materials, world, ox - 6, oz + 3, baseY + 1, Material.LECTERN);
                    cityAdd(spots, materials, world, ox + 6, oz + 3, baseY + 1, Material.CRAFTING_TABLE);
                    cityLantern(spots, materials, world, ox - 5, oz, baseY + 4);
                    cityLantern(spots, materials, world, ox + 5, oz, baseY + 4);
                    cityLantern(spots, materials, world, ox, oz - 5, baseY + 4);
                    cityPath(spots, materials, world, ox, oz + 8, baseY, 5);
                }
                case 1, 2 -> { // Two visually different residential houses
                    Material wood = type == 1 ? Material.SPRUCE_PLANKS : Material.DARK_OAK_PLANKS;
                    Material log = type == 1 ? Material.SPRUCE_LOG : Material.DARK_OAK_LOG;
                    Material stairs = type == 1 ? Material.SPRUCE_STAIRS : Material.DARK_OAK_STAIRS;
                    Material foundation = type == 1 ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS;
                    cityFloor(spots, materials, world, ox, oz, baseY, 7, 7, foundation);
                    cityRoomWalls(spots, materials, states, world, ox, oz, baseY, 7, 7, 4, wood, log, true);
                    cityWindows(spots, materials, world, ox, oz, baseY, 7, 7);
                    cityDoor(spots, materials, states, world, ox, oz + 3, baseY + 1,
                            type == 1 ? Material.SPRUCE_DOOR : Material.DARK_OAK_DOOR, "south");
                    // Gabled roof: stair rows climb toward the ridge instead of a flat stone lid.
                    cityGableRoof(spots, materials, world, ox, oz, baseY + 4, 7, 7, stairs, wood);
                    cityInterior(spots, materials, world, ox, oz, baseY, false);
                    cityYard(spots, materials, world, ox, oz + 8, baseY, 9, 7);
                    cityPath(spots, materials, world, ox, oz + 4, baseY, 3);
                }
                case 3, 6 -> { // Market and cafe with counter, storage, seating
                    Material wood = type == 3 ? Material.OAK_PLANKS : Material.BIRCH_PLANKS;
                    Material log = type == 3 ? Material.OAK_LOG : Material.BIRCH_LOG;
                    Material stairs = type == 3 ? Material.OAK_STAIRS : Material.BIRCH_STAIRS;
                    cityFloor(spots, materials, world, ox, oz, baseY, 9, 7, Material.COBBLED_DEEPSLATE);
                    cityRoomWalls(spots, materials, states, world, ox, oz, baseY, 9, 7, 4, wood, log, true);
                    cityWindows(spots, materials, world, ox, oz, baseY, 9, 7);
                    cityDoor(spots, materials, states, world, ox, oz + 3, baseY + 1, Material.OAK_DOOR, "south");
                    cityRoof(spots, materials, world, ox, oz, baseY + 4, 9, 7, stairs, wood);
                    cityAdd(spots, materials, world, ox - 2, oz - 1, baseY + 1, Material.BARREL);
                    cityAdd(spots, materials, world, ox + 2, oz - 1, baseY + 1, Material.CHEST);
                    cityAdd(spots, materials, world, ox, oz - 1, baseY + 1, Material.CRAFTING_TABLE);
                    cityAdd(spots, materials, world, ox - 2, oz + 1, baseY + 1, Material.SPRUCE_STAIRS);
                    cityAdd(spots, materials, world, ox + 2, oz + 1, baseY + 1, Material.SPRUCE_STAIRS);
                    cityAdd(spots, materials, world, ox, oz + 1, baseY + 1, Material.OAK_FENCE);
                    cityAdd(spots, materials, world, ox - 3, oz - 2, baseY + 1, Material.BOOKSHELF);
                    cityLantern(spots, materials, world, ox, oz, baseY + 3);
                    cityYard(spots, materials, world, ox, oz + 8, baseY, 11, 5);
                }
                case 4 -> { // Real crop plot with hydrated rows and planted wheat/carrot/potato
                    for (int x = -5; x <= 5; x++) {
                        for (int z = -4; z <= 4; z++) {
                            int ax = ox + x, az = oz + z;
                            if (x == 0) {
                                cityAdd(spots, materials, world, ax, az, baseY, Material.WATER);
                            } else if (Math.abs(x) == 5 || Math.abs(z) == 4) {
                                cityAdd(spots, materials, world, ax, az, baseY, Material.OAK_FENCE);
                            } else {
                                cityAdd(spots, materials, world, ax, az, baseY, Material.FARMLAND);
                                Location crop = new Location(world, ax, baseY + 1, az);
                                spots.add(crop); materials.put(crop, Material.WHEAT);
                                states.put(crop, "minecraft:wheat[age=0]");
                            }
                        }
                    }
                    cityAdd(spots, materials, world, ox + 6, oz, baseY, Material.COMPOSTER);
                    cityAdd(spots, materials, world, ox + 6, oz + 1, baseY, Material.BARREL);
                    cityPath(spots, materials, world, ox, oz + 5, baseY, 3);
                }
                case 5 -> { // Mine entrance with timber supports and storage
                    cityFloor(spots, materials, world, ox, oz, baseY, 7, 5, Material.COBBLED_DEEPSLATE);
                    for (int y = 1; y <= 4; y++) {
                        cityAdd(spots, materials, world, ox - 2, oz - 2, baseY + y, Material.SPRUCE_LOG);
                        cityAdd(spots, materials, world, ox + 2, oz - 2, baseY + y, Material.SPRUCE_LOG);
                        cityAdd(spots, materials, world, ox - 2, oz + 2, baseY + y, Material.SPRUCE_LOG);
                        cityAdd(spots, materials, world, ox + 2, oz + 2, baseY + y, Material.SPRUCE_LOG);
                    }
                    cityAdd(spots, materials, world, ox, oz - 2, baseY + 1, Material.RAIL);
                    cityAdd(spots, materials, world, ox, oz - 2, baseY + 2, Material.RAIL);
                    cityAdd(spots, materials, world, ox - 1, oz + 2, baseY + 1, Material.BARREL);
                    cityAdd(spots, materials, world, ox + 1, oz + 2, baseY + 1, Material.CHEST);
                    cityLantern(spots, materials, world, ox, oz, baseY + 3);
                }
                case 7 -> { // Forge / workshop
                    cityFloor(spots, materials, world, ox, oz, baseY, 7, 7, Material.STONE_BRICKS);
                    cityRoomWalls(spots, materials, states, world, ox, oz, baseY, 7, 7, 4,
                            Material.BRICKS, Material.STONE_BRICK_WALL, true);
                    cityDoor(spots, materials, states, world, ox, oz + 3, baseY + 1, Material.IRON_DOOR, "south");
                    cityRoof(spots, materials, world, ox, oz, baseY + 4, 7, 7, Material.STONE_BRICK_STAIRS, Material.BRICKS);
                    cityAdd(spots, materials, world, ox - 1, oz - 1, baseY + 1, Material.FURNACE);
                    cityAdd(spots, materials, world, ox, oz - 1, baseY + 1, Material.BLAST_FURNACE);
                    cityAdd(spots, materials, world, ox + 1, oz - 1, baseY + 1, Material.ANVIL);
                    cityAdd(spots, materials, world, ox - 2, oz + 1, baseY + 1, Material.CHEST);
                    cityAdd(spots, materials, world, ox + 2, oz + 1, baseY + 1, Material.BARREL);
                    cityLantern(spots, materials, world, ox, oz, baseY + 3);
                }
                case 8 -> { // Portal courtyard: use the nearest existing portal, otherwise build and ignite one.
                    cityFloor(spots, materials, world, ox, oz, baseY, 9, 9, Material.STONE_BRICKS);
                    if (existingPortal == null) {
                        for (int y = 0; y <= 4; y++) {
                            cityAdd(spots, materials, world, ox - 2, oz, baseY + y, Material.OBSIDIAN);
                            cityAdd(spots, materials, world, ox + 2, oz, baseY + y, Material.OBSIDIAN);
                        }
                        for (int x = -1; x <= 1; x++) {
                            cityAdd(spots, materials, world, ox + x, oz, baseY, Material.OBSIDIAN);
                            cityAdd(spots, materials, world, ox + x, oz, baseY + 4, Material.OBSIDIAN);
                        }
                    } else {
                        cityRoadBetween(spots, materials, world, center, existingPortal, 3);
                        cityAdd(spots, materials, world, ox - 4, oz + 3, baseY + 1, Material.BARREL);
                    }
                    cityAdd(spots, materials, world, ox - 4, oz + 3, baseY + 1, Material.CHEST);
                    cityAdd(spots, materials, world, ox + 4, oz + 3, baseY + 1, Material.BARREL);
                    cityLantern(spots, materials, world, ox - 3, oz - 2, baseY + 2);
                    cityLantern(spots, materials, world, ox + 3, oz - 2, baseY + 2);
                }
                case 9 -> { // Large central warehouse with storage aisles and loading yard
                    cityFloor(spots, materials, world, ox, oz, baseY, 17, 13, Material.STONE_BRICKS);
                    cityRoomWalls(spots, materials, states, world, ox, oz, baseY, 17, 13, 6,
                            Material.SPRUCE_PLANKS, Material.STONE_BRICKS, true);
                    cityWindows(spots, materials, world, ox, oz, baseY, 17, 13);
                    cityDoor(spots, materials, states, world, ox, oz + 6, baseY + 1, Material.SPRUCE_DOOR, "south");
                    // Broad roof: a stepped gable that fully covers the 17x13 building.
                    cityGableRoof(spots, materials, world, ox, oz, baseY + 6, 17, 13,
                            Material.SPRUCE_STAIRS, Material.SPRUCE_PLANKS);
                    // Two long storage aisles with clear walking lanes between them.
                    for (int z : new int[]{-4, -2, 2, 4}) {
                        for (int x : new int[]{-6, -4, 4, 6}) {
                            cityAdd(spots, materials, world, ox + x, oz + z, baseY + 1,
                                    ((x + z) % 2 == 0) ? Material.BARREL : Material.CHEST);
                        }
                    }
                    for (int x : new int[]{-2, 0, 2}) {
                        cityAdd(spots, materials, world, ox + x, oz - 5, baseY + 1, Material.CRAFTING_TABLE);
                    }
                    cityAdd(spots, materials, world, ox - 7, oz, baseY + 1, Material.BARREL);
                    cityAdd(spots, materials, world, ox + 7, oz, baseY + 1, Material.BARREL);
                    cityAdd(spots, materials, world, ox - 7, oz - 5, baseY + 1, Material.LECTERN);
                    cityAdd(spots, materials, world, ox + 7, oz - 5, baseY + 1, Material.SMITHING_TABLE);
                    cityLantern(spots, materials, world, ox - 7, oz + 5, baseY + 4);
                    cityLantern(spots, materials, world, ox + 7, oz + 5, baseY + 4);
                    cityYard(spots, materials, world, ox, oz + 9, baseY, 19, 7);
                    cityPath(spots, materials, world, ox, oz + 7, baseY, 5);
                }
                default -> { // Massive perimeter wall with controlled gate and reinforced towers
                    int wallRadius = 64;
                    for (int degree = 0; degree < 360; degree++) {
                        double a = Math.toRadians(degree);
                        int x = ox + (int)Math.round(Math.cos(a) * wallRadius);
                        int z = oz + (int)Math.round(Math.sin(a) * wallRadius);
                        boolean gate = Math.abs(x - ox) <= 2 && z > oz + wallRadius - 2;
                        if (gate) continue;
                        int localBaseY = (int) Math.floor(resolveGroundY(world, x, z, baseY));
                        for (int y = 0; y <= 6; y++) {
                            Material wallMat = y == 0 ? Material.STONE_BRICKS : (y == 6 ? Material.STONE_BRICK_WALL : Material.MOSSY_STONE_BRICKS);
                            cityAdd(spots, materials, world, x, z, localBaseY + y, wallMat);
                        }
                    }
                    // Gate piers and a deliberately open 5-block passage for NPC navigation.
                    int gateBaseY = (int) Math.floor(resolveGroundY(world, ox, oz + wallRadius, baseY));
                    for (int side : new int[]{-3, 3}) {
                        for (int y = 0; y <= 6; y++) cityAdd(spots, materials, world, ox + side, oz + wallRadius, gateBaseY + y, Material.CHISELED_STONE_BRICKS);
                        cityAdd(spots, materials, world, ox + side, oz + wallRadius - 1, gateBaseY + 1, Material.LANTERN);
                    }
                    for (int[] tower : new int[][]{{0,-wallRadius},{wallRadius,0},{-wallRadius,0}}) {
                        int towerX = ox + tower[0], towerZ = oz + tower[1];
                        int towerBaseY = (int) Math.floor(resolveGroundY(world, towerX, towerZ, baseY));
                        for (int y = 0; y <= 9; y++) {
                            cityAdd(spots, materials, world, towerX - 2, towerZ - 2, towerBaseY + y, Material.STONE_BRICKS);
                            cityAdd(spots, materials, world, towerX + 2, towerZ - 2, towerBaseY + y, Material.STONE_BRICKS);
                            cityAdd(spots, materials, world, towerX - 2, towerZ + 2, towerBaseY + y, Material.STONE_BRICKS);
                            cityAdd(spots, materials, world, towerX + 2, towerZ + 2, towerBaseY + y, Material.STONE_BRICKS);
                        }
                        cityFloor(spots, materials, world, towerX, towerZ, towerBaseY + 9, 5, 5, Material.SPRUCE_PLANKS);
                    }
                    cityPath(spots, materials, world, ox, oz + wallRadius - 3, baseY, 5);
                }
            }

            // У одной координаты может быть несколько ролей в макете (стена -> окно,
            // стена -> дверь, пол -> мебель). Оставляем последнюю, наиболее конкретную.
            Map<Location, Material> uniquePlan = new LinkedHashMap<>();
            for (Location planned : spots) uniquePlan.put(planned, materials.getOrDefault(planned, Material.COBBLESTONE));
            spots.clear();
            spots.addAll(uniquePlan.keySet());
            materials.clear();
            materials.putAll(uniquePlan);
            // Target count must be calculated AFTER de-duplication. Otherwise the builder
            // can finish every unique coordinate but wait forever for duplicate entries.
            CivilTask task = new CivilTask(CivilTaskKind.BUILD_SHELTER, true, false, null,
                    Math.max(1, spots.size()), spots);
            task.plannedMaterials.putAll(materials);
            task.plannedBlockData.putAll(states);
            // Beds are real paired blocks, not decorative single blocks.
            if (type == 1 || type == 2) {
                Location bedFoot = new Location(world, ox - 1, baseY + 1, oz - 2);
                Location bedHead = new Location(world, ox, baseY + 1, oz - 2);
                task.plannedBlockData.put(bedFoot, "minecraft:red_bed[facing=east,part=foot,occupied=false]");
                task.plannedBlockData.put(bedHead, "minecraft:red_bed[facing=east,part=head,occupied=false]");
            }
            return task;
        }

        private Location findNearestNetherPortal(Location from, int radius) {
            if (from == null || from.getWorld() == null) return null;
            World world = from.getWorld();
            int cx = from.getBlockX(), cz = from.getBlockZ();
            int minY = Math.max(world.getMinHeight(), from.getBlockY() - 24);
            int maxY = Math.min(world.getMaxHeight() - 1, from.getBlockY() + 24);
            Location nearest = null;
            double best = (double) radius * radius;
            int minChunkX = (cx - radius) >> 4, maxChunkX = (cx + radius) >> 4;
            int minChunkZ = (cz - radius) >> 4, maxChunkZ = (cz + radius) >> 4;
            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                    if (!world.isChunkLoaded(chunkX, chunkZ)) continue;
                    int x0 = Math.max(cx - radius, chunkX << 4);
                    int x1 = Math.min(cx + radius, (chunkX << 4) + 15);
                    int z0 = Math.max(cz - radius, chunkZ << 4);
                    int z1 = Math.min(cz + radius, (chunkZ << 4) + 15);
                    for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                        for (int y = minY; y <= maxY; y++) {
                            if (world.getBlockAt(x, y, z).getType() != Material.NETHER_PORTAL) continue;
                            double dx = x + 0.5 - from.getX();
                            double dy = y + 0.5 - from.getY();
                            double dz = z + 0.5 - from.getZ();
                            double distance = dx * dx + dy * dy + dz * dz;
                            if (distance < best) {
                                best = distance;
                                nearest = new Location(world, x + 0.5, y, z + 0.5);
                            }
                        }
                    }
                }
            }
            return nearest;
        }

        private void cityRoadBetween(List<Location> spots, Map<Location, Material> mats, World world,
                                     Location start, Location end, int width) {
            int x0 = start.getBlockX(), z0 = start.getBlockZ();
            int x1 = end.getBlockX(), z1 = end.getBlockZ();
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            if (steps <= 0) return;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                int x = (int) Math.round(x0 + (x1 - x0) * t);
                int z = (int) Math.round(z0 + (z1 - z0) * t);
                int y = (int) Math.floor(resolveGroundY(world, x, z, start.getY() + (end.getY() - start.getY()) * t));
                for (int side = -width / 2; side <= width / 2; side++) {
                    int px = x + (Math.abs(x1 - x0) >= Math.abs(z1 - z0) ? 0 : side);
                    int pz = z + (Math.abs(x1 - x0) >= Math.abs(z1 - z0) ? side : 0);
                    cityAdd(spots, mats, world, px, pz, y, Material.DIRT_PATH);
                }
            }
        }

        private void cityAdd(List<Location> spots, Map<Location, Material> mats, World w,
                             int x, int z, int y, Material material) {
            Location l = new Location(w, x, y, z);
            spots.add(l);
            mats.put(l, material);
        }

        private void cityFloor(List<Location> spots, Map<Location, Material> mats, World w,
                               int cx, int cz, int y, int width, int depth, Material material) {
            for (int x = -width / 2; x <= width / 2; x++)
                for (int z = -depth / 2; z <= depth / 2; z++) cityAdd(spots, mats, w, cx + x, cz + z, y, material);
        }

        private void cityRoomWalls(List<Location> spots, Map<Location, Material> mats, Map<Location, String> states,
                                   World w, int cx, int cz, int y, int width, int depth, int height,
                                   Material wall, Material corner, boolean leaveDoor) {
            int hw = width / 2, hd = depth / 2;
            for (int level = 1; level <= height; level++) {
                for (int x = -hw; x <= hw; x++) {
                    if (!(leaveDoor && x == 0)) cityAdd(spots, mats, w, cx + x, cz + hd, y + level, wall);
                    cityAdd(spots, mats, w, cx + x, cz - hd, y + level, wall);
                }
                for (int z = -hd + 1; z < hd; z++) {
                    cityAdd(spots, mats, w, cx - hw, cz + z, y + level, wall);
                    cityAdd(spots, mats, w, cx + hw, cz + z, y + level, wall);
                }
            }
            for (int x : new int[]{-hw, hw}) for (int z : new int[]{-hd, hd})
                for (int level = 1; level <= height; level++) cityAdd(spots, mats, w, cx + x, cz + z, y + level, corner);
        }

        private void cityWindows(List<Location> spots, Map<Location, Material> mats, World w,
                                 int cx, int cz, int y, int width, int depth) {
            int hw = width / 2, hd = depth / 2;
            // Two-block-high glazed windows read clearly as windows, not fence openings.
            for (int x : new int[]{-hw + 2, hw - 2}) {
                for (int level = 2; level <= 3; level++) {
                    cityAdd(spots, mats, w, cx + x, cz - hd, y + level, Material.GLASS_PANE);
                    cityAdd(spots, mats, w, cx + x, cz + hd, y + level, Material.GLASS_PANE);
                }
            }
            for (int z : new int[]{-hd + 2, hd - 2}) {
                for (int level = 2; level <= 3; level++) {
                    cityAdd(spots, mats, w, cx - hw, cz + z, y + level, Material.GLASS_PANE);
                    cityAdd(spots, mats, w, cx + hw, cz + z, y + level, Material.GLASS_PANE);
                }
            }
        }

        private void cityDoor(List<Location> spots, Map<Location, Material> mats, Map<Location, String> states,
                              World w, int x, int z, int y, Material door, String facing) {
            Location lower = new Location(w, x, y, z);
            Location upper = new Location(w, x, y + 1, z);
            spots.add(lower); mats.put(lower, door);
            states.put(lower, "minecraft:" + door.name().toLowerCase(Locale.ROOT) + "[facing=" + facing + ",half=lower,hinge=left,open=false,powered=false]");
            spots.add(upper); mats.put(upper, door);
            states.put(upper, "minecraft:" + door.name().toLowerCase(Locale.ROOT) + "[facing=" + facing + ",half=upper,hinge=left,open=false,powered=false]");
        }

        private void cityRoof(List<Location> spots, Map<Location, Material> mats, World w,
                              int cx, int cz, int y, int width, int depth, Material stair, Material ridge) {
            for (int x = -width / 2; x <= width / 2; x++) {
                for (int z : new int[]{-depth / 2, depth / 2}) cityAdd(spots, mats, w, cx + x, cz + z, y, stair);
            }
            for (int x = -width / 2; x <= width / 2; x++)
                for (int z = -depth / 2 + 1; z < depth / 2; z++) cityAdd(spots, mats, w, cx + x, cz + z, y + 1, ridge);
        }

        private void cityGableRoof(List<Location> spots, Map<Location, Material> mats, World w,
                                   int cx, int cz, int y, int width, int depth, Material stair, Material ridge) {
            int hw = width / 2, hd = depth / 2;
            int halfDepth = Math.max(2, hd);
            // Every roof row is continuous. This avoids the floating, disconnected
            // stair strips visible in the previous screenshots.
            for (int step = 0; step < halfDepth; step++) {
                int z1 = -hd + step;
                int z2 = hd - step;
                for (int x = -hw; x <= hw; x++) {
                    cityAdd(spots, mats, w, cx + x, cz + z1, y + step, stair);
                    if (z2 != z1) cityAdd(spots, mats, w, cx + x, cz + z2, y + step, stair);
                }
            }
            int ridgeY = y + Math.max(1, halfDepth - 1);
            for (int x = -hw; x <= hw; x++) {
                cityAdd(spots, mats, w, cx + x, cz, ridgeY, ridge);
            }
        }

        private void cityInterior(List<Location> spots, Map<Location, Material> mats, World w,
                                  int cx, int cz, int y, boolean hall) {
            cityAdd(spots, mats, w, cx - 2, cz - 1, y + 1, Material.CHEST);
            cityAdd(spots, mats, w, cx + 2, cz - 1, y + 1, Material.BARREL);
            cityAdd(spots, mats, w, cx - 2, cz + 1, y + 1, Material.BOOKSHELF);
            cityAdd(spots, mats, w, cx + 2, cz + 1, y + 1, Material.CRAFTING_TABLE);
            cityAdd(spots, mats, w, cx - 2, cz + 2, y + 1, Material.SPRUCE_STAIRS);
            cityAdd(spots, mats, w, cx + 2, cz + 2, y + 1, Material.SPRUCE_STAIRS);
            cityAdd(spots, mats, w, cx, cz - 2, y + 1, Material.RED_CARPET);
            cityAdd(spots, mats, w, cx, cz + 2, y + 1, Material.LANTERN);
            if (!hall) {
                Location foot = new Location(w, cx - 1, y + 1, cz - 2);
                Location head = new Location(w, cx, y + 1, cz - 2);
                spots.add(foot); mats.put(foot, Material.RED_BED);
                spots.add(head); mats.put(head, Material.RED_BED);
                // Correct two-block bed halves and facing are applied by BuilderAI.
                // The exact part property is kept in the task state map by the caller below.
            } else {
                cityAdd(spots, mats, w, cx - 3, cz, y + 1, Material.SPRUCE_STAIRS);
                cityAdd(spots, mats, w, cx + 3, cz, y + 1, Material.SPRUCE_STAIRS);
            }
        }

        private void cityYard(List<Location> spots, Map<Location, Material> mats, World w,
                              int cx, int cz, int y, int width, int depth) {
            int hw = width / 2, hd = depth / 2;
            for (int x = -hw; x <= hw; x++) {
                cityAdd(spots, mats, w, cx + x, cz - hd, y, Material.OAK_FENCE);
                cityAdd(spots, mats, w, cx + x, cz + hd, y, Material.OAK_FENCE);
            }
            for (int z = -hd + 1; z < hd; z++) {
                cityAdd(spots, mats, w, cx - hw, cz + z, y, Material.OAK_FENCE);
                cityAdd(spots, mats, w, cx + hw, cz + z, y, Material.OAK_FENCE);
            }
            cityAdd(spots, mats, w, cx, cz + hd, y, Material.OAK_FENCE_GATE);
            cityAdd(spots, mats, w, cx - hw + 1, cz - hd + 1, y + 1, Material.FLOWER_POT);
            cityAdd(spots, mats, w, cx + hw - 1, cz - hd + 1, y + 1, Material.POPPY);
            cityAdd(spots, mats, w, cx + hw - 1, cz + hd - 1, y + 1, Material.LANTERN);
        }

        private void cityPath(List<Location> spots, Map<Location, Material> mats, World w,
                              int cx, int cz, int y, int width) {
            for (int z = -4; z <= 4; z++) for (int x = -width / 2; x <= width / 2; x++)
                cityAdd(spots, mats, w, cx + x, cz + z, y, (z % 3 == 0 ? Material.STONE_BRICKS : Material.DIRT_PATH));
        }

        private void cityLantern(List<Location> spots, Map<Location, Material> mats, World w,
                                 int x, int z, int y) {
            cityAdd(spots, mats, w, x, z, y, Material.IRON_BARS);
            cityAdd(spots, mats, w, x, z, y + 1, Material.LANTERN);
        }

        private void clearAssignments() {
            for (NullBot data : activeBots.values()) {
                if (data.activeCivilTask != null && data.activeCivilTask.leaderDirected) data.activeCivilTask = null;
                data.cityBuildQueue.clear();
                data.temporaryProfession = null;
                data.cityBuildNotBeforeMs = 0L;
                data.wanderTarget = null;
                data.stayInBase = false;
                data.baseAnchor = null;
                data.dailyRoute.clear();
                data.pendingWorkstations.clear();
                data.memoryCapacity = 12;
            }
        }
    }

    private final class BuilderAI {
        boolean stepBuild(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                activatePortalFrame(task, data);
                return false;
            }
            if (now - data.lastWorkStepMs < 90L) return true;
            data.lastWorkStepMs = now;

            // Бесконечный виртуальный строительный запас: ресурсы не забираются из инвентаря NPC.
            Material blockMat = pickBuildMaterial(data, task.focusMaterial);

            if (task.plannedSpots.isEmpty()) {
                // Восстановление схемы из цифровой памяти бота; если данных недостаточно,
                // увеличиваем рабочую память и заново строим локальный макет из типа задания.
                if (data.blueprintCipher == null || data.blueprintCipher.isBlank()) {
                    data.memoryCapacity = Math.min(64, Math.max(32, data.memoryCapacity * 2));
                    DigitalPacket recall = digitalEncoder.encodeLeaderCommand(data.personaName, Profession.BUILDERS,
                            task.kind, task.focusMaterial, Math.max(1, task.targetAmount),
                            "BLUEPRINT_RECALL|RELOAD_SCHEME|IDENTITY|" + data.personaName);
                    data.blueprintCipher = encodeLeaderWordsToDigits(
                            "восстановить макет расчистить поставить блоки фундамент стены крыша " + task.kind.name(), null);
                    if (data.identityCipher == null || data.identityCipher.isBlank()) {
                        data.identityCipher = encodeLeaderWordsToDigits(
                                "личность " + data.personaName + " роль " + data.getEffectiveProfession().name(), null);
                    }
                    data.lastLeaderDigits = data.blueprintCipher + data.identityCipher + recall.numericCipher();
                    data.recordAction("Запросил восстановление схемы цифровым кодом " + recall.numericCipher());
                }
                generateBuildSpots(bot, owner, task);
            }
            if (task.cursorIndex >= task.plannedSpots.size()) {
                return false;
            }

            Location spot = task.plannedSpots.get(task.cursorIndex);
            if (!spot.getWorld().equals(bot.getWorld())) {
                task.cursorIndex++;
                return true;
            }

            String reservationKey = cityBlockKey(spot);
            UUID reservationOwner = cityBuildBlockOwners.get(reservationKey);
            Long reservationTime = cityBuildBlockLockTimes.get(reservationKey);
            if (reservationOwner != null && !reservationOwner.equals(data.botId)
                    && reservationTime != null && now - reservationTime < 20_000L) {
                NullBot other = activeBots.get(reservationOwner);
                if (other != null) {
                    data.recordAction("Попросил " + other.personaName + " освободить общий строительный блок");
                    other.recordAction("Обсуждает с " + data.personaName + " конфликт строительных координат");
                }
                Long lastNotice = cityBuildConflictNotices.get(reservationKey);
                if (lastNotice == null || now - lastNotice > 8_000L) {
                    cityBuildConflictNotices.put(reservationKey, now);
                    for (Player nearby : bot.getWorld().getPlayers()) {
                        if (nearby.getLocation().distanceSquared(spot) <= 24.0 * 24.0) {
                            nearby.sendMessage(Component.text("[NULL TALK] " + data.personaName
                                    + ": Здесь уже работает другой строитель. Согласуем участок и не будем ставить блоки друг в друга.", NamedTextColor.GRAY));
                        }
                    }
                }
                stopHorizontalVelocity(bot);
                return true;
            }
            // A stale lock is reclaimed if a builder vanished or got stuck.
            cityBuildBlockOwners.put(reservationKey, data.botId);
            cityBuildBlockLockTimes.put(reservationKey, now);

            // Строитель подходит к колонне блока по земле. Высота крыши/башни не должна
            // заставлять навигацию пытаться идти прямо в воздух: блоки ставятся в рабочем радиусе.
            double dx = bot.getLocation().getX() - (spot.getBlockX() + 0.5);
            double dz = bot.getLocation().getZ() - (spot.getBlockZ() + 0.5);
            double horizontalDistanceSquared = dx * dx + dz * dz;
            if (horizontalDistanceSquared > 4.5 * 4.5) {
                Location approach = new Location(spot.getWorld(), spot.getBlockX() + 0.5,
                        resolveGroundY(spot.getWorld(), spot.getX(), spot.getZ(), spot.getY()), spot.getBlockZ() + 0.5);
                bot.setAI(true);
                moveBotToward(bot, approach, 0.30);
                return true;
            }

            Material placementMaterial = task.plannedMaterials.getOrDefault(spot, blockMat);
            Block targetBlock = spot.getBlock();
            if (!targetBlock.getType().isAir() && !targetBlock.isLiquid()
                    && targetBlock.getType() != Material.BEDROCK
                    && targetBlock.getType() != Material.OBSIDIAN
                    && targetBlock.getType() != Material.END_PORTAL_FRAME
                    && task.kind == CivilTaskKind.BUILD_SHELTER
                    && targetBlock.getType() != placementMaterial
                    && botMayChange(bot, targetBlock, Material.AIR)) {
                Material oldType = targetBlock.getType();
                if (botHarvest(bot, data, targetBlock, oldType)) {
                    bot.swingMainHand();
                    data.recordAction("Расчистил место под макет: " + oldType.name().toLowerCase(Locale.ROOT));
                    return true; // та же точка останется активной; на следующем цикле бот поставит блок схемы.
                }
            }
            if (targetBlock.getType() == placementMaterial) {
                String existingBlockState = task.plannedBlockData.get(spot);
                if (existingBlockState != null) {
                    try {
                        targetBlock.setBlockData(Bukkit.createBlockData(existingBlockState), false);
                    } catch (IllegalArgumentException invalidState) {
                        getLogger().warning("Invalid city block state '" + existingBlockState + "': " + invalidState.getMessage());
                    }
                }
                task.completedCount++;
                cityBuildBlockOwners.remove(reservationKey, data.botId);
                cityBuildBlockLockTimes.remove(reservationKey);
                task.cursorIndex++;
                if (task.isComplete()) activatePortalFrame(task, data);
                return !task.isComplete();
            }
            if (targetBlock.getType().isAir() || targetBlock.isLiquid() || task.kind == CivilTaskKind.REPAIR_STRUCTURE) {
                if (botMayChange(bot, targetBlock, placementMaterial)) {
                    targetBlock.setType(placementMaterial, false);
                    String blockState = task.plannedBlockData.get(spot);
                    if (blockState != null) {
                        try {
                            targetBlock.setBlockData(Bukkit.createBlockData(blockState), false);
                        } catch (IllegalArgumentException invalidState) {
                            getLogger().warning("Invalid city block state '" + blockState + "': " + invalidState.getMessage());
                        }
                    }
                    bot.swingMainHand();
                    bot.getWorld().playSound(spot, Sound.BLOCK_STONE_PLACE, 0.8f, 1.0f);
                    task.completedCount++;
                    data.recordAction("Построил " + placementMaterial.name().toLowerCase(Locale.ROOT) + " (" + task.completedCount + "/" + task.targetAmount + ")");
                } else {
                    cityBuildBlockOwners.remove(reservationKey, data.botId);
                    cityBuildBlockLockTimes.remove(reservationKey);
                    return false;
                }
            } else {
                // Блок занят и не может быть заменён: пропускаем его, не зацикливаясь.
                task.completedCount++;
            }
            cityBuildBlockOwners.remove(reservationKey, data.botId);
            cityBuildBlockLockTimes.remove(reservationKey);
            task.cursorIndex++;
            if (task.isComplete()) activatePortalFrame(task, data);
            return !task.isComplete();
        }

        private void activatePortalFrame(CivilTask task, NullBot data) {
            if (task.plannedMaterials.isEmpty()
                    || !task.plannedMaterials.containsValue(Material.OBSIDIAN)) return;
            int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
            World world = null;
            for (Map.Entry<Location, Material> entry : task.plannedMaterials.entrySet()) {
                if (entry.getValue() != Material.OBSIDIAN) continue;
                Location l = entry.getKey();
                world = l.getWorld();
                minX = Math.min(minX, l.getBlockX()); maxX = Math.max(maxX, l.getBlockX());
                minY = Math.min(minY, l.getBlockY()); maxY = Math.max(maxY, l.getBlockY());
                minZ = Math.min(minZ, l.getBlockZ()); maxZ = Math.max(maxZ, l.getBlockZ());
            }
            if (world == null || maxX - minX != 4 || maxY - minY != 4 || maxZ != minZ) return;
            // Do not light an incomplete frame. All four sides must really be obsidian.
            int frameZ = minZ;
            for (int y = minY; y <= maxY; y++) {
                if (world.getBlockAt(minX, y, frameZ).getType() != Material.OBSIDIAN
                        || world.getBlockAt(maxX, y, frameZ).getType() != Material.OBSIDIAN) return;
            }
            for (int x = minX; x <= maxX; x++) {
                if (world.getBlockAt(x, minY, frameZ).getType() != Material.OBSIDIAN
                        || world.getBlockAt(x, maxY, frameZ).getType() != Material.OBSIDIAN) return;
            }
            boolean changed = false;
            for (int x = minX + 1; x < maxX; x++) {
                for (int y = minY + 1; y < maxY; y++) {
                    Block inside = world.getBlockAt(x, y, frameZ);
                    if (inside.getType().isAir() || inside.getType() == Material.FIRE
                            || inside.getType() == Material.NETHER_PORTAL) {
                        inside.setType(Material.NETHER_PORTAL, false);
                        try { inside.setBlockData(Bukkit.createBlockData("minecraft:nether_portal[axis=x]"), false); }
                        catch (IllegalArgumentException ignored) { }
                        changed = true;
                    }
                }
            }
            if (changed) {
                world.playSound(new Location(world, (minX + maxX) / 2.0, minY + 1, frameZ + 0.5),
                        Sound.BLOCK_PORTAL_TRIGGER, 1.0f, 1.0f);
                data.recordAction("Завершив рамку та активував портал у Незер");
            }
        }

        private String cityBlockKey(Location location) {
            return location.getWorld().getUID() + ":" + location.getBlockX() + ":"
                    + location.getBlockY() + ":" + location.getBlockZ();
        }

        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_000L) return false;
            Material mat = pickBuildMaterial(data, null);
            if (mat == null) return false;
            Block below = bot.getLocation().clone().add(0, -1, 0).getBlock();
            if (below.isLiquid() && botMayChange(bot, below, mat) && data.removeItem(mat, 1)) {
                data.lastWorkStepMs = now;
                holdMaterialForAction(bot, data, mat, 700L, now);
                below.setType(mat, false);
                bot.swingMainHand();
                data.recordAction("Укрепил проход блоком " + mat.name().toLowerCase(Locale.ROOT));
                return true;
            }
            return false;
        }

        private Material pickBuildMaterial(NullBot data, Material focus) {
            if (focus != null && focus.isBlock()) return focus;
            return Material.COBBLESTONE;
        }

        private void generateBuildSpots(Zombie bot, Player owner, CivilTask task) {
            Location base = (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld()))
                    ? owner.getLocation() : bot.getLocation();
            World world = base.getWorld();
            Vector dir = getCardinalForward(base.getYaw());
            Vector right = new Vector(-dir.getZ(), 0, dir.getX());
            int count = Math.min(32, Math.max(4, task.targetAmount));

            for (int i = 0; i < count; i++) {
                Location spot;
                if (task.kind == CivilTaskKind.BUILD_SHELTER) {
                    int side = (i % 4) - 1;
                    int ring = i / 4;
                    spot = base.clone().add(dir.clone().multiply(3.0 + ring)).add(right.clone().multiply(side));
                } else {
                    spot = base.clone().add(dir.clone().multiply(2.0 + i)).add(0, -1, 0);
                }
                spot.setY(Math.max(world.getMinHeight() + 1, Math.min(world.getMaxHeight() - 2, spot.getBlockY())));
                task.plannedSpots.add(spot);
            }
        }
    }

    private final class RaiderAI {
        boolean stepRaid(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) return false;
            if (now - data.lastWorkStepMs < 900L) return true;
            data.lastWorkStepMs = now;

            World world = bot.getWorld();
            Location origin = bot.getLocation();

            // Рейдовый отряд ищет враждебных игроков и мобов, не трогая лидера и союзников.
            LivingEntity raidTarget = findRaidTarget(bot, data, 26.0);
            if (raidTarget != null) {
                data.currentTargetId = raidTarget.getUniqueId();
                data.state = BotBehaviorState.COMBAT;
                tryRaidLavaBucket(bot, raidTarget, data, now);
                bot.setAI(true);
                if (origin.distanceSquared(raidTarget.getLocation()) > 3.2 * 3.2) {
                    moveBotToward(bot, raidTarget.getLocation(), 0.37);
                } else if (now - data.lastAttackMs >= 650L) {
                    data.lastAttackMs = now;
                    holdItemForAction(bot, data, new ItemStack(Material.IRON_AXE, 1), 800L, now);
                    bot.swingMainHand();
                    raidTarget.damage(calculateWeaponDamage(new ItemStack(Material.IRON_AXE, 1), 7.0), bot);
                }
                return true;
            }
            if (data.state == BotBehaviorState.COMBAT) {
                data.currentTargetId = null;
                data.state = BotBehaviorState.FREE;
            }

            if ((task.kind == CivilTaskKind.RAID_TNT || task.kind == CivilTaskKind.RAID_GRIEF)
                    && allowTntRaiding && data.getItemCount(Material.TNT) > 0
                    && (task.kind == CivilTaskKind.RAID_TNT || ThreadLocalRandom.current().nextDouble() < 0.025)) {
                if (isNearProtectedLeader(origin, owner)) return true;
                Location spot = origin.clone().add(getCardinalForward(origin.getYaw()).multiply(2.0));
                if (!isNearProtectedLeader(spot, owner)
                        && botMayChange(bot, spot.getBlock(), Material.TNT)
                        && data.removeItem(Material.TNT, 1)) {
                    holdMaterialForAction(bot, data, Material.TNT, 700L, now);
                    Location fuseLoc = spot.getBlock().getLocation().add(0.5, 0.0, 0.5);
                    TNTPrimed primed = world.spawn(fuseLoc, TNTPrimed.class);
                    primed.setFuseTicks(50);
                    primed.setYield(2.5f);
                    bot.swingMainHand();
                    task.completedCount++;
                    data.recordAction("Подорвал TNT при рейде");
                    return !task.isComplete();
                }
            }

            if ((task.kind == CivilTaskKind.RAID_BURN || task.kind == CivilTaskKind.RAID_GRIEF)
                    && allowFireRaiding && data.getItemCount(Material.FLINT_AND_STEEL) > 0
                    && (task.kind == CivilTaskKind.RAID_BURN || ThreadLocalRandom.current().nextDouble() < 0.035)) {
                if (isNearProtectedLeader(origin, owner)) return true;
                Block front = origin.clone().add(getCardinalForward(origin.getYaw()).multiply(1.5)).getBlock();
                if (front.getType().isAir() && !front.getRelative(0, -1, 0).getType().isAir() && botMayChange(bot, front, Material.FIRE)) {
                    holdMaterialForAction(bot, data, Material.FLINT_AND_STEEL, 700L, now);
                    front.setType(Material.FIRE, true);
                    bot.swingMainHand();
                    task.completedCount++;
                    data.recordAction("Поджёг область при рейде");
                    return !task.isComplete();
                }
            }

            Block breakTarget = findBreakableRaidBlock(world, origin, owner);
            if (breakTarget != null) {
                double dSq = origin.distanceSquared(breakTarget.getLocation().add(0.5, 0, 0.5));
                if (dSq > 3.5 * 3.5) {
                    bot.setAI(true);
                    moveBotToward(bot, breakTarget.getLocation(), 0.31);
                    return true;
                }
                holdBestToolForMaterial(bot, data, breakTarget.getType(), 750L, now);
                bot.swingMainHand();
                Material dropped = breakTarget.getType();
                if (!botHarvest(bot, data, breakTarget, dropped)) return false;
                task.completedCount++;
                data.recordAction("Разрушил блок " + dropped.name().toLowerCase(Locale.ROOT) + " (" + task.completedCount + "/" + task.targetAmount + ")");
                return !task.isComplete();
            }

            wanderNaturallyNearAnchor(bot, owner, data, now);
            if (task.kind == CivilTaskKind.RAID_GRIEF && ThreadLocalRandom.current().nextDouble() < 0.12) {
                data.recordAction("Продолжает поиск целей и добычи для рейда");
            }
            return true;
        }

        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_800L) return false;
            Block target = findBreakableRaidBlock(bot.getWorld(), bot.getLocation(), owner);
            if (target == null) return false;
            data.lastWorkStepMs = now;
            holdBestToolForMaterial(bot, data, target.getType(), 750L, now);
            bot.swingMainHand();
            Material mat = target.getType();
            if (!botHarvest(bot, data, target, mat)) return false;
            data.recordAction("Рейдер добыл/сломал " + mat.name().toLowerCase(Locale.ROOT));
            return true;
        }

        private LivingEntity findRaidTarget(Zombie bot, NullBot data, double range) {
            LivingEntity best = null;
            double bestDistance = range * range;
            for (Entity entity : bot.getWorld().getNearbyEntities(bot.getLocation(), range, 12.0, range)) {
                if (!(entity instanceof LivingEntity living)) continue;
                if (!(living instanceof Player) && !(living instanceof Monster)) continue;
                if (!canBotAttackEntity(living, data.ownerId) || !bot.hasLineOfSight(living)) continue;
                double distance = bot.getLocation().distanceSquared(living.getLocation());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = living;
                }
            }
            return best;
        }

        private boolean isNearProtectedLeader(Location loc, Player owner) {
            if (owner == null || !owner.isOnline() || !owner.getWorld().equals(loc.getWorld())) return false;
            return loc.distanceSquared(owner.getLocation()) < (double) protectedRadiusFromLeader * protectedRadiusFromLeader;
        }

        private Block findBreakableRaidBlock(World world, Location center, Player owner) {
            int cx = center.getBlockX();
            int cy = center.getBlockY();
            int cz = center.getBlockZ();
            for (int dx = -5; dx <= 5; dx++) {
                for (int dy = -2; dy <= 3; dy++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        Block b = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                        Material m = b.getType();
                        if (m.isAir() || m == Material.BEDROCK || m == Material.OBSIDIAN || b.isLiquid()) continue;
                        if (isNearProtectedLeader(b.getLocation(), owner)) continue;
                        if (m == Material.COBBLESTONE || m == Material.STONE || m == Material.DEEPSLATE
                                || m == Material.OAK_PLANKS || m == Material.SPRUCE_PLANKS
                                || m == Material.OAK_LOG || m == Material.SPRUCE_LOG
                                || m == Material.CHEST || m == Material.BARREL || m == Material.GLASS
                                || m == Material.IRON_ORE || m == Material.DEEPSLATE_IRON_ORE
                                || m == Material.GOLD_ORE || m == Material.DEEPSLATE_GOLD_ORE
                                || m == Material.COAL_ORE || m == Material.DEEPSLATE_COAL_ORE
                                || m == Material.COPPER_ORE || m == Material.DEEPSLATE_COPPER_ORE
                                || m == Material.DIAMOND_ORE || m == Material.DEEPSLATE_DIAMOND_ORE) {
                            return b;
                        }
                    }
                }
            }
            return null;
        }
    }

    private final class GathererAI {
        boolean stepGather(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) return false;
            if (now - data.lastWorkStepMs < 550L) return true;
            data.lastWorkStepMs = now;

            if (task.kind == CivilTaskKind.GATHER_MOBS) {
                LivingEntity mob = findNearbyMobForHunting(bot, data.ownerId);
                if (mob != null) {
                    double dSq = bot.getLocation().distanceSquared(mob.getLocation());
                    if (dSq > MELEE_HIT_RANGE_SQ || !canSee(bot, mob)) {
                        bot.setAI(true);
                        moveBotToward(bot, mob.getLocation(), 0.35);
                        return true;
                    }
                    if (now - data.lastAttackMs >= 650L) {
                        data.lastAttackMs = now;
                        bot.swingMainHand();
                        mob.damage(calculateWeaponDamage(data.getSwordItem(), 9.5), bot);
                        task.completedCount++;
                    }
                    return !task.isComplete();
                }
            }

            Block resourceBlock = findResourceBlock(bot.getWorld(), bot.getLocation(), task.kind);
            if (resourceBlock != null) {
                double dSq = bot.getLocation().distanceSquared(resourceBlock.getLocation().add(0.5, 0, 0.5));
                if (dSq > 3.6 * 3.6) {
                    bot.setAI(true);
                    moveBotToward(bot, resourceBlock.getLocation(), 0.32);
                    return true;
                }
                holdBestToolForMaterial(bot, data, resourceBlock.getType(), 750L, now);
                bot.swingMainHand();
                Material dropMat = mapBlockToGatheredMaterial(resourceBlock.getType());
                if (!botHarvest(bot, data, resourceBlock, dropMat)) return false;
                task.completedCount++;
                data.recordAction("Добыл " + dropMat.name().toLowerCase(Locale.ROOT) + " (" + task.completedCount + "/" + task.targetAmount + ")");
                return !task.isComplete();
            }

            wanderNaturallyNearAnchor(bot, owner, data, now);
            return true;
        }

        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_600L) return false;
            Block block = findResourceBlock(bot.getWorld(), bot.getLocation(), null);
            if (block == null) return false;
            data.lastWorkStepMs = now;
            holdBestToolForMaterial(bot, data, block.getType(), 750L, now);
            bot.swingMainHand();
            Material dropMat = mapBlockToGatheredMaterial(block.getType());
            if (!botHarvest(bot, data, block, dropMat)) return false;
            data.recordAction("Добыватель собрал " + dropMat.name().toLowerCase(Locale.ROOT));
            return true;
        }

        private Block findResourceBlock(World world, Location center, CivilTaskKind specificKind) {
            int cx = center.getBlockX();
            int cy = center.getBlockY();
            int cz = center.getBlockZ();
            for (int dx = -5; dx <= 5; dx++) {
                for (int dy = -3; dy <= 4; dy++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        Block b = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                        Material m = b.getType();
                        if (specificKind == CivilTaskKind.GATHER_IRON) {
                            if (m == Material.IRON_ORE || m == Material.DEEPSLATE_IRON_ORE) return b;
                        } else if (specificKind == CivilTaskKind.GATHER_WOOD) {
                            if (Tag.LOGS.isTagged(m)) return b;
                        } else if (specificKind == CivilTaskKind.GATHER_COAL) {
                            if (m == Material.COAL_ORE || m == Material.DEEPSLATE_COAL_ORE) return b;
                        } else if (specificKind == CivilTaskKind.GATHER_CROPS) {
                            if (m == Material.WHEAT || m == Material.CARROTS || m == Material.POTATOES) return b;
                        } else {
                            if (m == Material.IRON_ORE || m == Material.DEEPSLATE_IRON_ORE
                                    || m == Material.COAL_ORE || m == Material.DEEPSLATE_COAL_ORE
                                    || Tag.LOGS.isTagged(m)) {
                                return b;
                            }
                        }
                    }
                }
            }
            return null;
        }

        private Material mapBlockToGatheredMaterial(Material blockMat) {
            if (blockMat == Material.IRON_ORE || blockMat == Material.DEEPSLATE_IRON_ORE) return Material.RAW_IRON;
            if (blockMat == Material.COAL_ORE || blockMat == Material.DEEPSLATE_COAL_ORE) return Material.COAL;
            if (Tag.LOGS.isTagged(blockMat)) return Material.OAK_LOG;
            if (blockMat == Material.WHEAT) return Material.BREAD;
            return blockMat;
        }

        private LivingEntity findNearbyMobForHunting(Zombie bot, UUID ownerId) {
            for (Entity e : bot.getWorld().getNearbyEntities(bot.getLocation(), 12.0, 6.0, 12.0)) {
                if (e instanceof LivingEntity living && (e instanceof Animals || e instanceof Monster) && !(e instanceof Zombie)
                        && !(e instanceof Tameable tameable && tameable.isTamed())
                        && canBotAttackEntity(living, ownerId)) {
                    return living;
                }
            }
            return null;
        }
    }

    private final class FighterAI {
        boolean stepPatrol(Zombie bot, Player owner, NullBot data, long now) {
            LivingEntity hostile = findHostileTarget(bot, data);
            if (hostile != null) {
                data.currentTargetId = hostile.getUniqueId();
                data.state = BotBehaviorState.COMBAT;
                return true;
            }
            if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())
                    && rulesSystem.getBoolean("soldiers_guard_leader", true)) {
                double distSq = bot.getLocation().distanceSquared(owner.getLocation());
                if (distSq > 7.5 * 7.5) {
                    bot.setAI(true);
                    moveBotToward(bot, owner.getLocation(), 0.31);
                    return true;
                }
            }
            return false;
        }

        LivingEntity findHostileTarget(Zombie bot, NullBot data) {
            World world = bot.getWorld();
            Location loc = bot.getLocation();
            LivingEntity best = null;
            double bestDistSq = AGGRO_RANGE_SQ;

            for (Entity e : world.getNearbyEntities(loc, 28.0, 14.0, 28.0)) {
                if (!(e instanceof LivingEntity living)) continue;
                if (!canBotAttackEntity(living, data.ownerId)) continue;
                boolean isThreat = living instanceof Monster || living instanceof Warden;
                boolean enemyPlayer = hardcoreMode.isActive() && living instanceof Player;
                if (!isThreat && !enemyPlayer) continue;
                if (!bot.hasLineOfSight(living)) continue;
                double dSq = loc.distanceSquared(living.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    best = living;
                }
            }
            return best;
        }
    }

    private final class HardcoreMode {
        private boolean active = false;
        private long expiresAtMs = 0L;

        boolean isActive() {
            return active;
        }

        void activate(Player leader, long now) {
            active = true;
            expiresAtMs = now + hardcoreDurationMs;
            for (NullBot data : activeBots.values()) {
                Entity raw = Bukkit.getEntity(data.botId);
                if (raw instanceof Zombie bot && bot.isValid() && !bot.isDead()) {
                    applyToBot(bot, data);
                }
            }
            if (leader != null && leader.isOnline()) {
                sendBotDirect(leader, "<red>Хардкор-режим активирован (<white>" + (hardcoreDurationMs / 1000L) + " сек<red>).");
            }
        }

        void deactivate() {
            active = false;
            expiresAtMs = 0L;
            for (NullBot data : activeBots.values()) {
                Entity raw = Bukkit.getEntity(data.botId);
                if (raw instanceof Zombie bot && bot.isValid() && !bot.isDead()) {
                    restoreNormalHealthIfNeeded(bot, data);
                    bot.removePotionEffect(PotionEffectType.STRENGTH);
                }
            }
        }

        void resetAll() {
            active = false;
            expiresAtMs = 0L;
        }

        void tick(long now) {
            if (active && now >= expiresAtMs) {
                deactivate();
            }
        }

        void applyToBot(Zombie bot, NullBot data) {
            AttributeInstance attr = bot.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(hardcoreHealth);
            }
            bot.setHealth(Math.min(hardcoreHealth, Math.max(bot.getHealth(), hardcoreHealth)));
            bot.addPotionEffect(new PotionEffect(
                    PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, hardcoreStrengthAmplifier, false, false, false
            ));
            data.hardcoreApplied = true;
        }

        void ensureBotBuffs(Zombie bot, NullBot data) {
            if (!data.hardcoreApplied) {
                applyToBot(bot, data);
            } else if (!bot.hasPotionEffect(PotionEffectType.STRENGTH)) {
                bot.addPotionEffect(new PotionEffect(
                        PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, hardcoreStrengthAmplifier, false, false, false
                ));
            }
        }

        void restoreNormalHealthIfNeeded(Zombie bot, NullBot data) {
            if (!data.hardcoreApplied) return;
            data.hardcoreApplied = false;
            double normalHp = BOT_NORMAL_HP;
            AttributeInstance attr = bot.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(normalHp);
            }
            if (bot.getHealth() > normalHp) {
                bot.setHealth(normalHp);
            }
        }
    }

    private final class PositionEvaluator {
        double evaluateSafetyScore(Zombie bot, NullBot data, Location candidate, LivingEntity threat) {
            if (candidate == null || candidate.getWorld() == null) return -999.0;
            World w = candidate.getWorld();
            double score = 0.0;

            Block feet = w.getBlockAt(candidate);
            Block head = w.getBlockAt(candidate.clone().add(0, 1, 0));
            Block below = w.getBlockAt(candidate.clone().add(0, -1, 0));

            if (feet.isLiquid() || head.isLiquid()) score -= 12.0;
            if (!feet.isPassable() || !head.isPassable()) score -= 8.0;
            if (below.isPassable() && !below.isLiquid()) score -= 6.0;
            if (formationMemory.isHazardNearby(w, candidate) || battlefieldMemory.hasRecentDangerNear(candidate)) {
                score -= 10.0;
            }

            if (threat != null && threat.getWorld().equals(w)) {
                double dist = candidate.distance(threat.getLocation());
                if (data.role == NullRole.MACERS || data.role == NullRole.ME) {
                    if (dist >= 4.0 && dist <= 11.0) score += 6.0;
                    else if (dist < 2.0) score -= 2.0;
                } else if (data.role == NullRole.SE) {
                    if (dist >= 5.0 && dist <= 14.0) score += 5.0;
                } else {
                    if (dist >= 2.2 && dist <= 5.0) score += 4.0;
                }
            }
            return score;
        }
    }

    private final class CombatMovementPlanner {
        private final PositionEvaluator evaluator;

        CombatMovementPlanner(PositionEvaluator evaluator) {
            this.evaluator = evaluator;
        }

        void stepMeleeAndSpecialMovement(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();
            double distSq = botLoc.distanceSquared(targetLoc);

            Vector toTarget = targetLoc.toVector().subtract(botLoc.toVector());
            if (toTarget.lengthSquared() > 0.001) {
                Location look = botLoc.clone().setDirection(toTarget);
                bot.setRotation(look.getYaw(), look.getPitch());
            }

            if (data.role == NullRole.MACERS) {
                macerCombatController.stepMacerCombat(bot, owner, target, data, now);
                return;
            }
            if (data.role == NullRole.SE) {
                spearElytraController.stepSpearElytraCombat(bot, target, data, now);
                return;
            }
            if (data.role == NullRole.ME) {
                maceElytraController.stepMaceElytraCombat(bot, target, data, now);
                return;
            }

            if (distSq > MELEE_HIT_RANGE_SQ || !canSee(bot, target)) {
                if (!rulesSystem.getBoolean("combat_chase", true)) {
                    stopHorizontalVelocity(bot);
                    return;
                }
                double speed = hardcoreMode.isActive() ? 0.41 : 0.36;
                // Распределяем бойцов вокруг цели: каждый выбирает свою сторону,
                // чтобы отряд не собирался в одну точку.
                int slot = Math.floorMod(data.spawnOrder, 6);
                double angle = (Math.PI * 2.0 * slot / 6.0);
                double radius = 1.8 + (slot % 3) * 0.45;
                Location approach = targetLoc.clone().add(Math.cos(angle) * radius, 0,
                        Math.sin(angle) * radius);
                moveBotToward(bot, approach, speed);

                double dy = targetLoc.getY() - botLoc.getY();
                if (dy > 1.25 && bot.isOnGround() && data.endStones > 0 && (now - data.lastEndStoneMs >= END_STONE_COOLDOWN_MS)) {
                    placeEndStoneUnderBotToStepUp(bot, data, now);
                }

                Location bestSpot = targetLoc.clone();
                if (evaluator.evaluateSafetyScore(bot, data, bestSpot, target) < -15.0) {
                    stopHorizontalVelocity(bot);
                }
            } else {
                stopHorizontalVelocity(bot);
                if (now - data.lastAttackMs >= 430L) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    double dmg = calculateWeaponDamage(data.getSwordItem(), 10.5);
                    if (hardcoreMode.isActive()) dmg += 0.5;
                    // Небольшая серия ударов: каждый третий удар усилен.
                    data.comboHitCount++;
                    if (data.comboHitCount % 3 == 0) dmg *= 1.35;
                    // Критический удар при падении в воздухе.
                    if (!bot.isOnGround() && bot.getVelocity().getY() < -0.08
                            && bot.getFallDistance() > 0.0f) dmg *= 1.5;
                    target.damage(dmg, bot);
                }
            }
        }
    }

    private final class EnderPearlDecisionEngine {
        private final PositionEvaluator evaluator;

        EnderPearlDecisionEngine(PositionEvaluator evaluator) {
            this.evaluator = evaluator;
        }

        void tryExecutePearl(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            if (!rulesSystem.getBoolean("combat_use_pearls", true) || data.enderPearls <= 0) return;
            if (now - data.lastPearlMs < PEARL_COOLDOWN_MS) return;
            long pearlDelay = rulesSystem.getLong("pearl_reaction_delay", 700L);
            if (now - data.targetAcquiredAtMs < pearlDelay) return;

            PearlEvaluation eval = evaluatePearl(bot, owner, target, data);
            if (eval.decision() == PearlDecision.NO_TELEPORT || eval.destination() == null) return;

            data.enderPearls--;
            data.lastPearlMs = now;
            holdMaterialForAction(bot, data, Material.ENDER_PEARL, 500L, now);

            World world = bot.getWorld();
            Location eye = bot.getEyeLocation();
            Vector dir = eval.destination().toVector().subtract(eye.toVector());
            if (dir.lengthSquared() < 0.01) dir = bot.getLocation().getDirection();
            Vector vel = dir.normalize().multiply(1.45);

            EnderPearl pearl = world.spawn(eye.add(vel.clone().normalize().multiply(0.5)), EnderPearl.class);
            pearl.setShooter(bot);
            pearl.setVelocity(vel);
            world.playSound(eye, Sound.ENTITY_ENDER_PEARL_THROW, 0.9f, 1.0f);
            data.recordAction("Эндер-перл [" + eval.decision().name() + "]: " + eval.reason());
        }

        private PearlEvaluation evaluatePearl(Zombie bot, Player owner, LivingEntity target, NullBot data) {
            Location botLoc = bot.getLocation();
            double hpRatio = bot.getHealth() / Math.max(1.0, resolveMaxHealth(bot));

            if (hpRatio < 0.25 && owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                Location safeLeader = owner.getLocation().clone().add(0, 0.5, 0);
                if (evaluator.evaluateSafetyScore(bot, data, safeLeader, target) > -5.0) {
                    return new PearlEvaluation(PearlDecision.TELEPORT_TO_LEADER, safeLeader, "низкое HP, отход к лидеру");
                }
            }

            if (target != null && target.getWorld().equals(bot.getWorld())) {
                double dist = botLoc.distance(target.getLocation());
                if (dist > 13.0) {
                    Location flank = target.getLocation().clone().add(0, 0.5, 0);
                    if (evaluator.evaluateSafetyScore(bot, data, flank, target) > -6.0) {
                        return new PearlEvaluation(PearlDecision.TELEPORT_FORWARD, flank, "сокращение дистанции с целью");
                    }
                }
            }
            return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "нет выгодной точки");
        }
    }

    private final class CombatDiscipline {
        private final EnderPearlDecisionEngine pearlEngine;
        private final CombatMovementPlanner movementPlanner;

        CombatDiscipline(EnderPearlDecisionEngine pearlEngine, CombatMovementPlanner movementPlanner) {
            this.pearlEngine = pearlEngine;
            this.movementPlanner = movementPlanner;
        }

        void stepDisciplinedCombat(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            // В режиме COMBO взгляд лидера не останавливает бойцов.
            // Остановка по взгляду применяется только в режиме FOLLOW/FORMATION.
            if (data.activeCivilTask != null && isRaidTask(data.activeCivilTask.kind)) {
                tryRaidLavaBucket(bot, target, data, now);
            }

            if (data.role == NullRole.SOLDIER && data.arrows > 0 && !data.chargingBow
                    && (now - data.lastBowShotMs >= (hardcoreMode.isActive() ? BOW_HARDCORE_COOLDOWN_MS : BOW_NORMAL_COOLDOWN_MS))) {
                double distSq = bot.getLocation().distanceSquared(target.getLocation());
                if (distSq >= 9.0 * 9.0 && distSq <= 24.0 * 24.0 && bot.hasLineOfSight(target) && ThreadLocalRandom.current().nextInt(100) < 22) {
                    nullBotBrain.beginBowCharge(bot, data, target, false, now);
                    return;
                }
            }

            if (data.role == NullRole.SOLDIER || data.role == NullRole.MACERS) {
                cobwebTacticsEngine.tryFairCombatCobweb(bot, target, data, now);
            }

            double distSq = bot.getLocation().distanceSquared(target.getLocation());
            if (distSq > 16.0 * 16.0 && rulesSystem.getBoolean("combat_use_pearls", true) && data.enderPearls > 0) {
                pearlEngine.tryExecutePearl(bot, owner, target, data, now);
            }

            movementPlanner.stepMeleeAndSpecialMovement(bot, owner, target, data, now);
        }

        void stepRetreat(Zombie bot, Player owner, NullBot data, long now) {
            if (data.retreatDestination == null || !data.retreatDestination.getWorld().equals(bot.getWorld())) {
                Location anchor = (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld()))
                        ? owner.getLocation() : bot.getLocation();
                Vector away = bot.getLocation().toVector().subtract(anchor.toVector()).setY(0);
                if (away.lengthSquared() < 0.01) away = getCardinalForward(anchor.getYaw()).multiply(-1.0);
                else away.normalize();
                Location dest = anchor.clone().add(away.multiply(16.0));
                dest.setY(resolveGroundY(bot.getWorld(), dest.getX(), dest.getZ(), anchor.getY()));
                data.retreatDestination = dest;
            }

            double distSq = bot.getLocation().distanceSquared(data.retreatDestination);
            if (distSq <= 2.25 || now - data.targetAcquiredAtMs > 8_000L) {
                data.retreatActive = false;
                data.retreatDestination = null;
                data.currentTargetId = null;
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                stopHorizontalVelocity(bot);
                return;
            }

            bot.setAI(true);
            moveBotToward(bot, data.retreatDestination, 0.38);
        }
    }

    private final class RetreatCommandProcessor {
        boolean isRetreatCommand(String lower) {
            if (RETREAT_EXACT_PATTERN.matcher(lower).matches()) return true;
            if (BACK_ORDER_PATTERN.matcher(lower).matches()) return true;
            return containsAny(lower,
                    "отступаем", "отступайте", "отступай", "отступите", "отступить", "отходим", "отойдите", "сваливаем",
                    "відступаємо", "відступайте", "відступай", "відступіть", "відступити", "відходимо", "відійдіть",
                    "retreat", "fall back", "pull back");
        }

        void executeRetreat(Player leader, String rawMessage, List<NullBot> ownedBots) {
            long now = System.currentTimeMillis();
            int count = 0;
            for (NullBot bot : ownedBots) {
                if (bot.isStopped()) continue;
                bot.retreatActive = true;
                bot.retreatDestination = null;
                bot.currentTargetId = null;
                bot.targetAcquiredAtMs = now;
                bot.state = BotBehaviorState.RETREAT;
                bot.recordAction("Приказ отступления от лидера: " + rawMessage);
                count++;
            }
            DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.FIGHTERS, CivilTaskKind.GUARD_LEADER, null, count, "Отступление");
            sendBotDirect(leader, "<yellow>[" + pkt.numericCipher() + "] Приказ принят: отступают ботов: <white>" + count);
        }
    }

    private final class LeaderCommandProcessor {
        void processLeaderChat(Player leader, String rawMessage) {
            List<NullBot> ownedBots = getBotsByOwner(leader.getUniqueId());
            if (ownedBots.isEmpty()) return;

            String lower = rawMessage.toLowerCase(Locale.ROOT).trim();
            Integer rows = extractRequestedRows(lower);
            boolean secondTeam = isSecondTeamPhrase(lower);
            String digits = encodeLeaderWordsToDigits(rawMessage, rows);

            if (nullBotBrain.retreatCommandProcessor.isRetreatCommand(lower)) {
                nullBotBrain.retreatCommandProcessor.executeRetreat(leader, rawMessage, ownedBots);
                return;
            }

            if (reconSystem.isReconCommand(lower)) {
                reconSystem.startReconFromLeaderChat(leader, rawMessage, ownedBots);
                return;
            }

            if (containsAny(lower, "свободный режим", "свободно", "гуляйте", "автономно", "вільний режим", "вільно", "гуляйте вільно", "free mode")) {
                setFreeMode(leader, true);
                return;
            }
            if (containsAny(lower, "в строй", "строй", "стройся", "стройтесь", "постройтесь", "ко мне", "за мной", "до мене", "за мною", "у стрій", "в стрій", "шикуйсь", "follow")) {
                setFreeMode(leader, false);
                for (NullBot b : ownedBots) {
                    if (!b.isStopped()) {
                        b.activeCivilTask = null;
                        b.retreatActive = false;
                        b.desiredFormationRows = rows;
                        b.secondTeam = secondTeam;
                        b.lastLeaderDigits = digits;
                        b.state = BotBehaviorState.FOLLOW;
                    }
                }
                sendBotDirect(leader, "<green>Отряд перестроен в строй" + (rows != null ? " (<white>" + rows + " рядов<green>)" : "") + (secondTeam ? " <gray>[вторая команда]" : "") + ".");
                return;
            }

            CivilTaskKind parsedKind = parseCivilTaskKind(lower);
            if (parsedKind != null) {
                boolean deliver = containsAny(lower, "принесите", "принеси", "верните", "верни", "принесіть");
                int targetAmt = extractTargetAmount(lower, 16);
                Material focus = mapTaskToMaterial(parsedKind);
                int assigned = 0;
                for (NullBot b : ownedBots) {
                    if (b.isStopped()) continue;
                    b.freeMode = false;
                    b.retreatActive = false;
                    b.lastLeaderDigits = digits;
                    b.activeCivilTask = new CivilTask(parsedKind, true, deliver, focus, targetAmt, null);
                    if (rulesSystem.getBoolean("bots_remember_leader_orders", true)) {
                        b.recordAction("Приказ лидера: " + parsedKind.name() + " x" + targetAmt);
                    }
                    assigned++;
                }
                DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), mapTaskToProfession(parsedKind), parsedKind, focus, targetAmt, rawMessage);
                sendBotDirect(leader, "<aqua>[" + pkt.numericCipher() + "] Задача <white>" + parsedKind.name() + " <aqua>выдана ботам: <white>" + assigned + "<aqua>.");
            }
        }

        void setFreeMode(Player leader, boolean enabled) {
            freeModeDefault = enabled;
            int updated = 0;
            for (NullBot b : getBotsByOwner(leader.getUniqueId())) {
                if (!b.isStopped()) {
                    b.freeMode = enabled;
                    b.retreatActive = false;
                    if (!enabled) {
                        b.activeCivilTask = null;
                        b.cityBuildQueue.clear();
                        b.stayInBase = false;
                        b.baseAnchor = null;
                        b.dailyRoute.clear();
                    }
                    b.state = enabled ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                    updated++;
                }
            }
            saveData();
            if (enabled) {
                sendBotDirect(leader, "<green>Свободный автономный режим включён для <white>" + updated + " <green>ботов.");
            } else {
                sendBotDirect(leader, "<yellow>Свободный режим выключен. Боты возвращаются к строю (<white>" + updated + "<yellow>).");
            }
        }

        private CivilTaskKind parseCivilTaskKind(String lower) {
            if (containsAny(lower, "мост", "моста", "мосты", "міст", "bridge")) return CivilTaskKind.BUILD_BRIDGE;
            if (containsAny(lower, "проход", "туннель", "тоннель", "прохід", "тунель", "passage")) return CivilTaskKind.BUILD_PASSAGE;
            if (containsAny(lower, "укрытие", "базу", "стена", "стену", "стены", "укриття", "стіну", "стіна", "shelter")) return CivilTaskKind.BUILD_SHELTER;
            if (containsAny(lower, "почини", "почините", "отремонтируй", "отремонтируйте", "полагодь", "repair")) return CivilTaskKind.REPAIR_STRUCTURE;
            if (containsAny(lower, "тнт", "tnt", "взорви", "взорвите", "підірви", "підірвіть")) return CivilTaskKind.RAID_TNT;
            if (containsAny(lower, "подожги", "подожгите", "сожги", "сожгите", "підпали", "підпаліть")) return CivilTaskKind.RAID_BURN;
            if (containsAny(lower, "рейд", "сломай", "сломайте", "разрушь", "разрушьте", "гриф", "грифите", "raid")) return CivilTaskKind.RAID_GRIEF;
            if (containsAny(lower, "железо", "железа", "залізо", "заліза", "iron")) return CivilTaskKind.GATHER_IRON;
            if (containsAny(lower, "дерево", "дерева", "деревья", "лес", "леса", "бревна", "ліс", "лісу", "wood")) return CivilTaskKind.GATHER_WOOD;
            if (containsAny(lower, "уголь", "угля", "вугілля", "coal")) return CivilTaskKind.GATHER_COAL;
            if (containsAny(lower, "еду", "еда", "еды", "хлеб", "хлеба", "їжу", "їжа", "їжі", "food")) return CivilTaskKind.GATHER_FOOD;
            if (containsAny(lower, "урожай", "пшеницу", "пшеницю", "врожай", "crops")) return CivilTaskKind.GATHER_CROPS;
            if (containsAny(lower, "мобов", "мобів", "охота", "охоту", "охотьтесь", "полюй", "полюйте")) return CivilTaskKind.GATHER_MOBS;
            if (containsAny(lower, "добудь", "добудьте", "собери", "соберите", "добуть", "добудьте", "збирай", "збирайте", "gather", "mine")) return CivilTaskKind.GATHER_IRON;
            if (containsAny(lower, "построй", "постройте", "стройте", "побудуй", "побудуйте", "будуй", "будуйте", "build")) return CivilTaskKind.BUILD_SHELTER;
            return null;
        }

        private Profession mapTaskToProfession(CivilTaskKind kind) {
            return switch (kind) {
                case BUILD_BRIDGE, BUILD_PASSAGE, BUILD_SHELTER, REPAIR_STRUCTURE -> Profession.BUILDERS;
                case RAID_GRIEF, RAID_TNT, RAID_BREAK, RAID_BURN, RAID_DIG, RAID_LOOT -> Profession.RAIDERS;
                case GATHER_IRON, GATHER_WOOD, GATHER_COAL, GATHER_FOOD, GATHER_CROPS, GATHER_MOBS, RECON_AREA -> Profession.GATHERERS;
                case GUARD_LEADER -> Profession.FIGHTERS;
            };
        }

        private Material mapTaskToMaterial(CivilTaskKind kind) {
            return switch (kind) {
                case BUILD_BRIDGE, BUILD_PASSAGE, BUILD_SHELTER, REPAIR_STRUCTURE -> Material.COBBLESTONE;
                case RAID_TNT -> Material.TNT;
                case RAID_BURN -> Material.FLINT_AND_STEEL;
                case GATHER_IRON -> Material.RAW_IRON;
                case GATHER_WOOD -> Material.OAK_LOG;
                case GATHER_COAL -> Material.COAL;
                case GATHER_FOOD, GATHER_CROPS -> Material.BREAD;
                default -> null;
            };
        }

        private int extractTargetAmount(String lower, int fallback) {
            Matcher m = Pattern.compile("\\b(\\d{1,3})\\b").matcher(lower);
            if (m.find()) {
                try {
                    return Math.max(1, Math.min(128, Integer.parseInt(m.group(1))));
                } catch (NumberFormatException ignored) {
                }
            }
            return fallback;
        }
    }

    private final class DigitalDictionary {
        String codeIntent(MessageIntent intent) {
            return switch (intent) {
                case RESOURCE_REQUEST -> "10";
                case RESOURCE_GRANT -> "11";
                case RESOURCE_DENY -> "12";
                case TRADE_OFFER -> "20";
                case TRADE_ACCEPT -> "21";
                case TRADE_DECLINE -> "22";
                case COUNTER_OFFER -> "23";
                case LEADER_COMMAND -> "30";
                case RETREAT_COMMAND -> "31";
                case CROWD_VOLLEY -> "32";
                case CLARIFY_NEEDED -> "40";
                case SOCIAL_BANTER -> "50";
                case RECON_REPORT -> "60";
            };
        }

        String codeMaterial(Material m) {
            if (m == null) return "00";
            return switch (m) {
                case GOLDEN_APPLE -> "01";
                case COBWEB -> "02";
                case EXPERIENCE_BOTTLE -> "03";
                case END_STONE -> "04";
                case ENDER_PEARL -> "05";
                case ARROW -> "06";
                case BOW -> "07";
                case WIND_CHARGE -> "08";
                case FIREWORK_ROCKET -> "09";
                case BREAD -> "13";
                case RAW_IRON, IRON_INGOT -> "14";
                case OAK_LOG, OAK_PLANKS -> "15";
                case COBBLESTONE -> "16";
                case COAL -> "17";
                case TNT -> "18";
                case FLINT_AND_STEEL -> "19";
                case TOTEM_OF_UNDYING -> "24";
                default -> "99";
            };
        }
    }

    private final class DigitalEncoder {
        private final DigitalDictionary dict;
        DigitalEncoder(DigitalDictionary dict) { this.dict = dict; }

        String encodeCrowdVolley(NullBot bot, int shooterCount) {
            return dict.codeIntent(MessageIntent.CROWD_VOLLEY) + dict.codeMaterial(Material.ARROW) + String.format(Locale.ROOT, "%02d", Math.min(99, shooterCount));
        }

        DigitalPacket encodeTradeOffer(NullBot proposer, NullBot target, TradeProposal proposal) {
            Material reqMat = proposal.requestedItems().keySet().stream().findFirst().orElse(null);
            int amt = reqMat != null ? proposal.requestedItems().getOrDefault(reqMat, 1) : 1;
            String cipher = dict.codeIntent(MessageIntent.TRADE_OFFER) + dict.codeMaterial(reqMat) + String.format(Locale.ROOT, "%02d", Math.min(99, amt));
            return new DigitalPacket(cipher, MessageIntent.TRADE_OFFER, proposer.personaName, target.personaName,
                    target.getEffectiveProfession(), null, reqMat, amt, proposal.kind.name(), 2, "Обмен");
        }

        DigitalPacket encodeTradeAccept(NullBot acceptor, NullBot proposer, TradeProposal proposal) {
            Material reqMat = proposal.requestedItems().keySet().stream().findFirst().orElse(null);
            int amt = reqMat != null ? proposal.requestedItems().getOrDefault(reqMat, 1) : 1;
            String cipher = dict.codeIntent(MessageIntent.TRADE_ACCEPT) + dict.codeMaterial(reqMat) + String.format(Locale.ROOT, "%02d", Math.min(99, amt));
            return new DigitalPacket(cipher, MessageIntent.TRADE_ACCEPT, acceptor.personaName, proposer.personaName,
                    proposer.getEffectiveProfession(), null, reqMat, amt, "Принято", 2, "Принято");
        }

        DigitalPacket encodeDeny(NullBot denier, NullBot requester, Material mat, String reason) {
            String cipher = dict.codeIntent(MessageIntent.RESOURCE_DENY) + dict.codeMaterial(mat) + "01";
            return new DigitalPacket(cipher, MessageIntent.RESOURCE_DENY, denier.personaName, requester.personaName,
                    requester.getEffectiveProfession(), null, mat, 1, reason, 1, reason);
        }

        DigitalPacket encodeLeaderCommand(String leaderName, Profession prof, CivilTaskKind kind, Material mat, int amount, String raw) {
            MessageIntent intent = kind == CivilTaskKind.GUARD_LEADER ? MessageIntent.RETREAT_COMMAND : MessageIntent.LEADER_COMMAND;
            String cipher = dict.codeIntent(intent) + dict.codeMaterial(mat) + String.format(Locale.ROOT, "%02d", Math.min(99, amount));
            return new DigitalPacket(cipher, intent, leaderName, "ALL", prof, kind, mat, amount, raw, 5, raw);
        }
    }

    private final class DigitalDecoder {
        private final DigitalDictionary dict;
        DigitalDecoder(DigitalDictionary dict) { this.dict = dict; }
    }

    private final class DigitalCommunication {
        void triggerAmbientCivilizationExchange(long now) {
            if (activeBots.size() < 2) return;
            List<NullBot> list = new ArrayList<>(activeBots.values());
            NullBot a = list.get(ThreadLocalRandom.current().nextInt(list.size()));
            NullBot b = list.get(ThreadLocalRandom.current().nextInt(list.size()));
            if (a.botId.equals(b.botId) || a.isStopped() || b.isStopped()) return;
            if (now - a.lastSocialChatMs < socialBanterIntervalMs) return;
            a.lastSocialChatMs = now;
            String cipher = digitalEncoder.dict.codeIntent(MessageIntent.SOCIAL_BANTER) + "0001";
            sendLeaderFeed(a, "[" + cipher + "] координирует позицию с " + b.personaName + " (" + b.getEffectiveProfession().russianLabel + ").", now);
        }
    }

    private double resolveMaxHealth(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Attribute.MAX_HEALTH);
        return attr != null ? attr.getValue() : BOT_MAX_HP;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> root = new ArrayList<>(List.of("info", "balance", "economy", "village", "admin", "rod", "add", "off", "list", "tp", "totem", "leader", "shulker", "creategroup", "deletegroup", "group"));
            if (isStrictLeaderPlayer(sender)) root.add("bot");
            String p = args[0].toLowerCase(Locale.ROOT);
            return root.stream().filter(s -> s.startsWith(p)).sorted().toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("economy")) {
            return List.of("top", "history", "give", "take").stream()
                    .filter(v -> v.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin") && isAdminSender(sender)) {
            return List.of("reload", "save", "stats", "backup", "debug", "faction")
                    .stream().filter(v -> v.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("bot") && isStrictLeaderPlayer(sender)) {
            List<String> botSubs = List.of("add", "armor", "sword", "axe", "kirka", "shield", "commander", "macers", "se", "me", "clear", "stops", "starts", "free", "hardcore", "rule");
            String p = args[1].toLowerCase(Locale.ROOT);
            return botSubs.stream().filter(s -> s.startsWith(p)).sorted().toList();
        }
        if (args.length >= 3 && args[0].equalsIgnoreCase("bot") && args[1].equalsIgnoreCase("rule") && isStrictLeaderPlayer(sender)) {
            return rulesSystem.tabCompleteRule(args);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("bot") && isStrictLeaderPlayer(sender)) {
            String act = args[1].toLowerCase(Locale.ROOT);
            String p = args[2].toLowerCase(Locale.ROOT);
            if (List.of("armor", "sword", "axe", "kirka", "shield").contains(act)) {
                return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("commander")) {
                return List.of("armor", "sword", "mace", "elytra").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("macers")) {
                return List.of("add", "armor", "mace", "sword").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("se")) {
                return List.of("add", "armor", "sword", "spear", "elytra").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("me")) {
                return List.of("add", "mace", "sword", "armor", "elytra").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("free") || act.equals("hardcore")) {
                return List.of("on", "off").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("clear")) {
                return List.of("all", "1", "5", "10", "50").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (act.equals("starts") && sender instanceof Player pl) {
                List<String> opts = new ArrayList<>(List.of("all"));
                for (Integer gid : getStoppedGroupNumbers(pl.getUniqueId())) opts.add(String.valueOf(gid));
                return opts.stream().filter(s -> s.startsWith(p)).toList();
            }
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("bot") && isStrictLeaderPlayer(sender)) {
            String act = args[1].toLowerCase(Locale.ROOT);
            String p = args[3].toLowerCase(Locale.ROOT);
            if (List.of("commander", "macers", "se", "me").contains(act) && !args[2].equalsIgnoreCase("add")) {
                return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(p)).toList();
            }
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("faction")) {
            return List.of("add", "remove", "list", "leader")
                    .stream().filter(v -> v.startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("shulker")) {
            return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("group")) {
            return List.of("user", "inv").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("group") && args[1].equalsIgnoreCase("inv")) {
            return List.of("off", "on").stream().filter(s -> s.startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("off") || args[0].equalsIgnoreCase("tp") || args[0].equalsIgnoreCase("leader"))) {
            String p = args[1].toLowerCase(Locale.ROOT);
            List<String> names = Bukkit.getOnlinePlayers().stream().map(Player::getName).sorted().collect(Collectors.toList());
            if (args[0].equalsIgnoreCase("leader")) names.add(0, "clear");
            return names.stream().filter(n -> n.toLowerCase(Locale.ROOT).startsWith(p)).toList();
        }
        return Collections.emptyList();
    }
}