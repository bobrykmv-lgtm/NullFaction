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
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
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
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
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
    private static final int MIN_BOTS = 0;
    private static final int ABSOLUTE_MAX_BOTS = 10000;
    private static final double BOT_NORMAL_HP = 7.0;
    private static final double BOT_MAX_HP = 20.0;
    private static final long HARDCORE_DURATION_MS = 180_000L;
    private static final long CHAT_THROTTLE_MS = 4_500L;
    private static final long SOCIAL_BANTER_INTERVAL_MS = 22_000L;

    private static final Pattern ROWS_PATTERN = Pattern.compile(
            "(?:в|на|у)?\\s*(\\d+|один|одна|два|две|три|четыре|пять|один|одна|два|дві|три|чотири|п'ять|пять)\\s*(?:ряд|ряда|рядов|рядів)"
    );

    private static final Pattern SECOND_TEAM_PATTERN = Pattern.compile(
            "(?:вторая|2-?я|двух|два|второй|вторую|друга|другу|2-?а|2)\\s*(?:команда|команду|команди|группа|группу|група|групу)"
    );

    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<String> nullMembers = new HashSet<>();
    private final Set<String> definedGroups = new LinkedHashSet<>();
    private final Map<String, ItemStack> groupShulkers = new LinkedHashMap<>();
    private final Map<String, String> userGroups = new HashMap<>();
    private final NamespacedKey nullTotemKey = new NamespacedKey(this, "totem_of_null");
    private final NamespacedKey botOwnerKey = new NamespacedKey(this, "null_bot_owner");
    private final Map<UUID, Map<String, ItemStack>> stagedShulkers = new HashMap<>();

    private final Map<UUID, Integer> nextStopGroupNumber = new HashMap<>();
    private final Map<UUID, ItemStack[]> stagedBotArmor = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotSword = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotAxe = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotKirka = new HashMap<>();
    private final Map<UUID, ItemStack> stagedBotShield = new HashMap<>();

    private final LeaderCommandProcessor leaderCommandProcessor = new LeaderCommandProcessor();
    private NullBotBrain botBrain;

    private ItemStack[] savedBotArmor = new ItemStack[4];
    private ItemStack savedBotSword = null;
    private ItemStack savedBotAxe = null;
    private ItemStack savedBotKirka = null;
    private ItemStack savedBotShield = null;

    private int maxBotsPerSpawn = ABSOLUTE_MAX_BOTS;
    private int goldenApplesPerBot = 384;
    private int cobwebsPerBot = 16;
    private int xpBottlesPerBot = 64;
    private int endStonesPerBot = 64;
    private int enderPearlsPerBot = 16;
    private double botHealThresholdHp = 16.0;
    private double formationBackDistance = 2.0;
    private double formationRowSpacing = 1.0;
    private double formationColSpacing = 1.0;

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

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ensureDefaultConfigKeys();
        loadData();

        this.botBrain = new NullBotBrain(this);
        this.botBrain.loadConfigValues(getConfig());

        var cmd = getCommand("chaosnull");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }

        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (isNullMember(online)) {
                ensureInfiniteInvisibility(online);
            }
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (isNullMember(online)) {
                    ensureInfiniteInvisibility(online);
                }
            }
        }, FIVE_MINUTES_TICKS, FIVE_MINUTES_TICKS);

        this.botAiTask = Bukkit.getScheduler().runTaskTimer(this, () -> botBrain.tickAllBots(System.currentTimeMillis()), 4L, 4L);

        getLogger().info("NullFaction включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size() + ", max-bots: " + maxBotsPerSpawn);
    }

    @Override
    public void onDisable() {
        if (botAiTask != null) {
            botAiTask.cancel();
            botAiTask = null;
        }
        if (botBrain != null) {
            botBrain.resetHardcoreAll();
            removeBots(botBrain.getAllBotsSnapshot());
        }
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
        if (!getConfig().isSet("ai-civilization.free-mode-default")) {
            getConfig().set("ai-civilization.free-mode-default", false);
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
        goldenApplesPerBot = Math.max(0, getConfig().getInt("bot-config.golden-apples-per-bot", 384));
        cobwebsPerBot = Math.max(0, getConfig().getInt("bot-config.cobwebs-per-bot", 16));
        xpBottlesPerBot = Math.max(0, getConfig().getInt("bot-config.xp-bottles-per-bot", 64));
        endStonesPerBot = Math.max(0, getConfig().getInt("bot-config.end-stones-per-bot", 64));
        enderPearlsPerBot = Math.max(0, getConfig().getInt("bot-config.ender-pearls-per-bot", 16));
        botHealThresholdHp = Math.max(1.0, Math.min(BOT_MAX_HP, getConfig().getDouble("bot-config.heal-threshold-hp", 16.0)));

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

        if (botBrain != null) {
            botBrain.loadConfigValues(getConfig());
        }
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
        if (botBrain != null) {
            botBrain.saveConfigValues(getConfig());
        }

        saveConfig();
    }

    private void ensureInfiniteInvisibility(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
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

    boolean isNullMember(Player player) {
        return player != null && nullMembers.contains(player.getName().toLowerCase(Locale.ROOT));
    }

    boolean isPartOfNullSide(LivingEntity entity, UUID botOwnerId) {
        if (entity.getUniqueId().equals(botOwnerId)) {
            return true;
        }
        if (botBrain != null && botBrain.isBotEntity(entity.getUniqueId())) {
            return true;
        }
        if (entity instanceof Player player) {
            return isNullMember(player) || isLeader(player);
        }
        return false;
    }

    boolean canBotAttackEntity(LivingEntity entity, UUID botOwnerId) {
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
        if (!(sender instanceof Player player)) {
            return true;
        }
        return hasLeader() && player.getName().equalsIgnoreCase(leaderName);
    }

    private boolean isStrictLeaderPlayer(CommandSender sender) {
        return sender instanceof Player player
                && hasLeader()
                && player.getName().equalsIgnoreCase(leaderName);
    }

    private boolean canUseGeneralCommands(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        return player.isOp() || isLeader(player);
    }

    private boolean canManageLeader(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        if (!hasLeader()) {
            return player.isOp();
        }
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
            if (item != null && item.getType() != Material.AIR && item.getAmount() > 0) {
                return false;
            }
        }
        for (ItemStack armor : inv.getArmorContents()) {
            if (armor != null && armor.getType() != Material.AIR && armor.getAmount() > 0) {
                return false;
            }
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

    void sendBotDirect(CommandSender sender, String text) {
        sender.sendMessage(mm.deserialize("<dark_purple>[NULL] <gray>" + text));
    }

    void sendLeaderFeed(UUID ownerId, String personaName, String text, long now) {
        if (!leaderChatFeedEnabled || botBrain == null) {
            return;
        }
        if (!botBrain.canSendLeaderFeed(ownerId, personaName, now, chatThrottleMs)) {
            return;
        }
        Player leader = Bukkit.getPlayer(ownerId);
        if (leader == null || !leader.isOnline()) {
            return;
        }
        leader.sendMessage(Component.text("[NULLFACTION] ", NamedTextColor.DARK_GRAY)
                .append(Component.text(personaName + " ", NamedTextColor.YELLOW))
                .append(Component.text(text, NamedTextColor.GRAY)));
    }

    String getBotNick(Zombie bot) {
        String nick = bot.customName() != null
                ? PlainTextComponentSerializer.plainText().serialize(bot.customName())
                : "NULL_Bot";
        return nick.isBlank() ? "NULL_Bot" : nick;
    }

    void broadcastBotJoined(Zombie bot) {
        String nick = getBotNick(bot);
        Bukkit.broadcast(Component.text(nick + " зашёл в игру", NamedTextColor.YELLOW));
    }

    void broadcastBotDiedAndLeft(Zombie bot) {
        String nick = getBotNick(bot);
        Bukkit.broadcast(Component.text(nick + " умер", NamedTextColor.YELLOW));
        Bukkit.broadcast(Component.text(nick + " вышел из игры", NamedTextColor.YELLOW));
    }

    void dropBotCombatLoot(Zombie bot, NullBotBrain.NullBot data) {
        Location loc = bot.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        EntityEquipment eq = bot.getEquipment();
        if (eq != null) {
            ItemStack[] pieces = new ItemStack[]{
                    eq.getHelmet(),
                    eq.getChestplate(),
                    eq.getLeggings(),
                    eq.getBoots()
            };
            for (ItemStack piece : pieces) {
                if (piece != null && !piece.getType().isAir()) {
                    world.dropItemNaturally(loc, piece.clone());
                }
            }

            ItemStack handItem = eq.getItemInMainHand();
            if (handItem != null && !handItem.getType().isAir()
                    && handItem.getType() != Material.GOLDEN_APPLE
                    && handItem.getType() != Material.EXPERIENCE_BOTTLE
                    && handItem.getType() != Material.END_STONE
                    && handItem.getType() != Material.ENDER_PEARL) {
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

        if (savedBotAxe != null && !savedBotAxe.getType().isAir()) {
            world.dropItemNaturally(loc, savedBotAxe.clone());
        }
        if (savedBotKirka != null && !savedBotKirka.getType().isAir()) {
            world.dropItemNaturally(loc, savedBotKirka.clone());
        }

        if (data != null) {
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

    void clearBotEquipmentSilently(Zombie bot) {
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
                    Component.text("Символ связи фракции NULL", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Если собьют — все в списке NULL умрут", NamedTextColor.RED)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
            meta.getPersistentDataContainer().set(nullTotemKey, PersistentDataType.BYTE, (byte) 1);
            totem.setItemMeta(meta);
        }
        return totem;
    }

    private boolean isNullTotem(ItemStack item) {
        if (item == null || item.getType() != Material.TOTEM_OF_UNDYING) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(nullTotemKey, PersistentDataType.BYTE);
    }

    private LivingEntity extractAttackerLiving(Entity rawDamager) {
        Entity damager = rawDamager;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof LivingEntity shooter) {
            damager = shooter;
        }
        if (damager instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerListPing(ServerListPingEvent event) {
        int botCount = botBrain != null ? botBrain.getActiveBotCount() : 0;
        if (botCount <= 0) {
            return;
        }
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
        if (!nullMembers.contains(lower)) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!player.isOnline() || !isNullMember(player)) {
                return;
            }

            ensureInfiniteInvisibility(player);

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
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (!hasLeader() || !player.getName().equalsIgnoreCase(leaderName)) {
            return;
        }

        EquipmentSlot hand = event.getHand();
        ItemStack usedItem = null;
        if (hand == EquipmentSlot.HAND) {
            usedItem = player.getInventory().getItemInMainHand();
        } else if (hand == EquipmentSlot.OFF_HAND) {
            usedItem = player.getInventory().getItemInOffHand();
        }

        if (!isNullTotem(usedItem)) {
            return;
        }

        int killedCount = 0;
        for (String memberLower : nullMembers) {
            Player member = Bukkit.getPlayerExact(memberLower);
            if (member != null && member.isOnline() && !member.isDead()
                    && !member.getUniqueId().equals(player.getUniqueId())) {
                sendMsg(member, "totem-triggered-victim", "{leader}", player.getName());
                member.setHealth(0.0);
                killedCount++;
            }
        }

        if (botBrain != null) {
            List<NullBotBrain.NullBot> leaderBots = botBrain.getBotsByOwner(player.getUniqueId());
            int killedBots = killBots(leaderBots);
            if (killedBots > 0) {
                sendMsg(player, "bot-totem-killed", "{count}", String.valueOf(killedBots));
            }
        }

        sendMsg(player, "totem-triggered-leader", "{count}", String.valueOf(killedCount));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player deadPlayer = event.getPlayer();
        if (isStrictLeaderPlayer(deadPlayer) && botBrain != null) {
            botBrain.activateHardcoreMode(deadPlayer, System.currentTimeMillis());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatTriggers(EntityDamageByEntityEvent event) {
        if (botBrain == null) {
            return;
        }
        LivingEntity attacker = extractAttackerLiving(event.getDamager());
        if (!(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        long now = System.currentTimeMillis();

        if (attacker instanceof Player pAttacker && isStrictLeaderPlayer(pAttacker)) {
            UUID leaderId = pAttacker.getUniqueId();
            if (canBotAttackEntity(victim, leaderId)) {
                botBrain.onLeaderAttackedTarget(leaderId, victim, now);
            }
            return;
        }

        if (attacker instanceof Player pAttacker && isNullMember(pAttacker)) {
            return;
        }

        if (victim instanceof Player pVictim && isStrictLeaderPlayer(pVictim)) {
            UUID ownerId = pVictim.getUniqueId();
            if (attacker != null && canBotAttackEntity(attacker, ownerId)) {
                botBrain.assignCombatTargetToSquad(ownerId, attacker, "Защита лидера от " + attacker.getName(), now);
            }
            return;
        }

        if (victim instanceof Player allyPlayer && isNullMember(allyPlayer)) {
            UUID ownerId = resolveOwnerForAlly();
            if (ownerId != null && attacker != null && canBotAttackEntity(attacker, ownerId)) {
                botBrain.assignCombatTargetToSquad(ownerId, attacker, "Помощь союзнику " + allyPlayer.getName(), now);
            }
            return;
        }

        if (attacker != null) {
            botBrain.onBotDamagedByEntity(victim.getUniqueId(), attacker, now);
        }
    }

    private UUID resolveOwnerForAlly() {
        if (hasLeader()) {
            Player leader = Bukkit.getPlayerExact(leaderName);
            if (leader != null) {
                return leader.getUniqueId();
            }
        }
        return botBrain != null ? botBrain.findAnyOwnerId() : null;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotTarget(EntityTargetEvent event) {
        if (botBrain != null && botBrain.isBotEntity(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
            event.setTarget(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotFriendlyFire(EntityDamageByEntityEvent event) {
        if (botBrain == null) return;
        UUID damagerOwner = botBrain.getBotOwnerId(event.getDamager().getUniqueId());
        if (damagerOwner != null && event.getEntity() instanceof LivingEntity victim) {
            if (isPartOfNullSide(victim, damagerOwner)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onBotDeath(EntityDeathEvent event) {
        if (botBrain == null) return;
        NullBotBrain.NullBot data = botBrain.removeBotMind(event.getEntity().getUniqueId());
        if (data != null) {
            botBrain.cleanupExpiredCobweb(data, Long.MAX_VALUE);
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
        if (botBrain == null) return;
        UUID botId = event.getEntity().getUniqueId();
        if (botBrain.isBotEntity(botId) && event.getEntity() instanceof Zombie botLiving) {
            botBrain.recordBotDamage(botId, botLiving, event.getFinalDamage());
            botLiving.getWorld().spawnParticle(
                    Particle.DAMAGE_INDICATOR,
                    botLiving.getLocation().add(0, 1.0, 0),
                    5,
                    0.2,
                    0.25,
                    0.2,
                    0.05
            );
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        if (botBrain == null || botBrain.getActiveBotCount() == 0) {
            return;
        }
        Player speaker = event.getPlayer();
        if (!isStrictLeaderPlayer(speaker)) {
            return;
        }
        String message = event.getMessage();
        if (message == null || message.isBlank()) {
            return;
        }

        Bukkit.getScheduler().runTask(this, () -> leaderCommandProcessor.processLeaderChat(speaker, message));
    }

    private Integer extractRequestedRows(String clause) {
        Matcher matcher = ROWS_PATTERN.matcher(clause);
        if (!matcher.find()) {
            return null;
        }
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

    private boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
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
                    stagedShulkers
                            .computeIfAbsent(leaderPlayer.getUniqueId(), k -> new HashMap<>())
                            .put(bufferKey, copy);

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
                    if (playerBuffer != null) {
                        playerBuffer.remove(bufferKey);
                    }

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

            String newLeader = args[1].trim();
            if (newLeader.equalsIgnoreCase("clear") || newLeader.equalsIgnoreCase("none")) {
                leaderName = "";
                saveData();
                sendMsg(sender, "leader-cleared");
                return true;
            }

            leaderName = newLeader;
            saveData();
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
                    String currentGroup = userGroups.getOrDefault(targetLower, "не назначена");
                    sendMsg(sender, "group-user-info",
                            "{player}", targetName,
                            "{group}", currentGroup);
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
                if (onlineTarget != null) {
                    ensureInfiniteInvisibility(onlineTarget);
                }

                sendMsg(sender, "group-user-set",
                        "{player}", targetName,
                        "{group}", groupName);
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
                if (onlineTarget != null) {
                    ensureInfiniteInvisibility(onlineTarget);
                }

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
                if (onlineTarget != null) {
                    clearInvisibility(onlineTarget);
                }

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

                sendMsg(sender, "tp-success",
                        "{target}", anchor.getName(),
                        "{count}", String.valueOf(count));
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
                            if (p != null && p.isOnline()) {
                                return "<green>" + p.getName() + groupTag + "<white>";
                            }
                            return "<gray>" + name + groupTag + "<white>";
                        })
                        .collect(Collectors.joining(", "));
                sendMsg(sender, "list-header",
                        "{count}", String.valueOf(nullMembers.size()),
                        "{members}", joined);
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
            case "free" -> {
                if (args.length < 3) {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot free <on|off>");
                    return true;
                }
                String modeArg = args[2].toLowerCase(Locale.ROOT);
                if (modeArg.equals("on") || modeArg.equals("true") || modeArg.equals("1")) {
                    leaderCommandProcessor.setFreeMode(leader, true);
                } else if (modeArg.equals("off") || modeArg.equals("false") || modeArg.equals("0")) {
                    leaderCommandProcessor.setFreeMode(leader, false);
                } else {
                    sendBotDirect(leader, "Использование: <white>/chaosnull bot free <on|off>");
                }
            }

            case "stops" -> {
                List<NullBotBrain.NullBot> activeUnstopped = botBrain.getActiveUnstoppedBotsByOwner(uuid);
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
                for (NullBotBrain.NullBot botData : activeUnstopped) {
                    botBrain.putBotOnManualStop(botData, groupId, leader);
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
                    int resumed = botBrain.resumeStoppedGroup(uuid, null);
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

                int resumed = botBrain.resumeStoppedGroup(uuid, targetGroupId);
                if (resumed == 0) {
                    sendBotDirect(leader, "<red>Группа <white>#" + targetGroupId + " <red>не найдена. Доступные группы: <white>" + availableGroups);
                } else {
                    sendBotDirect(leader, "<green>Группа <light_purple>#" + targetGroupId + " <green>(<white>" + resumed + " ботов<green>) снова в строю!");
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
                    List<NullBotBrain.NullBot> owned = botBrain.getBotsByOwner(uuid);
                    int removed = removeBots(owned);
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
                String armorSub = args[2].toLowerCase(Locale.ROOT);
                switch (armorSub) {
                    case "add" -> {
                        PlayerInventory inv = leader.getInventory();
                        ItemStack[] worn = new ItemStack[]{
                                cloneOrNull(inv.getHelmet()),
                                cloneOrNull(inv.getChestplate()),
                                cloneOrNull(inv.getLeggings()),
                                cloneOrNull(inv.getBoots())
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
                        if (staged != null) {
                            savedBotArmor = copyArmorArray(staged);
                        }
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
                String swordSub = args[2].toLowerCase(Locale.ROOT);
                switch (swordSub) {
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
                        if (staged != null) {
                            savedBotSword = staged.clone();
                        }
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
                String axeSub = args[2].toLowerCase(Locale.ROOT);
                switch (axeSub) {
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
                        if (staged != null) {
                            savedBotAxe = staged.clone();
                        }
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
                String kirkaSub = args[2].toLowerCase(Locale.ROOT);
                switch (kirkaSub) {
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
                        if (staged != null) {
                            savedBotKirka = staged.clone();
                        }
                        saveData();
                        sendBotDirect(leader, "<green>Кирка ботов NULL сохранена в конфиг!");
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
                String shieldSub = args[2].toLowerCase(Locale.ROOT);
                switch (shieldSub) {
                    case "add" -> {
                        ItemStack mainHand = leader.getInventory().getItemInMainHand();
                        ItemStack offHand = leader.getInventory().getItemInOffHand();
                        ItemStack shieldItem = null;
                        if (mainHand.getType() == Material.SHIELD) {
                            shieldItem = mainHand;
                        } else if (offHand.getType() == Material.SHIELD) {
                            shieldItem = offHand;
                        }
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
                        if (staged != null) {
                            savedBotShield = staged.clone();
                        }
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
                List<NullBotBrain.NullBot> owned = botBrain.getBotsByOwner(uuid);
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
                if (botBrain.getBotsByOwner(uuid).isEmpty()) {
                    nextStopGroupNumber.remove(uuid);
                }
                sendMsg(leader, "bot-cleared", "{count}", String.valueOf(removed));
            }

            default -> sendMsg(leader, "bot-usage");
        }
        return true;
    }

    private int allocateNextStopGroupNumber(UUID ownerId) {
        Set<Integer> used = getStoppedGroupNumbers(ownerId);
        int candidate = 1;
        while (used.contains(candidate)) {
            candidate++;
        }
        nextStopGroupNumber.put(ownerId, candidate + 1);
        return candidate;
    }

    private Set<Integer> getStoppedGroupNumbers(UUID ownerId) {
        Set<Integer> groups = new TreeSet<>();
        if (botBrain == null) return groups;
        for (NullBotBrain.NullBot b : botBrain.getBotsByOwner(ownerId)) {
            if (b.stopGroupId != null) {
                groups.add(b.stopGroupId);
            }
        }
        return groups;
    }

    private int spawnBotsAllAtOnce(Player leader, int count) {
        Location center = leader.getLocation();
        World world = center.getWorld();
        if (world == null || botBrain == null) return 0;

        int existingCount = botBrain.getActiveUnstoppedBotsByOwner(leader.getUniqueId()).size();
        int totalAfter = existingCount + count;
        int spawnedCount = 0;

        for (int i = 0; i < count; i++) {
            Location spawnLoc = botBrain.computeFormationSlot(center, existingCount + i, totalAfter, null);
            Zombie bot = spawnBotBody(world, spawnLoc, leader.getUniqueId());
            if (bot != null) {
                botBrain.lookDirectlyAtOwner(bot, leader);
                botBrain.registerSpawnedBot(
                        bot,
                        leader,
                        existingCount + i,
                        getBotNick(bot),
                        freeModeDefault,
                        goldenApplesPerBot,
                        cobwebsPerBot,
                        xpBottlesPerBot,
                        endStonesPerBot,
                        enderPearlsPerBot,
                        System.currentTimeMillis()
                );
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
            var maxHp = bot.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(BOT_NORMAL_HP);
                bot.setHealth(BOT_NORMAL_HP);
            }
        } catch (Throwable ignored) {
        }

        try {
            var speed = bot.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(0.32);
            }
        } catch (Throwable ignored) {
        }

        try {
            bot.getPersistentDataContainer().set(botOwnerKey, PersistentDataType.STRING, ownerId.toString());
        } catch (Throwable ignored) {
        }

        try {
            bot.addPotionEffect(new PotionEffect(
                    PotionEffectType.INVISIBILITY,
                    PotionEffect.INFINITE_DURATION,
                    0,
                    false,
                    false,
                    false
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

    private int removeBots(List<NullBotBrain.NullBot> list) {
        int removed = 0;
        for (NullBotBrain.NullBot data : list) {
            if (botBrain != null) {
                botBrain.cleanupExpiredCobweb(data, Long.MAX_VALUE);
                botBrain.removeBotMind(data.botId);
            }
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

    private int killBots(List<NullBotBrain.NullBot> list) {
        int killed = 0;
        for (NullBotBrain.NullBot data : list) {
            if (botBrain != null) {
                botBrain.cleanupExpiredCobweb(data, Long.MAX_VALUE);
                botBrain.removeBotMind(data.botId);
            }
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
            list.stream()
                    .map(d -> Bukkit.getEntity(d.botId))
                    .filter(e -> e != null)
                    .findFirst()
                    .ifPresent(e -> e.getWorld().playSound(e.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.5f, 1.2f));
        }
        return killed;
    }

    static ItemStack cloneOrNull(ItemStack item) {
        return (item == null || item.getType().isAir()) ? null : item.clone();
    }

    static ItemStack cloneShieldOrNull(ItemStack item) {
        if (item == null || item.getType() != Material.SHIELD) {
            return null;
        }
        ItemStack copy = item.clone();
        copy.setAmount(1);
        return copy;
    }

    private static ItemStack[] copyArmorArray(ItemStack[] src) {
        ItemStack[] copy = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            copy[i] = cloneOrNull(src[i]);
        }
        return copy;
    }

    ItemStack[] getSavedBotArmor() {
        return savedBotArmor;
    }

    ItemStack getSavedBotSword() {
        return savedBotSword;
    }

    ItemStack getSavedBotAxe() {
        return savedBotAxe;
    }

    ItemStack getSavedBotKirka() {
        return savedBotKirka;
    }

    double getBotHealThresholdHp() {
        return botHealThresholdHp;
    }

    double getFormationBackDistance() {
        return formationBackDistance;
    }

    double getFormationRowSpacing() {
        return formationRowSpacing;
    }

    double getFormationColSpacing() {
        return formationColSpacing;
    }

    long getSocialBanterIntervalMs() {
        return socialBanterIntervalMs;
    }

    boolean isAllowTntRaiding() {
        return allowTntRaiding;
    }

    boolean isAllowFireRaiding() {
        return allowFireRaiding;
    }

    int getProtectedRadiusFromLeader() {
        return protectedRadiusFromLeader;
    }

    long getHardcoreDurationMs() {
        return hardcoreDurationMs;
    }

    double getHardcoreHealth() {
        return hardcoreHealth;
    }

    int getHardcoreStrengthAmplifier() {
        return hardcoreStrengthAmplifier;
    }

    private final class LeaderCommandProcessor {

        void processLeaderChat(Player leader, String rawMessage) {
            if (botBrain == null) return;
            String lower = rawMessage.trim().toLowerCase(Locale.ROOT);
            List<NullBotBrain.NullBot> ownedBots = botBrain.getBotsByOwner(leader.getUniqueId());
            if (ownedBots.isEmpty()) {
                return;
            }

            Integer rows = extractRequestedRows(lower);
            String digits = botBrain.encodeLeaderWordsToDigits(rawMessage, rows);
            if (digits.isEmpty()) {
                return;
            }

            botBrain.recordLeaderDigits(ownedBots, digits);
            long now = System.currentTimeMillis();

            if (isSecondTeamPhrase(lower)) {
                int targetRows = rows != null ? rows : 2;
                int count = botBrain.formSecondTeamInFormation(leader.getUniqueId(), targetRows, now);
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
                botBrain.sendClarificationSignal(leader, "уточните цель и действие (мост, укрытие, рейд, добыча)");
                return;
            }

            if (containsAny(lower, "копайте", "копай", "копать") && !containsAny(lower, "рейдеры", "постройку", "дом")) {
                botBrain.startDiggingToBase(leader.getUniqueId());
                sendBotDirect(leader, "Принято по цифровому сигналу: начинаем копать вниз.");
                return;
            }

            if (containsAny(lower, "билдеры", "строители", "мост", "укрытие", "проход", "лестниц", "почини", "ремонт")) {
                NullBotBrain.CivilTaskKind kind = containsAny(lower, "укрытие", "дом", "стена") ? NullBotBrain.CivilTaskKind.BUILD_SHELTER
                        : containsAny(lower, "проход", "лестниц") ? NullBotBrain.CivilTaskKind.BUILD_PASSAGE
                        : containsAny(lower, "почини", "ремонт") ? NullBotBrain.CivilTaskKind.REPAIR_STRUCTURE
                        : NullBotBrain.CivilTaskKind.BUILD_BRIDGE;
                String taskRu = switch (kind) {
                    case BUILD_SHELTER -> "строительство укрытия";
                    case BUILD_PASSAGE -> "прокладка прохода";
                    case REPAIR_STRUCTURE -> "ремонт конструкции";
                    default -> "строительство моста";
                };
                int assigned = botBrain.assignTaskToProfession(leader, ownedBots, NullBotBrain.Profession.BUILDERS,
                        kind, Material.COBBLESTONE, 8, false, "Билдеры получили задачу: " + taskRu);
                sendBotDirect(leader, "<green>Билдеры получили задачу: " + taskRu + " (" + assigned + " ботов)");
                return;
            }

            if (containsAny(lower, "рейдеры", "загрифьте", "взорвите", "сломайте", "подожгите", "разберите постройку")) {
                NullBotBrain.CivilTaskKind kind = containsAny(lower, "взорвите", "tnt", "тнт") ? NullBotBrain.CivilTaskKind.RAID_TNT
                        : containsAny(lower, "подожгите", "огонь", "подожги") ? NullBotBrain.CivilTaskKind.RAID_BURN
                        : containsAny(lower, "сломайте", "сломай", "разбери") ? NullBotBrain.CivilTaskKind.RAID_BREAK
                        : containsAny(lower, "собирайте блоки", "лут", "заберите блоки") ? NullBotBrain.CivilTaskKind.RAID_LOOT
                        : NullBotBrain.CivilTaskKind.RAID_GRIEF;
                Material mat = kind == NullBotBrain.CivilTaskKind.RAID_TNT ? Material.TNT
                        : kind == NullBotBrain.CivilTaskKind.RAID_BURN ? Material.FLINT_AND_STEEL
                        : Material.COBBLESTONE;
                String raidRu = switch (kind) {
                    case RAID_TNT -> "подрыв TNT";
                    case RAID_BURN -> "поджог цели";
                    case RAID_BREAK -> "разрушение блоков";
                    case RAID_LOOT -> "сбор блоков при рейде";
                    default -> "рейд по постройке";
                };
                int assigned = botBrain.assignTaskToProfession(leader, ownedBots, NullBotBrain.Profession.RAIDERS,
                        kind, mat, 6, false, "Рейдеры начали задачу: " + raidRu);
                sendBotDirect(leader, "<green>Рейдеры начали задачу: " + raidRu + " (" + assigned + " ботов)");
                return;
            }

            if (containsAny(lower, "добыватели", "добывайте", "собирайте", "убейте зомби", "поохотьтесь")) {
                boolean bringToLeader = containsAny(lower, "и принесите мне", "принесите мне", "принеси мне");
                NullBotBrain.CivilTaskKind kind;
                Material mat;
                if (containsAny(lower, "желез")) {
                    kind = NullBotBrain.CivilTaskKind.GATHER_IRON;
                    mat = Material.RAW_IRON;
                } else if (containsAny(lower, "дерев", "бревн", "доск")) {
                    kind = NullBotBrain.CivilTaskKind.GATHER_WOOD;
                    mat = Material.OAK_LOG;
                } else if (containsAny(lower, "угол")) {
                    kind = NullBotBrain.CivilTaskKind.GATHER_COAL;
                    mat = Material.COAL;
                } else if (containsAny(lower, "ед", "хлеб")) {
                    kind = NullBotBrain.CivilTaskKind.GATHER_FOOD;
                    mat = Material.BREAD;
                } else if (containsAny(lower, "растен", "семен", "пшениц")) {
                    kind = NullBotBrain.CivilTaskKind.GATHER_CROPS;
                    mat = Material.WHEAT_SEEDS;
                } else if (containsAny(lower, "зомби", "моб")) {
                    kind = NullBotBrain.CivilTaskKind.GATHER_MOBS;
                    mat = Material.BONE;
                } else {
                    kind = NullBotBrain.CivilTaskKind.GATHER_IRON;
                    mat = Material.RAW_IRON;
                }
                String summary = "Добыватели начали добычу (" + mat.name().toLowerCase(Locale.ROOT)
                        + (bringToLeader ? ", принесут лидеру" : "") + ")";
                int assigned = botBrain.assignTaskToProfession(leader, ownedBots, NullBotBrain.Profession.GATHERERS,
                        kind, mat, 16, bringToLeader, summary);
                sendBotDirect(leader, "<green>" + summary + " (" + assigned + " ботов)");
                return;
            }

            if (rows != null || containsAny(lower, "стройте", "строй", "стройтесь", "постройтесь", "ряд", "ряды", "ряди")) {
                int targetRows = rows != null ? rows : 2;
                int count = botBrain.orderFormationRows(leader.getUniqueId(), targetRows, now);
                sendBotDirect(leader, "Выстраиваемся в строй (" + targetRows + " ряд., ботов: " + count + ").");
                return;
            }

            if (containsAny(lower, "следуйте", "следуй", "идите", "иди", "за мной", "за мною")) {
                int count = botBrain.orderFollowLeader(leader.getUniqueId(), now);
                sendBotDirect(leader, "Следуем за вами (ботов: " + count + ").");
            }
        }

        void setFreeMode(Player leader, boolean enabled) {
            if (botBrain == null) return;
            int count = botBrain.applyFreeMode(leader.getUniqueId(), enabled, System.currentTimeMillis());
            if (enabled) {
                sendBotDirect(leader, "<green>Нулли свободны (" + count + "). Позову, если что-то пойдёт не так.");
            } else {
                sendBotDirect(leader, "<green>Собираемся снова в строй (" + count + " ботов).");
            }
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!canUseGeneralCommands(sender)) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> subs = new ArrayList<>(List.of("add", "off", "tp", "totem", "list", "creategroup", "deletegroup", "group"));
            if (canManageLeader(sender)) {
                subs.add("leader");
            }
            if (isStrictLeaderPlayer(sender)) {
                subs.add("shulker");
                subs.add("bot");
            }
            return subs.stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);

            if (sub.equals("bot") && isStrictLeaderPlayer(sender)) {
                return List.of("add", "armor", "sword", "axe", "kirka", "shield", "clear", "stops", "starts", "free").stream()
                        .filter(s -> s.startsWith(prefix))
                        .toList();
            }

            if (sub.equals("shulker") && isStrictLeaderPlayer(sender)) {
                return List.of("add", "safe", "clear").stream()
                        .filter(s -> s.startsWith(prefix))
                        .toList();
            }

            if (sub.equals("group")) {
                return List.of("user").stream()
                        .filter(s -> s.startsWith(prefix))
                        .toList();
            }

            if (sub.equals("deletegroup")) {
                return definedGroups.stream()
                        .filter(g -> g.startsWith(prefix))
                        .sorted()
                        .toList();
            }

            if (sub.equals("add") || sub.equals("tp") || (sub.equals("leader") && canManageLeader(sender))) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                        .toList();
            }

            if (sub.equals("off")) {
                return nullMembers.stream()
                        .filter(name -> name.startsWith(prefix))
                        .sorted()
                        .toList();
            }
        }

        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String second = args[1].toLowerCase(Locale.ROOT);
            String prefix = args[2].toLowerCase(Locale.ROOT);

            if (sub.equals("bot") && isStrictLeaderPlayer(sender)) {
                if (second.equals("free")) {
                    return List.of("on", "off").stream()
                            .filter(s -> s.startsWith(prefix))
                            .toList();
                }
                if (second.equals("starts") && sender instanceof Player p) {
                    List<String> options = new ArrayList<>();
                    options.add("all");
                    for (Integer gid : getStoppedGroupNumbers(p.getUniqueId())) {
                        options.add(String.valueOf(gid));
                    }
                    return options.stream()
                            .filter(s -> s.startsWith(prefix))
                            .toList();
                }
                if (second.equals("armor") || second.equals("sword") || second.equals("axe")
                        || second.equals("kirka") || second.equals("shield")) {
                    return List.of("add", "clear", "safe").stream()
                            .filter(s -> s.startsWith(prefix))
                            .toList();
                }
                if (second.equals("clear")) {
                    return List.of("all", "0", "1", "5", "10", "100").stream()
                            .filter(s -> s.startsWith(prefix))
                            .toList();
                }
                if (second.equals("add")) {
                    return List.of("0", "1", "4", "8", "12", "100", "500", "1000").stream()
                            .filter(s -> s.startsWith(prefix))
                            .toList();
                }
            }

            if (sub.equals("shulker") && isStrictLeaderPlayer(sender)
                    && (second.equals("add") || second.equals("safe") || second.equals("save") || second.equals("clear"))) {
                return definedGroups.stream()
                        .filter(g -> g.startsWith(prefix))
                        .sorted()
                        .toList();
            }

            if (sub.equals("group") && second.equals("user")) {
                Set<String> candidates = new LinkedHashSet<>(nullMembers);
                Bukkit.getOnlinePlayers().forEach(p -> candidates.add(p.getName()));
                return candidates.stream()
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                        .toList();
            }
        }

        if (args.length == 4) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String second = args[1].toLowerCase(Locale.ROOT);
            String prefix = args[3].toLowerCase(Locale.ROOT);

            if (sub.equals("group") && second.equals("user")) {
                return definedGroups.stream()
                        .filter(g -> g.startsWith(prefix))
                        .sorted()
                        .toList();
            }
        }

        return Collections.emptyList();
    }
}
