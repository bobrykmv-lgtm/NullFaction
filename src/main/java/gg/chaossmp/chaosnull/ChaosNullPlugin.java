package gg.chaossmp.chaosnull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Color;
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
import org.bukkit.block.data.Orientable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChaosNullPlugin extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final String DEFAULT_STAGED_KEY = "__default__";
    private static final long FIVE_MINUTES_TICKS = 5L * 60L * 20L;
    private static final double AGGRO_RANGE_SQ = 36.0 * 36.0;
    private static final double MELEE_HIT_RANGE_SQ = 2.8 * 2.8;
    private static final double MACE_THREAT_RADIUS_SQ = 10.0 * 10.0;
    private static final int MIN_BOTS = 0;
    private static final int ABSOLUTE_MAX_BOTS = 10000;
    private static final double BOT_MAX_HP = 20.0;
    private static final long APPLE_EAT_DURATION_MS = 1_500L;
    private static final long APPLE_TICK_EFFECT_MS = 350L;
    private static final long COBWEB_COOLDOWN_MS = 3_500L;
    private static final long XP_BOTTLE_COOLDOWN_MS = 1_200L;
    private static final long END_STONE_COOLDOWN_MS = 900L;
    private static final long PEARL_COOLDOWN_MS = 3_500L;
    private static final long POTION_THROW_COOLDOWN_MS = 1_500L;
    private static final long DIG_COOLDOWN_MS = 450L;
    private static final long PORTAL_TELEPORT_COOLDOWN_MS = 2_500L;
    private static final long QUEUED_STEP_DURATION_MS = 3_500L;
    private static final double ARMOR_LOW_DURABILITY_RATIO = 0.30;
    private static final int NETHER_ROOF_BEDROCK_Y = 128;
    private static final int NETHER_ROOF_PORTAL_BASE_Y = 127;

    private static final Pattern MATH_PATTERN = Pattern.compile("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)\\s*$");
    private static final Pattern ROWS_PATTERN = Pattern.compile("(?:в|у|in)\\s*(\\d+|один|одна|два|две|три|четыре|пять|один|два|три|чотири|п'ять|one|two|three|four|five)\\s*(?:ряд|ряда|рядов|рядів|rows?|row)");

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
    private final List<PortalLink> linkedPortals = new ArrayList<>();
    private final Map<UUID, Long> portalCooldowns = new ConcurrentHashMap<>();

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
    private int splashStrengthPotionsPerBot = 8;
    private int splashSpeedPotionsPerBot = 8;
    private double botHealThresholdHp = 16.0;
    private double formationBackDistance = 2.0;
    private double formationRowSpacing = 1.0;
    private double formationColSpacing = 1.0;
    private boolean botChatEnabled = true;
    private double botChatReplyChance = 0.75;

    private String leaderName = "";
    private ItemStack savedStarterShulker = null;
    private BukkitTask botAiTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadData();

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

        this.botAiTask = Bukkit.getScheduler().runTaskTimer(this, this::tickBots, 4L, 4L);

        getLogger().info("NullFaction включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size() + ", max-bots: " + maxBotsPerSpawn);
    }

    @Override
    public void onDisable() {
        if (botAiTask != null) {
            botAiTask.cancel();
            botAiTask = null;
        }
        removeBots(new ArrayList<>(activeBots.values()));
        saveData();
    }

    private void loadData() {
        reloadConfig();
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
        splashStrengthPotionsPerBot = Math.max(0, getConfig().getInt("bot-config.splash-strength-potions-per-bot", 8));
        splashSpeedPotionsPerBot = Math.max(0, getConfig().getInt("bot-config.splash-speed-potions-per-bot", 8));
        botHealThresholdHp = Math.max(1.0, Math.min(BOT_MAX_HP, getConfig().getDouble("bot-config.heal-threshold-hp", 16.0)));
        botChatEnabled = getConfig().getBoolean("bot-config.chat.enabled", true);
        botChatReplyChance = Math.max(0.0, Math.min(1.0, getConfig().getDouble("bot-config.chat.reply-chance", 0.75)));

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
        getConfig().set("bot-config.splash-strength-potions-per-bot", splashStrengthPotionsPerBot);
        getConfig().set("bot-config.splash-speed-potions-per-bot", splashSpeedPotionsPerBot);
        getConfig().set("bot-config.heal-threshold-hp", botHealThresholdHp);
        getConfig().set("bot-config.chat.enabled", botChatEnabled);
        getConfig().set("bot-config.chat.reply-chance", botChatReplyChance);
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

        saveConfig();
    }

    private ItemStack createSplashBuffPotion(PotionEffectType type, Color color) {
        ItemStack stack = new ItemStack(Material.SPLASH_POTION, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof PotionMeta potionMeta) {
            potionMeta.setColor(color);
            potionMeta.addCustomEffect(new PotionEffect(type, 20 * 180, 0, false, true, true), true);
            stack.setItemMeta(potionMeta);
        }
        return stack;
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

    private boolean isNullMember(Player player) {
        return nullMembers.contains(player.getName().toLowerCase(Locale.ROOT));
    }

    private boolean isPartOfNullSide(LivingEntity entity, UUID botOwnerId) {
        if (entity.getUniqueId().equals(botOwnerId)) {
            return true;
        }
        if (activeBots.containsKey(entity.getUniqueId())) {
            return true;
        }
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

    private void sendBotDirect(CommandSender sender, String text) {
        sender.sendMessage(mm.deserialize("<dark_purple>[NULL] <gray>" + text));
    }

    private String getBotNick(Zombie bot) {
        String nick = bot.customName() != null
                ? PlainTextComponentSerializer.plainText().serialize(bot.customName())
                : "NULL_Bot";
        return nick.isBlank() ? "NULL_Bot" : nick;
    }

    private void broadcastBotJoined(Zombie bot) {
        String nick = getBotNick(bot);
        Bukkit.broadcast(Component.text(nick + " зашёл в игру", NamedTextColor.YELLOW));
    }

    private void broadcastBotDiedAndLeft(Zombie bot) {
        String nick = getBotNick(bot);
        Bukkit.broadcast(Component.text(nick + " Умер", NamedTextColor.YELLOW));
        Bukkit.broadcast(Component.text(nick + " вышел с игры", NamedTextColor.YELLOW));
    }

    private void dropBotCombatLoot(Zombie bot, NullBot data) {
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
                    && handItem.getType() != Material.ENDER_PEARL
                    && handItem.getType() != Material.SPLASH_POTION) {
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

            int strLeft = Math.max(0, data.splashStrengthPotions);
            while (strLeft > 0) {
                int batch = Math.min(64, strLeft);
                ItemStack potion = createSplashBuffPotion(PotionEffectType.STRENGTH, Color.RED);
                potion.setAmount(batch);
                world.dropItemNaturally(loc, potion);
                strLeft -= batch;
            }

            int spdLeft = Math.max(0, data.splashSpeedPotions);
            while (spdLeft > 0) {
                int batch = Math.min(64, spdLeft);
                ItemStack potion = createSplashBuffPotion(PotionEffectType.SPEED, Color.AQUA);
                potion.setAmount(batch);
                world.dropItemNaturally(loc, potion);
                spdLeft -= batch;
            }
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
        int botCount = activeBots.size();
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

        List<NullBot> leaderBots = getBotsByOwner(player.getUniqueId());
        int killedBots = killBots(leaderBots);
        if (killedBots > 0) {
            sendMsg(player, "bot-totem-killed", "{count}", String.valueOf(killedBots));
        }

        sendMsg(player, "totem-triggered-leader", "{count}", String.valueOf(killedCount));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatTriggers(EntityDamageByEntityEvent event) {
        LivingEntity attacker = extractAttackerLiving(event.getDamager());
        if (!(event.getEntity() instanceof LivingEntity victim) || attacker == null) {
            return;
        }

        if (attacker instanceof Player pAttacker && (isNullMember(pAttacker) || isStrictLeaderPlayer(pAttacker))) {
            return;
        }

        if (victim instanceof Player pVictim && isStrictLeaderPlayer(pVictim)) {
            UUID ownerId = pVictim.getUniqueId();
            if (canBotAttackEntity(attacker, ownerId)) {
                assignTargetToActiveLeaderBots(ownerId, attacker);
            }
            return;
        }

        if (victim instanceof Player allyPlayer && isNullMember(allyPlayer)) {
            UUID ownerId = resolveOwnerForAlly(allyPlayer);
            if (ownerId != null && canBotAttackEntity(attacker, ownerId)) {
                assignTargetToActiveLeaderBots(ownerId, attacker);
            }
            return;
        }

        NullBot victimBot = activeBots.get(victim.getUniqueId());
        if (victimBot != null && !victimBot.isStopped() && canBotAttackEntity(attacker, victimBot.ownerId)) {
            assignTargetToActiveLeaderBots(victimBot.ownerId, attacker);
        }
    }

    private UUID resolveOwnerForAlly(Player ally) {
        if (hasLeader()) {
            Player leader = Bukkit.getPlayerExact(leaderName);
            if (leader != null) {
                return leader.getUniqueId();
            }
        }
        return activeBots.values().stream()
                .map(b -> b.ownerId)
                .findFirst()
                .orElse(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBotTarget(EntityTargetEvent event) {
        NullBot botData = activeBots.get(event.getEntity().getUniqueId());
        if (botData != null) {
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
            if (botData.isStopped()) {
                botLiving.setAI(false);
                botLiving.setVelocity(new Vector(0, 0, 0));
            }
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
        if (!botChatEnabled || activeBots.isEmpty()) {
            return;
        }
        Player speaker = event.getPlayer();
        String message = event.getMessage();
        if (message == null || message.isBlank()) {
            return;
        }

        Bukkit.getScheduler().runTask(this, () -> handleChatAiInstruction(speaker, message));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerPortalMove(PlayerMoveEvent event) {
        if (linkedPortals.isEmpty()) {
            return;
        }
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()
                && event.getFrom().getWorld().equals(event.getTo().getWorld())) {
            return;
        }

        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        Long nextAllowed = portalCooldowns.get(player.getUniqueId());
        if (nextAllowed != null && now < nextAllowed) {
            return;
        }

        Block blockAt = event.getTo().getBlock();
        if (blockAt.getType() != Material.NETHER_PORTAL) {
            return;
        }

        for (PortalLink link : linkedPortals) {
            if (link.isNearOverworldPortal(event.getTo())) {
                Location dest = link.netherSpawn.clone();
                portalCooldowns.put(player.getUniqueId(), now + PORTAL_TELEPORT_COOLDOWN_MS);
                player.teleport(dest);
                player.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.85f);
                sendBotDirect(player, "<light_purple>Портал перенёс вас на крышу ада (y = " + NETHER_ROOF_PORTAL_BASE_Y + ", сверху бедрок).");
                return;
            }
            if (link.isNearNetherPortal(event.getTo())) {
                Location dest = link.overworldSpawn.clone();
                portalCooldowns.put(player.getUniqueId(), now + PORTAL_TELEPORT_COOLDOWN_MS);
                player.teleport(dest);
                player.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                sendBotDirect(player, "<light_purple>Портал вернул вас в верхний мир.");
                return;
            }
        }
    }

    private void handleChatAiInstruction(Player speaker, String rawMessage) {
        String trimmed = rawMessage.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        boolean isLeaderSpeaker = isStrictLeaderPlayer(speaker);

        String mathResult = evaluateSimpleMath(lower);
        if (mathResult != null && !activeBots.isEmpty()) {
            List<NullBot> pool = isLeaderSpeaker ? getBotsByOwner(speaker.getUniqueId()) : new ArrayList<>(activeBots.values());
            if (pool.isEmpty()) pool = new ArrayList<>(activeBots.values());
            speakAsBot(pool.get(ThreadLocalRandom.current().nextInt(pool.size())), mathResult);
            return;
        }

        if (isLeaderSpeaker) {
            List<NullBot> ownedBots = getBotsByOwner(speaker.getUniqueId());
            if (!ownedBots.isEmpty()) {
                List<String> clauses = splitSequentialClauses(lower);
                List<AiStep> parsedSteps = new ArrayList<>();
                for (String clause : clauses) {
                    AiStep step = parseClauseToStep(clause);
                    if (step != null) {
                        parsedSteps.add(step);
                    }
                }

                if (!parsedSteps.isEmpty()) {
                    long now = System.currentTimeMillis();
                    AiStep firstStep = parsedSteps.get(0);
                    List<AiStep> remaining = new ArrayList<>(parsedSteps.subList(1, parsedSteps.size()));

                    for (NullBot bot : ownedBots) {
                        bot.actionQueue.clear();
                        for (AiStep rem : remaining) {
                            bot.actionQueue.addLast(new AiStep(rem.type, rem.rowsCount, rem.targetRedstoneSilence));
                        }
                        bot.activeStepDeadlineMs = remaining.isEmpty() ? 0L : now + QUEUED_STEP_DURATION_MS;
                        applyAiStepToBot(bot, speaker, firstStep, now);
                    }

                    String summary = parsedSteps.stream()
                            .map(AiStep::describe)
                            .collect(Collectors.joining(" -> "));
                    speakAsBot(ownedBots.get(0), "Принято, " + speaker.getName() + "! План: " + summary + ".");
                    return;
                }
            }
        }

        if (ThreadLocalRandom.current().nextDouble() <= botChatReplyChance) {
            List<NullBot> candidates = isLeaderSpeaker
                    ? getBotsByOwner(speaker.getUniqueId())
                    : new ArrayList<>(activeBots.values());
            if (candidates.isEmpty()) {
                candidates = new ArrayList<>(activeBots.values());
            }
            if (!candidates.isEmpty()) {
                NullBot chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
                speakAsBot(chosen, generateAiReply(speaker, trimmed));
            }
        }
    }

    private List<String> splitSequentialClauses(String lower) {
        String normalized = lower
                .replace(" а потом ", " | ")
                .replace(" потом ", " | ")
                .replace(" затем ", " | ")
                .replace(" после этого ", " | ")
                .replace(" а потім ", " | ")
                .replace(" потім ", " | ")
                .replace(" then ", " | ")
                .replace(" after that ", " | ");

        String[] rawParts = normalized.split("\\|");
        List<String> result = new ArrayList<>();
        for (String part : rawParts) {
            String cleaned = part.trim();
            if (!cleaned.isEmpty()) {
                result.add(cleaned);
            }
        }
        return result;
    }

    private AiStep parseClauseToStep(String clause) {
        boolean redstoneSilence = (containsAny(clause, "тишин", "silence")
                && containsAny(clause, "редстоун", "redstone", "отделк", "trim"));

        if (containsAny(clause, "стой", "стоп", "замри", "stop", "freeze", "halt", "стоять", "стій")) {
            return new AiStep(AiActionType.STOP, null, false);
        }

        if (containsAny(clause, "прыг", "прыгай", "прыгайте", "прыгните", "стриб", "стрибай", "стрибайте", "jump")) {
            return new AiStep(AiActionType.JUMP, null, false);
        }

        if (containsAny(clause, "зелье", "зелья", "сила", "силу", "скорость", "швидкість", "бафф", "бафни", "potion", "strength", "speed")) {
            return new AiStep(AiActionType.THROW_SPLASH_POTIONS, null, false);
        }

        if (containsAny(clause, "копатся", "копаться", "копать", "копай", "копайте", "копати", "dig", "mine")) {
            return new AiStep(AiActionType.DIG_TO_BASE, null, false);
        }

        if (containsAny(clause, "атакуй", "атакуйте", "напад", "нападай", "нападаем", "нападайте", "бей", "бейте", "убей", "убейте", "attack", "kill", "fight", "атакуйт")) {
            return new AiStep(AiActionType.ATTACK, null, redstoneSilence);
        }

        if (containsAny(clause, "паутин", "cobweb", "web")) {
            return new AiStep(AiActionType.COBWEB, null, false);
        }

        if (containsAny(clause, "яблок", "хиль", "лечи", "heal", "apple", "яблук")) {
            return new AiStep(AiActionType.EAT_APPLE, null, false);
        }

        Integer rows = extractRequestedRows(clause);
        if (rows != null || containsAny(clause, "построй", "постройтесь", "ряд", "ряды", "рядов", "иди", "пошли", "вперед", "вперёд", "за мной", "follow", "go", "start", "старт", "йди", "побудуй")) {
            return new AiStep(AiActionType.FOLLOW_ROWS, rows, false);
        }

        return null;
    }

    private Integer extractRequestedRows(String clause) {
        Matcher matcher = ROWS_PATTERN.matcher(clause);
        if (!matcher.find()) {
            return null;
        }
        String token = matcher.group(1).toLowerCase(Locale.ROOT);
        return switch (token) {
            case "1", "один", "одна", "one" -> 1;
            case "2", "два", "две", "two" -> 2;
            case "3", "три", "чотири", "three" -> 3;
            case "4", "четыре", "four" -> 4;
            case "5", "пять", "п'ять", "five" -> 5;
            default -> {
                try {
                    yield Math.max(1, Math.min(20, Integer.parseInt(token)));
                } catch (NumberFormatException ex) {
                    yield null;
                }
            }
        };
    }

    private void applyAiStepToBot(NullBot bot, Player leader, AiStep step, long now) {
        switch (step.type) {
            case STOP -> {
                int gid = allocateNextStopGroupNumber(leader.getUniqueId());
                bot.stopGroupId = gid;
                bot.currentTargetId = null;
                bot.desiredFormationRows = null;
                bot.diggingToBase = false;
                bot.state = BotBehaviorState.MANUAL_STOP;
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z) {
                    cancelAppleEating(z, bot);
                    z.setAI(false);
                    z.setVelocity(new Vector(0, 0, 0));
                }
            }
            case JUMP -> {
                bot.stopGroupId = null;
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) {
                    Vector vel = z.getVelocity();
                    z.setVelocity(new Vector(vel.getX(), 0.62, vel.getZ()));
                    z.swingMainHand();
                }
            }
            case THROW_SPLASH_POTIONS -> {
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) {
                    throwSplashBuffPotions(z, bot, now, true);
                }
            }
            case FOLLOW_ROWS -> {
                bot.stopGroupId = null;
                bot.currentTargetId = null;
                bot.desiredFormationRows = step.rowsCount;
                bot.diggingToBase = false;
                bot.forcedFollowTickUntilMs = now + 10_000L;
                bot.state = BotBehaviorState.FOLLOW;
            }
            case ATTACK -> {
                bot.stopGroupId = null;
                bot.desiredFormationRows = null;
                bot.diggingToBase = false;
                LivingEntity target = step.targetRedstoneSilence
                        ? findTargetWithRedstoneSilenceTrim(leader)
                        : findNearestHostileTarget(leader);
                if (target != null) {
                    bot.currentTargetId = target.getUniqueId();
                    bot.state = BotBehaviorState.COMBAT;
                }
            }
            case DIG_TO_BASE -> {
                bot.stopGroupId = null;
                bot.currentTargetId = null;
                bot.desiredFormationRows = null;
                bot.diggingToBase = true;
                bot.state = BotBehaviorState.DIGGING;
            }
            case COBWEB -> {
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z) {
                    LivingEntity target = findNearestHostileTarget(leader);
                    if (target == null) target = leader;
                    placeCobwebUnderTargetOrBot(z, target, bot, now);
                }
            }
            case EAT_APPLE -> {
                if (bot.goldenApples > 0) {
                    bot.eatingApple = true;
                    bot.appleEatStartMs = now;
                }
            }
        }
    }

    private LivingEntity findTargetWithRedstoneSilenceTrim(Player leader) {
        LivingEntity best = null;
        double bestDistSq = AGGRO_RANGE_SQ;
        for (Entity entity : leader.getWorld().getNearbyEntities(leader.getLocation(), 36.0, 24.0, 36.0)) {
            if (entity instanceof LivingEntity living
                    && canBotAttackEntity(living, leader.getUniqueId())
                    && hasRedstoneSilenceTrim(living)) {
                double dSq = living.getLocation().distanceSquared(leader.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    best = living;
                }
            }
        }
        return best;
    }

    private boolean hasRedstoneSilenceTrim(LivingEntity entity) {
        EntityEquipment eq = entity.getEquipment();
        if (eq == null) return false;
        ItemStack[] pieces = new ItemStack[]{
                eq.getHelmet(),
                eq.getChestplate(),
                eq.getLeggings(),
                eq.getBoots()
        };
        for (ItemStack item : pieces) {
            if (item == null || item.getType().isAir()) continue;
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof ArmorMeta armorMeta && armorMeta.hasTrim()) {
                ArmorTrim trim = armorMeta.getTrim();
                if (trim != null
                        && trim.getPattern() == TrimPattern.SILENCE
                        && trim.getMaterial() == TrimMaterial.REDSTONE) {
                    return true;
                }
            }
        }
        return false;
    }

    private LivingEntity findIncomingMaceThreat(Zombie bot, UUID ownerId) {
        Location botLoc = bot.getLocation();
        for (Entity entity : bot.getWorld().getNearbyEntities(botLoc, 10.0, 10.0, 10.0)) {
            if (!(entity instanceof LivingEntity living) || !canBotAttackEntity(living, ownerId)) {
                continue;
            }
            EntityEquipment eq = living.getEquipment();
            if (eq == null) continue;
            ItemStack main = eq.getItemInMainHand();
            ItemStack off = eq.getItemInOffHand();
            boolean holdsMace = (main != null && main.getType() == Material.MACE)
                    || (off != null && off.getType() == Material.MACE);
            if (!holdsMace) continue;

            double distSq = living.getLocation().distanceSquared(botLoc);
            boolean fallingFromAbove = living.getVelocity().getY() < -0.15
                    && living.getLocation().getY() >= botLoc.getY() - 0.5;
            if (distSq <= MACE_THREAT_RADIUS_SQ && fallingFromAbove) {
                return living;
            }
        }
        return null;
    }

    private void evadeMaceThreat(Zombie bot, LivingEntity maceAttacker, NullBot data, long now) {
        if (data.enderPearls > 0 && now - data.lastPearlMs >= PEARL_COOLDOWN_MS) {
            tryThrowEnderPearlToRetreat(bot, maceAttacker, data, now);
            return;
        }

        Vector away = bot.getLocation().toVector().subtract(maceAttacker.getLocation().toVector());
        away.setY(0);
        if (away.lengthSquared() < 0.001) {
            away = new Vector(1, 0, 0);
        }
        Vector side = new Vector(-away.getZ(), 0, away.getX()).normalize().multiply(0.25);
        Vector evadeDir = away.normalize().multiply(0.55).add(side);
        double vy = bot.isOnGround() ? 0.45 : bot.getVelocity().getY();
        bot.setVelocity(new Vector(evadeDir.getX(), vy, evadeDir.getZ()));
        bot.setRotation(bot.getLocation().getYaw() + 25.0f, -20.0f);
    }

    private String evaluateSimpleMath(String lower) {
        Matcher matcher = MATH_PATTERN.matcher(lower);
        if (!matcher.matches()) {
            return null;
        }
        try {
            double a = Double.parseDouble(matcher.group(1));
            String op = matcher.group(2);
            double b = Double.parseDouble(matcher.group(3));
            double res = switch (op) {
                case "+" -> a + b;
                case "-" -> a - b;
                case "*" -> a * b;
                case "/" -> b == 0.0 ? Double.NaN : a / b;
                default -> Double.NaN;
            };
            if (Double.isNaN(res) || Double.isInfinite(res)) {
                return "На ноль делить нельзя.";
            }
            if (Math.abs(res - Math.rint(res)) < 1e-9) {
                return String.valueOf((long) Math.rint(res));
            }
            return String.format(Locale.ROOT, "%.2f", res);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void speakAsBot(NullBot botData, String text) {
        Entity e = Bukkit.getEntity(botData.botId);
        String nick = (e instanceof Zombie z) ? getBotNick(z) : "NULL_Bot";
        Bukkit.broadcast(Component.text("<" + nick + "> ", NamedTextColor.LIGHT_PURPLE)
                .append(Component.text(text, NamedTextColor.WHITE)));
    }

    private String generateAiReply(Player speaker, String message) {
        String trimmed = message.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);

        if (lower.contains("привіт") || lower.contains("привет") || lower.contains("hello") || lower.contains("hi")) {
            return "Привіт, " + speaker.getName() + "! Я на зв'язку і готовий до дій.";
        }
        if (lower.contains("як справи") || lower.contains("как дела") || lower.contains("how are you")) {
            return "Система в нормі, тримаю стрій і стежу за периметром.";
        }
        if (lower.contains("портал") || lower.contains("portal") || lower.contains("ад") || lower.contains("nether")) {
            return "Для порталу на верх аду використовуй /chaosnull portal.";
        }
        if (trimmed.endsWith("?")) {
            return "Цікаве питання щодо \"" + shorten(trimmed, 42) + "\" — я врахував це.";
        }
        return "Зрозумів тебе, " + speaker.getName() + ": \"" + shorten(trimmed, 48) + "\".";
    }

    private String shorten(String text, int maxLen) {
        if (text.length() <= maxLen) return text;
        return text.substring(0, maxLen - 1) + "…";
    }

    private boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private LivingEntity findNearestHostileTarget(Player leader) {
        LivingEntity best = null;
        double bestDistSq = AGGRO_RANGE_SQ;
        for (Entity entity : leader.getWorld().getNearbyEntities(leader.getLocation(), 36.0, 24.0, 36.0)) {
            if (entity instanceof LivingEntity living && canBotAttackEntity(living, leader.getUniqueId())) {
                double dSq = living.getLocation().distanceSquared(leader.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    best = living;
                }
            }
        }
        return best;
    }

    private PortalLink createPortalPairInFrontOfPlayer(Player player) {
        Location baseLoc = player.getLocation().clone();
        World overworld = baseLoc.getWorld();
        if (overworld == null) {
            return null;
        }

        Vector forward = getCardinalForward(baseLoc.getYaw());
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        Location portalOrigin = baseLoc.clone().add(forward.clone().multiply(3.0));
        portalOrigin.setY(resolveGroundY(overworld, portalOrigin.getX(), portalOrigin.getZ(), baseLoc.getY()));

        buildNetherPortalStructure(overworld, portalOrigin, forward, right, false);
        Location overworldSpawn = portalOrigin.clone().add(forward.clone().multiply(1.5));
        overworldSpawn.setY(portalOrigin.getY() + 0.2);

        World netherWorld = Bukkit.getWorld(overworld.getName() + "_nether");
        if (netherWorld == null) {
            netherWorld = Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == World.Environment.NETHER)
                    .findFirst()
                    .orElse(null);
        }

        Location netherSpawn = null;
        if (netherWorld != null) {
            int nx = Location.locToBlock(portalOrigin.getX() / 8.0);
            int nz = Location.locToBlock(portalOrigin.getZ() / 8.0);
            Location netherPortalOrigin = new Location(netherWorld, nx + 0.5, NETHER_ROOF_PORTAL_BASE_Y, nz + 0.5);
            buildNetherPortalStructure(netherWorld, netherPortalOrigin, forward, right, true);
            netherSpawn = netherPortalOrigin.clone().add(forward.clone().multiply(1.5));
            netherSpawn.setY(NETHER_ROOF_PORTAL_BASE_Y + 0.2);
        }

        PortalLink link = new PortalLink(overworldSpawn, netherSpawn);
        linkedPortals.add(link);
        overworld.playSound(portalOrigin, Sound.BLOCK_PORTAL_TRIGGER, 1.0f, 1.0f);
        return link;
    }

    private void buildNetherPortalStructure(World world, Location origin, Vector forward, Vector right, boolean roofBedrock) {
        int bx = origin.getBlockX();
        int by = origin.getBlockY();
        int bz = origin.getBlockZ();

        int dx = (int) Math.round(right.getX());
        int dz = (int) Math.round(right.getZ());
        if (dx == 0 && dz == 0) {
            dx = 1;
        }

        for (int h = 0; h <= 4; h++) {
            for (int w = -1; w <= 2; w++) {
                int x = bx + dx * w;
                int y = by + h;
                int z = bz + dz * w;

                boolean isBorder = (w == -1 || w == 2 || h == 0 || h == 4);
                boolean isTopCap = (h == 4);
                Block block = world.getBlockAt(x, y, z);

                if (isTopCap && roofBedrock) {
                    block.setType(Material.BEDROCK, false);
                } else if (isBorder) {
                    block.setType(Material.OBSIDIAN, false);
                } else {
                    block.setType(Material.NETHER_PORTAL, false);
                    if (block.getBlockData() instanceof Orientable orientable) {
                        orientable.setAxis(dx != 0 ? Axis.X : Axis.Z);
                        block.setBlockData(orientable, false);
                    }
                }
            }
        }

        if (roofBedrock) {
            for (int w = -2; w <= 3; w++) {
                for (int d = -1; d <= 1; d++) {
                    int x = bx + dx * w + (int) Math.round(forward.getX()) * d;
                    int z = bz + dz * w + (int) Math.round(forward.getZ()) * d;
                    Block ceiling = world.getBlockAt(x, NETHER_ROOF_BEDROCK_Y, z);
                    if (ceiling.getType() != Material.BEDROCK) {
                        ceiling.setType(Material.BEDROCK, false);
                    }
                }
            }
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        try {
            return executeChaosNullCommand(sender, args);
        } catch (Throwable t) {
            getLogger().severe("Ошибка при выполнении /chaosnull: " + t.getMessage());
            t.printStackTrace();
            sendBotDirect(sender, "<red>Произошла ошибка при выполнении команды. Подробности в консоли сервера.");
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

        if (sub.equals("portal")) {
            if (!(sender instanceof Player player)) {
                sendBotDirect(sender, "<red>Команду <white>/chaosnull portal <red>может выполнить только игрок.");
                return true;
            }
            if (!canUseGeneralCommands(player)) {
                sendMsg(player, "no-permission");
                return true;
            }
            PortalLink created = createPortalPairInFrontOfPlayer(player);
            if (created == null) {
                sendBotDirect(player, "<red>Не удалось создать портал.");
                return true;
            }
            if (created.netherSpawn != null) {
                sendBotDirect(player, "<light_purple>Портал создан! Ведёт на крышу ада (y = "
                        + NETHER_ROOF_PORTAL_BASE_Y + ", сверху бедрок на y = " + NETHER_ROOF_BEDROCK_Y + ").");
            } else {
                sendBotDirect(player, "<yellow>Портал в текущем мире создан, но мир ада (_nether) не найден на сервере.");
            }
            return true;
        }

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
                    botData.state = BotBehaviorState.MANUAL_STOP;
                    Entity e = Bukkit.getEntity(botData.botId);
                    if (e instanceof Zombie z) {
                        cancelAppleEating(z, botData);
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
                            botData.state = BotBehaviorState.FOLLOW;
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
                        botData.state = BotBehaviorState.FOLLOW;
                        resumed++;
                    }
                }

                if (resumed == 0) {
                    sendBotDirect(leader, "<red>Группа <white>#" + targetGroupId + " <red>не найдена. Доступные группы: <white>" + availableGroups);
                } else {
                    sendBotDirect(leader, "<green>Группа <light_purple>#" + targetGroupId + " <green>(<white>" + resumed + " ботов<green>) снова идёт за вами и готова к бою!");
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
                    List<NullBot> owned = getBotsByOwner(uuid);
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
                        sendBotDirect(leader, "<green>Топор из руки считан для сбивания щитов! Введите <white>/chaosnull bot axe safe<green>.");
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
                if (getBotsByOwner(uuid).isEmpty()) {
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

        int highest = world.getHighestBlockYAt(bx, bz);
        return highest + 1.0;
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

        double groundY = world != null
                ? resolveGroundY(world, slot.getX(), slot.getZ(), leaderLoc.getY())
                : leaderLoc.getY();
        slot.setY(groundY);
        return slot;
    }

    private int spawnBotsAllAtOnce(Player leader, int count) {
        Location center = leader.getLocation();
        World world = center.getWorld();
        if (world == null) return 0;

        List<NullBot> unstoppedBefore = getActiveUnstoppedBotsByOwner(leader.getUniqueId());
        int existingCount = unstoppedBefore.size();
        int totalAfter = existingCount + count;
        int spawnedCount = 0;

        for (int i = 0; i < count; i++) {
            Location spawnLoc = computeSlotLocation(center, existingCount + i, totalAfter, null);
            Zombie bot = spawnBotBody(world, spawnLoc, leader.getUniqueId());
            if (bot != null) {
                lookDirectlyAtOwner(bot, leader);
                activeBots.put(bot.getUniqueId(), new NullBot(
                        bot.getUniqueId(),
                        leader.getUniqueId(),
                        goldenApplesPerBot,
                        cobwebsPerBot,
                        xpBottlesPerBot,
                        endStonesPerBot,
                        enderPearlsPerBot,
                        splashStrengthPotionsPerBot,
                        splashSpeedPotionsPerBot
                ));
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
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(BOT_MAX_HP);
                bot.setHealth(BOT_MAX_HP);
            }
        } catch (Throwable ignored) {
        }

        try {
            AttributeInstance speed = bot.getAttribute(Attribute.MOVEMENT_SPEED);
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

    private void tickBots() {
        if (activeBots.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();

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

                bot.setSilent(true);
                bot.setInvulnerable(false);
                bot.setCollidable(false);
                if (!bot.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                    bot.addPotionEffect(new PotionEffect(
                            PotionEffectType.INVISIBILITY,
                            PotionEffect.INFINITE_DURATION,
                            0,
                            false,
                            false,
                            false
                    ));
                }

                Player owner = Bukkit.getPlayer(data.ownerId);

                if (!data.actionQueue.isEmpty() && now >= data.activeStepDeadlineMs && owner != null && owner.isOnline()) {
                    AiStep next = data.actionQueue.pollFirst();
                    if (next != null) {
                        data.activeStepDeadlineMs = data.actionQueue.isEmpty() ? 0L : now + QUEUED_STEP_DURATION_MS;
                        applyAiStepToBot(data, owner, next, now);
                    }
                }

                if (data.isStopped()) {
                    cancelAppleEating(bot, data);
                    data.currentTargetId = null;
                    data.diggingToBase = false;
                    data.state = BotBehaviorState.MANUAL_STOP;
                    bot.setAI(false);
                    bot.setTarget(null);
                    bot.setVelocity(new Vector(0, 0, 0));
                    if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                        lookDirectlyAtOwner(bot, owner);
                    }
                    continue;
                }

                LivingEntity maceThreat = findIncomingMaceThreat(bot, data.ownerId);
                if (maceThreat != null) {
                    cancelAppleEating(bot, data);
                    evadeMaceThreat(bot, maceThreat, data, now);
                    continue;
                }

                if (hasLowDurabilityArmor(bot) && data.xpBottles > 0 && (now - data.lastXpBottleMs >= XP_BOTTLE_COOLDOWN_MS)) {
                    throwXpBottleUnderBot(bot, data, now);
                }

                if (throwSplashBuffPotions(bot, data, now, false)) {
                    continue;
                }

                if (data.diggingToBase) {
                    processDiggingToBase(bot, data, now);
                    continue;
                }

                if (owner == null || !owner.isOnline() || owner.isDead()) {
                    cancelAppleEating(bot, data);
                    data.currentTargetId = null;
                    bot.setAI(false);
                    continue;
                }

                LivingEntity target = resolveValidTarget(bot, data);

                if ((bot.getHealth() < botHealThresholdHp || data.eatingApple) && data.goldenApples > 0) {
                    processAppleEating(bot, target, data, now);
                    continue;
                } else {
                    cancelAppleEating(bot, data);
                }

                if (target != null && canBotAttackEntity(target, data.ownerId)) {
                    data.currentTargetId = target.getUniqueId();
                    data.state = BotBehaviorState.COMBAT;
                    bot.setAI(true);
                    attackTargetPvpStyle(bot, target, data, now);
                } else {
                    data.currentTargetId = null;
                    bot.setAI(false);
                    followOwnerInNeatRows(bot, owner, data, now);
                }
            } catch (Throwable t) {
                getLogger().warning("Ошибка в tickBots для бота " + botId + ": " + t.getMessage());
            }
        }
    }

    private boolean hasLowDurabilityArmor(Zombie bot) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return false;
        ItemStack[] pieces = new ItemStack[]{
                eq.getHelmet(),
                eq.getChestplate(),
                eq.getLeggings(),
                eq.getBoots()
        };
        for (ItemStack piece : pieces) {
            if (piece == null || piece.getType().isAir()) continue;
            int maxDur = piece.getType().getMaxDurability();
            if (maxDur <= 0) continue;
            ItemMeta meta = piece.getItemMeta();
            if (meta instanceof Damageable damageable) {
                int remaining = Math.max(0, maxDur - damageable.getDamage());
                if ((double) remaining / (double) maxDur <= ARMOR_LOW_DURABILITY_RATIO) {
                    return true;
                }
            }
        }
        return false;
    }

    private void throwXpBottleUnderBot(Zombie bot, NullBot data, long now) {
        if (data.xpBottles <= 0) return;
        data.xpBottles--;
        data.lastXpBottleMs = now;

        Location loc = bot.getLocation().add(0, 1.3, 0);
        World world = loc.getWorld();
        if (world == null) return;

        ThrownExpBottle bottle = world.spawn(loc, ThrownExpBottle.class);
        bottle.setShooter(bot);
        bottle.setVelocity(new Vector(0, -0.25, 0));
        world.playSound(loc, Sound.ENTITY_EXPERIENCE_BOTTLE_THROW, 0.8f, 1.0f);
    }

    private boolean throwSplashBuffPotions(Zombie bot, NullBot data, long now, boolean forcedByCommand) {
        if (now - data.lastPotionThrowMs < POTION_THROW_COOLDOWN_MS) {
            return false;
        }

        PotionEffect strength = bot.getPotionEffect(PotionEffectType.STRENGTH);
        boolean needStrength = forcedByCommand || strength == null || strength.getDuration() < 60;
        if (needStrength && data.splashStrengthPotions > 0) {
            data.splashStrengthPotions--;
            data.lastPotionThrowMs = now;
            launchSplashPotion(bot, createSplashBuffPotion(PotionEffectType.STRENGTH, Color.RED));
            return true;
        }

        PotionEffect speed = bot.getPotionEffect(PotionEffectType.SPEED);
        boolean needSpeed = forcedByCommand || speed == null || speed.getDuration() < 60;
        if (needSpeed && data.splashSpeedPotions > 0) {
            data.splashSpeedPotions--;
            data.lastPotionThrowMs = now;
            launchSplashPotion(bot, createSplashBuffPotion(PotionEffectType.SPEED, Color.AQUA));
            return true;
        }

        return false;
    }

    private void launchSplashPotion(Zombie bot, ItemStack splashItem) {
        Location feet = bot.getLocation().add(0, 0.35, 0);
        ThrownPotion thrown = bot.launchProjectile(ThrownPotion.class, new Vector(0, -0.35, 0));
        thrown.setItem(splashItem);
        thrown.setShooter(bot);
        bot.swingMainHand();
        bot.getWorld().playSound(feet, Sound.ENTITY_SPLASH_POTION_THROW, 0.9f, 1.0f);
    }

    private void tryThrowEnderPearlToRetreat(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (data.enderPearls <= 0 || now - data.lastPearlMs < PEARL_COOLDOWN_MS) {
            return;
        }
        data.enderPearls--;
        data.lastPearlMs = now;

        Vector away = target != null
                ? bot.getLocation().toVector().subtract(target.getLocation().toVector())
                : bot.getLocation().getDirection().multiply(-1.0);
        away.setY(0);
        if (away.lengthSquared() < 0.001) {
            away = new Vector(1, 0, 0);
        }
        Vector dir = away.normalize();
        Location eye = bot.getEyeLocation();
        EnderPearl pearl = bot.launchProjectile(EnderPearl.class, dir.multiply(1.15).add(new Vector(0, 0.25, 0)));
        pearl.setShooter(bot);
        bot.getWorld().playSound(eye, Sound.ENTITY_ENDER_PEARL_THROW, 0.9f, 1.0f);
    }

    private void processDiggingToBase(Zombie bot, NullBot data, long now) {
        if (now - data.lastDigMs < DIG_COOLDOWN_MS) {
            return;
        }
        data.lastDigMs = now;

        if (bot.getEquipment() != null && savedBotKirka != null && !savedBotKirka.getType().isAir()) {
            bot.getEquipment().setItemInMainHand(savedBotKirka.clone());
        }

        World world = bot.getWorld();
        Block below = bot.getLocation().clone().add(0, -1, 0).getBlock();
        if (below.getType() == Material.BEDROCK || below.getY() <= world.getMinHeight()) {
            data.diggingToBase = false;
            data.state = BotBehaviorState.FOLLOW;
            restoreSwordToHand(bot, data);
            return;
        }

        if (!below.isPassable() && below.getType() != Material.BEDROCK) {
            bot.swingMainHand();
            below.breakNaturally(savedBotKirka);
            bot.teleport(bot.getLocation().add(0, -0.5, 0));
        }
    }

    private void processAppleEating(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (data.goldenApples <= 0) {
            cancelAppleEating(bot, data);
            return;
        }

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
            if (distSq < 16.0) {
                tryThrowEnderPearlToRetreat(bot, target, data, now);
            }
            Vector away = bot.getLocation().toVector().subtract(target.getLocation().toVector());
            away.setY(0);
            if (away.lengthSquared() > 0.001 && distSq < 25.0) {
                Vector step = away.normalize().multiply(0.28);
                bot.setVelocity(new Vector(step.getX(), bot.getVelocity().getY(), step.getZ()));
            }
            Location lookAt = bot.getLocation().clone().setDirection(target.getEyeLocation().toVector().subtract(bot.getLocation().add(0, 1.6, 0).toVector()));
            bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
        }

        if (now - data.lastAppleEffectMs >= APPLE_TICK_EFFECT_MS) {
            data.lastAppleEffectMs = now;
            bot.swingMainHand();
            Location mouthLoc = bot.getLocation().add(0, 1.35, 0);
            bot.getWorld().playSound(mouthLoc, Sound.ENTITY_GENERIC_EAT, 0.9f, 1.0f);
            bot.getWorld().spawnParticle(
                    Particle.ITEM,
                    mouthLoc,
                    6,
                    0.18,
                    0.18,
                    0.18,
                    0.02,
                    new ItemStack(Material.GOLDEN_APPLE)
            );
        }

        if (now - data.appleEatStartMs >= APPLE_EAT_DURATION_MS) {
            data.goldenApples--;
            data.eatingApple = false;

            double maxHp = BOT_MAX_HP;
            AttributeInstance attr = bot.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                maxHp = attr.getValue();
            }
            bot.setHealth(Math.min(maxHp, bot.getHealth() + 4.0));
            bot.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1, false, false, false));
            bot.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 0, false, false, false));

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
    }

    private LivingEntity resolveValidTarget(LivingEntity bot, NullBot data) {
        if (data.currentTargetId == null) {
            return null;
        }
        Entity targetEntity = Bukkit.getEntity(data.currentTargetId);
        if (!(targetEntity instanceof LivingEntity living) || !canBotAttackEntity(living, data.ownerId)) {
            return null;
        }
        if (!living.getWorld().equals(bot.getWorld())) {
            return null;
        }
        if (living.getLocation().distanceSquared(bot.getLocation()) > AGGRO_RANGE_SQ) {
            return null;
        }
        return living;
    }

    private void attackTargetPvpStyle(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (!canBotAttackEntity(target, data.ownerId)) {
            data.currentTargetId = null;
            bot.setAI(false);
            bot.setVelocity(new Vector(0, 0, 0));
            return;
        }

        if (bot.getHealth() < 8.0) {
            tryThrowEnderPearlToRetreat(bot, target, data, now);
        }

        if (bot.getHealth() < botHealThresholdHp && data.cobwebs > 0 && (now - data.lastCobwebMs >= COBWEB_COOLDOWN_MS)) {
            placeCobwebUnderTargetOrBot(bot, target, data, now);
        }

        if (target.getLocation().getY() > bot.getLocation().getY() + 1.5
                && data.endStones > 0
                && (now - data.lastEndStoneMs >= END_STONE_COOLDOWN_MS)) {
            placeEndStoneUnderBotToStepUp(bot, data, now);
        }

        boolean targetBlocking = (target instanceof Player pTarget && pTarget.isBlocking()) || target.isHandRaised();
        if (bot.getEquipment() != null) {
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

        double distSq = botLoc.distanceSquared(targetLoc);

        if (distSq > MELEE_HIT_RANGE_SQ) {
            moveBotToward(bot, targetLoc, 0.34);
        } else {
            stopHorizontalVelocity(bot);
            if (now - data.lastAttackMs >= 650L) {
                data.lastAttackMs = now;
                bot.swingMainHand();
                if (targetBlocking && target instanceof Player pTarget) {
                    pTarget.setCooldown(Material.SHIELD, 100);
                }
                target.damage(calculateSwordDamage(), bot);
            }
        }
    }

    private void placeEndStoneUnderBotToStepUp(Zombie bot, NullBot data, long now) {
        if (data.endStones <= 0) return;
        Block currentBlock = bot.getLocation().getBlock();
        if (currentBlock.getType().isAir()) {
            data.endStones--;
            data.lastEndStoneMs = now;
            currentBlock.setType(Material.END_STONE, false);
            bot.teleport(bot.getLocation().add(0, 1.05, 0));
            bot.getWorld().playSound(currentBlock.getLocation(), Sound.BLOCK_STONE_PLACE, 0.9f, 1.0f);
        }
    }

    private boolean placeCobwebUnderTargetOrBot(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (data.cobwebs <= 0) return false;

        World world = bot.getWorld();
        Location webLoc = target.getLocation().getBlock().getLocation();
        if (bot.getLocation().distanceSquared(target.getLocation()) > 9.0) {
            webLoc = bot.getLocation().getBlock().getLocation();
        }

        Block block = world.getBlockAt(webLoc);
        if (block.getType().isAir() || block.getType() == Material.SHORT_GRASS || block.getType() == Material.FERN) {
            block.setType(Material.COBWEB);
            data.cobwebs--;
            data.lastCobwebMs = now;
            data.placedCobwebLoc = block.getLocation();
            data.cobwebExpireMs = now + 3_500L;
            world.playSound(block.getLocation(), Sound.BLOCK_COBWEB_PLACE, 0.9f, 1.0f);
            return true;
        }
        return false;
    }

    private void cleanupExpiredCobweb(NullBot data, long now) {
        if (data.placedCobwebLoc != null && now >= data.cobwebExpireMs) {
            World world = data.placedCobwebLoc.getWorld();
            if (world != null) {
                Block block = world.getBlockAt(data.placedCobwebLoc);
                if (block.getType() == Material.COBWEB) {
                    block.setType(Material.AIR);
                }
            }
            data.placedCobwebLoc = null;
        }
    }

    private double calculateSwordDamage() {
        double dmg = 6.0;
        if (savedBotSword != null && !savedBotSword.getType().isAir()) {
            String typeName = savedBotSword.getType().name();
            if (typeName.contains("NETHERITE")) {
                dmg = 8.0;
            } else if (typeName.contains("DIAMOND")) {
                dmg = 7.0;
            }
            int sharpness = savedBotSword.getEnchantmentLevel(Enchantment.SHARPNESS);
            if (sharpness > 0) {
                dmg += 0.5 * sharpness + 0.5;
            }
        }
        return dmg;
    }

    private boolean isOwnerLookingAtBot(Player owner, Zombie bot) {
        Vector eyePos = owner.getEyeLocation().toVector();
        Vector lookDir = owner.getLocation().getDirection().normalize();
        Vector toBot = bot.getLocation().add(0, 1.0, 0).toVector().subtract(eyePos);
        double distSq = toBot.lengthSquared();
        if (distSq < 0.0001 || distSq > 64.0 * 64.0) {
            return false;
        }
        double dot = lookDir.dot(toBot.normalize());
        return dot > 0.85;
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
        Location ownerTarget = owner.getEyeLocation();
        Vector dir = ownerTarget.toVector().subtract(botEye.toVector());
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

        List<NullBot> squad = getActiveUnstoppedBotsByOwner(data.ownerId);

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
        double distSq = bot.getLocation().distanceSquared(squarePos);

        if (distSq > 900.0) {
            bot.teleport(squarePos);
            lookDirectlyAtOwner(bot, owner);
        } else if (distSq > 0.16) {
            Vector step = squarePos.toVector().subtract(bot.getLocation().toVector());
            double len = step.length();
            if (len > 0.001) {
                double moveStep = Math.min(len, 0.55);
                Location nextPos = bot.getLocation().add(step.multiply(moveStep / len));
                bot.teleport(nextPos);
            }
            lookDirectlyAtOwner(bot, owner);
        } else {
            if (distSq > 0.0025) {
                bot.teleport(squarePos);
            }
            bot.setVelocity(new Vector(0, 0, 0));
            lookDirectlyAtOwner(bot, owner);
        }
    }

    private void moveBotToward(LivingEntity bot, Location destination, double speed) {
        Location current = bot.getLocation();
        Vector delta = destination.toVector().subtract(current.toVector());
        delta.setY(0.0);

        double horizDistSq = delta.lengthSquared();
        if (horizDistSq < 0.04) {
            stopHorizontalVelocity(bot);
            return;
        }

        Vector dir = delta.normalize().multiply(speed);
        double dy = destination.getY() - current.getY();
        double currentVy = bot.getVelocity().getY();
        if (dy > 0.45 && bot.isOnGround()) {
            currentVy = 0.42;
        }
        bot.setVelocity(new Vector(dir.getX(), currentVy, dir.getZ()));
    }

    private void stopHorizontalVelocity(LivingEntity bot) {
        Vector vel = bot.getVelocity();
        bot.setVelocity(new Vector(0.0, vel.getY(), 0.0));
    }

    private void assignTargetToActiveLeaderBots(UUID leaderId, LivingEntity target) {
        if (!canBotAttackEntity(target, leaderId)) {
            return;
        }
        for (NullBot botData : getActiveUnstoppedBotsByOwner(leaderId)) {
            botData.currentTargetId = target.getUniqueId();
            botData.diggingToBase = false;
            botData.state = BotBehaviorState.COMBAT;
        }
    }

    private List<NullBot> getBotsByOwner(UUID ownerId) {
        List<NullBot> result = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId)) {
                result.add(b);
            }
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
            list.stream()
                    .map(d -> Bukkit.getEntity(d.botId))
                    .filter(e -> e != null)
                    .findFirst()
                    .ifPresent(e -> e.getWorld().playSound(e.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.5f, 1.2f));
        }
        return killed;
    }

    private static ItemStack cloneOrNull(ItemStack item) {
        return (item == null || item.getType().isAir()) ? null : item.clone();
    }

    private static ItemStack cloneShieldOrNull(ItemStack item) {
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

    private enum AiActionType {
        STOP,
        JUMP,
        THROW_SPLASH_POTIONS,
        FOLLOW_ROWS,
        ATTACK,
        DIG_TO_BASE,
        COBWEB,
        EAT_APPLE
    }

    private static final class AiStep {
        final AiActionType type;
        final Integer rowsCount;
        final boolean targetRedstoneSilence;

        AiStep(AiActionType type, Integer rowsCount, boolean targetRedstoneSilence) {
            this.type = type;
            this.rowsCount = rowsCount;
            this.targetRedstoneSilence = targetRedstoneSilence;
        }

        String describe() {
            return switch (type) {
                case STOP -> "стоп";
                case JUMP -> "прыжок";
                case THROW_SPLASH_POTIONS -> "взрывные зелья силы/скорости";
                case FOLLOW_ROWS -> rowsCount != null ? "строй в " + rowsCount + " ряд(а)" : "следование";
                case ATTACK -> targetRedstoneSilence ? "атака (редстоун-тишина)" : "атака";
                case DIG_TO_BASE -> "копать до основания";
                case COBWEB -> "паутина";
                case EAT_APPLE -> "золотое яблоко";
            };
        }
    }

    private static final class PortalLink {
        final Location overworldSpawn;
        final Location netherSpawn;

        PortalLink(Location overworldSpawn, Location netherSpawn) {
            this.overworldSpawn = overworldSpawn;
            this.netherSpawn = netherSpawn;
        }

        boolean isNearOverworldPortal(Location loc) {
            return overworldSpawn != null
                    && overworldSpawn.getWorld() != null
                    && overworldSpawn.getWorld().equals(loc.getWorld())
                    && overworldSpawn.distanceSquared(loc) <= 16.0;
        }

        boolean isNearNetherPortal(Location loc) {
            return netherSpawn != null
                    && netherSpawn.getWorld() != null
                    && netherSpawn.getWorld().equals(loc.getWorld())
                    && netherSpawn.distanceSquared(loc) <= 16.0;
        }
    }

    private enum BotBehaviorState {
        FOLLOW,
        WATCH_STOP,
        MANUAL_STOP,
        COMBAT,
        DIGGING
    }

    private static final class NullBot {
        final UUID botId;
        final UUID ownerId;
        int goldenApples;
        int cobwebs;
        int xpBottles;
        int endStones;
        int enderPearls;
        int splashStrengthPotions;
        int splashSpeedPotions;

        Integer stopGroupId;
        Integer desiredFormationRows;
        boolean diggingToBase;
        long forcedFollowTickUntilMs;
        final Deque<AiStep> actionQueue = new ArrayDeque<>();
        long activeStepDeadlineMs;

        boolean eatingApple;
        long appleEatStartMs;
        long lastAppleEffectMs;
        ItemStack previousMainHand;

        long lastCobwebMs;
        long cobwebExpireMs;
        Location placedCobwebLoc;

        long lastXpBottleMs;
        long lastEndStoneMs;
        long lastPearlMs;
        long lastPotionThrowMs;
        long lastDigMs;

        UUID currentTargetId;
        long lastAttackMs;
        BotBehaviorState state = BotBehaviorState.FOLLOW;

        NullBot(UUID botId, UUID ownerId, int goldenApples, int cobwebs, int xpBottles,
                int endStones, int enderPearls, int splashStrengthPotions, int splashSpeedPotions) {
            this.botId = botId;
            this.ownerId = ownerId;
            this.goldenApples = goldenApples;
            this.cobwebs = cobwebs;
            this.xpBottles = xpBottles;
            this.endStones = endStones;
            this.enderPearls = enderPearls;
            this.splashStrengthPotions = splashStrengthPotions;
            this.splashSpeedPotions = splashSpeedPotions;
        }

        boolean isStopped() {
            return stopGroupId != null;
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
            List<String> subs = new ArrayList<>(List.of("add", "off", "tp", "totem", "list", "creategroup", "deletegroup", "group", "portal"));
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
                return List.of("add", "armor", "sword", "axe", "kirka", "shield", "clear", "stops", "starts").stream()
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
