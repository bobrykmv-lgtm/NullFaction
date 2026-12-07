package gg.chaossmp.chaosnull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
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
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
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
import java.util.LinkedHashSet;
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
    private static final double AGGRO_RANGE_SQ = 36.0 * 36.0;
    private static final double MELEE_HIT_RANGE_SQ = 2.85 * 2.85;
    private static final int MIN_BOTS = 0;
    private static final int ABSOLUTE_MAX_BOTS = 10000;
    private static final double BOT_NORMAL_HP = 7.0;
    private static final double BOT_MAX_HP = 20.0;
    private static final long APPLE_EAT_DURATION_MS = 1_500L;
    private static final long APPLE_TICK_EFFECT_MS = 350L;
    private static final long APPLE_REUSE_COOLDOWN_MS = 4_500L;
    private static final long COBWEB_COOLDOWN_MS = 4_200L;
    private static final long COBWEB_PREDICT_COOLDOWN_MS = 3_800L;
    private static final long COBWEB_BURST_STEP_MS = 220L;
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
    private static final long BOW_CHARGE_DURATION_MS = 900L;
    private static final double VOLLEY_BLAST_RADIUS = 7.5;

    private static final List<Material> TRADEABLE_POOL = List.of(
            Material.COBBLESTONE,
            Material.OAK_PLANKS,
            Material.OAK_LOG,
            Material.END_STONE,
            Material.RAW_IRON,
            Material.IRON_INGOT,
            Material.COAL,
            Material.BREAD,
            Material.GOLDEN_APPLE,
            Material.COBWEB,
            Material.EXPERIENCE_BOTTLE,
            Material.ENDER_PEARL,
            Material.ARROW,
            Material.TNT,
            Material.FLINT_AND_STEEL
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

    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<String> nullMembers = new HashSet<>();
    private final Set<String> definedGroups = new LinkedHashSet<>();
    private final Map<String, ItemStack> groupShulkers = new LinkedHashMap<>();
    private final Map<String, String> userGroups = new HashMap<>();
    private final NamespacedKey nullTotemKey = new NamespacedKey(this, "totem_of_null");
    private final NamespacedKey botOwnerKey = new NamespacedKey(this, "null_bot_owner");
    private final Map<UUID, Map<String, ItemStack>> stagedShulkers = new HashMap<>();

    private final Map<UUID, NullBot> activeBots = new HashMap<>();
    private final Map<UUID, Integer> nextStopGroupNumber = new HashMap<>();
    private final Map<UUID, ItemStack[]> stagedBotArmor = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotSword = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotAxe = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotKirka = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotShield = new HashMap<>();

    private final DigitalDictionary digitalDictionary = new DigitalDictionary();
    private final DigitalEncoder digitalEncoder = new DigitalEncoder(digitalDictionary);
    private final DigitalDecoder digitalDecoder = new DigitalDecoder(digitalDictionary);
    private final ResourceTransfer resourceTransfer = new ResourceTransfer();
    private final BotTrading botTrading = new BotTrading(resourceTransfer);
    private final ItemPickup itemPickup = new ItemPickup();
    private final WorkWeb workWeb = new WorkWeb();
    private final BuilderAI builderAI = new BuilderAI();
    private final RaiderAI raiderAI = new RaiderAI();
    private final GathererAI gathererAI = new GathererAI();
    private final FighterAI fighterAI = new FighterAI();
    private final HardcoreMode hardcoreMode = new HardcoreMode();
    private final LeaderCommandProcessor leaderCommandProcessor = new LeaderCommandProcessor();
    private final DigitalCommunication digitalCommunication = new DigitalCommunication();
    private final NullBotBrain nullBotBrain = new NullBotBrain();

    private ItemStack[] savedBotArmor = new ItemStack[4];
    private ItemStack savedBotSword = null;
    private ItemStack savedBotAxe = null;
    private ItemStack savedBotKirka = null;
    private ItemStack savedBotShield = null;

    private int maxBotsPerSpawn = ABSOLUTE_MAX_BOTS;
    private int goldenApplesPerBot = 32;
    private int cobwebsPerBot = 24;
    private int xpBottlesPerBot = 64;
    private int endStonesPerBot = 64;
    private int enderPearlsPerBot = 16;
    private int arrowsPerBot = 32;
    private double botHealThresholdHp = 8.0;
    private double formationBackDistance = 2.0;
    private double formationRowSpacing = 1.0;
    private double formationColSpacing = 1.0;

    private boolean freeModeDefault = true;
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

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                syncPlayerInvisibility(online);
            }
        }, FIVE_MINUTES_TICKS, FIVE_MINUTES_TICKS);

        this.botAiTask = Bukkit.getScheduler().runTaskTimer(this, this::tickBots, 4L, 4L);

        getLogger().info("ChaosNull включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size() + ", max-bots: " + maxBotsPerSpawn);
    }

    @Override
    public void onDisable() {
        if (botAiTask != null) {
            botAiTask.cancel();
            botAiTask = null;
        }
        hardcoreMode.resetAll();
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
        if (!getConfig().isSet("bot-config.arrows-per-bot")) {
            getConfig().set("bot-config.arrows-per-bot", 32);
        }
        if (!getConfig().isSet("ai-civilization.free-mode-default")) {
            getConfig().set("ai-civilization.free-mode-default", true);
        }
        if (!getConfig().isSet("ai-civilization.leader-chat-feed")) {
            getConfig().set("ai-civilization.leader-chat-feed", true);
        }
        if (!getConfig().isSet("ai-civilization.chat-throttle-ms")) {
            getConfig().set("ai-civilization.chat-throttle-ms", CHAT_THROTTLE_MS);
        }
        if (!getConfig().isSet("ai-civilization.social-banter-interval-ms")) {
            getConfig().set("ai-civilization.social-banter-interval-ms", SOCIAL_BANTER_INTERVAL_MS);
        }
        if (!getConfig().isSet("raiders.allow-tnt")) {
            getConfig().set("raiders.allow-tnt", true);
        }
        if (!getConfig().isSet("raiders.allow-fire")) {
            getConfig().set("raiders.allow-fire", true);
        }
        if (!getConfig().isSet("raiders.leader-safe-radius")) {
            getConfig().set("raiders.leader-safe-radius", 6);
        }
        if (!getConfig().isSet("hardcore-mode.duration-ms")) {
            getConfig().set("hardcore-mode.duration-ms", HARDCORE_DURATION_MS);
        }
        if (!getConfig().isSet("hardcore-mode.health")) {
            getConfig().set("hardcore-mode.health", BOT_MAX_HP);
        }
        if (!getConfig().isSet("hardcore-mode.strength-amplifier")) {
            getConfig().set("hardcore-mode.strength-amplifier", 1);
        }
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
        ConfigurationSection groupsSection = getConfig().getConfigurationSection("groups");
        if (groupsSection != null) {
            for (String rawGroup : groupsSection.getKeys(false)) {
                String groupKey = normalizeGroupName(rawGroup);
                if (groupKey.isEmpty()) continue;
                definedGroups.add(groupKey);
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
        goldenApplesPerBot = Math.max(0, getConfig().getInt("bot-config.golden-apples-per-bot", 32));
        cobwebsPerBot = Math.max(0, getConfig().getInt("bot-config.cobwebs-per-bot", 24));
        xpBottlesPerBot = Math.max(0, getConfig().getInt("bot-config.xp-bottles-per-bot", 64));
        endStonesPerBot = Math.max(0, getConfig().getInt("bot-config.end-stones-per-bot", 64));
        enderPearlsPerBot = Math.max(0, getConfig().getInt("bot-config.ender-pearls-per-bot", 16));
        arrowsPerBot = Math.max(0, getConfig().getInt("bot-config.arrows-per-bot", 32));
        botHealThresholdHp = Math.max(1.0, Math.min(BOT_MAX_HP, getConfig().getDouble("bot-config.heal-threshold-hp", 8.0)));

        formationBackDistance = Math.max(0.5, getConfig().getDouble("bot-config.formation.back-distance", 2.0));
        formationRowSpacing = Math.max(0.5, getConfig().getDouble("bot-config.formation.row-spacing", 1.0));
        formationColSpacing = Math.max(0.5, getConfig().getDouble("bot-config.formation.col-spacing", 1.0));

        savedBotArmor = new ItemStack[4];
        ConfigurationSection botArmorSec = getConfig().getConfigurationSection("bot-config.armor");
        if (botArmorSec != null) {
            savedBotArmor[0] = cloneOrNull(botArmorSec.getItemStack("helmet"));
            savedBotArmor[1] = cloneOrNull(botArmorSec.getItemStack("chestplate"));
            savedBotArmor[2] = cloneOrNull(botArmorSec.getItemStack("leggings"));
            savedBotArmor[3] = cloneOrNull(botArmorSec.getItemStack("boots"));
        }
        savedBotSword = cloneOrNull(getConfig().getItemStack("bot-config.sword"));
        savedBotAxe = cloneOrNull(getConfig().getItemStack("bot-config.axe"));
        savedBotKirka = cloneOrNull(getConfig().getItemStack("bot-config.kirka"));
        savedBotShield = cloneShieldOrNull(getConfig().getItemStack("bot-config.shield"));

        freeModeDefault = getConfig().getBoolean("ai-civilization.free-mode-default", true);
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
        getConfig().set("bot-config.golden-apples-per-bot", goldenApplesPerBot);
        getConfig().set("bot-config.cobwebs-per-bot", cobwebsPerBot);
        getConfig().set("bot-config.xp-bottles-per-bot", xpBottlesPerBot);
        getConfig().set("bot-config.end-stones-per-bot", endStonesPerBot);
        getConfig().set("bot-config.ender-pearls-per-bot", enderPearlsPerBot);
        getConfig().set("bot-config.arrows-per-bot", arrowsPerBot);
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

        saveConfig();
    }

    private void syncPlayerInvisibility(Player player) {
        if (player == null || !player.isOnline()) return;
        if (isStrictLeaderPlayer(player)) {
            clearInvisibility(player);
            return;
        }
        if (isNullMember(player)) {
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
                && !isPartOfNullSide(entity, botOwnerId);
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
                .append(Component.text(bot.personaName + " ", NamedTextColor.YELLOW))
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

    private void broadcastBotDiedAndLeft(Zombie bot) {
        String nick = getBotNick(bot);
        Bukkit.broadcast(Component.text(nick + " умер", NamedTextColor.YELLOW));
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
                    && handItem.getType() != Material.BOW) {
                world.dropItemNaturally(loc, handItem.clone());
            } else if (data != null && data.previousMainHand != null && !data.previousMainHand.getType().isAir()) {
                world.dropItemNaturally(loc, data.previousMainHand.clone());
            } else if (savedBotSword != null && !savedBotSword.getType().isAir()) {
                world.dropItemNaturally(loc, savedBotSword.clone());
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
            dropMaterialStacks(world, loc, Material.BOW, data.bows);
            dropMaterialStacks(world, loc, Material.ARROW, data.arrows);
            dropMaterialStacks(world, loc, Material.GOLDEN_APPLE, data.goldenApples);
            dropMaterialStacks(world, loc, Material.COBWEB, data.cobwebs);
            dropMaterialStacks(world, loc, Material.EXPERIENCE_BOTTLE, data.xpBottles);
            dropMaterialStacks(world, loc, Material.END_STONE, data.endStones);
            dropMaterialStacks(world, loc, Material.ENDER_PEARL, data.enderPearls);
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

    // ==================== HAND HELD ACTION ITEM HELPERS ====================

    private void holdItemForAction(Zombie bot, NullBot data, ItemStack itemToHold, long durationMs, long now) {
        if (bot.getEquipment() == null || itemToHold == null || itemToHold.getType().isAir()) return;
        if (!data.holdingTemporaryItem) {
            data.savedBeforeActionItem = cloneOrNull(bot.getEquipment().getItemInMainHand());
            data.holdingTemporaryItem = true;
        }
        ItemStack copy = itemToHold.clone();
        copy.setAmount(1);
        bot.getEquipment().setItemInMainHand(copy);
        data.holdRevertAtMs = now + Math.max(400L, durationMs);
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
                bot.getEquipment().setItemInMainHand(cloneOrNull(savedBotSword));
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
            hardcoreMode.activate(deadPlayer, System.currentTimeMillis());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatTriggers(EntityDamageByEntityEvent event) {
        LivingEntity attacker = extractAttackerLiving(event.getDamager());
        if (!(event.getEntity() instanceof LivingEntity victim)) return;

        boolean maceAttack = isMaceAttack(event, attacker);

        if (attacker instanceof Player pAttacker && isStrictLeaderPlayer(pAttacker)) {
            if (canBotAttackEntity(victim, pAttacker.getUniqueId())) {
                assignTargetToActiveLeaderBots(pAttacker.getUniqueId(), victim, false);
            }
            return;
        }
        if (attacker instanceof Player pAttacker && isNullMember(pAttacker)) return;

        if (victim instanceof Player pVictim && isStrictLeaderPlayer(pVictim)) {
            UUID ownerId = pVictim.getUniqueId();
            if (attacker != null && canBotAttackEntity(attacker, ownerId)) {
                assignTargetToActiveLeaderBots(ownerId, attacker, maceAttack);
            }
            return;
        }
        if (victim instanceof Player allyPlayer && isNullMember(allyPlayer)) {
            UUID ownerId = resolveOwnerForAlly();
            if (ownerId != null && attacker != null && canBotAttackEntity(attacker, ownerId)) {
                assignTargetToActiveLeaderBots(ownerId, attacker, maceAttack);
            }
            return;
        }

        NullBot victimBot = activeBots.get(victim.getUniqueId());
        if (victimBot != null && !victimBot.isStopped() && attacker != null && canBotAttackEntity(attacker, victimBot.ownerId)) {
            victimBot.lastMaceThreatMs = maceAttack ? System.currentTimeMillis() : victimBot.lastMaceThreatMs;
            assignTargetToActiveLeaderBots(victimBot.ownerId, attacker, maceAttack);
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
            if (isPartOfNullSide(victim, damagerBot.ownerId)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onBotDeath(EntityDeathEvent event) {
        NullBot data = activeBots.remove(event.getEntity().getUniqueId());
        if (data != null) {
            cleanupExpiredCobweb(data, Long.MAX_VALUE);
            event.getDrops().clear();
            event.setDroppedExp(0);
            if (event.getEntity() instanceof Zombie zombie) {
                dropBotCombatLoot(zombie, data);
                broadcastBotDiedAndLeft(zombie);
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
                botLiving.setAI(false);
                botLiving.setVelocity(new Vector(0, 0, 0));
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
        Bukkit.getScheduler().runTask(this, () -> leaderCommandProcessor.processLeaderChat(speaker, message));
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

    private boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) return true;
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
                userGroups.entrySet().removeIf(entry -> entry.getValue().equals(groupName));
                getConfig().set("groups." + groupName, null);
                for (Map.Entry<String, String> entry : userGroups.entrySet()) {
                    getConfig().set("user-groups." + entry.getKey(), entry.getValue());
                }
                saveConfig();
                sendMsg(sender, "group-deleted", "{group}", groupName);
            }
            case "group" -> {
                if (args.length < 3 || !args[1].equalsIgnoreCase("user")) {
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

    private boolean handleBotCommand(Player leader, String[] args) {
        if (args.length < 2) {
            sendMsg(leader, "bot-usage");
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        UUID uuid = leader.getUniqueId();

        switch (action) {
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
                    botData.cobwebBurstRemaining = 0;
                    botData.state = BotBehaviorState.MANUAL_STOP;
                    Entity e = Bukkit.getEntity(botData.botId);
                    if (e instanceof Zombie z) {
                        cancelAppleEating(z, botData);
                        releaseHeldActionItem(z, botData);
                        z.setAI(false);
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
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot add <0..10000>");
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
                int spawned = spawnBotsAllAtOnce(leader, count);
                sendMsg(leader, "bot-spawned", "{count}", String.valueOf(spawned));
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

    private Location computeSlotLocation(Location leaderLoc, int index, int totalCount, Integer explicitRows) {
        World world = leaderLoc.getWorld();
        int rows;
        int cols;
        if (explicitRows != null && explicitRows >= 1) {
            rows = Math.min(explicitRows, Math.max(1, totalCount));
            cols = Math.max(1, (int) Math.ceil((double) totalCount / rows));
        } else {
            cols = Math.max(1, (int) Math.ceil(Math.sqrt(totalCount)));
            rows = Math.max(1, (int) Math.ceil((double) totalCount / cols));
        }
        int row = (explicitRows != null && explicitRows >= 1) ? (index % rows) : (index / cols);
        int col = (explicitRows != null && explicitRows >= 1) ? (index / rows) : (index % cols);
        double centeredCol = col - (cols - 1) / 2.0;

        Vector forward = getCardinalForward(leaderLoc.getYaw());
        Vector back = forward.clone().multiply(-1.0);
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());

        Location slot = leaderLoc.clone()
                .add(back.multiply(formationBackDistance + row * formationRowSpacing))
                .add(right.multiply(centeredCol * formationColSpacing));
        double groundY = world != null ? resolveGroundY(world, slot.getX(), slot.getZ(), leaderLoc.getY()) : leaderLoc.getY();
        slot.setY(groundY);
        return slot;
    }

    private int spawnBotsAllAtOnce(Player leader, int count) {
        Location center = leader.getLocation();
        World world = center.getWorld();
        if (world == null) return 0;

        int existingCount = getActiveUnstoppedBotsByOwner(leader.getUniqueId()).size();
        int totalAfter = existingCount + count;
        int spawnedCount = 0;

        for (int i = 0; i < count; i++) {
            Location spawnLoc = computeSlotLocation(center, existingCount + i, totalAfter, null);
            Zombie bot = spawnBotBody(world, spawnLoc, leader.getUniqueId());
            if (bot != null) {
                lookDirectlyAtOwner(bot, leader);
                Profession assignedProf = workWeb.chooseProfession(existingCount + i);
                NullBot data = new NullBot(
                        bot.getUniqueId(),
                        leader.getUniqueId(),
                        getBotNick(bot),
                        assignedProf,
                        freeModeDefault,
                        goldenApplesPerBot,
                        cobwebsPerBot,
                        xpBottlesPerBot,
                        endStonesPerBot,
                        enderPearlsPerBot,
                        arrowsPerBot,
                        1
                );
                seedStarterCivilizationResources(data);
                activeBots.put(bot.getUniqueId(), data);
                if (hardcoreMode.isActive()) {
                    hardcoreMode.applyToBot(bot, data);
                }
                broadcastBotJoined(bot);
                spawnedCount++;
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

    private Zombie spawnBotBody(World world, Location loc, UUID ownerId) {
        try {
            return world.spawn(loc, Zombie.class, bot -> setupBotEntity(bot, ownerId));
        } catch (Throwable t) {
            getLogger().warning("Не удалось заспавнить тело бота: " + t.getMessage());
            return null;
        }
    }

    private void setupBotEntity(Zombie bot, UUID ownerId) {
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
            bot.setPersistent(true);
            bot.setInvulnerable(false);
            bot.setAI(false);
            bot.setCollidable(false);
        } catch (Throwable ignored) {
        }
        try {
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(BOT_NORMAL_HP);
                bot.setHealth(BOT_NORMAL_HP);
            }
        } catch (Throwable ignored) {
        }
        try {
            AttributeInstance speed = bot.getAttribute(Attribute.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.32);
        } catch (Throwable ignored) {
        }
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
                eq.setHelmet(cloneOrNull(savedBotArmor[0]));
                eq.setChestplate(cloneOrNull(savedBotArmor[1]));
                eq.setLeggings(cloneOrNull(savedBotArmor[2]));
                eq.setBoots(cloneOrNull(savedBotArmor[3]));
                eq.setItemInMainHand(cloneOrNull(savedBotSword));
                eq.setItemInOffHand(cloneShieldOrNull(savedBotShield));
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

    private void tickBots() {
        if (activeBots.isEmpty()) return;
        long now = System.currentTimeMillis();
        hardcoreMode.tick(now);

        for (UUID botId : new ArrayList<>(activeBots.keySet())) {
            NullBot data = activeBots.get(botId);
            if (data == null) {
                activeBots.remove(botId);
                continue;
            }
            Entity raw = Bukkit.getEntity(botId);
            if (!(raw instanceof Zombie bot) || !bot.isValid() || bot.isDead()) {
                activeBots.remove(botId);
                continue;
            }

            try {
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
                nullBotBrain.tickBot(bot, owner, data, now);
            } catch (Throwable t) {
                getLogger().warning("Ошибка в tickBots для бота " + botId + ": " + t.getMessage());
            }
        }

        if (now - lastSocialBanterMs >= socialBanterIntervalMs) {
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
        if (task.deliverToLeader && task.isComplete()) {
            boolean delivered = resourceTransfer.deliverTaskItemsToLeader(bot, data, owner, task.focusMaterial, now);
            if (delivered) {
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
            case GUARD_LEADER -> {
                followOwnerInNeatRows(bot, owner, data, now);
                yield true;
            }
        };
        if (!acted) {
            releaseHeldActionItem(bot, data);
            data.activeCivilTask = null;
            followOwnerInNeatRows(bot, owner, data, now);
        }
    }

    private void stepCivilizationAutonomous(Zombie bot, Player owner, NullBot data, long now) {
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
            if (piece == null || piece.getType().isAir()) continue;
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
            bot.swingMainHand();
            below.breakNaturally(resolveBestToolForBlock(below.getType()));
            bot.teleport(bot.getLocation().add(0, -0.5, 0));
        }
    }

    private void processAppleEating(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (data.goldenApples <= 0) {
            cancelAppleEating(bot, data);
            return;
        }
        double maxHp = resolveMaxHealth(bot);
        double safeHealTarget = maxHp * (hardcoreMode.isActive() ? 0.80 : 0.65);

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
            bot.getEquipment().setItemInMainHand(cloneOrNull(savedBotSword));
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
        if (currentBlock.getType().isAir()) {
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
        Vector vel = target.getVelocity().clone().setY(0);

        if (vel.lengthSquared() < 0.0025) {
            Vector dir = cur.toVector().subtract(bot.getLocation().toVector()).setY(0);
            if (dir.lengthSquared() > 0.001) {
                vel = dir.normalize().multiply(0.18);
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

    private boolean tryPlacePredictedCobweb(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (data.cobwebs <= 0 || target == null || !target.isValid() || target.isDead()) {
            data.cobwebBurstRemaining = 0;
            return false;
        }

        boolean inBurst = data.cobwebBurstRemaining > 0;
        if (!inBurst && (now - data.lastCobwebMs < COBWEB_PREDICT_COOLDOWN_MS)) {
            return false;
        }
        if (inBurst && now < data.nextCobwebBurstMs) {
            return false;
        }

        if (!inBurst && ThreadLocalRandom.current().nextInt(100) < 12) {
            data.cobwebBurstRemaining = 2;
            inBurst = true;
        }

        double lookahead = 0.35 + ThreadLocalRandom.current().nextDouble() * 0.25;
        Location predicted = predictNextEnemySpot(bot, target, lookahead);

        data.lastCobwebMs = now;
        if (inBurst) {
            data.cobwebBurstRemaining--;
            data.nextCobwebBurstMs = now + COBWEB_BURST_STEP_MS;
        }

        if (!isValidCobwebSpot(bot.getWorld(), predicted)) {
            return false;
        }

        double enemyToSpotDistSq = target.getLocation().distanceSquared(predicted.clone().add(0.5, 0.0, 0.5));
        if (enemyToSpotDistSq > 2.6 * 2.6) {
            return false;
        }

        if (!data.removeItem(Material.COBWEB, 1)) {
            data.cobwebBurstRemaining = 0;
            return false;
        }

        holdMaterialForAction(bot, data, Material.COBWEB, 750L, now);
        Block webBlock = bot.getWorld().getBlockAt(predicted);
        webBlock.setType(Material.COBWEB);
        bot.swingMainHand();
        data.placedCobwebLoc = webBlock.getLocation();
        data.cobwebExpireMs = now + 2_800L;
        bot.getWorld().playSound(webBlock.getLocation(), Sound.BLOCK_COBWEB_PLACE, 0.85f, 1.0f);
        return true;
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

    private double calculateSwordDamage() {
        double dmg = 5.0;
        if (savedBotSword != null && !savedBotSword.getType().isAir()) {
            String typeName = savedBotSword.getType().name();
            if (typeName.contains("NETHERITE")) dmg = 7.0;
            else if (typeName.contains("DIAMOND")) dmg = 6.0;
            int sharpness = savedBotSword.getEnchantmentLevel(Enchantment.SHARPNESS);
            if (sharpness > 0) dmg += 0.5 * sharpness + 0.5;
        }
        return Math.max(1.0, dmg);
    }

    private boolean isOwnerLookingAtBot(Player owner, Zombie bot) {
        Vector eyePos = owner.getEyeLocation().toVector();
        Vector lookDir = owner.getLocation().getDirection().normalize();
        Vector toBot = bot.getLocation().add(0, 1.0, 0).toVector().subtract(eyePos);
        double distSq = toBot.lengthSquared();
        if (distSq < 0.0001 || distSq > 64.0 * 64.0) return false;
        return lookDir.dot(toBot.normalize()) > 0.85;
    }

    private boolean isAnyBotWatchedByOwner(Player owner, List<NullBot> squad) {
        for (NullBot b : squad) {
            Entity e = Bukkit.getEntity(b.botId);
            if (e instanceof Zombie z && z.isValid() && !z.isDead() && isOwnerLookingAtBot(owner, z)) {
                return true;
            }
        }
        return false;
    }

    private void lookDirectlyAtOwner(Zombie bot, Player owner) {
        Location botEye = bot.getLocation().add(0, 1.6, 0);
        Vector dir = owner.getEyeLocation().toVector().subtract(botEye.toVector());
        if (dir.lengthSquared() > 0.0001) {
            Location lookLoc = bot.getLocation().clone().setDirection(dir);
            bot.setRotation(lookLoc.getYaw(), lookLoc.getPitch());
        }
    }

    private void followOwnerInNeatRows(Zombie bot, Player owner, NullBot data, long now) {
        Location leaderLoc = owner.getLocation();
        if (!bot.getWorld().equals(leaderLoc.getWorld())) {
            bot.teleport(leaderLoc);
            lookDirectlyAtOwner(bot, owner);
            data.state = BotBehaviorState.FOLLOW;
            return;
        }

        List<NullBot> squad = getActiveFormationBotsByOwner(data.ownerId, data.secondTeam);
        boolean forcedFollow = now < data.forcedFollowTickUntilMs;
        if (!forcedFollow && isAnyBotWatchedByOwner(owner, squad)) {
            data.state = BotBehaviorState.WATCH_STOP;
            bot.setVelocity(new Vector(0, 0, 0));
            lookDirectlyAtOwner(bot, owner);
            return;
        }

        data.state = BotBehaviorState.FOLLOW;
        int idx = 0;
        for (int i = 0; i < squad.size(); i++) {
            if (squad.get(i).botId.equals(data.botId)) {
                idx = i;
                break;
            }
        }

        Location squarePos = computeSlotLocation(leaderLoc, idx, Math.max(1, squad.size()), data.desiredFormationRows);
        if (data.secondTeam) {
            Vector right = new Vector(-getCardinalForward(leaderLoc.getYaw()).getZ(), 0, getCardinalForward(leaderLoc.getYaw()).getX());
            squarePos.add(right.multiply(Math.max(3.0, formationColSpacing * 3.0)));
        }

        double distSq = bot.getLocation().distanceSquared(squarePos);
        if (distSq > 900.0) {
            bot.teleport(squarePos);
            lookDirectlyAtOwner(bot, owner);
        } else if (distSq > 0.16) {
            Vector step = squarePos.toVector().subtract(bot.getLocation().toVector());
            double len = step.length();
            if (len > 0.001) {
                double moveStep = Math.min(len, 0.55);
                bot.teleport(bot.getLocation().add(step.multiply(moveStep / len)));
            }
            lookDirectlyAtOwner(bot, owner);
        } else {
            if (distSq > 0.0025) bot.teleport(squarePos);
            bot.setVelocity(new Vector(0, 0, 0));
            lookDirectlyAtOwner(bot, owner);
        }
    }

    private List<NullBot> getActiveFormationBotsByOwner(UUID ownerId, boolean secondTeam) {
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped() && !b.freeMode && b.secondTeam == secondTeam
                    && (b.activeCivilTask == null || !b.activeCivilTask.leaderDirected)) {
                list.add(b);
            }
        }
        list.sort(Comparator.comparing(b -> b.botId));
        return list;
    }

    private void moveBotToward(LivingEntity bot, Location destination, double speed) {
        Location current = bot.getLocation();
        Vector delta = destination.toVector().subtract(current.toVector());
        delta.setY(0.0);
        if (delta.lengthSquared() < 0.04) {
            stopHorizontalVelocity(bot);
            return;
        }
        Vector dir = delta.normalize().multiply(speed);
        double dy = destination.getY() - current.getY();
        double currentVy = bot.getVelocity().getY();
        if (dy > 0.45 && bot.isOnGround()) currentVy = 0.42;
        bot.setVelocity(new Vector(dir.getX(), currentVy, dir.getZ()));
    }

    private void stopHorizontalVelocity(LivingEntity bot) {
        Vector vel = bot.getVelocity();
        bot.setVelocity(new Vector(0.0, vel.getY(), 0.0));
    }

    private void assignTargetToActiveLeaderBots(UUID leaderId, LivingEntity target, boolean maceThreat) {
        if (!canBotAttackEntity(target, leaderId)) return;
        long now = System.currentTimeMillis();
        for (NullBot botData : getActiveUnstoppedBotsByOwner(leaderId)) {
            botData.currentTargetId = target.getUniqueId();
            botData.diggingToBase = false;
            botData.retreatActive = false;
            botData.state = BotBehaviorState.COMBAT;
            if (maceThreat) botData.lastMaceThreatMs = now;
            botData.recordAction("Перешёл в бой против " + target.getName());
        }
    }

    private List<NullBot> getBotsByOwner(UUID ownerId) {
        List<NullBot> result = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId)) result.add(b);
        }
        result.sort(Comparator.comparing(b -> b.botId));
        return result;
    }

    private int removeBots(List<NullBot> list) {
        int removed = 0;
        for (NullBot data : list) {
            cleanupExpiredCobweb(data, Long.MAX_VALUE);
            activeBots.remove(data.botId);
            Entity e = Bukkit.getEntity(data.botId);
            if (e != null && e.isValid()) {
                if (e instanceof Zombie zombie) {
                    clearBotEquipmentSilently(zombie);
                    broadcastBotDiedAndLeft(zombie);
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
            cleanupExpiredCobweb(data, Long.MAX_VALUE);
            activeBots.remove(data.botId);
            Entity e = Bukkit.getEntity(data.botId);
            if (e instanceof LivingEntity living && living.isValid() && !living.isDead()) {
                if (living instanceof Zombie zombie) {
                    dropBotCombatLoot(zombie, data);
                    broadcastBotDiedAndLeft(zombie);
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

    // ==================== ENUMS & RECORDS ====================

    private enum BotBehaviorState { FOLLOW, WATCH_STOP, MANUAL_STOP, COMBAT, DIGGING, FREE, RETREAT }

    private enum Profession {
        BUILDERS("Билдеры"), RAIDERS("Рейдеры"), GATHERERS("Добыватели"), FIGHTERS("Бойцы");
        final String russianLabel;
        Profession(String russianLabel) { this.russianLabel = russianLabel; }
    }

    private enum CivilTaskKind {
        BUILD_BRIDGE, BUILD_PASSAGE, BUILD_SHELTER, REPAIR_STRUCTURE,
        RAID_GRIEF, RAID_TNT, RAID_BREAK, RAID_BURN, RAID_DIG, RAID_LOOT,
        GATHER_IRON, GATHER_WOOD, GATHER_COAL, GATHER_FOOD, GATHER_CROPS, GATHER_MOBS, GUARD_LEADER
    }

    private enum MessageIntent {
        RESOURCE_REQUEST, RESOURCE_GRANT, RESOURCE_DENY, TRADE_OFFER, TRADE_ACCEPT, TRADE_DECLINE,
        COUNTER_OFFER, LEADER_COMMAND, RETREAT_COMMAND, CROWD_VOLLEY, CLARIFY_NEEDED, SOCIAL_BANTER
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
        final Profession primaryProfession;
        final EnumMap<Material, Integer> backpack = new EnumMap<>(Material.class);
        final EnumMap<Material, Integer> loanedItems = new EnumMap<>(Material.class);
        final Set<Material> deniedMaterialsThisCycle = new HashSet<>();
        final Deque<String> actionHistory = new ArrayDeque<>(12);
        final List<String> wishlist = new ArrayList<>(List.of("Стрелы", "Золотые яблоки", "Камінь / Булыжник", "Еда"));

        int goldenApples;
        int cobwebs;
        int xpBottles;
        int endStones;
        int enderPearls;
        int arrows;
        int bows;

        boolean freeMode;
        boolean secondTeam;
        boolean retreatActive;
        Location retreatDestination;
        String lastLeaderDigits = "";
        Integer stopGroupId;
        Integer desiredFormationRows;
        boolean diggingToBase;
        long forcedFollowTickUntilMs;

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

        long lastCobwebMs;
        int cobwebBurstRemaining;
        long nextCobwebBurstMs;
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

        NullBot(UUID botId, UUID ownerId, String personaName, Profession primaryProfession, boolean freeMode,
                int goldenApples, int cobwebs, int xpBottles, int endStones, int enderPearls, int arrows, int bows) {
            this.botId = botId;
            this.ownerId = ownerId;
            this.personaName = personaName;
            this.primaryProfession = primaryProfession;
            this.freeMode = freeMode;
            this.state = freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
            this.goldenApples = goldenApples;
            this.cobwebs = cobwebs;
            this.xpBottles = xpBottles;
            this.endStones = endStones;
            this.enderPearls = enderPearls;
            this.arrows = arrows;
            this.bows = bows;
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
                case ARROW -> 8;
                case BOW -> 1;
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

    // ==================== CENTRAL BRAIN: NullBotBrain ====================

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

        void tickBot(Zombie bot, Player owner, NullBot data, long now) {
            if (data.chargingBow) {
                if (stepBowChargeAndShoot(bot, data, now)) {
                    return;
                }
            }

            if (data.isStopped()) {
                cancelAppleEating(bot, data);
                releaseHeldActionItem(bot, data);
                data.currentTargetId = null;
                data.diggingToBase = false;
                data.retreatActive = false;
                data.cobwebBurstRemaining = 0;
                data.state = BotBehaviorState.MANUAL_STOP;
                bot.setAI(false);
                bot.setTarget(null);
                bot.setVelocity(new Vector(0, 0, 0));
                if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                    lookDirectlyAtOwner(bot, owner);
                }
                return;
            }

            if (data.retreatActive) {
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
            if (target == null && (hardcoreMode.isActive() || data.freeMode)) {
                target = fighterAI.findHostileTarget(bot, data);
            }

            if (target != null) {
                battleResourceTransfer.stepBattleExchange(bot, target, data, now);
            }

            double maxHp = resolveMaxHealth(bot);
            double healRatio = hardcoreMode.isActive() ? 0.55 : 0.40;
            double healLimit = maxHp * healRatio;
            double criticalHp = maxHp * 0.25;
            boolean cooldownReady = (now - data.lastAppleAteMs) >= APPLE_REUSE_COOLDOWN_MS;
            boolean shouldEatApple = data.goldenApples > 0
                    && (data.eatingApple || (bot.getHealth() < healLimit && (cooldownReady || bot.getHealth() <= criticalHp)));

            if (shouldEatApple) {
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
                data.cobwebBurstRemaining = 0;
                if (data.state == BotBehaviorState.COMBAT) {
                    releaseHeldActionItem(bot, data);
                    data.recordAction("Завершил бой и восстановил задачу");
                    data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                }
            }

            if (!hardcoreMode.isActive() && data.arrows > 0 && (now - data.lastBowShotMs >= BOW_NORMAL_COOLDOWN_MS)) {
                LivingEntity casualTarget = fighterAI.findHostileTarget(bot, data);
                if (casualTarget != null && bot.getLocation().distanceSquared(casualTarget.getLocation()) <= 24.0 * 24.0
                        && ThreadLocalRandom.current().nextInt(100) < 12) {
                    beginBowCharge(bot, data, casualTarget, false, now);
                    return;
                }
            }

            if (owner == null || !owner.isOnline() || owner.isDead()) {
                if (data.freeMode || hardcoreMode.isActive()) {
                    stepCivilizationAutonomous(bot, null, data, now);
                } else {
                    releaseHeldActionItem(bot, data);
                    bot.setAI(false);
                }
                return;
            }

            if (data.freeMode) {
                data.state = BotBehaviorState.FREE;
                stepCivilizationAutonomous(bot, owner, data, now);
            } else {
                if (data.activeCivilTask != null && data.activeCivilTask.leaderDirected) {
                    stepDirectedCivilTask(bot, owner, data, now);
                } else {
                    releaseHeldActionItem(bot, data);
                    bot.setAI(false);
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
                if (b.isStopped() || b.retreatActive || b.arrows <= 0 || b.cobwebBurstRemaining > 0) continue;
                if (now - b.lastBowShotMs < minBowCooldown) continue;
                Entity e = Bukkit.getEntity(b.botId);
                if (!(e instanceof Zombie z) || !z.isValid() || z.isDead()) continue;
                LivingEntity t = resolveValidTarget(z, b);
                if (t == null && (b.freeMode || isHardcore)) {
                    t = fighterAI.findHostileTarget(z, b);
                }
                if (t != null && z.getLocation().distanceSquared(t.getLocation()) <= 26.0 * 26.0) {
                    shooters.add(new ArcherUnit(z, b));
                    if (commonTarget == null) commonTarget = t;
                }
            }
            int triggerChance = isHardcore ? 35 : 14;
            if (shooters.size() < 2 || commonTarget == null || ThreadLocalRandom.current().nextInt(100) >= triggerChance) return;

            lastCrowdVolleyMs = now;
            NullBot leaderBot = shooters.get(0).data();
            String cipher = digitalEncoder.encodeCrowdVolley(leaderBot, shooters.size());
            sendLeaderFeed(leaderBot, "[" + cipher + "] СТРІЛЯЄМО ТОВПОЮ! Заряджаємо луки та перевіряємо радіус!", now);

            for (ArcherUnit unit : shooters) {
                beginBowCharge(unit.bot(), unit.data(), commonTarget, true, now);
            }
        }

        void beginBowCharge(Zombie bot, NullBot data, LivingEntity target, boolean crowdVolley, long now) {
            if (data.arrows <= 0 || target == null || !target.isValid() || target.isDead()) return;
            data.chargingBow = true;
            data.bowChargeStartMs = now;
            data.bowTargetId = target.getUniqueId();
            data.crowdVolleyActive = crowdVolley;
            holdItemForAction(bot, data, new ItemStack(Material.BOW, 1), BOW_CHARGE_DURATION_MS + 700L, now);
            Location lookUp = bot.getLocation().clone();
            Vector dir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
            if (dir.lengthSquared() > 0.001) {
                Location horiz = lookUp.setDirection(dir);
                bot.setRotation(horiz.getYaw(), -55.0f);
            } else {
                bot.setRotation(bot.getLocation().getYaw(), -55.0f);
            }
            bot.swingMainHand();
            bot.getWorld().playSound(bot.getLocation(), Sound.ENTITY_ARROW_SHOOT, 0.7f, 0.8f);
        }

        boolean stepBowChargeAndShoot(Zombie bot, NullBot data, long now) {
            Entity rawTarget = data.bowTargetId != null ? Bukkit.getEntity(data.bowTargetId) : null;
            if (!(rawTarget instanceof LivingEntity target) || !canBotAttackEntity(target, data.ownerId)
                    || !target.getWorld().equals(bot.getWorld()) || data.arrows <= 0) {
                data.chargingBow = false;
                data.crowdVolleyActive = false;
                releaseHeldActionItem(bot, data);
                return false;
            }

            double distSq = bot.getLocation().distanceSquared(target.getLocation());
            if (distSq > (VOLLEY_BLAST_RADIUS * VOLLEY_BLAST_RADIUS * 12.0)) {
                data.chargingBow = false;
                data.crowdVolleyActive = false;
                releaseHeldActionItem(bot, data);
                return false;
            }

            long elapsed = now - data.bowChargeStartMs;
            if (elapsed < BOW_CHARGE_DURATION_MS) {
                Vector dir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
                float yaw = dir.lengthSquared() > 0.001 ? bot.getLocation().clone().setDirection(dir).getYaw() : bot.getLocation().getYaw();
                bot.setRotation(yaw, -55.0f);
                bot.getWorld().spawnParticle(Particle.CRIT, bot.getLocation().add(0, 1.5, 0), 2, 0.1, 0.1, 0.1, 0.01);
                return true;
            }

            LivingEntity bestInRadius = findBestTargetInBlastRadius(bot, target, VOLLEY_BLAST_RADIUS, data.ownerId);
            if (bestInRadius == null) {
                data.chargingBow = false;
                data.crowdVolleyActive = false;
                releaseHeldActionItem(bot, data);
                return false;
            }

            data.arrows--;
            data.lastBowShotMs = now;
            data.chargingBow = false;
            data.crowdVolleyActive = false;

            Location eye = bot.getEyeLocation();
            Vector aim = bestInRadius.getEyeLocation().add(0, 0.15, 0).toVector().subtract(eye.toVector());
            double horizDist = Math.hypot(aim.getX(), aim.getZ());
            double arcBoost = horizDist * 0.035;
            Vector vel = aim.normalize().add(new Vector(0, arcBoost, 0)).normalize().multiply(2.45);
            Location lookAt = bot.getLocation().clone().setDirection(vel);
            bot.setRotation(lookAt.getYaw(), lookAt.getPitch());

            Arrow arrow = bot.launchProjectile(Arrow.class, vel);
            arrow.setShooter(bot);
            arrow.setDamage(hardcoreMode.isActive() ? 4.5 : 2.5);
            arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
            bot.swingMainHand();
            bot.getWorld().playSound(eye, Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.05f);
            releaseHeldActionItem(bot, data);
            return false;
        }

        private LivingEntity findBestTargetInBlastRadius(Zombie shooter, LivingEntity primary, double blastRadius, UUID ownerId) {
            double rSq = blastRadius * blastRadius;
            LivingEntity best = canBotAttackEntity(primary, ownerId) ? primary : null;
            int bestCluster = 0;

            List<LivingEntity> candidates = new ArrayList<>();
            for (Entity e : shooter.getNearbyEntities(28.0, 14.0, 28.0)) {
                if (e instanceof LivingEntity le && canBotAttackEntity(le, ownerId)) {
                    candidates.add(le);
                }
            }
            for (LivingEntity cand : candidates) {
                int cluster = 0;
                for (LivingEntity other : candidates) {
                    if (cand.getLocation().distanceSquared(other.getLocation()) <= rSq) {
                        cluster++;
                    }
                }
                if (cluster > bestCluster) {
                    bestCluster = cluster;
                    best = cand;
                }
            }
            return best;
        }
    }

    // ==================== TRADING & RESOURCE COMPONENTS ====================

    private final class TradeDecisionEngine {
        double itemValueForProfession(NullBot bot, Material mat) {
            if (mat == null) return 1.0;
            Profession prof = bot.getEffectiveProfession();
            double base = switch (mat) {
                case GOLDEN_APPLE -> 9.0;
                case ENDER_PEARL -> 7.5;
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
                default -> 2.5;
            };
            double mult = switch (prof) {
                case BUILDERS -> (mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS || mat == Material.OAK_LOG || mat == Material.END_STONE) ? 1.8 : 0.85;
                case GATHERERS -> (mat == Material.BREAD || mat == Material.COAL || mat == Material.RAW_IRON) ? 1.7 : 1.0;
                case FIGHTERS -> (mat == Material.ARROW || mat == Material.BOW || mat == Material.GOLDEN_APPLE || mat == Material.COBWEB || mat == Material.ENDER_PEARL) ? 1.85 : 0.8;
                case RAIDERS -> (mat == Material.TNT || mat == Material.FLINT_AND_STEEL || mat == Material.COBBLESTONE) ? 1.75 : 0.9;
            };
            if (bot.activeCivilTask != null && bot.activeCivilTask.focusMaterial == mat && !bot.activeCivilTask.isComplete()) {
                mult += 0.75;
            }
            int current = bot.getItemCount(mat);
            double scarcityFactor = current <= 2 ? 1.65 : (current <= 8 ? 1.25 : (current >= 32 ? 0.55 : 1.0));
            return base * mult * scarcityFactor;
        }

        List<Material> detectUrgentNeeds(NullBot bot) {
            List<Material> needs = new ArrayList<>();
            Profession prof = bot.getEffectiveProfession();
            if (bot.goldenApples <= 6) needs.add(Material.GOLDEN_APPLE);
            if (bot.getItemCount(Material.BREAD) <= 4) needs.add(Material.BREAD);
            if (prof == Profession.FIGHTERS && bot.arrows <= 10) needs.add(Material.ARROW);
            if (prof == Profession.BUILDERS && bot.getItemCount(Material.COBBLESTONE) <= 12) needs.add(Material.COBBLESTONE);
            if (prof == Profession.RAIDERS && bot.getItemCount(Material.TNT) <= 2) needs.add(Material.TNT);
            if (bot.activeCivilTask != null && bot.activeCivilTask.focusMaterial != null
                    && bot.getItemCount(bot.activeCivilTask.focusMaterial) < 8) {
                needs.add(bot.activeCivilTask.focusMaterial);
            }
            for (Material m : TRADEABLE_POOL) {
                if (!needs.contains(m) && bot.getItemCount(m) <= 4 && itemValueForProfession(bot, m) >= 5.5) {
                    needs.add(m);
                }
            }
            return needs;
        }

        TradeProposal formProposal(NullBot proposer, NullBot responder, boolean inCombat) {
            List<Material> needs = detectUrgentNeeds(proposer);
            if (needs.isEmpty()) return null;

            Material bestReqMat = null;
            double bestReqScore = 0.0;
            for (Material req : needs) {
                if (responder.getAvailableToShare(req) <= 0) continue;
                double score = itemValueForProfession(proposer, req);
                if (score > bestReqScore) {
                    bestReqScore = score;
                    bestReqMat = req;
                }
            }
            if (bestReqMat == null) return null;

            if (proposer.activeCivilTask != null && proposer.activeCivilTask.focusMaterial == bestReqMat
                    && responder.getAvailableToShare(bestReqMat) >= 6) {
                int loanAmt = Math.min(8, responder.getAvailableToShare(bestReqMat));
                return new TradeProposal(proposer.botId, responder.botId, ExchangeKind.TEMPORARY_TASK_SUPPLY,
                        Map.of(), Map.of(bestReqMat, loanAmt), true, false);
            }

            List<Material> offerCandidates = new ArrayList<>();
            for (Material m : TRADEABLE_POOL) {
                if (m == bestReqMat) continue;
                if (proposer.getAvailableToShare(m) >= 2 && responder.getItemCount(m) <= 20) {
                    offerCandidates.add(m);
                }
            }
            if (offerCandidates.isEmpty()) {
                if (responder.getAvailableToShare(bestReqMat) >= 10 && proposer.getItemCount(bestReqMat) <= 4) {
                    int aidAmt = Math.min(4, responder.getAvailableToShare(bestReqMat));
                    return new TradeProposal(proposer.botId, responder.botId, ExchangeKind.MUTUAL_AID,
                            Map.of(), Map.of(bestReqMat, aidAmt), false, false);
                }
                return null;
            }

            offerCandidates.sort(Comparator.comparingDouble(m -> itemValueForProfession(proposer, m)));
            Material primaryOffer = offerCandidates.get(0);
            int maxPrimary = proposer.getAvailableToShare(primaryOffer);
            int offerAmt = Math.min(maxPrimary, inCombat ? Math.min(6, maxPrimary) : Math.min(10, maxPrimary));
            if (offerAmt <= 0) return null;

            int reqAmt = Math.min(responder.getAvailableToShare(bestReqMat), inCombat ? 6 : 8);
            if (reqAmt <= 0) return null;

            ExchangeKind kind = (bestReqMat == Material.BREAD || bestReqMat == Material.GOLDEN_APPLE)
                    ? ExchangeKind.RESOURCE_FOR_FOOD
                    : (bestReqMat == Material.BOW || bestReqMat == Material.ARROW || bestReqMat == Material.COBWEB || bestReqMat == Material.ENDER_PEARL)
                    ? ExchangeKind.RESOURCE_FOR_GEAR
                    : ExchangeKind.ITEM_FOR_ITEM;

            Map<Material, Integer> offeredMap = new LinkedHashMap<>();
            offeredMap.put(primaryOffer, offerAmt);

            double offeredVal = itemValueForProfession(responder, primaryOffer) * offerAmt;
            double requestedVal = itemValueForProfession(responder, bestReqMat) * reqAmt;
            if (offeredVal < requestedVal * 0.75 && offerCandidates.size() >= 2) {
                Material secondOffer = offerCandidates.get(1);
                int secondAmt = Math.min(4, proposer.getAvailableToShare(secondOffer));
                if (secondAmt > 0) {
                    offeredMap.put(secondOffer, secondAmt);
                    kind = ExchangeKind.MULTI_FOR_ONE;
                }
            }

            return new TradeProposal(proposer.botId, responder.botId, kind,
                    offeredMap, Map.of(bestReqMat, reqAmt), false, false);
        }

        TradeProposal counterProposalIfNeeded(NullBot proposer, NullBot responder, TradeProposal original) {
            if (original.kind() == ExchangeKind.MUTUAL_AID || original.kind() == ExchangeKind.TEMPORARY_TASK_SUPPLY) {
                return null;
            }
            for (Map.Entry<Material, Integer> reqEntry : original.requestedItems().entrySet()) {
                int avail = responder.getAvailableToShare(reqEntry.getKey());
                if (avail > 0 && avail < reqEntry.getValue()) {
                    return new TradeProposal(proposer.botId, responder.botId, original.kind(),
                            original.offeredItems(), Map.of(reqEntry.getKey(), avail),
                            original.temporaryLoan(), true);
                }
            }
            return null;
        }

        boolean shouldAccept(NullBot responder, NullBot proposer, TradeProposal proposal) {
            if (proposal == null) return false;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                if (responder.getAvailableToShare(req.getKey()) < req.getValue()) {
                    return false;
                }
            }
            if (proposal.kind() == ExchangeKind.TEMPORARY_TASK_SUPPLY) {
                return true;
            }
            if (proposal.kind() == ExchangeKind.MUTUAL_AID) {
                for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                    if (responder.getAvailableToShare(req.getKey()) < req.getValue() + 3) {
                        return false;
                    }
                }
                return true;
            }
            double gainScore = 0.0;
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                gainScore += itemValueForProfession(responder, off.getKey()) * off.getValue();
            }
            double lossScore = 0.0;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                lossScore += itemValueForProfession(responder, req.getKey()) * req.getValue() * 1.15;
            }
            return gainScore >= lossScore * 0.70;
        }
    }

    private final class ResourceExchange {
        boolean executeAtomicProposal(NullBot proposer, NullBot responder, TradeProposal proposal, long now) {
            if (proposer == null || responder == null || proposal == null) return false;
            if (proposer.botId.equals(responder.botId)) return false;

            Map<Material, Integer> takenFromProposer = new LinkedHashMap<>();
            Map<Material, Integer> takenFromResponder = new LinkedHashMap<>();

            try {
                for (Map.Entry<Material, Integer> entry : proposal.offeredItems().entrySet()) {
                    Material mat = entry.getKey();
                    int amt = entry.getValue();
                    if (amt <= 0 || proposer.getItemCount(mat) < amt) throw new IllegalStateException("Insufficient offer");
                    if (!proposer.removeItem(mat, amt)) throw new IllegalStateException("Remove failed");
                    takenFromProposer.put(mat, amt);
                }

                for (Map.Entry<Material, Integer> entry : proposal.requestedItems().entrySet()) {
                    Material mat = entry.getKey();
                    int amt = entry.getValue();
                    if (amt <= 0 || responder.getItemCount(mat) < amt) throw new IllegalStateException("Insufficient request");
                    if (!responder.removeItem(mat, amt)) throw new IllegalStateException("Remove failed");
                    takenFromResponder.put(mat, amt);
                }

                for (Map.Entry<Material, Integer> entry : takenFromProposer.entrySet()) {
                    if (!responder.addBackpackItem(entry.getKey(), entry.getValue())) {
                        throw new IllegalStateException("Add to responder failed");
                    }
                }

                for (Map.Entry<Material, Integer> entry : takenFromResponder.entrySet()) {
                    if (!proposer.addBackpackItem(entry.getKey(), entry.getValue())) {
                        throw new IllegalStateException("Add to proposer failed");
                    }
                    if (proposal.temporaryLoan()) {
                        proposer.loanedItems.put(entry.getKey(),
                                proposer.loanedItems.getOrDefault(entry.getKey(), 0) + entry.getValue());
                    }
                }

                Entity propEntity = Bukkit.getEntity(proposer.botId);
                if (propEntity instanceof Zombie propZombie && !proposer.chargingBow && !proposer.eatingApple) {
                    Material handMat = takenFromProposer.keySet().stream().findFirst()
                            .orElse(takenFromResponder.keySet().stream().findFirst().orElse(null));
                    if (handMat != null) holdMaterialForAction(propZombie, proposer, handMat, 800L, now);
                    propZombie.swingMainHand();
                }

                Entity respEntity = Bukkit.getEntity(responder.botId);
                if (respEntity instanceof Zombie respZombie && !responder.chargingBow && !responder.eatingApple) {
                    Material handMat = takenFromResponder.keySet().stream().findFirst()
                            .orElse(takenFromProposer.keySet().stream().findFirst().orElse(null));
                    if (handMat != null) holdMaterialForAction(respZombie, responder, handMat, 800L, now);
                    respZombie.swingMainHand();
                }

                String summary = formatProposalSummary(proposer, responder, proposal);
                proposer.recordAction("Обмен: " + summary);
                responder.recordAction("Обмен: " + summary);
                DigitalPacket pkt = digitalEncoder.encodeTradeResult(responder, proposer, true, summary);
                sendLeaderFeed(responder, digitalDecoder.decodeToRussian(pkt), now);
                return true;
            } catch (Throwable ex) {
                for (Map.Entry<Material, Integer> entry : takenFromProposer.entrySet()) {
                    responder.removeItem(entry.getKey(), entry.getValue());
                    proposer.addBackpackItem(entry.getKey(), entry.getValue());
                }
                for (Map.Entry<Material, Integer> entry : takenFromResponder.entrySet()) {
                    proposer.removeItem(entry.getKey(), entry.getValue());
                    responder.addBackpackItem(entry.getKey(), entry.getValue());
                }
                return false;
            }
        }

        private String formatProposalSummary(NullBot proposer, NullBot responder, TradeProposal proposal) {
            String offStr = proposal.offeredItems().isEmpty()
                    ? "безвозмездно"
                    : proposal.offeredItems().entrySet().stream()
                    .map(e -> e.getValue() + "x " + DigitalEncoder.formatMaterialName(e.getKey()))
                    .collect(Collectors.joining(" + "));
            String reqStr = proposal.requestedItems().entrySet().stream()
                    .map(e -> e.getValue() + "x " + DigitalEncoder.formatMaterialName(e.getKey()))
                    .collect(Collectors.joining(" + "));
            String tag = proposal.temporaryLoan() ? " [временно под задачу]"
                    : (proposal.counterProposal() ? " [контрпредложение]" : "");
            return proposer.personaName + " <-> " + responder.personaName + ": " + offStr + " за " + reqStr + tag;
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
            if (now - data.lastTradeMs < TRADE_COOLDOWN_MS || activeBots.size() < 2) return;

            List<NullBot> candidates = new ArrayList<>();
            for (NullBot other : activeBots.values()) {
                if (other.botId.equals(data.botId) || other.isStopped()) continue;
                Entity e = Bukkit.getEntity(other.botId);
                if (e instanceof Zombie oz && oz.isValid() && oz.getWorld().equals(bot.getWorld())
                        && oz.getLocation().distanceSquared(bot.getLocation()) <= 24.0 * 24.0) {
                    candidates.add(other);
                }
            }
            if (candidates.isEmpty()) return;

            NullBot partner = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
            TradeProposal proposal = decisionEngine.formProposal(data, partner, false);
            if (proposal == null) return;

            data.lastTradeMs = now;
            partner.lastTradeMs = now;

            Material firstOff = proposal.offeredItems().keySet().stream().findFirst().orElse(Material.COBBLESTONE);
            int firstOffAmt = proposal.offeredItems().getOrDefault(firstOff, 1);
            Material firstReq = proposal.requestedItems().keySet().stream().findFirst().orElse(Material.BREAD);
            int firstReqAmt = proposal.requestedItems().getOrDefault(firstReq, 1);

            DigitalPacket offerPkt = digitalEncoder.encodeTradeOffer(data, partner, firstOff, firstOffAmt, firstReq, firstReqAmt);
            if (!digitalDecoder.isValidPacket(offerPkt)) return;

            if (decisionEngine.shouldAccept(partner, data, proposal)) {
                exchange.executeAtomicProposal(data, partner, proposal, now);
                return;
            }

            TradeProposal counter = decisionEngine.counterProposalIfNeeded(data, partner, proposal);
            if (counter != null && decisionEngine.shouldAccept(partner, data, counter)) {
                exchange.executeAtomicProposal(data, partner, counter, now);
            } else {
                DigitalPacket decline = digitalEncoder.encodeTradeResult(partner, data, false,
                        partner.personaName + " отклонил обмен с " + data.personaName);
                if (digitalDecoder.isValidPacket(decline)) {
                    data.recordAction("Обмен отклонён: " + partner.personaName);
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

        void stepBattleExchange(Zombie bot, LivingEntity threat, NullBot data, long now) {
            if (now - data.lastRequestMs < REQUEST_COOLDOWN_MS || activeBots.size() < 2) return;

            boolean needsArrows = data.arrows <= 8 && data.bows > 0;
            boolean needsBlocks = data.getEffectiveProfession() == Profession.BUILDERS && data.getItemCount(Material.COBBLESTONE) <= 6;
            boolean needsApples = bot.getHealth() < 6.0 && data.goldenApples <= 3;
            if (!needsArrows && !needsBlocks && !needsApples) return;

            NullBot nearestAlly = null;
            double bestDistSq = 20.0 * 20.0;
            for (NullBot candidate : activeBots.values()) {
                if (candidate.botId.equals(data.botId) || candidate.isStopped()) continue;
                Entity e = Bukkit.getEntity(candidate.botId);
                if (!(e instanceof Zombie oz) || !oz.isValid() || oz.isDead() || !oz.getWorld().equals(bot.getWorld())) continue;
                if (oz.getHealth() < 5.0) continue;
                double dSq = oz.getLocation().distanceSquared(bot.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearestAlly = candidate;
                }
            }
            if (nearestAlly == null) return;

            Material wanted = needsArrows ? Material.ARROW : (needsBlocks ? Material.COBBLESTONE : Material.GOLDEN_APPLE);
            int avail = nearestAlly.getAvailableToShare(wanted);
            if (avail <= 0) return;

            int amt = Math.min(avail, wanted == Material.ARROW ? 16 : 6);
            data.lastRequestMs = now;
            nearestAlly.lastRequestMs = now;

            DigitalPacket reqPkt = digitalEncoder.encodeResourceRequest(data, nearestAlly, wanted, amt, "нужно в бою", 5);
            if (!digitalDecoder.isValidPacket(reqPkt)) return;

            TradeProposal battleSupply = new TradeProposal(
                    data.botId, nearestAlly.botId,
                    needsArrows && data.getAvailableToShare(Material.COBBLESTONE) >= 4 ? ExchangeKind.ITEM_FOR_ITEM : ExchangeKind.MUTUAL_AID,
                    (needsArrows && data.getAvailableToShare(Material.COBBLESTONE) >= 4) ? Map.of(Material.COBBLESTONE, 4) : Map.of(),
                    Map.of(wanted, amt),
                    true, false
            );

            if (decisionEngine.shouldAccept(nearestAlly, data, battleSupply)) {
                exchange.executeAtomicProposal(data, nearestAlly, battleSupply, now);
            }
        }
    }

    // ==================== POSITION, PEARL & MOVEMENT COMPONENTS ====================

    private final class PositionEvaluator {
        boolean isSafeLandingSpot(World world, Location loc, LivingEntity threat) {
            if (world == null || loc == null) return false;
            int bx = loc.getBlockX();
            int by = loc.getBlockY();
            int bz = loc.getBlockZ();
            if (by <= world.getMinHeight() + 1 || by >= world.getMaxHeight() - 2) return false;

            Block feet = world.getBlockAt(bx, by, bz);
            Block head = world.getBlockAt(bx, by + 1, bz);
            Block below = world.getBlockAt(bx, by - 1, bz);

            if (!feet.isPassable() || !head.isPassable()) return false;
            if (feet.isLiquid() || head.isLiquid() || below.isLiquid()) return false;
            if (below.isPassable()) return false;

            boolean hasExit = world.getBlockAt(bx + 1, by, bz).isPassable()
                    || world.getBlockAt(bx - 1, by, bz).isPassable()
                    || world.getBlockAt(bx, by, bz + 1).isPassable()
                    || world.getBlockAt(bx, by, bz - 1).isPassable();
            if (!hasExit) return false;

            if (threat != null && threat.getWorld().equals(world)) {
                double distSq = loc.distanceSquared(threat.getLocation());
                if (distSq < 1.5 * 1.5) return false;
            }
            return true;
        }

        double scoreCombatPosition(Location candidate, LivingEntity target, double hpRatio) {
            double dist = candidate.distance(target.getLocation());
            if (target instanceof Warden) {
                double ideal = hpRatio < 0.45 ? 7.5 : 4.5;
                return -Math.abs(dist - ideal) * 2.0;
            }
            double idealRange = hpRatio < 0.35 ? 6.0 : 2.2;
            return -Math.abs(dist - idealRange) * 1.5;
        }
    }

    private final class CombatMovementPlanner {
        private final PositionEvaluator evaluator;
        CombatMovementPlanner(PositionEvaluator evaluator) { this.evaluator = evaluator; }

        void planAndMove(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();

            tryPlacePredictedCobweb(bot, target, data, now);

            boolean maceDanger = (now - data.lastMaceThreatMs < 3_500L)
                    || (target.getEquipment() != null && target.getEquipment().getItemInMainHand().getType() == Material.MACE)
                    || (!target.isOnGround() && target.getFallDistance() > 1.2f && botLoc.distanceSquared(targetLoc) < 64.0);

            if (maceDanger) {
                if (data.cobwebs > 0 && (now - data.lastCobwebMs >= COBWEB_COOLDOWN_MS)) {
                    tryPlacePredictedCobweb(bot, target, data, now);
                }
                Vector away = botLoc.toVector().subtract(targetLoc.toVector()).setY(0);
                if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
                Vector strafe = new Vector(-away.normalize().getZ(), 0, away.normalize().getX()).multiply(0.38);
                bot.setVelocity(new Vector(strafe.getX(), Math.max(bot.getVelocity().getY(), 0.25), strafe.getZ()));
                return;
            }

            if (targetLoc.getY() > botLoc.getY() + 1.5 && data.endStones > 0
                    && (now - data.lastEndStoneMs >= END_STONE_COOLDOWN_MS)) {
                placeEndStoneUnderBotToStepUp(bot, data, now);
            }

            if (botLoc.distanceSquared(targetLoc) > MELEE_HIT_RANGE_SQ) {
                moveBotToward(bot, targetLoc, hardcoreMode.isActive() ? 0.38 : 0.34);
            } else {
                stopHorizontalVelocity(bot);
            }

            double dist = botLoc.distance(targetLoc);
            boolean isHardcore = hardcoreMode.isActive();
            long bowCooldown = isHardcore ? BOW_HARDCORE_COOLDOWN_MS : BOW_NORMAL_COOLDOWN_MS;
            int shotChance = isHardcore ? 14 : 6;
            if (!data.chargingBow
                    && data.cobwebBurstRemaining <= 0
                    && data.arrows > 0
                    && dist >= 8.0 && dist <= 24.0
                    && (now - data.lastBowShotMs >= bowCooldown)
                    && ThreadLocalRandom.current().nextInt(100) < shotChance) {
                nullBotBrain.beginBowCharge(bot, data, target, false, now);
            }
        }
    }

    private final class EnderPearlDecisionEngine {
        private final PositionEvaluator evaluator;
        EnderPearlDecisionEngine(PositionEvaluator evaluator) { this.evaluator = evaluator; }

        PearlEvaluation evaluate(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            if (data.retreatActive) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Отступление управляется дисциплиной отхода");
            }
            if (data.enderPearls <= 0 || (now - data.lastPearlMs < PEARL_COOLDOWN_MS)) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Нет доступных перлов или кулдаун");
            }

            World world = bot.getWorld();
            Location origin = bot.getLocation();
            double maxHp = resolveMaxHealth(bot);
            double hpRatio = bot.getHealth() / Math.max(1.0, maxHp);

            String reason = null;
            Location goalLoc = null;
            PearlDecision preferredType = PearlDecision.TELEPORT_FORWARD;

            if (target != null && target.getWorld().equals(world)) {
                double distSq = origin.distanceSquared(target.getLocation());
                if (distSq > 8.0 * 8.0) {
                    reason = "Нужно приблизиться к боевой цели (" + target.getName() + ")";
                    goalLoc = target.getLocation();
                    preferredType = PearlDecision.TELEPORT_FORWARD;
                } else if (hpRatio < 0.35 && data.goldenApples > 0) {
                    reason = "Низкое HP при наличии лечений — смена позиции в сторону с сохранением фронта";
                    goalLoc = target.getLocation();
                    preferredType = PearlDecision.TELEPORT_SIDEWAYS;
                } else if (isRouteBlockedAhead(world, origin, target.getLocation())) {
                    reason = "Обычный маршрут к цели заблокирован препятствием";
                    goalLoc = target.getLocation();
                    preferredType = PearlDecision.TELEPORT_FORWARD;
                }
            } else if (owner != null && owner.isOnline() && owner.getWorld().equals(world)) {
                if (origin.distanceSquared(owner.getLocation()) > 22.0 * 22.0) {
                    reason = "Нужно добраться до лидера";
                    goalLoc = owner.getLocation();
                    preferredType = PearlDecision.TELEPORT_TO_LEADER;
                }
            }

            if (reason == null || goalLoc == null) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Конкретная причина для телепортации отсутствует");
            }

            boolean lowHealth = hpRatio < 0.25;
            if (lowHealth && target != null && target instanceof Warden) {
                preferredType = PearlDecision.TELEPORT_SIDEWAYS;
            }

            Vector toGoal = goalLoc.toVector().subtract(origin.toVector()).setY(0);
            if (toGoal.lengthSquared() < 0.001) toGoal = origin.getDirection().setY(0);
            Vector dir = toGoal.normalize();

            List<Location> candidates = new ArrayList<>();
            if (preferredType == PearlDecision.TELEPORT_TO_LEADER) {
                candidates.add(goalLoc.clone().add(dir.clone().multiply(-2.0)));
            } else if (preferredType == PearlDecision.TELEPORT_SIDEWAYS) {
                Vector right = new Vector(-dir.getZ(), 0, dir.getX());
                candidates.add(origin.clone().add(right.clone().multiply(5.5)));
                candidates.add(origin.clone().add(right.clone().multiply(-5.5)));
            } else {
                candidates.add(origin.clone().add(dir.clone().multiply(6.5)));
                candidates.add(origin.clone().add(dir.clone().multiply(4.5)));
                Vector right = new Vector(-dir.getZ(), 0, dir.getX());
                candidates.add(origin.clone().add(dir.clone().multiply(4.0).add(right.clone().multiply(3.0))));
                candidates.add(origin.clone().add(dir.clone().multiply(4.0).add(right.clone().multiply(-3.0))));
            }

            Location bestSpot = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            double currentDistToGoal = origin.distance(goalLoc);

            for (Location cand : candidates) {
                double groundY = resolveGroundY(world, cand.getX(), cand.getZ(), origin.getY());
                Location grounded = new Location(world, cand.getX(), groundY, cand.getZ());
                if (!evaluator.isSafeLandingSpot(world, grounded, target)) continue;

                if (preferredType == PearlDecision.TELEPORT_FORWARD && grounded.distance(goalLoc) > currentDistToGoal + 1.0) {
                    continue;
                }

                double score = evaluator.scoreCombatPosition(grounded, target != null ? target : bot, hpRatio);
                if (score > bestScore) {
                    bestScore = score;
                    bestSpot = grounded;
                }
            }

            if (bestSpot == null) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Подходящая безопасная точка не найдена");
            }

            return new PearlEvaluation(preferredType, bestSpot, reason);
        }

        boolean tryExecutePearl(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            PearlEvaluation eval = evaluate(bot, owner, target, data, now);
            if (eval.decision() == PearlDecision.NO_TELEPORT || eval.destination() == null) {
                return false;
            }
            data.enderPearls--;
            data.lastPearlMs = now;
            holdMaterialForAction(bot, data, Material.ENDER_PEARL, 800L, now);

            Location dest = eval.destination();
            Vector lookDir = dest.toVector().subtract(bot.getLocation().toVector());
            if (lookDir.lengthSquared() > 0.001) {
                Location lookLoc = bot.getLocation().clone().setDirection(lookDir);
                bot.setRotation(lookLoc.getYaw(), lookLoc.getPitch());
            }

            EnderPearl pearl = bot.launchProjectile(EnderPearl.class, lookDir.normalize().multiply(1.45).add(new Vector(0, 0.2, 0)));
            pearl.setShooter(bot);
            bot.getWorld().playSound(bot.getLocation(), Sound.ENTITY_ENDER_PEARL_THROW, 0.9f, 1.0f);
            bot.teleport(dest);
            bot.getWorld().spawnParticle(Particle.PORTAL, dest.add(0, 1.0, 0), 16, 0.3, 0.4, 0.3, 0.05);
            bot.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 1.05f);
            data.recordAction("Перл [" + eval.decision().name() + "]: " + eval.reason());
            return true;
        }

        private boolean isRouteBlockedAhead(World world, Location from, Location to) {
            Vector dir = to.toVector().subtract(from.toVector()).setY(0);
            if (dir.lengthSquared() < 0.01) return false;
            Vector step = dir.normalize().multiply(2.0);
            Block aheadFeet = world.getBlockAt(from.clone().add(step));
            Block aheadHead = world.getBlockAt(from.clone().add(step).add(0, 1, 0));
            return !aheadFeet.isPassable() || !aheadHead.isPassable();
        }
    }

    // ==================== COMBAT DISCIPLINE & RETREAT PROCESSOR ====================

    private final class CombatDiscipline {
        private final EnderPearlDecisionEngine pearlEngine;
        private final CombatMovementPlanner movementPlanner;

        CombatDiscipline(EnderPearlDecisionEngine pearlEngine, CombatMovementPlanner movementPlanner) {
            this.pearlEngine = pearlEngine;
            this.movementPlanner = movementPlanner;
        }

        void stepDisciplinedCombat(Zombie bot, Player owner, LivingEntity target, NullBot data, long now) {
            if (!canBotAttackEntity(target, data.ownerId)) {
                data.currentTargetId = null;
                data.cobwebBurstRemaining = 0;
                bot.setAI(false);
                bot.setVelocity(new Vector(0, 0, 0));
                releaseHeldActionItem(bot, data);
                workWeb.restoreAfterCombatIfNeeded(data);
                return;
            }

            pearlEngine.tryExecutePearl(bot, owner, target, data, now);
            movementPlanner.planAndMove(bot, owner, target, data, now);

            boolean targetBlocking = (target instanceof Player pTarget && pTarget.isBlocking()) || target.isHandRaised();
            if (!data.holdingTemporaryItem && !data.chargingBow && bot.getEquipment() != null) {
                if (targetBlocking && savedBotAxe != null && !savedBotAxe.getType().isAir()) {
                    bot.getEquipment().setItemInMainHand(savedBotAxe.clone());
                } else if (savedBotSword != null && !savedBotSword.getType().isAir()) {
                    bot.getEquipment().setItemInMainHand(savedBotSword.clone());
                }
            }

            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();
            Vector toTarget = targetLoc.toVector().subtract(botLoc.toVector());
            if (toTarget.lengthSquared() > 0.0001) {
                Location lookAt = botLoc.clone().setDirection(toTarget);
                bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
            }

            if (botLoc.distanceSquared(targetLoc) <= MELEE_HIT_RANGE_SQ) {
                stopHorizontalVelocity(bot);
                if (now - data.lastAttackMs >= 650L) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    if (targetBlocking && target instanceof Player pTarget) pTarget.setCooldown(Material.SHIELD, 100);
                    target.damage(calculateSwordDamage(), bot);
                    data.lastBattleMemory = "Атаковал " + target.getName() + " в ближнем бою";
                }
            }
        }

        void stepRetreat(Zombie bot, Player owner, NullBot data, long now) {
            data.state = BotBehaviorState.RETREAT;
            data.currentTargetId = null;
            data.chargingBow = false;
            data.cobwebBurstRemaining = 0;
            releaseHeldActionItem(bot, data);

            Location anchor = data.retreatDestination != null
                    ? data.retreatDestination
                    : (owner != null && owner.isOnline() ? owner.getLocation() : bot.getLocation());

            if (!bot.getWorld().equals(anchor.getWorld())) {
                bot.teleport(anchor);
                data.retreatActive = false;
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                sendLeaderFeed(data, "организованно отступил к точке сбора.", now);
                return;
            }

            double distSq = bot.getLocation().distanceSquared(anchor);
            if (distSq <= 4.0) {
                stopHorizontalVelocity(bot);
                bot.setAI(false);
                data.retreatActive = false;
                data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                data.recordAction("Завершил организованный отход по приказу лидера");
                sendLeaderFeed(data, "прибыл на позицию отхода и доложил о готовности.", now);
                return;
            }

            bot.setAI(true);
            moveBotToward(bot, anchor, 0.36);
        }
    }

    private final class RetreatCommandProcessor {
        boolean isExplicitRetreatOrder(String rawMessage) {
            if (rawMessage == null) return false;
            String trimmed = rawMessage.trim();
            if (RETREAT_EXACT_PATTERN.matcher(trimmed).matches()) {
                return true;
            }
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (lower.contains("?") || lower.contains("почему") || lower.contains("зачем")
                    || lower.contains("не отступаем") || lower.contains("слово") || lower.contains("команд")) {
                return false;
            }
            return lower.equals("отступаем!") || lower.equals("отступаем")
                    || lower.equals("нулл отступаем!") || lower.equals("нулл отступаем")
                    || lower.equals("відступаємо!") || lower.equals("відступаємо");
        }

        void executeRetreatOrder(Player leader, List<NullBot> bots, String rawMessage) {
            long now = System.currentTimeMillis();
            String cipher = digitalEncoder.encodeRetreatCommand(leader.getName(), bots.size());
            Location leaderLoc = leader.getLocation();
            Vector back = getCardinalForward(leaderLoc.getYaw()).multiply(-4.0);
            Location rallyPoint = leaderLoc.clone().add(back);
            if (rallyPoint.getWorld() != null) {
                rallyPoint.setY(resolveGroundY(rallyPoint.getWorld(), rallyPoint.getX(), rallyPoint.getZ(), leaderLoc.getY()));
            }

            int affected = 0;
            for (NullBot bot : bots) {
                if (bot.isStopped()) continue;
                bot.activeCivilTask = null;
                bot.currentTargetId = null;
                bot.diggingToBase = false;
                bot.chargingBow = false;
                bot.cobwebBurstRemaining = 0;
                bot.retreatActive = true;
                bot.retreatDestination = rallyPoint.clone();
                bot.state = BotBehaviorState.RETREAT;
                bot.recordAction("Принят приказ на отступление [" + cipher + "]");
                affected++;
            }

            sendBotDirect(leader, "<light_purple>[" + cipher + "] Приказ «Отступаем!» принят. Организованный отход начат (" + affected + " нуллов).");
            if (affected > 0) {
                sendLeaderFeed(bots.get(0), "передаёт код отступления [" + cipher + "] отряду (" + affected + " бойцов).", now);
            }
        }
    }

    private static double resolveMaxHealth(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Attribute.MAX_HEALTH);
        return attr != null ? attr.getValue() : BOT_NORMAL_HP;
    }

    // ==================== DIGITAL DICTIONARY, ENCODER & DECODER ====================

    private static final class DigitalDictionary {
        private final Map<String, Integer> tokenToCode = new LinkedHashMap<>();

        DigitalDictionary() {
            register(201, "BUILDERS"); register(202, "RAIDERS"); register(203, "GATHERERS"); register(204, "FIGHTERS");
            register(301, "REQUEST"); register(302, "GRANT"); register(303, "DENY");
            register(304, "TRADE_OFFER"); register(305, "TRADE_ACCEPT"); register(306, "TRADE_DECLINE");
            register(307, "COMMAND"); register(308, "CLARIFY"); register(309, "BANTER");
            register(310, "RETREAT"); register(311, "CROWD_VOLLEY");
        }

        private void register(int code, String token) { tokenToCode.put(token, code); }

        int codeOf(String token) { return tokenToCode.getOrDefault(token, 999); }

        int codeForMaterial(Material mat) {
            if (mat == null) return 501;
            return switch (mat) {
                case COBBLESTONE -> 501; case OAK_PLANKS -> 502; case OAK_LOG -> 503; case RAW_IRON -> 504;
                case IRON_INGOT -> 505; case COAL -> 506; case BREAD -> 507; case GOLDEN_APPLE -> 508;
                case COBWEB -> 509; case EXPERIENCE_BOTTLE -> 510; case END_STONE -> 511; case ENDER_PEARL -> 512;
                case TNT -> 513; case FLINT_AND_STEEL -> 514; case WHEAT_SEEDS -> 515; case ROTTEN_FLESH -> 516;
                case BONE -> 517; case ARROW -> 518; case BOW -> 519; default -> 501;
            };
        }

        int codeForProfession(Profession prof) {
            if (prof == null) return 203;
            return switch (prof) { case BUILDERS -> 201; case RAIDERS -> 202; case GATHERERS -> 203; case FIGHTERS -> 204; };
        }

        int codeForTask(CivilTaskKind kind) {
            if (kind == null) return 411;
            return switch (kind) {
                case BUILD_BRIDGE -> 401; case BUILD_PASSAGE -> 402; case BUILD_SHELTER -> 403; case REPAIR_STRUCTURE -> 404;
                case RAID_GRIEF -> 405; case RAID_TNT -> 406; case RAID_BREAK -> 407; case RAID_BURN -> 408;
                case RAID_DIG -> 409; case RAID_LOOT -> 410; case GATHER_IRON -> 411; case GATHER_WOOD -> 412;
                case GATHER_COAL -> 413; case GATHER_FOOD -> 414; case GATHER_CROPS -> 415; case GATHER_MOBS -> 416;
                case GUARD_LEADER -> 417;
            };
        }
    }

    private static final class DigitalEncoder {
        private final DigitalDictionary dict;
        DigitalEncoder(DigitalDictionary dict) { this.dict = dict; }

        DigitalPacket encodeResourceRequest(NullBot sender, NullBot receiver, Material mat, int amount, String reason, int priority) {
            int clampedAmt = Math.max(1, Math.min(999, amount));
            String cipher = String.format(Locale.ROOT, "%d%03d%03d%03d%d",
                    dict.codeOf("REQUEST"), dict.codeForProfession(sender.getEffectiveProfession()),
                    dict.codeForMaterial(mat), clampedAmt, Math.max(1, Math.min(5, priority)));
            String summary = "запрашивает " + clampedAmt + "x " + formatMaterialName(mat) + " (" + reason + ")";
            return new DigitalPacket(cipher, MessageIntent.RESOURCE_REQUEST, sender.personaName, receiver.personaName,
                    sender.getEffectiveProfession(), null, mat, clampedAmt, reason, priority, summary);
        }

        DigitalPacket encodeTradeOffer(NullBot proposer, NullBot target, Material offerMat, int offerAmt, Material reqMat, int reqAmt) {
            String cipher = String.format(Locale.ROOT, "%d%03d%02d%03d%02d",
                    dict.codeOf("TRADE_OFFER"), dict.codeForMaterial(offerMat), Math.min(99, Math.max(1, offerAmt)),
                    dict.codeForMaterial(reqMat), Math.min(99, Math.max(1, reqAmt)));
            String summary = "предлагает обмен: " + offerAmt + "x " + formatMaterialName(offerMat)
                    + " на " + reqAmt + "x " + formatMaterialName(reqMat) + " (" + target.personaName + ")";
            return new DigitalPacket(cipher, MessageIntent.TRADE_OFFER, proposer.personaName, target.personaName,
                    proposer.getEffectiveProfession(), null, offerMat, offerAmt, "Бартер", 2, summary);
        }

        DigitalPacket encodeTradeResult(NullBot actor, NullBot partner, boolean accepted, String detail) {
            String cipher = String.valueOf(dict.codeOf(accepted ? "TRADE_ACCEPT" : "TRADE_DECLINE")) + (Math.abs(detail.hashCode()) % 900 + 100);
            return new DigitalPacket(cipher, accepted ? MessageIntent.TRADE_ACCEPT : MessageIntent.TRADE_DECLINE,
                    actor.personaName, partner.personaName, actor.getEffectiveProfession(), null, null, 0, detail, 2, detail);
        }

        DigitalPacket encodeLeaderCommand(String leaderName, Profession targetProf, CivilTaskKind taskKind, Material mat, int amount, String rawSummary) {
            String cipher = String.format(Locale.ROOT, "%d%03d%03d%03d",
                    dict.codeOf("COMMAND"), dict.codeForProfession(targetProf), dict.codeForTask(taskKind), Math.max(1, Math.min(999, amount)));
            return new DigitalPacket(cipher, MessageIntent.LEADER_COMMAND, leaderName, "NULL_FACTION",
                    targetProf, taskKind, mat, amount, rawSummary, 5, rawSummary);
        }

        String encodeRetreatCommand(String leaderName, int count) {
            return String.format(Locale.ROOT, "%d%03d%02d", dict.codeOf("RETREAT"), Math.abs(leaderName.hashCode()) % 900 + 100, Math.min(99, Math.max(1, count)));
        }

        String encodeCrowdVolley(NullBot speaker, int shootersCount) {
            return String.format(Locale.ROOT, "%d%03d%02d", dict.codeOf("CROWD_VOLLEY"), dict.codeForMaterial(Material.ARROW), Math.min(99, Math.max(1, shootersCount)));
        }

        DigitalPacket encodeClarification(String botName, String reason) {
            String cipher = String.valueOf(dict.codeOf("CLARIFY")) + (Math.abs(reason.hashCode()) % 900 + 100);
            return new DigitalPacket(cipher, MessageIntent.CLARIFY_NEEDED, botName, "LEADER",
                    null, null, null, 0, reason, 4, "уточняет приказ: " + reason);
        }

        DigitalPacket encodeSocialBanter(NullBot speaker, String text) {
            String cipher = String.valueOf(dict.codeOf("BANTER")) + (Math.abs((speaker.personaName + text).hashCode()) % 9000 + 1000);
            return new DigitalPacket(cipher, MessageIntent.SOCIAL_BANTER, speaker.personaName, "SQUAD",
                    speaker.getEffectiveProfession(), null, null, 0, text, 1, text);
        }

        static String formatMaterialName(Material mat) {
            if (mat == null) return "ресурсы";
            return switch (mat) {
                case COBBLESTONE -> "булыжник"; case OAK_PLANKS -> "доски"; case OAK_LOG -> "бревна";
                case RAW_IRON -> "сырое железо"; case IRON_INGOT -> "железо"; case COAL -> "уголь";
                case BREAD -> "хлеб"; case GOLDEN_APPLE -> "золотые яблоки"; case COBWEB -> "паутина";
                case EXPERIENCE_BOTTLE -> "пузырьки опыта"; case END_STONE -> "эндерняк"; case ENDER_PEARL -> "эндер-перлы";
                case ARROW -> "стрелы"; case BOW -> "лук"; case TNT -> "TNT"; case FLINT_AND_STEEL -> "огниво";
                case WHEAT_SEEDS -> "семена"; case ROTTEN_FLESH -> "гнилая плоть"; case BONE -> "кости";
                default -> mat.name().toLowerCase(Locale.ROOT);
            };
        }
    }

    private static final class DigitalDecoder {
        private final DigitalDictionary dict;
        DigitalDecoder(DigitalDictionary dict) { this.dict = dict; }

        boolean isValidPacket(DigitalPacket packet) {
            if (packet == null || packet.numericCipher() == null || packet.numericCipher().length() < 4) return false;
            for (int i = 0; i < packet.numericCipher().length(); i++) {
                if (!Character.isDigit(packet.numericCipher().charAt(i))) return false;
            }
            return packet.intent() != null;
        }

        String decodeToRussian(DigitalPacket packet) {
            if (!isValidPacket(packet)) return "повреждённый цифровой пакет";
            return "[" + packet.numericCipher() + "] " + packet.summaryText();
        }
    }

    // ==================== RESOURCE TRANSFER & BOT TRADING ====================

    private final class ResourceTransfer {
        boolean deliverTaskItemsToLeader(Zombie bot, NullBot data, Player leader, Material focusMaterial, long now) {
            if (leader == null || !leader.isOnline() || !leader.getWorld().equals(bot.getWorld())) return false;
            if (bot.getLocation().distanceSquared(leader.getLocation()) > 9.0) {
                bot.setAI(true);
                moveBotToward(bot, leader.getLocation(), 0.32);
                return false;
            }
            stopHorizontalVelocity(bot);
            Material toGive = focusMaterial != null ? focusMaterial : Material.COBBLESTONE;
            int count = data.getItemCount(toGive);
            if (count <= 0) {
                for (Map.Entry<Material, Integer> entry : data.backpack.entrySet()) {
                    if (entry.getValue() > 0) {
                        toGive = entry.getKey();
                        count = entry.getValue();
                        break;
                    }
                }
            }
            if (count <= 0) return true;
            int giveAmt = Math.min(64, count);
            holdMaterialForAction(bot, data, toGive, 1_000L, now);
            if (!data.removeItem(toGive, giveAmt)) return false;
            bot.swingMainHand();
            var overflow = leader.getInventory().addItem(new ItemStack(toGive, giveAmt));
            if (!overflow.isEmpty()) overflow.values().forEach(rem -> leader.getWorld().dropItemNaturally(leader.getLocation(), rem));
            sendLeaderFeed(data, "принёс лидеру " + giveAmt + "x " + DigitalEncoder.formatMaterialName(toGive) + ".", now);
            return true;
        }
    }

    private final class BotTrading {
        private final ResourceTransfer transfer;
        BotTrading(ResourceTransfer transfer) { this.transfer = transfer; }
    }

    // ==================== ITEM PICKUP ====================

    private final class ItemPickup {
        void stepPickup(Zombie bot, NullBot data, long now) {
            if (data.usedBackpackStacks() >= 20) return;
            World world = bot.getWorld();
            Item nearest = null;
            double bestDistSq = 16.0;
            for (Entity entity : world.getNearbyEntities(bot.getLocation(), 4.0, 2.5, 4.0)) {
                if (!(entity instanceof Item itemEntity) || !itemEntity.isValid() || itemEntity.isDead()) continue;
                Material mat = itemEntity.getItemStack().getType();
                if (!isUsefulMaterial(data, mat)) continue;
                double dSq = itemEntity.getLocation().distanceSquared(bot.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearest = itemEntity;
                }
            }
            if (nearest != null) {
                ItemStack stack = nearest.getItemStack();
                int amt = stack.getAmount();
                Material mat = stack.getType();
                if (data.addBackpackItem(mat, amt)) {
                    holdMaterialForAction(bot, data, mat, 700L, now);
                    bot.swingMainHand();
                    nearest.remove();
                    data.recordAction("Подобрал " + amt + "x " + mat.name());
                    if (data.activeCivilTask != null && data.activeCivilTask.focusMaterial == mat) {
                        data.activeCivilTask.completedCount += amt;
                    }
                }
            }
        }

        private boolean isUsefulMaterial(NullBot data, Material mat) {
            if (mat == null || mat.isAir()) return false;
            return switch (data.getEffectiveProfession()) {
                case BUILDERS -> mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS || mat == Material.OAK_LOG || mat == Material.END_STONE;
                case RAIDERS -> mat == Material.TNT || mat == Material.FLINT_AND_STEEL || mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS || mat == Material.OAK_LOG;
                case GATHERERS -> mat == Material.RAW_IRON || mat == Material.IRON_INGOT || mat == Material.COAL || mat == Material.OAK_LOG
                        || mat == Material.OAK_PLANKS || mat == Material.BREAD || mat == Material.WHEAT_SEEDS || mat == Material.ROTTEN_FLESH
                        || mat == Material.BONE || mat == Material.COBBLESTONE;
                case FIGHTERS -> mat == Material.GOLDEN_APPLE || mat == Material.COBWEB || mat == Material.ENDER_PEARL
                        || mat == Material.EXPERIENCE_BOTTLE || mat == Material.END_STONE || mat == Material.ARROW || mat == Material.BOW;
            };
        }
    }

    // ==================== WORK WEB ====================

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
            if (totalWeight() <= 0) weights.put(Profession.GATHERERS, 1);
        }

        void saveWeightsToConfig(org.bukkit.configuration.file.FileConfiguration cfg) {
            cfg.set("work-web.professions.builders", weights.getOrDefault(Profession.BUILDERS, 2));
            cfg.set("work-web.professions.raiders", weights.getOrDefault(Profession.RAIDERS, 2));
            cfg.set("work-web.professions.gatherers", weights.getOrDefault(Profession.GATHERERS, 4));
            cfg.set("work-web.professions.fighters", weights.getOrDefault(Profession.FIGHTERS, 4));
        }

        private int totalWeight() {
            int sum = 0;
            for (int v : weights.values()) sum += Math.max(0, v);
            return sum;
        }

        Profession chooseProfession(int slotIndex) {
            int total = totalWeight();
            if (total <= 0) return Profession.GATHERERS;
            int pick = Math.floorMod(slotIndex, total);
            int acc = 0;
            for (Profession prof : Profession.values()) {
                acc += Math.max(0, weights.getOrDefault(prof, 0));
                if (pick < acc) return prof;
            }
            return Profession.GATHERERS;
        }

        void restoreAfterCombatIfNeeded(NullBot bot) {
            if (bot.temporaryProfession != null && bot.currentTargetId == null) {
                bot.temporaryProfession = null;
                bot.state = bot.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                bot.recordAction("Вернулся к профессии " + bot.primaryProfession.russianLabel);
            }
        }
    }

    // ==================== BUILDER AI ====================

    private final class BuilderAI {
        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_200L) return true;
            data.lastWorkStepMs = now;
            Material blockMat = pickBuilderMaterial(data);
            if (blockMat == null) {
                digitalCommunication.requestMissingResource(bot, data, Material.COBBLESTONE, 24, "нужны блоки для постройки", 3, now);
                return false;
            }
            Block front = bot.getLocation().clone().add(bot.getLocation().getDirection().setY(0).normalize().multiply(2.0)).getBlock();
            Block under = front.getRelative(0, -1, 0);
            if (under.isPassable() && !under.isLiquid() && data.removeItem(blockMat, 1)) {
                holdMaterialForAction(bot, data, blockMat, 850L, now);
                under.setType(blockMat, false);
                bot.swingMainHand();
                data.recordAction("Взял в руку и поставил блок " + blockMat.name());
                return true;
            }
            return false;
        }

        boolean stepBuild(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                releaseHeldActionItem(bot, data);
                sendLeaderFeed(data, "завершил строительство.", now);
                return false;
            }
            if (now - data.lastWorkStepMs < 900L) return true;
            data.lastWorkStepMs = now;

            Material blockMat = pickBuilderMaterial(data);
            if (blockMat == null) {
                if (!data.deniedMaterialsThisCycle.contains(Material.COBBLESTONE)) {
                    digitalCommunication.requestMissingResource(bot, data, Material.COBBLESTONE, 32, "нехватка блоков на стройке", 4, now);
                }
                return true;
            }

            if (task.plannedSpots.isEmpty()) {
                Location anchor = owner != null ? owner.getLocation() : bot.getLocation();
                Vector dir = anchor.getDirection().setY(0);
                if (dir.lengthSquared() < 0.01) dir = new Vector(0, 0, 1);
                dir.normalize();
                for (int i = 2; i <= 7; i++) {
                    Location spot = anchor.clone().add(dir.clone().multiply(i));
                    if (task.kind == CivilTaskKind.BUILD_SHELTER) {
                        task.plannedSpots.add(spot.clone().add(1, 0, 0));
                        task.plannedSpots.add(spot.clone().add(-1, 0, 0));
                        task.plannedSpots.add(spot.clone().add(0, 2, 0));
                    } else {
                        task.plannedSpots.add(spot.clone().add(0, -1, 0));
                    }
                }
            }

            if (task.cursorIndex >= task.plannedSpots.size()) {
                task.completedCount = task.targetAmount;
                return false;
            }

            Location targetLoc = task.plannedSpots.get(task.cursorIndex++);
            World world = bot.getWorld();
            if (targetLoc.getWorld() != null && targetLoc.getWorld().equals(world)) {
                if (bot.getLocation().distanceSquared(targetLoc) > 9.0) {
                    bot.setAI(true);
                    moveBotToward(bot, targetLoc, 0.30);
                    task.cursorIndex--;
                    return true;
                }
                Block block = world.getBlockAt(targetLoc);
                if (block.isPassable() && !block.isLiquid() && block.getType() != Material.BEDROCK && data.removeItem(blockMat, 1)) {
                    holdMaterialForAction(bot, data, blockMat, 850L, now);
                    block.setType(blockMat, false);
                    bot.swingMainHand();
                    task.completedCount++;
                    data.recordAction("Взял " + blockMat.name() + " и построил фрагмент (" + task.completedCount + "/" + task.targetAmount + ")");
                }
            }
            return true;
        }

        private Material pickBuilderMaterial(NullBot data) {
            if (data.getItemCount(Material.COBBLESTONE) > 0) return Material.COBBLESTONE;
            if (data.getItemCount(Material.OAK_PLANKS) > 0) return Material.OAK_PLANKS;
            if (data.getItemCount(Material.END_STONE) > 0) return Material.END_STONE;
            if (data.getItemCount(Material.OAK_LOG) > 0) return Material.OAK_LOG;
            return null;
        }
    }

    // ==================== RAIDER AI ====================

    private final class RaiderAI {
        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_600L) return true;
            data.lastWorkStepMs = now;
            Block candidate = findBreakableBlockNearby(bot, owner, 3);
            if (candidate != null && !isProtectedNearLeader(candidate.getLocation(), owner)) {
                Material brokenType = candidate.getType();
                holdBestToolForMaterial(bot, data, brokenType, 900L, now);
                bot.swingMainHand();
                candidate.breakNaturally(resolveBestToolForBlock(brokenType));
                data.addBackpackItem(brokenType, 1);
                data.recordAction("Взял инструмент и разобрал блок " + brokenType.name());
                return true;
            }
            return false;
        }

        boolean stepRaid(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                releaseHeldActionItem(bot, data);
                sendLeaderFeed(data, "рейдерская задача выполнена.", now);
                return false;
            }
            if (now - data.lastWorkStepMs < 1_000L) return true;
            data.lastWorkStepMs = now;

            Block targetBlock = findBreakableBlockNearby(bot, owner, 5);
            if (targetBlock == null) {
                Location anchor = owner != null ? owner.getLocation() : bot.getLocation();
                wanderNaturallyNearAnchor(bot, owner, data, now);
                if (bot.getLocation().distanceSquared(anchor) > 400.0) {
                    task.completedCount = task.targetAmount;
                }
                return true;
            }
            if (isProtectedNearLeader(targetBlock.getLocation(), owner)) return true;
            if (bot.getLocation().distanceSquared(targetBlock.getLocation()) > 16.0) {
                bot.setAI(true);
                moveBotToward(bot, targetBlock.getLocation(), 0.32);
                return true;
            }

            switch (task.kind) {
                case RAID_BURN -> {
                    if (!allowFireRaiding) {
                        sendLeaderFeed(data, "поджог отключён настройками сервера.", now);
                        task.completedCount = task.targetAmount;
                        return false;
                    }
                    Block above = targetBlock.getRelative(0, 1, 0);
                    if (above.isPassable() && data.getItemCount(Material.FLINT_AND_STEEL) > 0) {
                        holdMaterialForAction(bot, data, Material.FLINT_AND_STEEL, 900L, now);
                        above.setType(Material.FIRE);
                        bot.swingMainHand();
                        task.completedCount++;
                    }
                }
                case RAID_TNT -> {
                    if (!allowTntRaiding) {
                        sendLeaderFeed(data, "использование TNT отключено настройками сервера.", now);
                        task.completedCount = task.targetAmount;
                        return false;
                    }
                    if (data.removeItem(Material.TNT, 1)) {
                        holdMaterialForAction(bot, data, Material.TNT, 900L, now);
                        TNTPrimed primed = bot.getWorld().spawn(targetBlock.getLocation().add(0.5, 1.0, 0.5), TNTPrimed.class);
                        primed.setFuseTicks(60);
                        primed.setSource(bot);
                        bot.swingMainHand();
                        task.completedCount++;
                    } else {
                        digitalCommunication.requestMissingResource(bot, data, Material.TNT, 4, "нужен TNT для рейда", 4, now);
                    }
                }
                default -> {
                    Material brokenType = targetBlock.getType();
                    holdBestToolForMaterial(bot, data, brokenType, 900L, now);
                    targetBlock.breakNaturally(resolveBestToolForBlock(brokenType));
                    bot.swingMainHand();
                    if (task.kind == CivilTaskKind.RAID_LOOT) data.addBackpackItem(brokenType, 1);
                    task.completedCount++;
                }
            }
            return true;
        }

        private Block findBreakableBlockNearby(Zombie bot, Player owner, int radius) {
            World world = bot.getWorld();
            Location center = bot.getLocation();
            int bx = center.getBlockX(), by = center.getBlockY(), bz = center.getBlockZ();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -1; dy <= 2; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        Block b = world.getBlockAt(bx + dx, by + dy, bz + dz);
                        Material type = b.getType();
                        if (type == Material.AIR || type == Material.BEDROCK || type == Material.WATER || type == Material.LAVA) continue;
                        if (Tag.PLANKS.isTagged(type) || Tag.LOGS.isTagged(type) || type == Material.COBBLESTONE || type == Material.STONE) {
                            if (!isProtectedNearLeader(b.getLocation(), owner)) return b;
                        }
                    }
                }
            }
            return null;
        }

        private boolean isProtectedNearLeader(Location loc, Player owner) {
            if (owner == null || !owner.isOnline() || !owner.getWorld().equals(loc.getWorld())) return false;
            return owner.getLocation().distanceSquared(loc) <= (double) protectedRadiusFromLeader * protectedRadiusFromLeader;
        }
    }

    // ==================== GATHERER AI ====================

    private final class GathererAI {
        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_300L) return true;
            data.lastWorkStepMs = now;
            Material mat = pickGatherMaterial(data.primaryProfession);
            holdToolForGatherMaterial(bot, data, mat, 900L, now);
            bot.swingMainHand();
            data.addBackpackItem(mat, 2);
            data.recordAction("Взял инструмент и добыл 2x " + mat.name());
            return true;
        }

        boolean stepGather(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                if (!task.deliverToLeader) {
                    releaseHeldActionItem(bot, data);
                    sendLeaderFeed(data, "завершил добычу (" + DigitalEncoder.formatMaterialName(task.focusMaterial) + ").", now);
                    return false;
                }
                return true;
            }
            if (now - data.lastWorkStepMs < 1_000L) return true;
            data.lastWorkStepMs = now;

            if (task.kind == CivilTaskKind.GATHER_MOBS) {
                LivingEntity mob = findNearbyHostileMob(bot, 14.0);
                if (mob != null) {
                    data.currentTargetId = mob.getUniqueId();
                    data.state = BotBehaviorState.COMBAT;
                    bot.setAI(true);
                    fighterAI.stepCombat(bot, mob, data, now);
                    if (mob.isDead()) task.completedCount++;
                    return true;
                }
            }

            Material targetMat = task.focusMaterial != null ? task.focusMaterial : Material.COBBLESTONE;
            holdToolForGatherMaterial(bot, data, targetMat, 900L, now);
            bot.swingMainHand();
            int stepGain = Math.min(4, task.targetAmount - task.completedCount);
            data.addBackpackItem(targetMat, stepGain);
            task.completedCount += stepGain;
            data.recordAction("Взял инструмент и добыл " + stepGain + "x " + targetMat.name());
            return true;
        }

        private void holdToolForGatherMaterial(Zombie bot, NullBot data, Material mat, long durationMs, long now) {
            if (mat == Material.OAK_LOG || mat == Material.OAK_PLANKS) {
                ItemStack axe = (savedBotAxe != null && !savedBotAxe.getType().isAir())
                        ? savedBotAxe : new ItemStack(Material.IRON_AXE, 1);
                holdItemForAction(bot, data, axe, durationMs, now);
                return;
            }
            if (mat == Material.BONE || mat == Material.ROTTEN_FLESH) {
                ItemStack sword = (savedBotSword != null && !savedBotSword.getType().isAir())
                        ? savedBotSword : new ItemStack(Material.IRON_SWORD, 1);
                holdItemForAction(bot, data, sword, durationMs, now);
                return;
            }
            ItemStack pickaxe = (savedBotKirka != null && !savedBotKirka.getType().isAir())
                    ? savedBotKirka : new ItemStack(Material.IRON_PICKAXE, 1);
            holdItemForAction(bot, data, pickaxe, durationMs, now);
        }

        private Material pickGatherMaterial(Profession prof) {
            return switch (prof) {
                case BUILDERS -> Material.COBBLESTONE;
                case RAIDERS -> Material.OAK_LOG;
                case GATHERERS -> ThreadLocalRandom.current().nextBoolean() ? Material.RAW_IRON : Material.COAL;
                case FIGHTERS -> Material.BREAD;
            };
        }

        private LivingEntity findNearbyHostileMob(Zombie bot, double radius) {
            for (Entity entity : bot.getNearbyEntities(radius, radius, radius)) {
                if (entity instanceof LivingEntity living && !(entity instanceof Player)
                        && !activeBots.containsKey(entity.getUniqueId()) && living.isValid() && !living.isDead()) {
                    return living;
                }
            }
            return null;
        }
    }

    // ==================== FIGHTER AI ====================

    private final class FighterAI {
        LivingEntity findHostileTarget(Zombie bot, NullBot data) {
            double bestDistSq = AGGRO_RANGE_SQ;
            LivingEntity best = null;
            for (Entity entity : bot.getNearbyEntities(24.0, 12.0, 24.0)) {
                if (!(entity instanceof LivingEntity living)) continue;
                if (!canBotAttackEntity(living, data.ownerId)) continue;
                if (living instanceof Player p && isNullMember(p)) continue;
                if (!(living instanceof Player) && !(living instanceof Warden) && !hardcoreMode.isActive()) continue;
                double dSq = living.getLocation().distanceSquared(bot.getLocation());
                if (dSq < bestDistSq) {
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
                data.state = BotBehaviorState.COMBAT;
                bot.setAI(true);
                stepCombat(bot, hostile, data, now);
                return true;
            }
            return false;
        }

        void stepCombat(Zombie bot, LivingEntity target, NullBot data, long now) {
            nullBotBrain.combatDiscipline.stepDisciplinedCombat(bot, null, target, data, now);
        }
    }

    // ==================== HARDCORE MODE ====================

    private final class HardcoreMode {
        private boolean active = false;
        private long expiresAtMs = 0L;
        private UUID lastLeaderId = null;

        boolean isActive() { return active; }

        void activate(Player leaderPlayer, long now) {
            this.active = true;
            this.expiresAtMs = now + hardcoreDurationMs;
            this.lastLeaderId = leaderPlayer.getUniqueId();

            for (NullBot bot : activeBots.values()) {
                bot.stopGroupId = null;
                bot.freeMode = true;
                bot.diggingToBase = false;
                bot.retreatActive = false;
                if (bot.temporaryProfession == null) bot.temporaryProfession = bot.primaryProfession;
                bot.state = BotBehaviorState.COMBAT;
                bot.deniedMaterialsThisCycle.clear();
                bot.recordAction("Активирован HARDCORE MODE");
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) applyToBot(z, bot);
            }

            leaderPlayer.sendMessage(Component.text("[NULLFACTION] ", NamedTextColor.DARK_RED)
                    .append(Component.text("Активирован HARDCORE MODE! Все нулли перешли в агрессивный режим.", NamedTextColor.RED)));
        }

        void applyToBot(Zombie bot, NullBot data) {
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(hardcoreHealth);
                bot.setHealth(hardcoreHealth);
            }
            bot.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, hardcoreStrengthAmplifier, false, false, false));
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
            if (!data.hardcoreApplied && !data.freeMode && bot.hasPotionEffect(PotionEffectType.STRENGTH)) {
                bot.removePotionEffect(PotionEffectType.STRENGTH);
            }
            if (!data.hardcoreApplied) return;
            bot.removePotionEffect(PotionEffectType.STRENGTH);
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(BOT_NORMAL_HP);
                if (bot.getHealth() > BOT_NORMAL_HP) bot.setHealth(BOT_NORMAL_HP);
            }
            data.hardcoreApplied = false;
            data.temporaryProfession = null;
            data.currentTargetId = null;
            data.chargingBow = false;
            data.crowdVolleyActive = false;
            data.freeMode = freeModeDefault;
            data.state = data.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
            data.recordAction("Вышел из HARDCORE MODE");
        }

        void tick(long now) {
            if (active && now >= expiresAtMs) deactivate();
        }

        void deactivate() {
            this.active = false;
            this.expiresAtMs = 0L;
            for (NullBot bot : activeBots.values()) {
                bot.hardcoreApplied = false;
                bot.temporaryProfession = null;
                bot.currentTargetId = null;
                bot.chargingBow = false;
                bot.crowdVolleyActive = false;
                bot.freeMode = freeModeDefault;
                bot.state = bot.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) {
                    z.removePotionEffect(PotionEffectType.STRENGTH);
                    AttributeInstance maxHp = z.getAttribute(Attribute.MAX_HEALTH);
                    if (maxHp != null) {
                        maxHp.setBaseValue(BOT_NORMAL_HP);
                        if (z.getHealth() > BOT_NORMAL_HP) z.setHealth(BOT_NORMAL_HP);
                    }
                    releaseHeldActionItem(z, bot);
                }
            }
            if (lastLeaderId != null) {
                Player leader = Bukkit.getPlayer(lastLeaderId);
                if (leader != null && leader.isOnline()) {
                    leader.sendMessage(Component.text("[NULLFACTION] ", NamedTextColor.DARK_PURPLE)
                            .append(Component.text("HARDCORE MODE завершён. Нулли вернулись к обычным параметрам.", NamedTextColor.GRAY)));
                }
            }
        }

        void resetAll() {
            this.active = false;
            this.expiresAtMs = 0L;
            for (NullBot bot : activeBots.values()) bot.hardcoreApplied = false;
        }
    }

    // ==================== DIGITAL COMMUNICATION ====================

    private final class DigitalCommunication {
        void requestMissingResource(Zombie bot, NullBot requester, Material mat, int amount, String reason, int priority, long now) {
            if (now - requester.lastRequestMs < REQUEST_COOLDOWN_MS || requester.deniedMaterialsThisCycle.contains(mat)) return;
            requester.lastRequestMs = now;

            NullBot supplier = null;
            int bestAvailable = 0;
            for (NullBot candidate : activeBots.values()) {
                if (candidate.botId.equals(requester.botId)) continue;
                int avail = candidate.getAvailableToShare(mat);
                if (avail > bestAvailable) {
                    bestAvailable = avail;
                    supplier = candidate;
                }
            }
            if (supplier == null || bestAvailable <= 0) {
                requester.deniedMaterialsThisCycle.add(mat);
                return;
            }

            DigitalPacket reqPacket = digitalEncoder.encodeResourceRequest(requester, supplier, mat, amount, reason, priority);
            if (!digitalDecoder.isValidPacket(reqPacket)) return;

            int granted = Math.min(bestAvailable, Math.max(1, amount / 2));
            TradeProposal aidProposal = new TradeProposal(
                    requester.botId, supplier.botId, ExchangeKind.MUTUAL_AID,
                    Map.of(), Map.of(mat, granted), true, false
            );
            if (granted > 0 && nullBotBrain.resourceExchange.executeAtomicProposal(requester, supplier, aidProposal, now)) {
                holdMaterialForAction(bot, requester, mat, 900L, now);
                bot.swingMainHand();
            } else {
                requester.deniedMaterialsThisCycle.add(mat);
            }
        }

        void triggerAmbientCivilizationExchange(long now) {
            if (activeBots.isEmpty()) return;
            List<NullBot> pool = new ArrayList<>(activeBots.values());
            pool.sort(Comparator.comparing(b -> b.botId));

            NullBot speaker = null;
            for (NullBot candidate : pool) {
                if (!candidate.isStopped() && (candidate.freeMode || hardcoreMode.isActive())
                        && now - candidate.lastSocialChatMs >= socialBanterIntervalMs) {
                    speaker = candidate;
                    break;
                }
            }
            if (speaker == null) return;

            speaker.lastSocialChatMs = now;
            String wish = speaker.wishlist.isEmpty() ? "стрелы" : speaker.wishlist.get(ThreadLocalRandom.current().nextInt(speaker.wishlist.size()));
            String line = switch (ThreadLocalRandom.current().nextInt(4)) {
                case 0 -> "обсуждает с отрядом: " + speaker.lastBattleMemory + ".";
                case 1 -> "хочет обменять ресурс: " + wish + " для следующих задач.";
                case 2 -> "делится планом: держим позиции и бережём запасы фракции.";
                default -> "проверяет инвентарь (" + speaker.primaryProfession.russianLabel + ") и координирует действия рядом.";
            };
            DigitalPacket packet = digitalEncoder.encodeSocialBanter(speaker, line);
            if (digitalDecoder.isValidPacket(packet)) {
                sendLeaderFeed(speaker, "[" + packet.numericCipher() + "] " + line, now);
            }
        }
    }

    // ==================== LEADER COMMAND PROCESSOR ====================

    private final class LeaderCommandProcessor {
        void processLeaderChat(Player leader, String rawMessage) {
            String lower = rawMessage.trim().toLowerCase(Locale.ROOT);
            List<NullBot> ownedBots = getBotsByOwner(leader.getUniqueId());
            if (ownedBots.isEmpty()) return;

            if (nullBotBrain.retreatCommandProcessor.isExplicitRetreatOrder(rawMessage)) {
                nullBotBrain.retreatCommandProcessor.executeRetreatOrder(leader, ownedBots, rawMessage);
                return;
            }

            Integer rows = extractRequestedRows(lower);
            String digits = encodeLeaderWordsToDigits(rawMessage, rows);
            if (digits.isEmpty()) return;

            for (NullBot bot : ownedBots) {
                bot.lastLeaderDigits = digits;
            }
            long now = System.currentTimeMillis();

            if (isSecondTeamPhrase(lower)) {
                int targetRows = rows != null ? rows : 2;
                int count = 0;
                int idx = 0;
                for (NullBot bot : ownedBots) {
                    if (bot.isStopped()) continue;
                    if (idx % 2 == 1) {
                        bot.stopGroupId = null;
                        bot.currentTargetId = null;
                        bot.diggingToBase = false;
                        bot.retreatActive = false;
                        bot.freeMode = false;
                        bot.activeCivilTask = null;
                        bot.secondTeam = true;
                        bot.desiredFormationRows = targetRows;
                        bot.forcedFollowTickUntilMs = now + 10_000L;
                        bot.state = BotBehaviorState.FOLLOW;
                        count++;
                    }
                    idx++;
                }
                sendBotDirect(leader, "<light_purple>Вторая команда перестраивается в строй (" + targetRows + " ряд., ботов: " + count + ").");
                return;
            }

            if (containsAny(lower, "вы свободны", "свободны", "если что то не так", "если что-то не так", "вольный режим")) {
                setFreeMode(leader, true);
                return;
            }

            if (containsAny(lower, "собираемся снова в строй", "в строй", "строй", "собираемся")) {
                setFreeMode(leader, false);
                return;
            }

            if (lower.equals("сделай это") || lower.equals("сделайте это") || lower.equals("ну ты понял") || lower.equals("понял?")) {
                DigitalPacket clarify = digitalEncoder.encodeClarification("NULL_Squad", "уточните цель и действие (мост, укрытие, рейд, добыча)");
                sendBotDirect(leader, "<yellow>[" + clarify.numericCipher() + "] Уточните, пожалуйста, задачу и объект.");
                return;
            }

            if (containsAny(lower, "копайте", "копай", "копать") && !containsAny(lower, "рейдеры", "постройку", "дом")) {
                for (NullBot bot : ownedBots) {
                    bot.stopGroupId = null;
                    bot.currentTargetId = null;
                    bot.desiredFormationRows = null;
                    bot.activeCivilTask = null;
                    bot.retreatActive = false;
                    bot.diggingToBase = true;
                    bot.state = BotBehaviorState.DIGGING;
                }
                DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.BUILDERS, CivilTaskKind.RAID_DIG, Material.COBBLESTONE, 16, "Копаем вниз!");
                sendBotDirect(leader, "[" + pkt.numericCipher() + "] Копаем!");
                return;
            }

            if (containsAny(lower, "билдеры", "строители", "мост", "укрытие", "проход", "лестниц", "почини", "ремонт")) {
                CivilTaskKind kind = containsAny(lower, "укрытие", "дом", "стена") ? CivilTaskKind.BUILD_SHELTER
                        : containsAny(lower, "проход", "лестниц") ? CivilTaskKind.BUILD_PASSAGE
                        : containsAny(lower, "почини", "ремонт") ? CivilTaskKind.REPAIR_STRUCTURE
                        : CivilTaskKind.BUILD_BRIDGE;
                assignTaskToProfession(leader, ownedBots, Profession.BUILDERS, kind, Material.COBBLESTONE, 8, false, now,
                        "Билдеры начали задачу: " + kind.name());
                return;
            }

            if (containsAny(lower, "рейдеры", "загрифьте", "взорвите", "сломайте", "подожгите", "разберите постройку")) {
                CivilTaskKind kind = containsAny(lower, "взорвите", "tnt", "тнт") ? CivilTaskKind.RAID_TNT
                        : containsAny(lower, "подожгите", "огонь", "подожги") ? CivilTaskKind.RAID_BURN
                        : containsAny(lower, "сломайте", "сломай", "разбери") ? CivilTaskKind.RAID_BREAK
                        : containsAny(lower, "собирайте блоки", "лут", "заберите блоки") ? CivilTaskKind.RAID_LOOT
                        : CivilTaskKind.RAID_GRIEF;
                Material mat = kind == CivilTaskKind.RAID_TNT ? Material.TNT
                        : kind == CivilTaskKind.RAID_BURN ? Material.FLINT_AND_STEEL : Material.COBBLESTONE;
                assignTaskToProfession(leader, ownedBots, Profession.RAIDERS, kind, mat, 6, false, now,
                        "Рейдеры выдвинулись на задачу: " + kind.name());
                return;
            }

            if (containsAny(lower, "добыватели", "добудьте", "добывайте", "собирайте", "убейте зомби", "поохотьтесь")) {
                boolean bringToLeader = containsAny(lower, "и принесите мне", "принесите мне", "принеси мне");
                CivilTaskKind kind;
                Material mat;
                if (containsAny(lower, "желез", "заліз")) { kind = CivilTaskKind.GATHER_IRON; mat = Material.RAW_IRON; }
                else if (containsAny(lower, "дерев", "бревн", "доск")) { kind = CivilTaskKind.GATHER_WOOD; mat = Material.OAK_LOG; }
                else if (containsAny(lower, "угол", "вугіл")) { kind = CivilTaskKind.GATHER_COAL; mat = Material.COAL; }
                else if (containsAny(lower, "ед", "хлеб", "хліб")) { kind = CivilTaskKind.GATHER_FOOD; mat = Material.BREAD; }
                else if (containsAny(lower, "растен", "семен", "пшениц")) { kind = CivilTaskKind.GATHER_CROPS; mat = Material.WHEAT_SEEDS; }
                else if (containsAny(lower, "зомби", "моб")) { kind = CivilTaskKind.GATHER_MOBS; mat = Material.BONE; }
                else { kind = CivilTaskKind.GATHER_IRON; mat = Material.RAW_IRON; }
                assignTaskToProfession(leader, ownedBots, Profession.GATHERERS, kind, mat, 16, bringToLeader, now,
                        "Добыватели начали работу (" + DigitalEncoder.formatMaterialName(mat) + (bringToLeader ? ", принесут лидеру" : "") + ")");
                return;
            }

            if (rows != null || containsAny(lower, "стройте", "строй", "стройтесь", "постройтесь", "ряд", "ряды", "ряди")) {
                for (NullBot bot : ownedBots) {
                    bot.stopGroupId = null;
                    bot.currentTargetId = null;
                    bot.diggingToBase = false;
                    bot.retreatActive = false;
                    bot.freeMode = false;
                    bot.secondTeam = false;
                    bot.activeCivilTask = null;
                    bot.desiredFormationRows = rows != null ? rows : 2;
                    bot.forcedFollowTickUntilMs = now + 10_000L;
                    bot.state = BotBehaviorState.FOLLOW;
                }
                DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.FIGHTERS, CivilTaskKind.GUARD_LEADER, null, rows != null ? rows : 2, "Строимся!");
                sendBotDirect(leader, "[" + pkt.numericCipher() + "] Строимся!");
                return;
            }

            if (containsAny(lower, "следуйте", "следуй", "идите", "иди", "за мной", "за мною")) {
                for (NullBot bot : ownedBots) {
                    bot.stopGroupId = null;
                    bot.currentTargetId = null;
                    bot.diggingToBase = false;
                    bot.retreatActive = false;
                    bot.freeMode = false;
                    bot.secondTeam = false;
                    bot.activeCivilTask = null;
                    bot.desiredFormationRows = null;
                    bot.forcedFollowTickUntilMs = now + 10_000L;
                    bot.state = BotBehaviorState.FOLLOW;
                }
                DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.FIGHTERS, CivilTaskKind.GUARD_LEADER, null, 1, "Следуем!");
                sendBotDirect(leader, "[" + pkt.numericCipher() + "] Следуем!");
            }
        }

        private void assignTaskToProfession(Player leader, List<NullBot> ownedBots, Profession targetProf,
                                            CivilTaskKind kind, Material mat, int amount, boolean deliverToLeader,
                                            long now, String summary) {
            int assigned = 0;
            for (NullBot bot : ownedBots) {
                if (bot.isStopped()) continue;
                if (bot.primaryProfession == targetProf || assigned == 0) {
                    bot.stopGroupId = null;
                    bot.diggingToBase = false;
                    bot.retreatActive = false;
                    bot.deniedMaterialsThisCycle.clear();
                    bot.activeCivilTask = new CivilTask(kind, true, deliverToLeader, mat, amount, new ArrayList<>());
                    bot.recordAction("Получил приказ лидера: " + kind.name());
                    assigned++;
                }
            }
            if (assigned == 0) {
                for (NullBot bot : ownedBots) {
                    if (bot.isStopped()) continue;
                    bot.diggingToBase = false;
                    bot.retreatActive = false;
                    bot.deniedMaterialsThisCycle.clear();
                    bot.activeCivilTask = new CivilTask(kind, true, deliverToLeader, mat, amount, new ArrayList<>());
                    bot.recordAction("Временно принял приказ: " + kind.name());
                    assigned++;
                    break;
                }
            }
            DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), targetProf, kind, mat, amount, summary);
            sendBotDirect(leader, "<green>[" + pkt.numericCipher() + "] " + summary + " (" + assigned + " ботов)");
        }

        void setFreeMode(Player leader, boolean enabled) {
            freeModeDefault = enabled;
            List<NullBot> owned = getBotsByOwner(leader.getUniqueId());
            int count = 0;
            for (NullBot bot : owned) {
                bot.stopGroupId = null;
                bot.freeMode = enabled;
                bot.diggingToBase = false;
                bot.retreatActive = false;
                if (enabled) {
                    bot.state = BotBehaviorState.FREE;
                    bot.recordAction("Перешёл в свободный режим по приказу лидера");
                } else {
                    bot.activeCivilTask = null;
                    bot.secondTeam = false;
                    bot.state = BotBehaviorState.FOLLOW;
                    bot.forcedFollowTickUntilMs = System.currentTimeMillis() + 10_000L;
                    bot.recordAction("Вернулся в строй по приказу лидера");
                }
                count++;
            }
            if (enabled) {
                DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.GATHERERS, CivilTaskKind.GUARD_LEADER, null, count, "Свободный режим включён");
                sendBotDirect(leader, "<green>[" + pkt.numericCipher() + "] Нулли свободны (" + count + "). Позову, если что-то пойдёт не так.");
            } else {
                DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), Profession.FIGHTERS, CivilTaskKind.GUARD_LEADER, null, count, "Возврат в строй");
                sendBotDirect(leader, "<green>[" + pkt.numericCipher() + "] Собираемся снова в строй (" + count + " ботов)!");
            }
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!canUseGeneralCommands(sender)) return Collections.emptyList();

        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> subs = new ArrayList<>(List.of("add", "off", "tp", "totem", "list", "creategroup", "deletegroup", "group"));
            if (canManageLeader(sender)) subs.add("leader");
            if (isStrictLeaderPlayer(sender)) {
                subs.add("shulker");
                subs.add("bot");
            }
            return subs.stream().filter(s -> s.startsWith(prefix)).toList();
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);
            if (sub.equals("bot") && isStrictLeaderPlayer(sender)) {
                return List.of("add", "armor", "sword", "axe", "kirka", "shield", "clear", "stops", "starts", "free", "hardcore")
                        .stream().filter(s -> s.startsWith(prefix)).toList();
            }
            if (sub.equals("shulker") && isStrictLeaderPlayer(sender)) {
                return List.of("add", "safe", "clear").stream().filter(s -> s.startsWith(prefix)).toList();
            }
            if (sub.equals("group")) {
                return List.of("user").stream().filter(s -> s.startsWith(prefix)).toList();
            }
            if (sub.equals("deletegroup")) {
                return definedGroups.stream().filter(g -> g.startsWith(prefix)).sorted().toList();
            }
            if (sub.equals("add") || sub.equals("tp") || (sub.equals("leader") && canManageLeader(sender))) {
                return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
            if (sub.equals("off")) {
                return nullMembers.stream().filter(name -> name.startsWith(prefix)).sorted().toList();
            }
        }

        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String second = args[1].toLowerCase(Locale.ROOT);
            String prefix = args[2].toLowerCase(Locale.ROOT);
            if (sub.equals("bot") && isStrictLeaderPlayer(sender)) {
                if (second.equals("free") || second.equals("hardcore")) {
                    return List.of("on", "off").stream().filter(s -> s.startsWith(prefix)).toList();
                }
                if (second.equals("starts") && sender instanceof Player p) {
                    List<String> options = new ArrayList<>();
                    options.add("all");
                    for (Integer gid : getStoppedGroupNumbers(p.getUniqueId())) options.add(String.valueOf(gid));
                    return options.stream().filter(s -> s.startsWith(prefix)).toList();
                }
                if (second.equals("armor") || second.equals("sword") || second.equals("axe")
                        || second.equals("kirka") || second.equals("shield")) {
                    return List.of("add", "clear", "safe").stream().filter(s -> s.startsWith(prefix)).toList();
                }
                if (second.equals("clear")) return List.of("all", "0", "1", "5", "10", "100").stream().filter(s -> s.startsWith(prefix)).toList();
                if (second.equals("add")) return List.of("0", "1", "4", "8", "12", "100", "500", "1000").stream().filter(s -> s.startsWith(prefix)).toList();
            }
            if (sub.equals("shulker") && isStrictLeaderPlayer(sender)
                    && (second.equals("add") || second.equals("safe") || second.equals("save") || second.equals("clear"))) {
                return definedGroups.stream().filter(g -> g.startsWith(prefix)).sorted().toList();
            }
            if (sub.equals("group") && second.equals("user")) {
                Set<String> candidates = new LinkedHashSet<>(nullMembers);
                Bukkit.getOnlinePlayers().forEach(p -> candidates.add(p.getName()));
                return candidates.stream().filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
        }

        if (args.length == 4) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String second = args[1].toLowerCase(Locale.ROOT);
            String prefix = args[3].toLowerCase(Locale.ROOT);
            if (sub.equals("group") && second.equals("user")) {
                return definedGroups.stream().filter(g -> g.startsWith(prefix)).sorted().toList();
            }
        }

        return Collections.emptyList();
    }
}
```[cite: 2, 3]

---

### 2. Що варто перевірити у `config.yml`

У твоєму поточному `config.yml` значення `arrows-per-bot` вже задано (`64`), а `hardcore-mode.duration-ms` стоїть `180000` (3 хвилини)[cite: 2]. Якщо хочеш, щоб боти частіше мали стріли для лука, переконайся, що в `bot-config.arrows-per-bot` вказано достатню кількість стріл при спавні[cite: 2].

*Перевірка після оновлення плагіна:*
1. Зайди за лідера (`Infernus`) — ефект невидимості має знятися/не видаватися[cite: 2, 3].
2. Увімкни хардкор (`/chaosnull bot hardcore on`), а потім вимкни (`/chaosnull bot hardcore off`) — боти мають скинути баф сили, відновити нормальне здоров'я та вийти з агресивного хардкор-режиму[cite: 3].
3. У простому режимі боти зі стрілами в запасі тепер періодично заряджають лук і стріляють по ворогах, але значно рідше, ніж у хардкорі[cite: 3].
