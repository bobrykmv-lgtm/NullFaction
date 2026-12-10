


Значок JAVA
ChaosNullPlugin_fixed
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
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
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
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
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
    private static final double BOT_NORMAL_HP = 7.0;
    private static final double BOT_MAX_HP = 20.0;

    private static final long APPLE_EAT_DURATION_MS = 1_500L;
    private static final long APPLE_TICK_EFFECT_MS = 350L;
    private static final long APPLE_REUSE_COOLDOWN_MS = 4_500L;

    private static final long COBWEB_MIN_REACTION_DELAY_MS = 950L;
    private static final long COBWEB_BOT_COOLDOWN_MS = 7_500L;
    private static final long COBWEB_TARGET_GRACE_MS = 6_200L;

    private static final long WIND_CHARGE_COOLDOWN_MS = 3_400L;
    private static final long FIREWORK_COOLDOWN_MS = 1_450L;
    private static final long MACE_STRIKE_COOLDOWN_MS = 950L;
    private static final long SPEAR_STRIKE_COOLDOWN_MS = 750L;
    private static final int COMBAT_GROUP_UNIT_SIZE = 4;
    private static final int DEFAULT_ROLE_TOTEMS = 4;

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

    private static final Pattern TEAM_NUMBER_PATTERN = Pattern.compile(
            "(?:команда|команду|команди|группа|группу|група|групу|отряд|загін)\\s*#?(\\d+)|(\\d+)(?:-?[яауюй])?\\s*(?:команда|команду|команди|группа|группу|група|групу|отряд|загін)"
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
    private final Map<UUID, Map<String, ItemStack>> stagedShulkers = new HashMap<>();

    private final Map<UUID, NullBot> activeBots = new HashMap<>();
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
    private double hardcoreHealth = BOT_MAX_HP;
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

        getLogger().info("ChaosNull (LeafMC 1.21.11) включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size() + ", max-bots: " + maxBotsPerSpawn + ", max-total: " + maxTotalBots);
    }

    @Override
    public void onDisable() {
        if (botAiTask != null) {
            botAiTask.cancel();
            botAiTask = null;
        }
        hardcoreMode.resetAll();
        formationMemory.saveToConfig(getConfig());
        battlefieldMemory.saveToConfig(getConfig());
        rulesSystem.saveToConfig(getConfig());
        removeBots(new ArrayList<>(activeBots.values()));
        saveData();
    }

    private void ensureDefaultConfigKeys() {
        ConfigurationSection webSec = getConfig().getConfigurationSection("work-web.professions");
        if (webSec == null) {
            getConfig().set("work-web.professions.builders", 2);
            getConfig().set("work-web.professions.raiders", 2);
            getConfig().set("work-web.professions.gatherers", 4);
            getConfig().set("work-web.professions.fighters", 4);
        }
        if (!getConfig().isSet("bot-config.max-bots")) getConfig().set("bot-config.max-bots", ABSOLUTE_MAX_BOTS);
        if (!getConfig().isSet("bot-config.max-total-bots")) getConfig().set("bot-config.max-total-bots", DEFAULT_MAX_TOTAL_BOTS);
        if (!getConfig().isSet("bot-config.arrows-per-bot")) getConfig().set("bot-config.arrows-per-bot", 32);
        if (!getConfig().isSet("bot-config.wind-charges-per-bot")) getConfig().set("bot-config.wind-charges-per-bot", 32);
        if (!getConfig().isSet("bot-config.fireworks-per-bot")) getConfig().set("bot-config.fireworks-per-bot", 24);
        if (!getConfig().isSet("bot-config.totems-per-role-bot")) getConfig().set("bot-config.totems-per-role-bot", DEFAULT_ROLE_TOTEMS);
        if (!getConfig().isSet("ai-civilization.free-mode-default")) getConfig().set("ai-civilization.free-mode-default", false);
        if (!getConfig().isSet("ai-civilization.leader-chat-feed")) getConfig().set("ai-civilization.leader-chat-feed", true);
        if (!getConfig().isSet("ai-civilization.chat-throttle-ms")) getConfig().set("ai-civilization.chat-throttle-ms", CHAT_THROTTLE_MS);
        if (!getConfig().isSet("ai-civilization.social-banter-interval-ms")) getConfig().set("ai-civilization.social-banter-interval-ms", SOCIAL_BANTER_INTERVAL_MS);
        if (!getConfig().isSet("raiders.allow-tnt")) getConfig().set("raiders.allow-tnt", true);
        if (!getConfig().isSet("raiders.allow-fire")) getConfig().set("raiders.allow-fire", true);
        if (!getConfig().isSet("raiders.leader-safe-radius")) getConfig().set("raiders.leader-safe-radius", 6);
        if (!getConfig().isSet("hardcore-mode.duration-ms")) getConfig().set("hardcore-mode.duration-ms", HARDCORE_DURATION_MS);
        if (!getConfig().isSet("hardcore-mode.health")) getConfig().set("hardcore-mode.health", BOT_MAX_HP);
        if (!getConfig().isSet("hardcore-mode.strength-amplifier")) getConfig().set("hardcore-mode.strength-amplifier", 1);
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

        getConfig().set("bot-config.max-bots", ABSOLUTE_MAX_BOTS);
        getConfig().set("bot-config.max-total-bots", ABSOLUTE_MAX_BOTS);
        maxBotsPerSpawn = ABSOLUTE_MAX_BOTS;
        maxTotalBots = ABSOLUTE_MAX_BOTS;
        goldenApplesPerBot = Math.max(0, getConfig().getInt("bot-config.golden-apples-per-bot", 32));
        cobwebsPerBot = Math.max(0, getConfig().getInt("bot-config.cobwebs-per-bot", 24));
        xpBottlesPerBot = Math.max(0, getConfig().getInt("bot-config.xp-bottles-per-bot", 64));
        endStonesPerBot = Math.max(0, getConfig().getInt("bot-config.end-stones-per-bot", 64));
        enderPearlsPerBot = Math.max(0, getConfig().getInt("bot-config.ender-pearls-per-bot", 16));
        arrowsPerBot = Math.max(0, getConfig().getInt("bot-config.arrows-per-bot", 32));
        windChargesPerBot = Math.max(0, getConfig().getInt("bot-config.wind-charges-per-bot", 32));
        fireworksPerBot = Math.max(0, getConfig().getInt("bot-config.fireworks-per-bot", 24));
        combatRoleTotems = Math.max(0, getConfig().getInt("bot-config.totems-per-role-bot", DEFAULT_ROLE_TOTEMS));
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
        hardcoreHealth = Math.max(10.0, Math.min(40.0, getConfig().getDouble("hardcore-mode.health", BOT_MAX_HP)));
        hardcoreStrengthAmplifier = Math.max(0, Math.min(4, getConfig().getInt("hardcore-mode.strength-amplifier", 1)));

        workWeb.loadWeightsFromConfig(getConfig().getConfigurationSection("work-web.professions"));
        rulesSystem.loadFromConfig(getConfig());
        formationMemory.loadFromConfig(getConfig());
        battlefieldMemory.loadFromConfig(getConfig());
    }

    private void saveData() {
        getConfig().set("leader", leaderName);

        List<String> sortedMembers = new ArrayList<>(nullMembers);
        Collections.sort(sortedMembers);
        getConfig().set("members", sortedMembers);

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
                Player target = findOnlinePlayerIgnoreCase(entry.getKey());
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
        if (data.eatingApple || data.chargingBow) return;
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

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String lower = player.getName().toLowerCase(Locale.ROOT);
        if (isStrictLeaderPlayer(player)) {
            commanderSystem.onLeaderReturned(player);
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
            Player member = findOnlinePlayerIgnoreCase(memberLower);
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
                double finalDamage = event.getFinalDamage();
                boolean swordHit = isAttackedWithSword(attacker);
                if (swordHit && finalDamage > MIN_SWORD_DAMAGE_FOR_AUTO_AGGRO) {
                    battlefieldMemory.recordEnemySeen(attacker, weaponName, maceAttack, System.currentTimeMillis());
                    battlefieldMemory.recordDangerSpot(pVictim.getLocation(), "Атака мечом на лидера от " + attacker.getName(), System.currentTimeMillis());
                    if (rulesSystem.getBoolean("leader_attack_priority", true) || rulesSystem.getBoolean("leader_combat_protection", true)) {
                        assignTargetToActiveLeaderBots(ownerId, attacker, maceAttack);
                        commanderSystem.announceDefenseOrder(ownerId, attacker);
                    }
                }
            }
            return;
        }
        if (victim instanceof Player allyPlayer && isNullMember(allyPlayer)) {
            UUID ownerId = resolveOwnerForAlly();
            if (ownerId != null && attacker != null && canBotAttackEntity(attacker, ownerId)) {
                battlefieldMemory.recordAllyDanger(allyPlayer.getLocation(), System.currentTimeMillis());
                if (rulesSystem.getBoolean("bots_protect_allies", true) && rulesSystem.getBoolean("combat_assist_bots", true)
                        && rulesSystem.getBoolean("combat_auto_target", false)) {
                    assignTargetToActiveLeaderBots(ownerId, attacker, maceAttack);
                }
            }
            return;
        }

        NullBot victimBot = activeBots.get(victim.getUniqueId());
        if (victimBot != null && !victimBot.isStopped() && attacker != null && canBotAttackEntity(attacker, victimBot.ownerId)) {
            victimBot.lastMaceThreatMs = maceAttack ? System.currentTimeMillis() : victimBot.lastMaceThreatMs;
            battlefieldMemory.recordAllyDanger(victim.getLocation(), System.currentTimeMillis());
            if (rulesSystem.getBoolean("combat_assist_bots", true) && rulesSystem.getBoolean("combat_auto_target", false)) {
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

    private UUID resolveOwnerForAlly() {
        if (hasLeader()) {
            Player leader = findOnlinePlayerIgnoreCase(leaderName);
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

    private Player findOnlinePlayerIgnoreCase(String name) {
        if (name == null || name.isBlank()) return null;
        Player exact = Bukkit.getPlayerExact(name);
        if (exact != null) return exact;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getName().equalsIgnoreCase(name)) return p;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player speaker = event.getPlayer();
        String message = event.getMessage();
        if (message == null || message.isBlank()) return;
        Bukkit.getScheduler().runTask(this, () -> {
            if (activeBots.isEmpty()) return;
            if (!isStrictLeaderPlayer(speaker)) return;
            leaderCommandProcessor.processLeaderChat(speaker, message);
        });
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

    private int extractSquadTeamIndex(String lower) {
        Matcher m = TEAM_NUMBER_PATTERN.matcher(lower);
        if (m.find()) {
            String num = m.group(1) != null ? m.group(1) : m.group(2);
            if (num != null) {
                try {
                    return Math.max(1, Math.min(32, Integer.parseInt(num)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (containsAny(lower, "первая команда", "первую команду", "1 команда", "1-я команда",
                "перша команда", "першу команду", "первый отряд", "первую группу")) {
            return 1;
        }
        if (isSecondTeamPhrase(lower)) {
            return 2;
        }
        if (containsAny(lower, "третья команда", "третью команду", "3 команда", "3-я команда",
                "третя команда", "третю команду", "третий отряд", "третью группу")) {
            return 3;
        }
        if (containsAny(lower, "четвертая команда", "четвертую команду", "четвёртая команда", "четвёртую команду",
                "4 команда", "4-я команда", "четверта команда", "четверту команду", "четвертый отряд")) {
            return 4;
        }
        return 1;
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
            Player oldLeaderPlayer = hasLeader() ? findOnlinePlayerIgnoreCase(leaderName) : null;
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
            Player newLeaderPlayer = findOnlinePlayerIgnoreCase(leaderName);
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
                Player onlineTarget = findOnlinePlayerIgnoreCase(targetName);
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
                Player onlineTarget = findOnlinePlayerIgnoreCase(targetName);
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
                Player onlineTarget = findOnlinePlayerIgnoreCase(targetName);
                if (onlineTarget != null) clearInvisibility(onlineTarget);
                sendMsg(sender, "removed", "{player}", targetName);
            }
            case "tp" -> {
                String targetName = args.length >= 2 ? args[1] : sender.getName();
                Player anchor = findOnlinePlayerIgnoreCase(targetName);
                if (anchor == null || !anchor.isOnline()) {
                    sendMsg(sender, "tp-target-offline", "{target}", targetName);
                    return true;
                }
                Location dest = anchor.getLocation();
                int count = 0;
                for (String memberLower : nullMembers) {
                    Player member = findOnlinePlayerIgnoreCase(memberLower);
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
                            Player p = findOnlinePlayerIgnoreCase(name);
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
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot add <0..10000> [macers|se|me|soldier] [команда_1..32]");
                    return true;
                }
                int count;
                try {
                    count = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Укажите целое число ботов от <white>0 <red>до <white>10000<red>.");
                    return true;
                }
                int effectiveMax = ABSOLUTE_MAX_BOTS;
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
                NullRole explicitRole = null;
                int squadTeam = 1;
                for (int i = 3; i < args.length; i++) {
                    String token = args[i];
                    NullRole parsedRole = NullRole.fromToken(token);
                    if (parsedRole != null) {
                        explicitRole = parsedRole;
                        continue;
                    }
                    try {
                        squadTeam = Math.max(1, Math.min(32, Integer.parseInt(token)));
                    } catch (NumberFormatException ex) {
                        sendBotDirect(leader, "<red>Неизвестный параметр: <white>" + token + "<red>. Доступно: <white>macers|se|me|soldier [номер_команды]");
                        return true;
                    }
                }
                int spawned = spawnBotsAllAtOnce(leader, count, explicitRole, squadTeam);
                sendBotDirect(leader, "<green>Заспавнено ботов NULL: <white>" + spawned
                        + (explicitRole != null ? " <gray>(тип: <light_purple>" + explicitRole.displayName + "<gray>)" : " <gray>(квадратный строй)")
                        + (squadTeam > 1 ? " <gray>[команда #" + squadTeam + "]" : ""));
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
                int effectiveMax = ABSOLUTE_MAX_BOTS;
                if (count < 1 || count > effectiveMax) {
                    sendBotDirect(leader, "<red>Количество должно быть от <white>1 <red>до <white>" + effectiveMax);
                    return true;
                }
                int squadTeam = 1;
                if (args.length >= 5) {
                    try {
                        squadTeam = Math.max(1, Math.min(32, Integer.parseInt(args[4])));
                    } catch (NumberFormatException ignored) {
                    }
                }
                int spawned = spawnBotsAllAtOnce(leader, count, role, squadTeam);
                sendBotDirect(leader, "<green>Заспавнено <light_purple>" + role.displayName + "<green>: <white>" + spawned
                        + (squadTeam > 1 ? " <gray>[команда #" + squadTeam + "]" : ""));
                return true;
            } catch (NumberFormatException ignored) {
                sendBotDirect(leader, "<red>Укажите число для спавна: <white>/chaosnull bot " + role.configKey + " add <количество> [команда]");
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
        if (batchTotal < 4) return NullRole.SOLDIER;

        int existingMacers = countOwnerRole(ownerId, NullRole.MACERS);
        int existingMe = countOwnerRole(ownerId, NullRole.ME);
        int existingSe = countOwnerRole(ownerId, NullRole.SE);

        int targetGroupQuota = batchTotal >= 24 ? 8 : COMBAT_GROUP_UNIT_SIZE;
        if (existingMacers < targetGroupQuota) return NullRole.MACERS;
        if (existingMe < targetGroupQuota) return NullRole.ME;
        if (existingSe < targetGroupQuota) return NullRole.SE;
        return NullRole.SOLDIER;
    }

    private int countOwnerRole(UUID ownerId, NullRole role) {
        int c = 0;
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && b.role == role) c++;
        }
        return c;
    }

    private int spawnBotsAllAtOnce(Player leader, int count, NullRole explicitRole, int squadTeamIndex) {
        Location center = leader.getLocation();
        World world = center.getWorld();
        if (world == null) return 0;

        int existingCount = getActiveUnstoppedBotsByOwner(leader.getUniqueId()).size();
        int spawnedCount = 0;

        int effectiveTotalCap = ABSOLUTE_MAX_BOTS;
        int freeSlots = Math.max(0, effectiveTotalCap - activeBots.size());
        if (count > freeSlots) {
            sendBotDirect(leader, "<yellow>Общий лимит ботов: <white>" + effectiveTotalCap
                    + "<yellow>. Свободных мест: <white>" + freeSlots);
            count = freeSlots;
        }

        int normalizedTeam = Math.max(1, Math.min(32, squadTeamIndex));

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
                data.squadTeamIndex = normalizedTeam;
                data.secondTeam = (normalizedTeam == 2);
                applyRoleKitToBot(bot, data);
                seedStarterCivilizationResources(data);
                activeBots.put(bot.getUniqueId(), data);
                commanderSystem.ensureCommanderExists(leader.getUniqueId());
                if (hardcoreMode.isActive()) {
                    hardcoreMode.applyToBot(bot, data);
                }
                if (count <= 64) {
                    broadcastBotJoined(bot);
                }
                spawnedCount++;
            }
        }

        if (spawnedCount > 64) {
            Bukkit.broadcast(Component.text("Отряд NULL (" + spawnedCount + " бойцов) зашёл в игру", NamedTextColor.YELLOW));
        }

        List<NullBot> allFormationBots = getAllActiveFormationBotsByOwner(leader.getUniqueId());
        Map<UUID, Location> slots = formationLayoutEngine.computeAllTeamsFormationSlots(center, allFormationBots);
        for (NullBot b : allFormationBots) {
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
                double baseHp = role == NullRole.SOLDIER ? BOT_NORMAL_HP : 14.0;
                maxHp.setBaseValue(baseHp);
                bot.setHealth(baseHp);
            }
        } catch (Throwable ignored) {
        }
        try {
            AttributeInstance speed = bot.getAttribute(Attribute.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.33);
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

    private void tickBots() {
        if (activeBots.isEmpty()) return;
        long now = System.currentTimeMillis();
        hardcoreMode.tick(now);
        commanderSystem.tickCommander(now);

        // Предрасчитываем квадратные слоты формации для каждого лидера 1 раз за тик
        Map<UUID, Map<UUID, Location>> precomputedOwnerSlots = new HashMap<>();
        Set<UUID> ownerIds = new HashSet<>();
        for (NullBot b : activeBots.values()) {
            ownerIds.add(b.ownerId);
        }
        for (UUID ownerId : ownerIds) {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner != null && owner.isOnline() && !owner.isDead()) {
                List<NullBot> squad = getAllActiveFormationBotsByOwner(ownerId);
                if (!squad.isEmpty()) {
                    precomputedOwnerSlots.put(ownerId, formationLayoutEngine.computeAllTeamsFormationSlots(owner.getLocation(), squad));
                }
            }
        }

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
                Map<UUID, Location> ownerSlots = precomputedOwnerSlots.get(data.ownerId);
                Location assignedSquareSlot = ownerSlots != null ? ownerSlots.get(botId) : null;
                nullBotBrain.tickBot(bot, owner, data, assignedSquareSlot, now);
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

    private void stepDirectedCivilTask(Zombie bot, Player owner, NullBot data, Location precomputedSlot, long now) {
        CivilTask task = data.activeCivilTask;
        if (task == null) {
            followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
            return;
        }
        if (task.kind == CivilTaskKind.RECON_AREA) {
            reconSystem.stepRecon(bot, owner, data, task, now);
            return;
        }
        if (task.deliverToLeader && task.isComplete()) {
            boolean delivered = resourceTransfer.deliverTaskItemsToLeader(bot, data, owner, task.focusMaterial, now);
            if (delivered) {
                releaseHeldActionItem(bot, data);
                data.activeCivilTask = null;
                data.recordAction("Доставил ресурсы лидеру");
                followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
                return;
            }
        }
        boolean acted = switch (task.kind) {
            case BUILD_BRIDGE, BUILD_PASSAGE, BUILD_SHELTER, REPAIR_STRUCTURE -> builderAI.stepBuild(bot, owner, data, task, now);
            case RAID_GRIEF, RAID_TNT, RAID_BREAK, RAID_BURN, RAID_DIG, RAID_LOOT -> raiderAI.stepRaid(bot, owner, data, task, now);
            case GATHER_IRON, GATHER_WOOD, GATHER_COAL, GATHER_FOOD, GATHER_CROPS, GATHER_MOBS -> gathererAI.stepGather(bot, owner, data, task, now);
            case GUARD_LEADER, RECON_AREA -> {
                followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
                yield true;
            }
        };
        if (!acted) {
            releaseHeldActionItem(bot, data);
            data.activeCivilTask = null;
            followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
        }
    }

    private void stepCivilizationAutonomous(Zombie bot, Player owner, NullBot data, Location precomputedSlot, long now) {
        if (!rulesSystem.getBoolean("bots_autonomous", true)) {
            followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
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

    private void wanderNaturallyNearAnchor(Zombie bot, Player owner, NullBot data, long now) {
        World world = bot.getWorld();
        if (owner != null && owner.isOnline() && owner.getWorld().equals(world)) {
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
            if (data.holdingTemporaryItem && data.savedBeforeActionItem != null) {
                data.previousMainHand = cloneOrNull(data.savedBeforeActionItem);
                data.holdingTemporaryItem = false;
                data.savedBeforeActionItem = null;
                data.holdRevertAtMs = 0L;
            } else {
                data.previousMainHand = cloneOrNull(bot.getEquipment() != null ? bot.getEquipment().getItemInMainHand() : null);
            }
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
        Block headDest = currentBlock.getRelative(0, 1, 0);
        Block aboveHeadDest = currentBlock.getRelative(0, 2, 0);
        if (currentBlock.getType().isAir()
                && headDest.isPassable()
                && aboveHeadDest.isPassable()
                && botMayChange(bot, currentBlock, Material.END_STONE)) {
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
                int cx = data.placedCobwebLoc.getBlockX() >> 4;
                int cz = data.placedCobwebLoc.getBlockZ() >> 4;
                if (world.isChunkLoaded(cx, cz)) {
                    Block block = world.getBlockAt(data.placedCobwebLoc);
                    if (block.getType() == Material.COBWEB) block.setType(Material.AIR);
                }
            }
            data.placedCobwebLoc = null;
        }
    }

    private double calculateWeaponDamage(ItemStack weapon, double fallbackDamage) {
        double dmg = fallbackDamage;
        if (weapon != null && !weapon.getType().isAir()) {
            String typeName = weapon.getType().name();
            if (weapon.getType() == Material.MACE) dmg = 6.0;
            else if (typeName.contains("NETHERITE")) dmg = 8.0;
            else if (typeName.contains("DIAMOND")) dmg = 7.0;
            else if (typeName.contains("IRON")) dmg = 6.0;
            else if (weapon.getType() == Material.TRIDENT) dmg = 8.0;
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

    private void followOwnerInNeatRows(Zombie bot, Player owner, NullBot data, Location precomputedSlot, long now) {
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
        Location squarePos = precomputedSlot != null ? precomputedSlot.clone() : null;
        if (squarePos == null) {
            List<NullBot> allSquad = getAllActiveFormationBotsByOwner(data.ownerId);
            Map<UUID, Location> slotMap = formationLayoutEngine.computeAllTeamsFormationSlots(leaderLoc, allSquad);
            squarePos = slotMap.get(data.botId);
        }
        if (squarePos == null) return;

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

    private List<NullBot> getAllActiveFormationBotsByOwner(UUID ownerId) {
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped() && !b.freeMode
                    && (b.activeCivilTask == null || !b.activeCivilTask.leaderDirected)) {
                list.add(b);
            }
        }
        list.sort(Comparator.comparingInt((NullBot b) -> b.squadTeamIndex)
                .thenComparingInt(b -> b.spawnOrder)
                .thenComparing(b -> b.botId));
        return list;
    }

    private List<NullBot> getActiveFormationBotsByOwner(UUID ownerId, boolean secondTeam) {
        int targetTeam = secondTeam ? 2 : 1;
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped() && !b.freeMode && b.getEffectiveSquadTeam() == targetTeam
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
        result.sort(Comparator.comparingInt((NullBot b) -> b.squadTeamIndex)
                .thenComparingInt(b -> b.spawnOrder)
                .thenComparing(b -> b.botId));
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
                    if (list.size() <= 64) {
                        broadcastBotRemovedWithoutDeath(zombie);
                    }
                }
                if (list.size() <= 128) {
                    e.getWorld().spawnParticle(Particle.POOF, e.getLocation().add(0, 1.0, 0), 8, 0.2, 0.25, 0.2, 0.03);
                }
                e.remove();
                removed++;
            }
        }
        if (removed > 64) {
            Bukkit.broadcast(Component.text("Отряд NULL (" + removed + " бойцов) вышел из игры", NamedTextColor.YELLOW));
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
        int endStones;
        int enderPearls;
        int arrows;
        int windCharges;
        int fireworks;
        int bows;
        int totems;

        boolean freeMode;
        boolean secondTeam;
        int squadTeamIndex = 1;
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
        long lastEndStoneMs;
        long lastPearlMs;
        long lastDigMs;
        long lastWorkStepMs;
        long lastRequestMs;
        long lastTradeMs;
        long lastLeaderChatMs;
        long lastSocialChatMs;
        long lastMaceThreatMs;
        long lastBowShotMs;

        UUID currentTargetId;
        long lastAttackMs;
        BotBehaviorState state;
        Profession temporaryProfession;
        CivilTask activeCivilTask;
        Location wanderTarget;
        long wanderDeadlineMs;
        String lastBattleMemory = "Последняя стычка прошла в напряжении";
        boolean hardcoreApplied;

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

        int getEffectiveSquadTeam() {
            if (squadTeamIndex > 1) return squadTeamIndex;
            return secondTeam ? 2 : 1;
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
            if (actionHistory.size() >= 12) actionHistory.pollFirst();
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

            defLong("reaction_delay", 350L, 0L, 10000L, "Базовая задержка реакции (мс)");
            defLong("reaction_randomness", 150L, 0L, 10000L, "Случайная добавка к реакции (мс)");
            defLong("web_cooldown", 12L, 1L, 300L, "Перезарядка паутины (сек)");
            defBool("web_only_in_combat", true, "Ставить паутину только в бою");
            defLong("pearl_reaction_delay", 700L, 0L, 10000L, "Задержка реакции на перл (мс)");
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
                Player leader = findOnlinePlayerIgnoreCase(leaderName);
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
                }
            } else if (!task.reconReported && data.botId.equals(task.reconReporterBotId) && owner != null && owner.isOnline()) {
                task.reconReported = true;
                deliverReconReport(owner, data, task);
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

            if (ThreadLocalRandom.current().nextInt(100) >= 28) {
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
        private static final double GROUP_SQUARE_GAP_BLOCKS = 3.2;

        /**
         * Строит все активные команды/группы солдат ровными квадратами (N x N)
         * с учётом других групп так, чтобы квадраты разных групп не накладывались друг на друга.
         */
        Map<UUID, Location> computeAllTeamsFormationSlots(Location leaderLoc, List<NullBot> allSquad) {
            Map<UUID, Location> allSlots = new HashMap<>();
            if (allSquad == null || allSquad.isEmpty() || leaderLoc == null || leaderLoc.getWorld() == null) {
                return allSlots;
            }

            World world = leaderLoc.getWorld();
            Vector forward = getCardinalForward(leaderLoc.getYaw());
            Vector back = forward.clone().multiply(-1.0);
            Vector right = new Vector(-forward.getZ(), 0, forward.getX());

            double ruleSpacing = Math.max(1.2, rulesSystem.getDouble("formation_spacing", 2.5));
            double rowGap = Math.max(formationRowSpacing, ruleSpacing * 0.72);
            double colGap = Math.max(formationColSpacing, ruleSpacing * 0.72);
            double startBackOffset = Math.max(formationBackDistance, ruleSpacing);

            // Разбиваем по командам (1, 2, 3...) с сохранением порядка
            Map<Integer, List<NullBot>> teams = new LinkedHashMap<>();
            for (NullBot b : allSquad) {
                int teamId = b.getEffectiveSquadTeam();
                teams.computeIfAbsent(teamId, k -> new ArrayList<>()).add(b);
            }

            List<Integer> sortedTeamIds = new ArrayList<>(teams.keySet());
            Collections.sort(sortedTeamIds);

            int teamCount = sortedTeamIds.size();
            // Сколько квадратов-групп ставим по ширине в одном эшелоне
            int teamsPerBand = Math.max(1, (int) Math.ceil(Math.sqrt(teamCount)));

            int cursor = 0;
            double currentBandBackOffset = startBackOffset;

            while (cursor < teamCount) {
                int bandEnd = Math.min(teamCount, cursor + teamsPerBand);
                int bandCount = bandEnd - cursor;

                double[] bandWidths = new double[bandCount];
                double maxBandDepth = 0.0;
                double totalBandWidth = 0.0;

                for (int i = 0; i < bandCount; i++) {
                    List<NullBot> teamBots = teams.get(sortedTeamIds.get(cursor + i));
                    int n = teamBots.size();
                    Integer explicitRows = findExplicitRowsForTeam(teamBots);
                    int sideCols = resolveSquareColumns(n, explicitRows);
                    int sideRows = Math.max(1, (int) Math.ceil((double) n / sideCols));

                    double width = Math.max(0.0, (sideCols - 1) * colGap);
                    double depth = Math.max(0.0, (sideRows - 1) * rowGap);
                    bandWidths[i] = width;
                    totalBandWidth += width;
                    if (i > 0) totalBandWidth += GROUP_SQUARE_GAP_BLOCKS;
                    if (depth > maxBandDepth) maxBandDepth = depth;
                }

                double lateralCursor = -totalBandWidth / 2.0;

                for (int i = 0; i < bandCount; i++) {
                    List<NullBot> teamBots = teams.get(sortedTeamIds.get(cursor + i));
                    // Сортируем внутри квадрата: элитные роли в первых рядах квадрата, солдаты за ними
                    teamBots.sort(Comparator.comparingInt((NullBot b) -> roleSquarePriority(b.role))
                            .thenComparingInt(b -> b.spawnOrder)
                            .thenComparing(b -> b.botId));

                    int n = teamBots.size();
                    Integer explicitRows = findExplicitRowsForTeam(teamBots);
                    int sideCols = resolveSquareColumns(n, explicitRows);
                    double groupCenterRight = lateralCursor + bandWidths[i] / 2.0;

                    for (int idx = 0; idx < n; idx++) {
                        int r = idx / sideCols;
                        int c = idx % sideCols;
                        int rowSize = Math.min(sideCols, n - r * sideCols);
                        double localColOffset = (c - (rowSize - 1) / 2.0) * colGap;

                        double totalRightOffset = groupCenterRight + localColOffset;
                        double totalBackOffset = currentBandBackOffset + r * rowGap;

                        Location pos = leaderLoc.clone()
                                .add(back.clone().multiply(totalBackOffset))
                                .add(right.clone().multiply(totalRightOffset));
                        pos.setY(resolveGroundY(world, pos.getX(), pos.getZ(), leaderLoc.getY()));
                        allSlots.put(teamBots.get(idx).botId, pos);
                    }

                    lateralCursor += bandWidths[i] + GROUP_SQUARE_GAP_BLOCKS;
                }

                currentBandBackOffset += maxBandDepth + rowGap + GROUP_SQUARE_GAP_BLOCKS;
                cursor = bandEnd;
            }

            return allSlots;
        }

        Map<UUID, Location> computeFormationSlots(Location leaderLoc, List<NullBot> squad, Integer explicitRows) {
            if (squad == null || squad.isEmpty()) return Collections.emptyMap();
            if (explicitRows != null) {
                for (NullBot b : squad) {
                    b.desiredFormationRows = explicitRows;
                }
            }
            return computeAllTeamsFormationSlots(leaderLoc, squad);
        }

        private int resolveSquareColumns(int count, Integer explicitRows) {
            if (count <= 1) return 1;
            if (explicitRows != null && explicitRows >= 1) {
                return Math.max(1, (int) Math.ceil((double) count / explicitRows));
            }
            // Ровный квадрат ceil(sqrt(N)) x ceil(sqrt(N))
            return Math.max(1, (int) Math.ceil(Math.sqrt(count)));
        }

        private Integer findExplicitRowsForTeam(List<NullBot> teamBots) {
            for (NullBot b : teamBots) {
                if (b.desiredFormationRows != null && b.desiredFormationRows >= 1) {
                    return b.desiredFormationRows;
                }
            }
            return null;
        }

        private int roleSquarePriority(NullRole role) {
            return switch (role) {
                case MACERS -> 0;
                case ME -> 1;
                case SE -> 2;
                case SOLDIER -> 3;
            };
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

        void tickBot(Zombie bot, Player owner, NullBot data, Location precomputedSlot, long now) {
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

            if (data.diggingToBase) {
                processDiggingToBase(bot, data, now);
                return;
            }

            LivingEntity target = resolveValidTarget(bot, data);
            if (target == null && (hardcoreMode.isActive() || rulesSystem.getBoolean("combat_auto_target", false))) {
                target = fighterAI.findHostileTarget(bot, data);
                if (target != null) {
                    boolean isNew = !target.getUniqueId().equals(data.currentTargetId);
                    data.currentTargetId = target.getUniqueId();
                    if (isNew) {
                        data.targetAcquiredAtMs = now;
                        long baseDelay = rulesSystem.getLong("reaction_delay", 350L);
                        long randDelay = rulesSystem.getLong("reaction_randomness", 150L);
                        data.reactionDelayMs = Math.max(50L, baseDelay + (randDelay > 0 ? ThreadLocalRandom.current().nextLong(0, randDelay + 1L) : 0L));
                    }
                }
            }

            if (target != null && canBotAttackEntity(target, data.ownerId)) {
                data.state = BotBehaviorState.COMBAT;
                combatDiscipline.stepCombat(bot, owner, target, data, now);
                return;
            }

            bot.setGliding(false);
            data.flightMode = null;
            data.diveMaceCommitted = false;
            if (data.wearingElytra && data.role != NullRole.SE && data.storedChestplate != null && bot.getEquipment() != null) {
                bot.getEquipment().setChestplate(data.storedChestplate.clone());
                data.wearingElytra = false;
            }

            data.currentTargetId = null;
            if (data.eatingApple) cancelAppleEating(bot, data);

            if (now < data.forcedFollowTickUntilMs && owner != null && owner.isOnline() && !owner.isDead()) {
                followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
                return;
            }

            if (data.activeCivilTask != null && data.activeCivilTask.leaderDirected) {
                stepDirectedCivilTask(bot, owner, data, precomputedSlot, now);
                return;
            }

            if (data.freeMode) {
                data.state = BotBehaviorState.FREE;
                stepCivilizationAutonomous(bot, owner, data, precomputedSlot, now);
                return;
            }

            if (owner != null && owner.isOnline() && !owner.isDead()) {
                if (rulesSystem.getBoolean("leader_nearby_bots_follow", true)) {
                    followOwnerInNeatRows(bot, owner, data, precomputedSlot, now);
                } else {
                    haltBot(bot);
                }
            } else {
                data.state = BotBehaviorState.FOLLOW;
                haltBot(bot);
            }
        }

        void tryInitiateCrowdBowVolley(long now) {
            if (!rulesSystem.getBoolean("combat_auto_target", false) && !hardcoreMode.isActive()) return;
            Map<UUID, List<ArcherUnit>> archersByTarget = new HashMap<>();
            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                NullBot data = entry.getValue();
                if (data.isStopped() || data.retreatActive || data.eatingApple || data.chargingBow) continue;
                if (data.bows <= 0 || data.arrows <= 0 || data.currentTargetId == null) continue;
                Entity rawBot = Bukkit.getEntity(entry.getKey());
                if (!(rawBot instanceof Zombie bot) || !bot.isValid() || bot.isDead()) continue;
                LivingEntity target = resolveValidTarget(bot, data);
                if (target == null || !bot.getWorld().equals(target.getWorld())) continue;
                double distSq = bot.getLocation().distanceSquared(target.getLocation());
                if (distSq < 6.0 * 6.0 || distSq > 36.0 * 36.0) continue;
                if (!canSee(bot, target)) continue;
                archersByTarget.computeIfAbsent(target.getUniqueId(), k -> new ArrayList<>()).add(new ArcherUnit(bot, data));
            }

            for (Map.Entry<UUID, List<ArcherUnit>> entry : archersByTarget.entrySet()) {
                List<ArcherUnit> squad = entry.getValue();
                if (squad.size() < 4) continue;
                Entity targetEntity = Bukkit.getEntity(entry.getKey());
                if (!(targetEntity instanceof LivingEntity target) || !target.isValid() || target.isDead()) continue;

                lastCrowdVolleyMs = now;
                int limit = Math.min(squad.size(), 10);
                for (int i = 0; i < limit; i++) {
                    ArcherUnit unit = squad.get(i);
                    startBowCharging(unit.bot(), target, unit.data(), now, true);
                }
                NullBot commander = squad.get(0).data();
                DigitalPacket packet = digitalEncoder.encodeCrowdVolley(commander.personaName, target.getName(), limit);
                sendLeaderFeed(commander, "[" + packet.numericCipher() + "] " + packet.summaryText(), now);
                break;
            }
        }

        void startBowCharging(Zombie bot, LivingEntity target, NullBot data, long now, boolean crowdVolley) {
            if (data.bows <= 0 || data.arrows <= 0 || data.chargingBow || data.eatingApple) return;
            if (!canSee(bot, target)) return;
            data.chargingBow = true;
            data.bowChargeStartMs = now;
            data.bowTargetId = target.getUniqueId();
            data.crowdVolleyActive = crowdVolley;
            if (bot.getEquipment() != null) {
                if (!data.holdingTemporaryItem) {
                    data.savedBeforeActionItem = cloneOrNull(bot.getEquipment().getItemInMainHand());
                    data.holdingTemporaryItem = true;
                }
                bot.getEquipment().setItemInMainHand(new ItemStack(Material.BOW, 1));
            }
            stopHorizontalVelocity(bot);
            Vector aim = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
            if (aim.lengthSquared() > 0.001) {
                Location look = bot.getLocation().clone().setDirection(aim);
                bot.setRotation(look.getYaw(), look.getPitch());
            }
            bot.getWorld().playSound(bot.getLocation(), Sound.ITEM_CROSSBOW_LOADING_START, 0.7f, 1.15f);
        }

        boolean stepBowChargeAndShoot(Zombie bot, NullBot data, long now) {
            if (!data.chargingBow) return false;
            Entity rawTarget = data.bowTargetId != null ? Bukkit.getEntity(data.bowTargetId) : null;
            if (!(rawTarget instanceof LivingEntity target) || !target.isValid() || target.isDead()
                    || !bot.getWorld().equals(target.getWorld()) || !canSee(bot, target)) {
                finishBowCharging(bot, data);
                return false;
            }
            stopHorizontalVelocity(bot);
            Vector aim = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
            if (aim.lengthSquared() > 0.001) {
                Location look = bot.getLocation().clone().setDirection(aim);
                bot.setRotation(look.getYaw(), look.getPitch());
            }
            if (now - data.bowChargeStartMs < BOW_CHARGE_DURATION_MS) {
                return true;
            }
            if (data.arrows > 0 && canSee(bot, target)) {
                data.arrows--;
                data.lastBowShotMs = now;
                Location eye = bot.getEyeLocation();
                Vector toTarget = target.getEyeLocation().toVector().subtract(eye.toVector());
                double dist = toTarget.length();
                if (dist > 0.05) {
                    Vector dir = toTarget.normalize().add(new Vector(0, Math.min(0.28, dist * 0.011), 0)).normalize();
                    Arrow arrow = bot.getWorld().spawn(eye.clone().add(dir.clone().multiply(0.65)), Arrow.class);
                    arrow.setShooter(bot);
                    arrow.setVelocity(dir.multiply(hardcoreMode.isActive() ? 2.55 : 2.15));
                    arrow.setDamage(hardcoreMode.isActive() ? 4.5 : 3.2);
                    arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
                    bot.swingMainHand();
                    bot.getWorld().playSound(eye, Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.0f);
                }
            }
            finishBowCharging(bot, data);
            return false;
        }

        void finishBowCharging(Zombie bot, NullBot data) {
            data.chargingBow = false;
            data.bowTargetId = null;
            data.crowdVolleyActive = false;
            data.holdingTemporaryItem = false;
            data.holdRevertAtMs = 0L;
            if (bot.getEquipment() != null && !data.eatingApple) {
                if (data.savedBeforeActionItem != null && !data.savedBeforeActionItem.getType().isAir()) {
                    bot.getEquipment().setItemInMainHand(data.savedBeforeActionItem.clone());
                } else {
                    bot.getEquipment().setItemInMainHand(cloneOrNull(data.getPrimaryWeapon()));
                }
            }
            data.savedBeforeActionItem = null;
        }
    }

    private final class TradeDecisionEngine {
        private final Map<Material, Integer> baseValues = new EnumMap<>(Material.class);

        TradeDecisionEngine() {
            baseValues.put(Material.COBBLESTONE, 1);
            baseValues.put(Material.END_STONE, 2);
            baseValues.put(Material.OAK_PLANKS, 2);
            baseValues.put(Material.OAK_LOG, 4);
            baseValues.put(Material.COAL, 3);
            baseValues.put(Material.RAW_IRON, 5);
            baseValues.put(Material.IRON_INGOT, 7);
            baseValues.put(Material.BREAD, 4);
            baseValues.put(Material.ARROW, 3);
            baseValues.put(Material.COBWEB, 6);
            baseValues.put(Material.EXPERIENCE_BOTTLE, 6);
            baseValues.put(Material.TNT, 8);
            baseValues.put(Material.FLINT_AND_STEEL, 9);
            baseValues.put(Material.WIND_CHARGE, 9);
            baseValues.put(Material.FIREWORK_ROCKET, 8);
            baseValues.put(Material.ENDER_PEARL, 10);
            baseValues.put(Material.GOLDEN_APPLE, 14);
            baseValues.put(Material.TOTEM_OF_UNDYING, 24);
        }

        int valueOf(Material material, int amount, NullBot evaluator) {
            if (material == null || amount <= 0) return 0;
            int unit = baseValues.getOrDefault(material, 3);
            Profession prof = evaluator.getEffectiveProfession();
            if (prof == Profession.BUILDERS && (material == Material.COBBLESTONE || material == Material.OAK_PLANKS || material == Material.OAK_LOG)) unit += 3;
            if (prof == Profession.RAIDERS && (material == Material.TNT || material == Material.FLINT_AND_STEEL)) unit += 4;
            if (prof == Profession.GATHERERS && (material == Material.RAW_IRON || material == Material.COAL || material == Material.BREAD)) unit += 2;
            if (prof == Profession.FIGHTERS && (material == Material.GOLDEN_APPLE || material == Material.ARROW || material == Material.ENDER_PEARL || material == Material.WIND_CHARGE)) unit += 3;
            return unit * amount;
        }

        boolean shouldAcceptTrade(NullBot receiver, NullBot proposer, TradeProposal proposal) {
            if (!rulesSystem.getBoolean("bots_cooperate", true)) return false;
            if (receiver.usedBackpackStacks() >= 25 && !proposal.temporaryLoan()) return false;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                if (receiver.getAvailableToShare(req.getKey()) < req.getValue()) return false;
            }
            if (proposal.temporaryLoan()) return true;

            int incomingValue = 0;
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                incomingValue += valueOf(off.getKey(), off.getValue(), receiver);
            }
            int outgoingValue = 0;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                outgoingValue += valueOf(req.getKey(), req.getValue(), receiver);
            }
            if (proposal.kind() == ExchangeKind.MUTUAL_AID) {
                return incomingValue >= (int) (outgoingValue * 0.70);
            }
            return incomingValue >= (int) (outgoingValue * 0.85);
        }

        TradeProposal buildCounterOffer(NullBot receiver, NullBot proposer, TradeProposal original) {
            if (!rulesSystem.getBoolean("bots_cooperate", true)) return null;
            Map.Entry<Material, Integer> reqEntry = original.requestedItems().entrySet().stream().findFirst().orElse(null);
            if (reqEntry == null) return null;
            Material wantedFromReceiver = reqEntry.getKey();
            int available = receiver.getAvailableToShare(wantedFromReceiver);
            if (available <= 0) return null;
            int offeredQty = Math.min(available, Math.max(1, reqEntry.getValue() / 2));

            Material desiredFromProposer = pickDesiredMaterialFor(receiver, proposer);
            if (desiredFromProposer == null) return null;
            int proposerAvailable = proposer.getAvailableToShare(desiredFromProposer);
            if (proposerAvailable <= 0) return null;

            int neededQty = Math.min(proposerAvailable, Math.max(1,
                    valueOf(wantedFromReceiver, offeredQty, receiver) / Math.max(1, valueOf(desiredFromProposer, 1, receiver))));

            Map<Material, Integer> counterOfferItems = Map.of(wantedFromReceiver, offeredQty);
            Map<Material, Integer> counterRequestItems = Map.of(desiredFromProposer, neededQty);
            return new TradeProposal(receiver.botId, proposer.botId, ExchangeKind.ITEM_FOR_ITEM, counterOfferItems, counterRequestItems, false, true);
        }

        Material pickDesiredMaterialFor(NullBot buyer, NullBot seller) {
            if (buyer.goldenApples < 12 && seller.getAvailableToShare(Material.GOLDEN_APPLE) >= 2) return Material.GOLDEN_APPLE;
            if (buyer.windCharges < 10 && seller.getAvailableToShare(Material.WIND_CHARGE) >= 4) return Material.WIND_CHARGE;
            if (buyer.fireworks < 8 && seller.getAvailableToShare(Material.FIREWORK_ROCKET) >= 4) return Material.FIREWORK_ROCKET;
            if (buyer.arrows < 16 && seller.getAvailableToShare(Material.ARROW) >= 6) return Material.ARROW;
            if (buyer.getItemCount(Material.BREAD) < 8 && seller.getAvailableToShare(Material.BREAD) >= 4) return Material.BREAD;
            Profession prof = buyer.getEffectiveProfession();
            if (prof == Profession.BUILDERS && seller.getAvailableToShare(Material.COBBLESTONE) >= 8) return Material.COBBLESTONE;
            if (prof == Profession.RAIDERS && seller.getAvailableToShare(Material.TNT) >= 2) return Material.TNT;
            for (Material mat : TRADEABLE_POOL) {
                if (seller.getAvailableToShare(mat) >= 4 && buyer.getItemCount(mat) < 16) return mat;
            }
            return null;
        }
    }

    private final class ResourceExchange {
        boolean executeTrade(Zombie botA, NullBot dataA, Zombie botB, NullBot dataB, TradeProposal proposal, long now) {
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                if (dataA.getItemCount(off.getKey()) < off.getValue()) return false;
            }
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                if (dataB.getItemCount(req.getKey()) < req.getValue()) return false;
            }
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                dataA.removeItem(off.getKey(), off.getValue());
                dataB.addBackpackItem(off.getKey(), off.getValue());
            }
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                dataB.removeItem(req.getKey(), req.getValue());
                dataA.addBackpackItem(req.getKey(), req.getValue());
                if (proposal.temporaryLoan()) {
                    dataA.loanedItems.put(req.getKey(), dataA.loanedItems.getOrDefault(req.getKey(), 0) + req.getValue());
                }
            }
            playExchangeVisuals(botA, botB);
            dataA.lastTradeMs = now;
            dataB.lastTradeMs = now;
            return true;
        }

        boolean grantFreeAid(Zombie donorBot, NullBot donor, Zombie receiverBot, NullBot receiver, Material mat, int amount, boolean loan, long now) {
            if (donor.getAvailableToShare(mat) < amount) return false;
            if (!donor.removeItem(mat, amount)) return false;
            receiver.addBackpackItem(mat, amount);
            if (loan) {
                receiver.loanedItems.put(mat, receiver.loanedItems.getOrDefault(mat, 0) + amount);
            }
            playExchangeVisuals(donorBot, receiverBot);
            donor.lastTradeMs = now;
            receiver.lastTradeMs = now;
            return true;
        }

        private void playExchangeVisuals(Zombie botA, Zombie botB) {
            botA.swingMainHand();
            botB.swingMainHand();
            Location mid = botA.getLocation().add(botB.getLocation()).multiply(0.5).add(0, 1.1, 0);
            botA.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, mid, 8, 0.3, 0.3, 0.3, 0.02);
            botA.getWorld().playSound(mid, Sound.ENTITY_ITEM_PICKUP, 0.7f, 1.25f);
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

            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                if (entry.getKey().equals(data.botId)) continue;
                NullBot partner = entry.getValue();
                if (!partner.ownerId.equals(data.ownerId) || partner.isStopped()) continue;
                if (now - partner.lastTradeMs < TRADE_COOLDOWN_MS) continue;
                Entity rawPartner = Bukkit.getEntity(entry.getKey());
                if (!(rawPartner instanceof Zombie partnerBot) || !partnerBot.isValid()) continue;
                if (!bot.getWorld().equals(partnerBot.getWorld())) continue;
                if (bot.getLocation().distanceSquared(partnerBot.getLocation()) > 16.0) continue;

                Material desired = decisionEngine.pickDesiredMaterialFor(data, partner);
                if (desired == null) continue;
                int reqQty = Math.min(partner.getAvailableToShare(desired), desired == Material.GOLDEN_APPLE ? 2 : 6);
                if (reqQty <= 0) continue;

                Material offerMat = null;
                int offerQty = 0;
                for (Material cand : TRADEABLE_POOL) {
                    if (cand == desired) continue;
                    int avail = data.getAvailableToShare(cand);
                    if (avail >= 2) {
                        offerMat = cand;
                        offerQty = Math.min(avail, Math.max(2,
                                decisionEngine.valueOf(desired, reqQty, data) / Math.max(1, decisionEngine.valueOf(cand, 1, data))));
                        break;
                    }
                }
                if (offerMat == null || offerQty <= 0) continue;

                TradeProposal proposal = new TradeProposal(data.botId, partner.botId, ExchangeKind.ITEM_FOR_ITEM,
                        Map.of(offerMat, offerQty), Map.of(desired, reqQty), false, false);

                DigitalPacket offerPkt = digitalEncoder.encodeTradeOffer(data.personaName, partner.personaName, offerMat, offerQty, desired, reqQty);
                sendLeaderFeed(data, "[" + offerPkt.numericCipher() + "] " + offerPkt.summaryText(), now);

                if (decisionEngine.shouldAcceptTrade(partner, data, proposal)) {
                    if (exchange.executeTrade(bot, data, partnerBot, partner, proposal, now)) {
                        DigitalPacket accPkt = digitalEncoder.encodeTradeAccept(partner.personaName, data.personaName, desired, reqQty);
                        sendLeaderFeed(partner, "[" + accPkt.numericCipher() + "] " + accPkt.summaryText(), now);
                    }
                } else {
                    TradeProposal counter = decisionEngine.buildCounterOffer(partner, data, proposal);
                    if (counter != null && decisionEngine.shouldAcceptTrade(data, partner, counter)) {
                        if (exchange.executeTrade(partnerBot, partner, bot, data, counter, now)) {
                            DigitalPacket cntPkt = digitalEncoder.encodeCounterOffer(partner.personaName, data.personaName);
                            sendLeaderFeed(partner, "[" + cntPkt.numericCipher() + "] " + cntPkt.summaryText(), now);
                        }
                    } else {
                        data.lastTradeMs = now;
                        DigitalPacket decPkt = digitalEncoder.encodeTradeDecline(partner.personaName, data.personaName, desired);
                        sendLeaderFeed(partner, "[" + decPkt.numericCipher() + "] " + decPkt.summaryText(), now);
                    }
                }
                return;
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

        boolean requestEmergencyResource(Zombie requesterBot, NullBot requester, Material neededMat, int desiredAmount, String reason, long now) {
            if (!rulesSystem.getBoolean("bots_cooperate", true)) return false;
            if (now - requester.lastRequestMs < REQUEST_COOLDOWN_MS) return false;
            if (requester.deniedMaterialsThisCycle.contains(neededMat)) return false;
            requester.lastRequestMs = now;

            NullBot bestAlly = null;
            Zombie bestAllyBot = null;
            double bestDistSq = 18.0 * 18.0;
            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                if (entry.getKey().equals(requester.botId)) continue;
                NullBot cand = entry.getValue();
                if (!cand.ownerId.equals(requester.ownerId) || cand.isStopped()) continue;
                if (cand.getAvailableToShare(neededMat) <= 0) continue;
                Entity raw = Bukkit.getEntity(entry.getKey());
                if (!(raw instanceof Zombie z) || !z.isValid() || !z.getWorld().equals(requesterBot.getWorld())) continue;
                double dSq = z.getLocation().distanceSquared(requesterBot.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    bestAlly = cand;
                    bestAllyBot = z;
                }
            }

            if (bestAlly == null || bestAllyBot == null) {
                requester.deniedMaterialsThisCycle.add(neededMat);
                return false;
            }

            DigitalPacket reqPkt = digitalEncoder.encodeResourceRequest(requester.personaName, bestAlly.personaName, neededMat, desiredAmount, reason);
            sendLeaderFeed(requester, "[" + reqPkt.numericCipher() + "] " + reqPkt.summaryText(), now);

            int shareQty = Math.min(desiredAmount, bestAlly.getAvailableToShare(neededMat));
            if (shareQty > 0 && exchange.grantFreeAid(bestAllyBot, bestAlly, requesterBot, requester, neededMat, shareQty, true, now)) {
                DigitalPacket grantPkt = digitalEncoder.encodeResourceGrant(bestAlly.personaName, requester.personaName, neededMat, shareQty);
                sendLeaderFeed(bestAlly, "[" + grantPkt.numericCipher() + "] " + grantPkt.summaryText(), now);
                return true;
            }

            requester.deniedMaterialsThisCycle.add(neededMat);
            DigitalPacket denyPkt = digitalEncoder.encodeResourceDeny(bestAlly.personaName, requester.personaName, neededMat);
            sendLeaderFeed(bestAlly, "[" + denyPkt.numericCipher() + "] " + denyPkt.summaryText(), now);
            return false;
        }
    }

    private final class PositionEvaluator {
        double scorePosition(Zombie bot, LivingEntity target, NullBot data, Location candidate) {
            if (candidate == null || candidate.getWorld() == null) return -10_000.0;
            World world = candidate.getWorld();
            Block feet = world.getBlockAt(candidate);
            Block below = world.getBlockAt(candidate.clone().add(0, -1, 0));
            Block head = world.getBlockAt(candidate.clone().add(0, 1, 0));

            if (below.isPassable() || below.isLiquid() || below.getType() == Material.LAVA || below.getType() == Material.MAGMA_BLOCK) {
                return -5_000.0;
            }
            if (!feet.isPassable() || !head.isPassable() || feet.getType() == Material.COBWEB || feet.getType() == Material.FIRE) {
                return -4_000.0;
            }

            double score = 50.0;
            double distToTarget = candidate.distance(target.getLocation());
            if (distToTarget >= 2.2 && distToTarget <= 4.5) score += 25.0;
            else if (distToTarget > 12.0) score -= distToTarget * 1.5;

            if (candidate.getY() > target.getLocation().getY() + 0.8) score += 14.0;

            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                if (entry.getKey().equals(data.botId)) continue;
                Entity other = Bukkit.getEntity(entry.getKey());
                if (other != null && other.getWorld().equals(world)) {
                    double allyDistSq = other.getLocation().distanceSquared(candidate);
                    if (allyDistSq < 1.8) score -= 22.0;
                    else if (allyDistSq < 16.0) score += 6.0;
                }
            }
            return score;
        }

        Location findBestFlankOrHighGround(Zombie bot, LivingEntity target, NullBot data) {
            World world = bot.getWorld();
            Location tLoc = target.getLocation();
            Location best = null;
            double bestScore = -9_999.0;
            for (int deg = 0; deg < 360; deg += 45) {
                double rad = Math.toRadians(deg);
                double cx = tLoc.getX() + Math.cos(rad) * 3.1;
                double cz = tLoc.getZ() + Math.sin(rad) * 3.1;
                double cy = resolveGroundY(world, cx, cz, tLoc.getY());
                Location cand = new Location(world, cx, cy, cz);
                double sc = scorePosition(bot, target, data, cand);
                if (sc > bestScore) {
                    bestScore = sc;
                    best = cand;
                }
            }
            return best;
        }
    }

    private final class CombatMovementPlanner {
        private final PositionEvaluator evaluator;

        CombatMovementPlanner(PositionEvaluator evaluator) {
            this.evaluator = evaluator;
        }

        void moveTacticallyTowardTarget(Zombie bot, LivingEntity target, NullBot data, long now) {
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();
            double dist = botLoc.distance(targetLoc);

            if (targetLoc.getY() - botLoc.getY() >= 1.1 && dist < 4.5 && bot.isOnGround()
                    && data.endStones > 0 && (now - data.lastEndStoneMs >= END_STONE_COOLDOWN_MS)) {
                placeEndStoneUnderBotToStepUp(bot, data, now);
                return;
            }

            if (dist <= 4.2 && rulesSystem.getBoolean("bots_adapt_combat", true)) {
                Location flank = evaluator.findBestFlankOrHighGround(bot, target, data);
                if (flank != null && flank.distanceSquared(botLoc) > 1.2) {
                    moveBotToward(bot, flank, 0.36);
                    return;
                }
            }
            moveBotToward(bot, targetLoc, 0.37);
        }
    }

    private final class EnderPearlDecisionEngine {
        private final PositionEvaluator evaluator;

        EnderPearlDecisionEngine(PositionEvaluator evaluator) {
            this.evaluator = evaluator;
        }

        PearlEvaluation evaluate(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            if (!rulesSystem.getBoolean("combat_use_pearls", true)) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Правило запрещает перлы");
            }
            if (data.enderPearls <= 0 || now - data.lastPearlMs < PEARL_COOLDOWN_MS) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Перл на перезарядке или отсутствует");
            }
            if (now - data.targetAcquiredAtMs < rulesSystem.getLong("pearl_reaction_delay", 700L)) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Задержка реакции на перл");
            }
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();
            double dist = botLoc.distance(targetLoc);
            double hpRatio = bot.getHealth() / Math.max(1.0, resolveMaxHealth(bot));

            if (hpRatio <= 0.32 && data.goldenApples == 0) {
                if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())
                        && owner.getLocation().distance(botLoc) > 10.0) {
                    return new PearlEvaluation(PearlDecision.TELEPORT_TO_LEADER, owner.getLocation(), "Отступление к лидеру при критическом HP");
                }
                Vector away = botLoc.toVector().subtract(targetLoc.toVector()).setY(0);
                if (away.lengthSquared() > 0.01) {
                    Location backSpot = botLoc.clone().add(away.normalize().multiply(12.0));
                    backSpot.setY(resolveGroundY(bot.getWorld(), backSpot.getX(), backSpot.getZ(), botLoc.getY()));
                    return new PearlEvaluation(PearlDecision.TELEPORT_BACKWARD, backSpot, "Экстренный отход перлом");
                }
            }

            if (dist >= 15.0 && dist <= 34.0 && rulesSystem.getBoolean("combat_chase", true)) {
                Location flank = evaluator.findBestFlankOrHighGround(bot, target, data);
                Location dest = flank != null ? flank : targetLoc;
                if (evaluator.scorePosition(bot, target, data, dest) > 0.0) {
                    return new PearlEvaluation(PearlDecision.TELEPORT_FORWARD, dest, "Сокращение дистанции к цели");
                }
            }

            return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Перл сейчас не требуется");
        }

        boolean tryExecutePearl(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            PearlEvaluation eval = evaluate(bot, owner, target, data, now);
            if (eval.decision() == PearlDecision.NO_TELEPORT || eval.destination() == null) return false;
            if (!data.removeItem(Material.ENDER_PEARL, 1)) return false;

            data.lastPearlMs = now;
            holdMaterialForAction(bot, data, Material.ENDER_PEARL, 600L, now);
            Location eye = bot.getEyeLocation();
            Vector dir = eval.destination().clone().add(0, 1.0, 0).toVector().subtract(eye.toVector());
            if (dir.lengthSquared() < 0.01) return false;
            dir.normalize().add(new Vector(0, 0.14, 0)).normalize();

            EnderPearl pearl = bot.getWorld().spawn(eye.clone().add(dir.clone().multiply(0.6)), EnderPearl.class);
            pearl.setShooter(bot);
            pearl.setVelocity(dir.multiply(1.45));
            bot.swingMainHand();
            bot.getWorld().playSound(eye, Sound.ENTITY_ENDER_PEARL_THROW, 0.9f, 1.0f);
            data.recordAction("Бросил перл: " + eval.reason());
            return true;
        }
    }

    private final class CombatDiscipline {
        private final EnderPearlDecisionEngine pearlEngine;
        private final CombatMovementPlanner movementPlanner;

        CombatDiscipline(EnderPearlDecisionEngine pearlEngine, CombatMovementPlanner movementPlanner) {
            this.pearlEngine = pearlEngine;
            this.movementPlanner = movementPlanner;
        }

        void stepCombat(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            double maxHp = resolveMaxHealth(bot);
            double healTrigger = hardcoreMode.isActive() ? Math.max(botHealThresholdHp, maxHp * 0.55) : botHealThresholdHp;

            if (rulesSystem.getBoolean("combat_eat_golden_apples", true)
                    && (data.eatingApple || (bot.getHealth() <= healTrigger && now - data.lastAppleAteMs >= APPLE_REUSE_COOLDOWN_MS))) {
                if (data.goldenApples > 0) {
                    processAppleEating(bot, target, data, now);
                    return;
                } else {
                    nullBotBrain.battleResourceTransfer.requestEmergencyResource(bot, data, Material.GOLDEN_APPLE, 3, "Критическое HP в бою", now);
                }
            }

            if (rulesSystem.getBoolean("combat_retreat", true)
                    && bot.getHealth() <= maxHp * 0.22 && data.goldenApples == 0 && !data.hasCombatTotems()) {
                data.retreatActive = true;
                data.retreatDestination = owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())
                        ? owner.getLocation() : null;
                stepRetreat(bot, owner, data, now);
                return;
            }

            cobwebTacticsEngine.tryFairCombatCobweb(bot, target, data, now);

            double dist = bot.getLocation().distance(target.getLocation());
            long bowCd = hardcoreMode.isActive() ? BOW_HARDCORE_COOLDOWN_MS : BOW_NORMAL_COOLDOWN_MS;
            if (dist >= 11.0 && dist <= 32.0 && data.bows > 0 && data.arrows > 0
                    && now - data.lastBowShotMs >= bowCd && canSee(bot, target)) {
                nullBotBrain.startBowCharging(bot, target, data, now, false);
                return;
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

            if (dist > 14.0 && pearlEngine.tryExecutePearl(bot, owner, target, data, now)) {
                return;
            }

            if (bot.getEquipment() != null && !data.holdingTemporaryItem && !data.eatingApple) {
                if (savedBotSword != null && !savedBotSword.getType().isAir()) {
                    bot.getEquipment().setItemInMainHand(savedBotSword.clone());
                }
            }

            if (dist > 2.85 || !canSee(bot, target)) {
                if (rulesSystem.getBoolean("combat_chase", true)) {
                    movementPlanner.moveTacticallyTowardTarget(bot, target, data, now);
                }
            } else {
                stopHorizontalVelocity(bot);
                Vector lookDir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
                if (lookDir.lengthSquared() > 0.001) {
                    Location l = bot.getLocation().clone().setDirection(lookDir);
                    bot.setRotation(l.getYaw(), l.getPitch());
                }
                if (now - data.lastAttackMs >= 650L) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    double dmg = calculateWeaponDamage(savedBotSword, 6.0);
                    if (hardcoreMode.isActive()) dmg *= 1.2;
                    target.damage(dmg, bot);
                }
            }
        }

        void stepRetreat(Zombie bot, Player owner, NullBot data, long now) {
            data.state = BotBehaviorState.RETREAT;
            Location safeDest = data.retreatDestination;
            if ((safeDest == null || !bot.getWorld().equals(safeDest.getWorld()))
                    && owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                safeDest = owner.getLocation();
            }
            if (safeDest == null || !bot.getWorld().equals(safeDest.getWorld())) {
                data.retreatActive = false;
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                return;
            }
            if (bot.getLocation().distanceSquared(safeDest) <= 9.0) {
                data.retreatActive = false;
                data.currentTargetId = null;
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                haltBot(bot);
                return;
            }
            moveBotToward(bot, safeDest, 0.36);
        }
    }

    private final class RetreatCommandProcessor {
        void executeRetreatOrder(Player leader, String rawMessage, List<NullBot> ownedBots) {
            Location rally = leader.getLocation();
            int count = 0;
            for (NullBot b : ownedBots) {
                if (b.isStopped()) continue;
                b.currentTargetId = null;
                b.retreatActive = true;
                b.retreatDestination = rally.clone();
                b.freeMode = false;
                b.state = BotBehaviorState.RETREAT;
                b.recordAction("Приказ лидера: отступление к лидеру");
                count++;
            }
            DigitalPacket pkt = digitalEncoder.encodeRetreat(leader.getName(), count);
            sendBotDirect(leader, "<yellow>[" + pkt.numericCipher() + "] Принято! Отряд (<white>" + count + "<yellow>) отступает к вам.");
        }
    }

    private final class LeaderCommandProcessor {
        void setFreeMode(Player leader, boolean enabled) {
            int count = 0;
            for (NullBot b : getBotsByOwner(leader.getUniqueId())) {
                if (b.isStopped()) continue;
                b.freeMode = enabled;
                if (b.currentTargetId == null) {
                    b.state = enabled ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                }
                count++;
            }
            if (enabled) {
                sendBotDirect(leader, "<green>Свободный режим цивилизации (<white>FREE ON<green>) включён для <white>" + count + " <green>ботов.");
            } else {
                sendBotDirect(leader, "<yellow>Свободный режим (<white>FREE OFF<yellow>) выключен. Боты (<white>" + count + "<yellow>) возвращаются в квадратный строй.");
            }
        }

        void processLeaderChat(Player leader, String message) {
            List<NullBot> owned = getBotsByOwner(leader.getUniqueId());
            if (owned.isEmpty()) return;

            String trimmed = message.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            Integer requestedRows = extractRequestedRows(lower);
            int targetTeam = extractSquadTeamIndex(lower);
            String digits = encodeLeaderWordsToDigits(trimmed, requestedRows);

            for (NullBot b : owned) {
                b.lastLeaderDigits = digits;
            }

            if (RETREAT_EXACT_PATTERN.matcher(trimmed).matches() || BACK_ORDER_PATTERN.matcher(trimmed).matches()) {
                nullBotBrain.retreatCommandProcessor.executeRetreatOrder(leader, trimmed, owned);
                return;
            }

            if (reconSystem.isReconCommand(lower)) {
                reconSystem.startReconFromLeaderChat(leader, trimmed, owned);
                return;
            }

            if (containsAny(lower, "копайте вниз", "копай вниз", "на базу", "копайте базу", "dig down")) {
                int diggers = 0;
                for (NullBot b : owned) {
                    if (!b.isStopped()) {
                        b.diggingToBase = true;
                        b.currentTargetId = null;
                        b.state = BotBehaviorState.DIGGING;
                        diggers++;
                    }
                }
                sendBotDirect(leader, "<light_purple>[" + digits + "] Принято! Боты (<white>" + diggers + "<light_purple>) копают вниз.");
                return;
            }

            if (containsAny(lower, "квадратом", "квадрат", "в квадрат", "строй", "в строй", "за мной", "рядом", "ко мне", "в ряд", "рядами", "шеренгой")) {
                List<NullBot> teamBots = new ArrayList<>();
                for (NullBot b : owned) {
                    if (b.isStopped()) continue;
                    b.freeMode = false;
                    b.retreatActive = false;
                    b.diggingToBase = false;
                    b.activeCivilTask = null;
                    b.forcedFollowTickUntilMs = System.currentTimeMillis() + 3_000L;
                    if (b.getEffectiveSquadTeam() == targetTeam) {
                        if (requestedRows != null) {
                            b.desiredFormationRows = requestedRows;
                        } else if (containsAny(lower, "квадратом", "квадрат", "в квадрат")) {
                            b.desiredFormationRows = null;
                        }
                        teamBots.add(b);
                    }
                }
                List<NullBot> allFormation = getAllActiveFormationBotsByOwner(leader.getUniqueId());
                Map<UUID, Location> slots = formationLayoutEngine.computeAllTeamsFormationSlots(leader.getLocation(), allFormation);
                for (NullBot b : allFormation) {
                    Entity e = Bukkit.getEntity(b.botId);
                    Location slot = slots.get(b.botId);
                    if (e instanceof Zombie z && slot != null) {
                        moveBotToward(z, slot, 0.35);
                    }
                }
                String rowsNote = requestedRows != null ? (" в " + requestedRows + " ряд(а)") : " квадратом";
                sendBotDirect(leader, "<light_purple>[" + digits + "] Команда #" + targetTeam + " (" + teamBots.size() + " бойцов) перестраивается" + rowsNote + " с учётом остальных групп.");
                return;
            }

            if (containsAny(lower, "свободный режим", "вольно", "гуляйте", "free mode")) {
                setFreeMode(leader, true);
                return;
            }

            if (containsAny(lower, "постройте", "строй мост", "мост", "укрытие", "стена", "build")) {
                assignCivilTaskToSubset(leader, owned, CivilTaskKind.BUILD_BRIDGE, Material.COBBLESTONE, 16, digits, "Строительство");
                return;
            }

            if (containsAny(lower, "добудьте", "добывайте", "дерево", "железо", "уголь", "еду", "gather", "mine")) {
                Material focus = containsAny(lower, "дерево", "бревна", "wood") ? Material.OAK_LOG
                        : containsAny(lower, "уголь", "coal") ? Material.COAL
                        : containsAny(lower, "еду", "хлеб", "food") ? Material.BREAD
                        : Material.RAW_IRON;
                CivilTaskKind kind = focus == Material.OAK_LOG ? CivilTaskKind.GATHER_WOOD
                        : focus == Material.COAL ? CivilTaskKind.GATHER_COAL
                        : focus == Material.BREAD ? CivilTaskKind.GATHER_FOOD
                        : CivilTaskKind.GATHER_IRON;
                assignCivilTaskToSubset(leader, owned, kind, focus, 12, digits, "Добыча " + focus.name());
                return;
            }

            if (containsAny(lower, "рейд", "взорвите", "динамитом", "подожгите", "raid")) {
                assignCivilTaskToSubset(leader, owned, CivilTaskKind.RAID_GRIEF, Material.TNT, 6, digits, "Рейд");
            }
        }

        private void assignCivilTaskToSubset(Player leader, List<NullBot> owned, CivilTaskKind kind,
                                             Material mat, int amount, String digits, String label) {
            int assigned = 0;
            for (NullBot b : owned) {
                if (b.isStopped()) continue;
                b.freeMode = false;
                b.activeCivilTask = new CivilTask(kind, true, true, mat, amount, new ArrayList<>());
                b.recordAction("Приказ лидера: " + label);
                assigned++;
                if (assigned >= 6) break;
            }
            if (assigned > 0) {
                sendBotDirect(leader, "<light_purple>[" + digits + "] Принято! Задача «" + label + "» назначена <white>" + assigned + " <light_purple>ботам.");
            }
        }
    }

    private final class WorkWeb {
        private int buildersWeight = 2;
        private int raidersWeight = 2;
        private int gatherersWeight = 4;
        private int fightersWeight = 4;

        void loadWeightsFromConfig(ConfigurationSection sec) {
            if (sec == null) return;
            buildersWeight = Math.max(1, sec.getInt("builders", 2));
            raidersWeight = Math.max(1, sec.getInt("raiders", 2));
            gatherersWeight = Math.max(1, sec.getInt("gatherers", 4));
            fightersWeight = Math.max(1, sec.getInt("fighters", 4));
        }

        void saveWeightsToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("work-web.professions.builders", buildersWeight);
            cfg.set("work-web.professions.raiders", raidersWeight);
            cfg.set("work-web.professions.gatherers", gatherersWeight);
            cfg.set("work-web.professions.fighters", fightersWeight);
        }

        Profession chooseProfession(int index) {
            int total = buildersWeight + raidersWeight + gatherersWeight + fightersWeight;
            int slot = Math.floorMod(index, total);
            if (slot < buildersWeight) return Profession.BUILDERS;
            slot -= buildersWeight;
            if (slot < raidersWeight) return Profession.RAIDERS;
            slot -= raidersWeight;
            if (slot < gatherersWeight) return Profession.GATHERERS;
            return Profession.FIGHTERS;
        }
    }

    private final class BuilderAI {
        boolean stepBuild(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (now - data.lastWorkStepMs < 750L) return true;
            data.lastWorkStepMs = now;
            Material buildMat = task.focusMaterial != null ? task.focusMaterial : Material.COBBLESTONE;
            if (data.getItemCount(buildMat) <= 0) {
                nullBotBrain.battleResourceTransfer.requestEmergencyResource(bot, data, buildMat, 8, "Нужны блоки для стройки", now);
                return false;
            }
            World world = bot.getWorld();
            Vector fwd = bot.getLocation().getDirection().setY(0);
            if (fwd.lengthSquared() < 0.01) fwd = new Vector(1, 0, 0);
            fwd.normalize();
            Location targetBlockLoc = bot.getLocation().clone().add(fwd.multiply(1.4));
            targetBlockLoc.setY(bot.getLocation().getY() - 1.0);
            Block targetBlock = world.getBlockAt(targetBlockLoc);
            if (targetBlock.isPassable() && botMayChange(bot, targetBlock, buildMat) && data.removeItem(buildMat, 1)) {
                holdMaterialForAction(bot, data, buildMat, 700L, now);
                targetBlock.setType(buildMat);
                bot.swingMainHand();
                world.playSound(targetBlock.getLocation(), Sound.BLOCK_STONE_PLACE, 0.8f, 1.0f);
                task.completedCount++;
            } else {
                task.completedCount++;
            }
            return !task.isComplete();
        }

        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 3_500L) return false;
            data.lastWorkStepMs = now;
            World world = bot.getWorld();
            Block belowFront = bot.getLocation().clone().add(bot.getLocation().getDirection().setY(0).normalize()).add(0, -1, 0).getBlock();
            if (belowFront.isLiquid() && data.getItemCount(Material.COBBLESTONE) > 4 && botMayChange(bot, belowFront, Material.COBBLESTONE)) {
                if (data.removeItem(Material.COBBLESTONE, 1)) {
                    holdMaterialForAction(bot, data, Material.COBBLESTONE, 650L, now);
                    belowFront.setType(Material.COBBLESTONE);
                    bot.swingMainHand();
                    return true;
                }
            }
            return false;
        }
    }

    private final class RaiderAI {
        boolean stepRaid(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (now - data.lastWorkStepMs < 1_100L) return true;
            data.lastWorkStepMs = now;
            if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                if (bot.getLocation().distance(owner.getLocation()) <= protectedRadiusFromLeader) {
                    Vector away = bot.getLocation().toVector().subtract(owner.getLocation().toVector()).setY(0);
                    if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
                    moveBotToward(bot, bot.getLocation().clone().add(away.normalize().multiply(4.0)), 0.30);
                    return true;
                }
            }
            Block front = bot.getLocation().clone().add(bot.getLocation().getDirection().setY(0).normalize().multiply(1.3)).getBlock();
            if (!front.isPassable() && front.getType() != Material.BEDROCK && !(front.getState() instanceof Container)) {
                if (botHarvest(bot, data, front, front.getType())) {
                    holdBestToolForMaterial(bot, data, front.getType(), 700L, now);
                    bot.swingMainHand();
                    task.completedCount++;
                    return !task.isComplete();
                }
            }
            task.completedCount++;
            return !task.isComplete();
        }

        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            return false;
        }
    }

    private final class GathererAI {
        boolean stepGather(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (now - data.lastWorkStepMs < 950L) return true;
            data.lastWorkStepMs = now;
            World world = bot.getWorld();
            Location origin = bot.getLocation();
            Block found = null;
            for (int dx = -4; dx <= 4 && found == null; dx++) {
                for (int dy = -2; dy <= 3 && found == null; dy++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        Block b = world.getBlockAt(origin.getBlockX() + dx, origin.getBlockY() + dy, origin.getBlockZ() + dz);
                        if (matchesGatherTarget(b.getType(), task.focusMaterial)) {
                            found = b;
                            break;
                        }
                    }
                }
            }
            if (found == null) {
                wanderNaturallyNearAnchor(bot, owner, data, now);
                task.completedCount++;
                return !task.isComplete();
            }
            if (found.getLocation().distanceSquared(origin) > 6.25) {
                moveBotToward(bot, found.getLocation(), 0.28);
                return true;
            }
            Material reward = task.focusMaterial != null ? task.focusMaterial : found.getType();
            if (botHarvest(bot, data, found, reward)) {
                holdBestToolForMaterial(bot, data, found.getType(), 750L, now);
                bot.swingMainHand();
                task.completedCount++;
            } else {
                task.completedCount++;
            }
            return !task.isComplete();
        }

        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 2_800L) return false;
            data.lastWorkStepMs = now;
            World world = bot.getWorld();
            Location origin = bot.getLocation();
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = 0; dy <= 2; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        Block b = world.getBlockAt(origin.getBlockX() + dx, origin.getBlockY() + dy, origin.getBlockZ() + dz);
                        if (Tag.LOGS.isTagged(b.getType()) || b.getType() == Material.COAL_ORE || b.getType() == Material.IRON_ORE) {
                            Material reward = Tag.LOGS.isTagged(b.getType()) ? Material.OAK_LOG
                                    : (b.getType() == Material.COAL_ORE ? Material.COAL : Material.RAW_IRON);
                            if (botHarvest(bot, data, b, reward)) {
                                holdBestToolForMaterial(bot, data, b.getType(), 700L, now);
                                bot.swingMainHand();
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }

        private boolean matchesGatherTarget(Material blockMat, Material focus) {
            if (focus == Material.OAK_LOG) return Tag.LOGS.isTagged(blockMat);
            if (focus == Material.COAL) return blockMat == Material.COAL_ORE || blockMat == Material.DEEPSLATE_COAL_ORE;
            if (focus == Material.RAW_IRON) return blockMat == Material.IRON_ORE || blockMat == Material.DEEPSLATE_IRON_ORE;
            return blockMat == focus;
        }
    }

    private final class FighterAI {
        LivingEntity findHostileTarget(Zombie bot, NullBot data) {
            World world = bot.getWorld();
            Location loc = bot.getLocation();
            LivingEntity best = null;
            double bestDistSq = AGGRO_RANGE_SQ;
            for (Entity entity : world.getNearbyEntities(loc, 32.0, 16.0, 32.0)) {
                if (!(entity instanceof LivingEntity living)) continue;
                if (!canBotAttackEntity(living, data.ownerId)) continue;
                if (living instanceof Animals || living instanceof Tameable) continue;
                if (!(living instanceof Monster) && !(living instanceof Player) && !(living instanceof Warden)) continue;
                double dSq = living.getLocation().distanceSquared(loc);
                if (dSq < bestDistSq && canSee(bot, living)) {
                    bestDistSq = dSq;
                    best = living;
                }
            }
            return best;
        }

        boolean stepPatrol(Zombie bot, Player owner, NullBot data, long now) {
            LivingEntity hostile = findHostileTarget(bot, data);
            if (hostile != null) {
                data.currentTargetId = hostile.getUniqueId();
                data.targetAcquiredAtMs = now;
                data.state = BotBehaviorState.COMBAT;
                return true;
            }
            return false;
        }
    }

    private final class ItemPickup {
        void stepPickup(Zombie bot, NullBot data, long now) {
            if (data.usedBackpackStacks() >= 27) return;
            World world = bot.getWorld();
            for (Entity entity : world.getNearbyEntities(bot.getLocation(), 2.4, 1.8, 2.4)) {
                if (!(entity instanceof Item itemEntity) || !itemEntity.isValid() || itemEntity.getPickupDelay() > 0) continue;
                ItemStack stack = itemEntity.getItemStack();
                if (stack.getType().isAir()) continue;
                if (data.addBackpackItem(stack.getType(), stack.getAmount())) {
                    world.playSound(bot.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.45f, 1.3f);
                    itemEntity.remove();
                    break;
                }
            }
        }
    }

    private final class ResourceTransfer {
        boolean deliverTaskItemsToLeader(Zombie bot, NullBot data, Player leader, Material focusMat, long now) {
            if (leader == null || !leader.isOnline() || !leader.getWorld().equals(bot.getWorld())) return true;
            if (bot.getLocation().distanceSquared(leader.getLocation()) > 9.0) {
                moveBotToward(bot, leader.getLocation(), 0.32);
                return false;
            }
            if (focusMat != null) {
                int qty = data.getItemCount(focusMat);
                if (qty > 0 && data.removeItem(focusMat, qty)) {
                    ItemStack drop = new ItemStack(focusMat, qty);
                    var overflow = leader.getInventory().addItem(drop);
                    overflow.values().forEach(rem -> leader.getWorld().dropItemNaturally(leader.getLocation(), rem));
                    bot.swingMainHand();
                    leader.getWorld().playSound(leader.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.1f);
                }
            }
            return true;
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
            for (Map.Entry<UUID, NullBot> entry : activeBots.entrySet()) {
                Entity raw = Bukkit.getEntity(entry.getKey());
                if (raw instanceof Zombie z && z.isValid() && !z.isDead()) {
                    applyToBot(z, entry.getValue());
                }
            }
        }

        void deactivate() {
            active = false;
            expiresAtMs = 0L;
        }

        void resetAll() {
            deactivate();
        }

        void tick(long now) {
            if (active && expiresAtMs > 0L && now >= expiresAtMs) {
                deactivate();
            }
        }

        void applyToBot(Zombie bot, NullBot data) {
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(hardcoreHealth);
                bot.setHealth(Math.min(hardcoreHealth, Math.max(bot.getHealth(), hardcoreHealth)));
            }
            bot.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, hardcoreStrengthAmplifier, false, false, false));
            bot.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 0, false, false, false));
            data.hardcoreApplied = true;
        }

        void ensureBotBuffs(Zombie bot, NullBot data) {
            if (!data.hardcoreApplied) {
                applyToBot(bot, data);
                return;
            }
            if (!bot.hasPotionEffect(PotionEffectType.STRENGTH)) {
                bot.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, hardcoreStrengthAmplifier, false, false, false));
            }
        }

        void restoreNormalHealthIfNeeded(Zombie bot, NullBot data) {
            if (!data.hardcoreApplied) return;
            data.hardcoreApplied = false;
            bot.removePotionEffect(PotionEffectType.STRENGTH);
            bot.removePotionEffect(PotionEffectType.SPEED);
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                double targetHp = data.role == NullRole.SOLDIER ? BOT_NORMAL_HP : 14.0;
                maxHp.setBaseValue(targetHp);
                if (bot.getHealth() > targetHp) bot.setHealth(targetHp);
            }
        }
    }

    private static final class DigitalDictionary {
        int codeForIntent(MessageIntent intent) {
            return switch (intent) {
                case RESOURCE_REQUEST -> 101;
                case RESOURCE_GRANT -> 102;
                case RESOURCE_DENY -> 103;
                case TRADE_OFFER -> 201;
                case TRADE_ACCEPT -> 202;
                case TRADE_DECLINE -> 203;
                case COUNTER_OFFER -> 204;
                case LEADER_COMMAND -> 301;
                case RETREAT_COMMAND -> 302;
                case CROWD_VOLLEY -> 401;
                case CLARIFY_NEEDED -> 501;
                case SOCIAL_BANTER -> 601;
                case RECON_REPORT -> 701;
            };
        }
    }

    private final class DigitalEncoder {
        private final DigitalDictionary dict;

        DigitalEncoder(DigitalDictionary dict) {
            this.dict = dict;
        }

        DigitalPacket encodeResourceRequest(String sender, String receiver, Material mat, int amount, String reason) {
            String cipher = dict.codeForIntent(MessageIntent.RESOURCE_REQUEST) + "-" + amount + "-" + Math.abs(mat.name().hashCode() % 900 + 100);
            return new DigitalPacket(cipher, MessageIntent.RESOURCE_REQUEST, sender, receiver, null, null, mat, amount, reason, 2,
                    "Запрашивает у " + receiver + ": " + mat.name() + " x" + amount + " (" + reason + ")");
        }

        DigitalPacket encodeResourceGrant(String sender, String receiver, Material mat, int amount) {
            String cipher = dict.codeForIntent(MessageIntent.RESOURCE_GRANT) + "-" + amount + "-" + Math.abs(mat.name().hashCode() % 900 + 100);
            return new DigitalPacket(cipher, MessageIntent.RESOURCE_GRANT, sender, receiver, null, null, mat, amount, "Передача", 2,
                    "Передал " + receiver + ": " + mat.name() + " x" + amount);
        }

        DigitalPacket encodeResourceDeny(String sender, String receiver, Material mat) {
            String cipher = dict.codeForIntent(MessageIntent.RESOURCE_DENY) + "-0-" + Math.abs(mat.name().hashCode() % 900 + 100);
            return new DigitalPacket(cipher, MessageIntent.RESOURCE_DENY, sender, receiver, null, null, mat, 0, "Нет запасов", 1,
                    "Не может поделиться " + mat.name() + " с " + receiver);
        }

        DigitalPacket encodeTradeOffer(String sender, String receiver, Material offerMat, int offerQty, Material reqMat, int reqQty) {
            String cipher = dict.codeForIntent(MessageIntent.TRADE_OFFER) + "-" + offerQty + "-" + reqQty;
            return new DigitalPacket(cipher, MessageIntent.TRADE_OFFER, sender, receiver, null, null, reqMat, reqQty, "Обмен", 1,
                    "Предлагает " + receiver + " обмен: " + offerMat.name() + " x" + offerQty + " -> " + reqMat.name() + " x" + reqQty);
        }

        DigitalPacket encodeTradeAccept(String sender, String receiver, Material mat, int qty) {
            String cipher = dict.codeForIntent(MessageIntent.TRADE_ACCEPT) + "-" + qty;
            return new DigitalPacket(cipher, MessageIntent.TRADE_ACCEPT, sender, receiver, null, null, mat, qty, "Сделка", 1,
                    "Принял обмен с " + receiver + " (" + mat.name() + " x" + qty + ")");
        }

        DigitalPacket encodeTradeDecline(String sender, String receiver, Material mat) {
            String cipher = dict.codeForIntent(MessageIntent.TRADE_DECLINE) + "-0";
            return new DigitalPacket(cipher, MessageIntent.TRADE_DECLINE, sender, receiver, null, null, mat, 0, "Отказ", 1,
                    "Отклонил обмен с " + receiver);
        }

        DigitalPacket encodeCounterOffer(String sender, String receiver) {
            String cipher = dict.codeForIntent(MessageIntent.COUNTER_OFFER) + "-1";
            return new DigitalPacket(cipher, MessageIntent.COUNTER_OFFER, sender, receiver, null, null, null, 0, "Встречное", 1,
                    "Заключил встречный обмен с " + receiver);
        }

        DigitalPacket encodeLeaderCommand(String sender, Profession prof, CivilTaskKind kind, Material mat, int amount, String reason) {
            String cipher = dict.codeForIntent(MessageIntent.LEADER_COMMAND) + "-" + amount;
            return new DigitalPacket(cipher, MessageIntent.LEADER_COMMAND, sender, "SQUAD", prof, kind, mat, amount, reason, 3, reason);
        }

        DigitalPacket encodeRetreat(String sender, int count) {
            String cipher = dict.codeForIntent(MessageIntent.RETREAT_COMMAND) + "-" + count;
            return new DigitalPacket(cipher, MessageIntent.RETREAT_COMMAND, sender, "SQUAD", null, null, null, count, "Отступление", 3,
                    "Отступление отряда (" + count + ")");
        }

        DigitalPacket encodeCrowdVolley(String sender, String targetName, int count) {
            String cipher = dict.codeForIntent(MessageIntent.CROWD_VOLLEY) + "-" + count;
            return new DigitalPacket(cipher, MessageIntent.CROWD_VOLLEY, sender, "ARCHERS", Profession.FIGHTERS, null, Material.ARROW, count, "Залп", 3,
                    "Залп из луков (" + count + " бойцов) по цели " + targetName);
        }

        DigitalPacket encodeSocialBanter(String sender, String receiver, String topic) {
            String cipher = dict.codeForIntent(MessageIntent.SOCIAL_BANTER) + "-" + Math.abs(topic.hashCode() % 90 + 10);
            return new DigitalPacket(cipher, MessageIntent.SOCIAL_BANTER, sender, receiver, null, null, null, 0, topic, 0, topic);
        }
    }

    private static final class DigitalDecoder {
        private final DigitalDictionary dict;

        DigitalDecoder(DigitalDictionary dict) {
            this.dict = dict;
        }
    }

    private final class DigitalCommunication {
        private final List<String> banterTopics = List.of(
                "Сверяет координаты квадратного строя с напарником",
                "Проверяет остаток золотых яблок и стрел в рюкзаке",
                "Обменивается цифровым статусом периметра",
                "Подтверждает готовность к перестроению по команде лидера"
        );

        void triggerAmbientCivilizationExchange(long now) {
            if (activeBots.size() < 2) return;
            List<NullBot> bots = new ArrayList<>(activeBots.values());
            NullBot a = bots.get(ThreadLocalRandom.current().nextInt(bots.size()));
            NullBot b = bots.get(ThreadLocalRandom.current().nextInt(bots.size()));
            if (a.botId.equals(b.botId) || !a.ownerId.equals(b.ownerId)) return;
            if (now - a.lastSocialChatMs < socialBanterIntervalMs) return;
            a.lastSocialChatMs = now;
            String topic = banterTopics.get(ThreadLocalRandom.current().nextInt(banterTopics.size()));
            DigitalPacket pkt = digitalEncoder.encodeSocialBanter(a.personaName, b.personaName, topic);
            sendLeaderFeed(a, "[" + pkt.numericCipher() + "] " + pkt.summaryText(), now);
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
            String p = args[0].toLowerCase(Locale.ROOT);
            List<String> subs = new ArrayList<>(List.of("add", "off", "tp", "totem", "list", "leader", "creategroup", "deletegroup", "group"));
            if (isStrictLeaderPlayer(sender)) {
                subs.add("shulker");
                subs.add("bot");
            }
            return subs.stream().filter(s -> s.startsWith(p)).toList();
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("bot") && isStrictLeaderPlayer(sender)) {
            if (args.length == 2) {
                String p = args[1].toLowerCase(Locale.ROOT);
                return List.of("add", "clear", "stops", "starts", "free", "hardcore", "rule",
                                "armor", "sword", "axe", "kirka", "shield",
                                "commander", "macers", "se", "me")
                        .stream().filter(s -> s.startsWith(p)).toList();
            }
            String bSub = args[1].toLowerCase(Locale.ROOT);
            if (bSub.equals("rule")) {
                return rulesSystem.tabCompleteRule(args);
            }
            if (bSub.equals("add")) {
                if (args.length == 3) {
                    return List.of("1", "4", "9", "16", "25", "100", "1000", "10000");
                }
                if (args.length == 4) {
                    String p = args[3].toLowerCase(Locale.ROOT);
                    return List.of("soldier", "macers", "se", "me", "1", "2", "3", "4")
                            .stream().filter(s -> s.startsWith(p)).toList();
                }
                if (args.length == 5) {
                    return List.of("1", "2", "3", "4");
                }
            }
            if (bSub.equals("hardcore") || bSub.equals("free")) {
                if (args.length == 3) {
                    return List.of("on", "off");
                }
            }
            if (bSub.equals("commander")) {
                if (args.length == 3) {
                    String p = args[2].toLowerCase(Locale.ROOT);
                    return List.of("armor", "sword", "mace", "elytra").stream().filter(s -> s.startsWith(p)).toList();
                }
                if (args.length == 4) {
                    String p = args[3].toLowerCase(Locale.ROOT);
                    return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(p)).toList();
                }
            }
            if (bSub.equals("macers") || bSub.equals("se") || bSub.equals("me")) {
                if (args.length == 3) {
                    String p = args[2].toLowerCase(Locale.ROOT);
                    List<String> opts = new ArrayList<>(List.of("add", "armor", "sword"));
                    if (bSub.equals("macers") || bSub.equals("me")) opts.add("mace");
                    if (bSub.equals("se")) opts.add("spear");
                    if (bSub.equals("se") || bSub.equals("me")) opts.add("elytra");
                    return opts.stream().filter(s -> s.startsWith(p)).toList();
                }
                if (args.length == 4) {
                    if (args[2].equalsIgnoreCase("add")) {
                        return List.of("4", "9", "16", "25");
                    }
                    String p = args[3].toLowerCase(Locale.ROOT);
                    return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(p)).toList();
                }
            }
            if (List.of("armor", "sword", "axe", "kirka", "shield").contains(bSub) && args.length == 3) {
                String p = args[2].toLowerCase(Locale.ROOT);
                return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(p)).toList();
            }
            if (bSub.equals("clear") && args.length == 3) {
                return List.of("all", "1", "5", "10", "100");
            }
        }
        return Collections.emptyList();
    }
}
Аналіз
