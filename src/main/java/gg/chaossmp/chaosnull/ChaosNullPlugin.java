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
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityTargetEvent;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
import java.util.stream.Collectors;

public final class ChaosNullPlugin extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final String DEFAULT_STAGED_KEY = "__default__";
    private static final long FIVE_MINUTES_TICKS = 5L * 60L * 20L;
    private static final double AGGRO_RANGE_SQ = 36.0 * 36.0;
    private static final double MELEE_HIT_RANGE_SQ = 3.1 * 3.1;
    private static final int MIN_BOTS = 0;
    private static final int ABSOLUTE_MAX_BOTS = 10000;

    private static final double BOT_MAX_HP = 14.0;
    private static final double CRITICAL_HP = 4.0;
    private static final double LOSING_HP_THRESHOLD = 8.0;
    private static final long APPLE_EAT_DURATION_MS = 1_600L;
    private static final long APPLE_TICK_EFFECT_MS = 350L;
    private static final long COBWEB_COOLDOWN_MS = 4_500L;
    private static final long XP_REPAIR_COOLDOWN_MS = 2_200L;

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
    private final Map<UUID, ItemStack> stagedBotShield = new HashMap<>();
    private ItemStack[] savedBotArmor = new ItemStack[4];
    private ItemStack savedBotSword = null;
    private ItemStack savedBotShield = null;

    private int maxBotsPerSpawn = ABSOLUTE_MAX_BOTS;
    private int goldenApplesPerBot = 384;
    private int cobwebsPerBot = 16;
    private int xpBottlesPerBot = 64;
    private double botHealThresholdHp = 10.0;
    private double formationBackDistance = 2.0;
    private double formationRowSpacing = 1.0;
    private double formationColSpacing = 1.0;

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

        this.botAiTask = Bukkit.getScheduler().runTaskTimer(this, this::tickBots, 2L, 2L);

        getLogger().info("NullFaction включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size() + ", max-bots: " + maxBotsPerSpawn);
    }

    @Override
    public void onDisable() {
        if (botAiTask != null) {
            botAiTask.cancel();
            botAiTask = null;
        }
        removeBotsSilently(new ArrayList<>(activeBots.values()));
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
        botHealThresholdHp = Math.max(1.0, Math.min(BOT_MAX_HP, getConfig().getDouble("bot-config.heal-threshold-hp", 10.0)));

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
        getConfig().set("bot-config.heal-threshold-hp", botHealThresholdHp);
        getConfig().set("bot-config.formation.back-distance", formationBackDistance);
        getConfig().set("bot-config.formation.row-spacing", formationRowSpacing);
        getConfig().set("bot-config.formation.col-spacing", formationColSpacing);
        getConfig().set("bot-config.armor.helmet", cloneOrNull(savedBotArmor[0]));
        getConfig().set("bot-config.armor.chestplate", cloneOrNull(savedBotArmor[1]));
        getConfig().set("bot-config.armor.leggings", cloneOrNull(savedBotArmor[2]));
        getConfig().set("bot-config.armor.boots", cloneOrNull(savedBotArmor[3]));
        getConfig().set("bot-config.sword", cloneOrNull(savedBotSword));
        getConfig().set("bot-config.shield", cloneShieldOrNull(savedBotShield));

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
            ItemStack[] armorPieces = new ItemStack[]{
                    eq.getHelmet(),
                    eq.getChestplate(),
                    eq.getLeggings(),
                    eq.getBoots()
            };
            for (ItemStack piece : armorPieces) {
                if (piece != null && !piece.getType().isAir()) {
                    world.dropItemNaturally(loc, piece.clone());
                }
            }

            ItemStack swordToDrop = (data != null && data.previousMainHand != null && !data.previousMainHand.getType().isAir())
                    ? data.previousMainHand.clone()
                    : eq.getItemInMainHand();
            if (swordToDrop != null && !swordToDrop.getType().isAir() && swordToDrop.getType() != Material.GOLDEN_APPLE) {
                world.dropItemNaturally(loc, swordToDrop.clone());
            } else if (savedBotSword != null && !savedBotSword.getType().isAir()) {
                world.dropItemNaturally(loc, savedBotSword.clone());
            }

            eq.setHelmet(null);
            eq.setChestplate(null);
            eq.setLeggings(null);
            eq.setBoots(null);
            eq.setItemInMainHand(null);
            eq.setItemInOffHand(null);
        }

        if (data != null) {
            int applesLeft = Math.max(0, data.goldenApples);
            while (applesLeft > 0) {
                int stackSize = Math.min(64, applesLeft);
                world.dropItemNaturally(loc, new ItemStack(Material.GOLDEN_APPLE, stackSize));
                applesLeft -= stackSize;
            }

            int websLeft = Math.max(0, data.cobwebs);
            while (websLeft > 0) {
                int stackSize = Math.min(64, websLeft);
                world.dropItemNaturally(loc, new ItemStack(Material.COBWEB, stackSize));
                websLeft -= stackSize;
            }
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
            victimBot.currentTargetId = attacker.getUniqueId();
            victimBot.lastThreatTimeMs = System.currentTimeMillis();
            victimBot.state = BotBehaviorState.COMBAT;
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
        if (botData != null && event.getEntity() instanceof Zombie zombie) {
            botData.lastDamageTakenMs = System.currentTimeMillis();
            damageBotArmorDurability(zombie, event.getFinalDamage());
            zombie.getWorld().spawnParticle(
                    Particle.DAMAGE_INDICATOR,
                    zombie.getLocation().add(0, 1.0, 0),
                    5,
                    0.2,
                    0.25,
                    0.2,
                    0.05
            );
        }
    }

    private void damageBotArmorDurability(Zombie bot, double rawDamage) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return;

        int durabilityLoss = Math.max(1, (int) Math.ceil(rawDamage / 3.0));
        ItemStack[] armor = new ItemStack[]{
                eq.getHelmet(),
                eq.getChestplate(),
                eq.getLeggings(),
                eq.getBoots()
        };

        boolean changed = false;
        for (int i = 0; i < armor.length; i++) {
            ItemStack piece = armor[i];
            if (piece == null || piece.getType().isAir()) continue;
            ItemMeta meta = piece.getItemMeta();
            if (!(meta instanceof Damageable damageable)) continue;
            int maxDur = piece.getType().getMaxDurability();
            if (maxDur <= 0) continue;

            int unbreaking = piece.getEnchantmentLevel(Enchantment.UNBREAKING);
            if (unbreaking > 0 && ThreadLocalRandom.current().nextInt(unbreaking + 1) != 0) {
                continue;
            }

            int nextDamage = damageable.getDamage() + durabilityLoss;
            if (nextDamage >= maxDur) {
                armor[i] = null;
                bot.getWorld().playSound(bot.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.9f, 1.0f);
            } else {
                damageable.setDamage(nextDamage);
                piece.setItemMeta(meta);
            }
            changed = true;
        }

        if (changed) {
            eq.setHelmet(armor[0]);
            eq.setChestplate(armor[1]);
            eq.setLeggings(armor[2]);
            eq.setBoots(armor[3]);
        }
    }

    private boolean hasLowArmorDurability(Zombie bot) {
        EntityEquipment eq = bot.getEquipment();
        if (eq == null) return false;

        ItemStack[] armor = new ItemStack[]{
                eq.getHelmet(),
                eq.getChestplate(),
                eq.getLeggings(),
                eq.getBoots()
        };
        for (ItemStack piece : armor) {
            if (piece == null || piece.getType().isAir()) continue;
            ItemMeta meta = piece.getItemMeta();
            if (!(meta instanceof Damageable damageable)) continue;
            int maxDur = piece.getType().getMaxDurability();
            if (maxDur <= 0) continue;

            int remaining = maxDur - damageable.getDamage();
            if ((double) remaining / (double) maxDur < 0.25) {
                return true;
            }
        }
        return false;
    }

    private void throwXpBottleAtFeet(Zombie bot, NullBot data, long now) {
        if (data.xpBottles <= 0 || (now - data.lastXpThrowMs < XP_REPAIR_COOLDOWN_MS)) {
            return;
        }

        int bottlesToThrow = Math.min(3, data.xpBottles);
        data.xpBottles -= bottlesToThrow;
        data.lastXpThrowMs = now;

        Location handLoc = bot.getLocation().add(0, 1.1, 0);
        bot.swingMainHand();
        bot.getWorld().playSound(handLoc, Sound.ENTITY_EXPERIENCE_BOTTLE_THROW, 0.9f, 1.0f);

        for (int i = 0; i < bottlesToThrow; i++) {
            ThrownExpBottle bottle = bot.getWorld().spawn(handLoc, ThrownExpBottle.class);
            bottle.setShooter(bot);
            bottle.setVelocity(new Vector(
                    ThreadLocalRandom.current().nextDouble(-0.08, 0.08),
                    -0.35,
                    ThreadLocalRandom.current().nextDouble(-0.08, 0.08)
            ));
        }

        EntityEquipment eq = bot.getEquipment();
        if (eq != null) {
            ItemStack[] armor = new ItemStack[]{
                    eq.getHelmet(),
                    eq.getChestplate(),
                    eq.getLeggings(),
                    eq.getBoots()
            };
            for (ItemStack piece : armor) {
                if (piece == null || piece.getType().isAir()) continue;
                ItemMeta meta = piece.getItemMeta();
                if (meta instanceof Damageable damageable && damageable.getDamage() > 0) {
                    int repairAmount = 24 * bottlesToThrow;
                    damageable.setDamage(Math.max(0, damageable.getDamage() - repairAmount));
                    piece.setItemMeta(meta);
                }
            }
            eq.setHelmet(armor[0]);
            eq.setChestplate(armor[1]);
            eq.setLeggings(armor[2]);
            eq.setBoots(armor[3]);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        try {
            return executeChaosNullCommand(sender, args);
        } catch (Throwable t) {
            getLogger().severe("Помилка під час виконання /chaosnull: " + t.getMessage());
            t.printStackTrace();
            sendBotDirect(sender, "<red>Сталася помилка під час виконання команди. Подробиці в консолі сервера.");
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
            case "stops" -> {
                List<NullBot> activeUnstopped = getActiveUnstoppedBotsByOwner(uuid);
                if (activeUnstopped.isEmpty()) {
                    Set<Integer> groups = getStoppedGroupNumbers(uuid);
                    if (groups.isEmpty()) {
                        sendBotDirect(leader, "<red>Немає активних ботів, яких можна зупинити.");
                    } else {
                        sendBotDirect(leader, "<yellow>Усі боти вже зупинені. Активні групи на стопі: <white>" + groups);
                    }
                    return true;
                }

                int groupId = allocateNextStopGroupNumber(uuid);
                for (NullBot botData : activeUnstopped) {
                    botData.stopGroupId = groupId;
                    botData.currentTargetId = null;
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
                sendBotDirect(leader, "<yellow>Залишено та зупинено ботів (<white>" + activeUnstopped.size()
                        + "<yellow>) як <light_purple>Група #" + groupId
                        + "<yellow>. Повернути: <white>/chaosnull bot starts " + groupId);
            }

            case "starts" -> {
                Set<Integer> availableGroups = getStoppedGroupNumbers(uuid);
                if (availableGroups.isEmpty()) {
                    sendBotDirect(leader, "<red>Немає жодної зупиненої групи ботів.");
                    return true;
                }

                if (args.length < 3) {
                    sendBotDirect(leader, "Вкажіть номер групи (<white>" + availableGroups + "<gray>) або <white>all<gray>: <white>/chaosnull bot starts <1|2|3|all>");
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
                    sendBotDirect(leader, "<green>Усі зупинені групи (<white>" + resumed + " ботів<green>) знову в строю!");
                    return true;
                }

                int targetGroupId;
                try {
                    targetGroupId = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    sendBotDirect(leader, "<red>Вкажіть номер групи (<white>" + availableGroups + "<red>) або <white>all<red>.");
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
                    sendBotDirect(leader, "<red>Група <white>#" + targetGroupId + " <red>не знайдена. Доступні групи: <white>" + availableGroups);
                } else {
                    sendBotDirect(leader, "<green>Група <light_purple>#" + targetGroupId + " <green>(<white>" + resumed + " ботів<green>) знову йде за вами та готова до бою!");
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
                    int removed = removeBotsSilently(owned);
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
                    int removed = removeBotsSilently(owned);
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
                int removed = removeBotsSilently(new ArrayList<>(owned.subList(0, limit)));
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
        int startY = Math.min(world.getMaxHeight() - 1, Math.max(world.getMinHeight(), Location.locToBlock(referenceY) + 3));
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

    private Location computeSquareSlotLocation(Location leaderLoc, int index, int totalCount) {
        World world = leaderLoc.getWorld();
        int side = Math.max(1, (int) Math.ceil(Math.sqrt(totalCount)));
        int row = index / side;
        int col = index % side;
        double centeredCol = col - (side - 1) / 2.0;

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
            Location spawnLoc = computeSquareSlotLocation(center, existingCount + i, totalAfter);
            Zombie bot = spawnBotBody(world, spawnLoc, leader.getUniqueId());
            if (bot != null) {
                lookDirectlyAtOwner(bot, leader);
                activeBots.put(bot.getUniqueId(), new NullBot(
                        bot.getUniqueId(),
                        leader.getUniqueId(),
                        goldenApplesPerBot,
                        cobwebsPerBot,
                        xpBottlesPerBot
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
            getLogger().warning("Не вдалося заспавнити тіло бота: " + t.getMessage());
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

                if (data.isStopped()) {
                    cancelAppleEating(bot, data);
                    data.currentTargetId = null;
                    data.state = BotBehaviorState.MANUAL_STOP;
                    bot.setAI(false);
                    bot.setVelocity(new Vector(0, 0, 0));
                    if (owner != null && owner.isOnline() && owner.getWorld().equals(bot.getWorld())) {
                        lookDirectlyAtOwner(bot, owner);
                    }
                    continue;
                }

                if (owner == null || !owner.isOnline() || owner.isDead()) {
                    cancelAppleEating(bot, data);
                    data.currentTargetId = null;
                    bot.setAI(false);
                    continue;
                }

                if (hasLowArmorDurability(bot)) {
                    throwXpBottleAtFeet(bot, data, now);
                }

                LivingEntity quickSwitchTarget = findQuickSwitchTarget(bot, data);
                if (quickSwitchTarget != null) {
                    data.currentTargetId = quickSwitchTarget.getUniqueId();
                }

                LivingEntity target = resolveValidTarget(bot, data);
                LivingEntity incomingMacer = findIncomingMacer(bot, data.ownerId);

                if (incomingMacer != null) {
                    cancelAppleEating(bot, data);
                    data.state = BotBehaviorState.EVADE_MACE;
                    bot.setAI(false);
                    evadeMacer(bot, incomingMacer, data);
                    continue;
                }

                if (bot.getHealth() < CRITICAL_HP && data.goldenApples > 0) {
                    data.state = BotBehaviorState.HEAL_RETREAT;
                    bot.setAI(false);
                    retreatAndEatApple(bot, target, data, now);
                    continue;
                }

                if (data.eatingApple && data.goldenApples > 0) {
                    processAppleEating(bot, target, data, now);
                    continue;
                }

                if (target != null && canBotAttackEntity(target, data.ownerId)) {
                    data.currentTargetId = target.getUniqueId();
                    data.state = BotBehaviorState.COMBAT;
                    bot.setAI(false);
                    playerStyleCombat(bot, target, data, now);
                } else {
                    cancelAppleEating(bot, data);
                    data.currentTargetId = null;
                    bot.setAI(false);
                    followOwnerInNeatRows(bot, owner, data);
                }
            } catch (Throwable t) {
                getLogger().warning("Помилка в tickBots для бота " + botId + ": " + t.getMessage());
            }
        }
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

    private LivingEntity findQuickSwitchTarget(LivingEntity bot, NullBot data) {
        LivingEntity current = resolveValidTarget(bot, data);
        double bestDistSq = current != null ? current.getLocation().distanceSquared(bot.getLocation()) : 144.0;
        LivingEntity best = current;

        for (Entity nearby : bot.getNearbyEntities(12.0, 6.0, 12.0)) {
            if (!(nearby instanceof LivingEntity living)) continue;
            if (!canBotAttackEntity(living, data.ownerId)) continue;
            if (!living.hasLineOfSight(bot)) continue;

            double dSq = living.getLocation().distanceSquared(bot.getLocation());
            if (current == null || dSq + 4.0 < bestDistSq) {
                bestDistSq = dSq;
                best = living;
            }
        }
        return best;
    }

    private LivingEntity findIncomingMacer(LivingEntity bot, UUID ownerId) {
        for (Entity nearby : bot.getNearbyEntities(10.0, 10.0, 10.0)) {
            if (!(nearby instanceof Player player)) continue;
            if (isPartOfNullSide(player, ownerId)) continue;

            ItemStack main = player.getInventory().getItemInMainHand();
            boolean holdingMace = main.getType() == Material.MACE;
            boolean fallingOrGliding = !player.isOnGround() && (player.getFallDistance() > 1.2f || player.isGliding() || player.getVelocity().getY() < -0.25);

            if ((holdingMace && fallingOrGliding) || (holdingMace && player.getLocation().distanceSquared(bot.getLocation()) < 36.0 && player.getLocation().getY() > bot.getLocation().getY() + 1.5)) {
                return player;
            }
        }
        return null;
    }

    private void evadeMacer(Zombie bot, LivingEntity macer, NullBot data) {
        Location botLoc = bot.getLocation();
        Location macerLoc = macer.getLocation();

        Vector away = botLoc.toVector().subtract(macerLoc.toVector());
        away.setY(0);
        if (away.lengthSquared() < 0.001) {
            away = new Vector(1, 0, 0);
        } else {
            away.normalize();
        }

        double angle = ((bot.getUniqueId().hashCode() & 1) == 0 ? 1.0 : -1.0) * 0.75;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        Vector spread = new Vector(
                away.getX() * cos - away.getZ() * sin,
                0,
                away.getX() * sin + away.getZ() * cos
        ).normalize().multiply(0.42);

        double vy = bot.getVelocity().getY();
        if (bot.isOnGround()) {
            vy = 0.25;
        }
        bot.setVelocity(new Vector(spread.getX(), vy, spread.getZ()));

        Location lookAt = botLoc.clone().setDirection(macerLoc.toVector().subtract(botLoc.toVector()));
        bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
    }

    private void retreatAndEatApple(Zombie bot, LivingEntity target, NullBot data, long now) {
        Location botLoc = bot.getLocation();
        if (target != null && target.getWorld().equals(bot.getWorld())) {
            Vector away = botLoc.toVector().subtract(target.getLocation().toVector());
            away.setY(0);
            if (away.lengthSquared() > 0.001) {
                Vector move = away.normalize().multiply(0.36);
                bot.setVelocity(new Vector(move.getX(), bot.getVelocity().getY(), move.getZ()));
            }
        }
        startOrContinueAppleEating(bot, data, now);
    }

    private void startOrContinueAppleEating(Zombie bot, NullBot data, long now) {
        if (!data.eatingApple) {
            data.eatingApple = true;
            data.appleEatStartMs = now;
            data.lastAppleEffectMs = 0L;
            data.previousMainHand = cloneOrNull(bot.getEquipment() != null ? bot.getEquipment().getItemInMainHand() : null);
        }
        if (bot.getEquipment() != null) {
            bot.getEquipment().setItemInMainHand(new ItemStack(Material.GOLDEN_APPLE, 1));
        }
        processAppleEating(bot, null, data, now);
    }

    private void processAppleEating(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (data.goldenApples <= 0) {
            cancelAppleEating(bot, data);
            return;
        }

        if (bot.getEquipment() != null) {
            bot.getEquipment().setItemInMainHand(new ItemStack(Material.GOLDEN_APPLE, 1));
        }

        if (bot.getHealth() < CRITICAL_HP && target != null && target.getWorld().equals(bot.getWorld())) {
            Vector away = bot.getLocation().toVector().subtract(target.getLocation().toVector());
            away.setY(0);
            if (away.lengthSquared() > 0.001 && bot.getLocation().distanceSquared(target.getLocation()) < 25.0) {
                Vector step = away.normalize().multiply(0.30);
                bot.setVelocity(new Vector(step.getX(), bot.getVelocity().getY(), step.getZ()));
            }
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

            if (bot.getHealth() < CRITICAL_HP && data.goldenApples > 0) {
                startOrContinueAppleEating(bot, data, now);
            }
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

    private PvpStyle choosePvpStyle(Zombie bot, LivingEntity target, NullBot data) {
        boolean targetInWeb = target.getLocation().getBlock().getType() == Material.COBWEB;
        boolean targetLowHp = target.getHealth() <= 8.0;
        boolean botHasHighGround = bot.getLocation().getY() > target.getLocation().getY() + 0.4;

        if (targetInWeb || targetLowHp || botHasHighGround || data.comboHits >= 3) {
            return PvpStyle.CRITS;
        }
        return PvpStyle.COMBO;
    }

    private void playerStyleCombat(Zombie bot, LivingEntity target, NullBot data, long now) {
        if (!canBotAttackEntity(target, data.ownerId)) {
            data.currentTargetId = null;
            data.comboHits = 0;
            bot.setVelocity(new Vector(0, 0, 0));
            return;
        }

        boolean losingFight = bot.getHealth() < LOSING_HP_THRESHOLD
                || (now - data.lastDamageTakenMs < 1_500L && bot.getHealth() < botHealThresholdHp);

        if (losingFight && data.cobwebs > 0 && (now - data.lastCobwebMs >= COBWEB_COOLDOWN_MS)) {
            if (placeCobwebBetweenOrUnder(bot, target, data, now)) {
                if (data.goldenApples > 0 && bot.getHealth() < botHealThresholdHp) {
                    startOrContinueAppleEating(bot, data, now);
                }
            }
        }

        PvpStyle style = choosePvpStyle(bot, target, data);
        Location botLoc = bot.getLocation();
        Location targetLoc = target.getLocation();

        Vector toTarget = targetLoc.toVector().subtract(botLoc.toVector());
        if (toTarget.lengthSquared() > 0.0001) {
            Location lookAt = botLoc.clone().setDirection(toTarget);
            bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
        }

        double distSq = botLoc.distanceSquared(targetLoc);
        Vector horizDir = toTarget.clone().setY(0);
        if (horizDir.lengthSquared() < 0.0001) {
            horizDir = new Vector(0, 0, 1);
        } else {
            horizDir.normalize();
        }
        Vector strafeDir = new Vector(-horizDir.getZ(), 0, horizDir.getX());
        double strafeSign = ((bot.getUniqueId().hashCode() + (int) (now / 450L)) & 1) == 0 ? 1.0 : -1.0;

        double vy = bot.getVelocity().getY();

        if (style == PvpStyle.CRITS) {
            if (distSq <= 14.0 && bot.isOnGround() && (now - data.lastJumpMs >= 680L)) {
                data.lastJumpMs = now;
                vy = 0.42;
            }

            if (distSq > MELEE_HIT_RANGE_SQ) {
                Vector move = horizDir.clone().multiply(0.36).add(strafeDir.clone().multiply(strafeSign * 0.12));
                move.normalize().multiply(0.37);
                bot.setVelocity(new Vector(move.getX(), vy, move.getZ()));
            } else {
                Vector closeMove = strafeDir.clone().multiply(strafeSign * 0.16);
                bot.setVelocity(new Vector(closeMove.getX(), vy, closeMove.getZ()));

                boolean isFallingCrit = !bot.isOnGround() && bot.getVelocity().getY() < -0.05;
                long attackCd = isFallingCrit ? 480L : 620L;
                if (now - data.lastAttackMs >= attackCd) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    double dmg = calculateSwordDamage() * (isFallingCrit ? 1.35 : 1.0);
                    target.damage(dmg, bot);
                    if (isFallingCrit) {
                        target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1.1, 0), 10, 0.25, 0.3, 0.25, 0.1);
                        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.9f, 1.0f);
                    }
                }
            }
        } else {
            if (distSq > MELEE_HIT_RANGE_SQ) {
                Vector move = horizDir.clone().multiply(0.38).add(strafeDir.clone().multiply(strafeSign * 0.18));
                move.normalize().multiply(0.39);
                bot.setVelocity(new Vector(move.getX(), vy, move.getZ()));
            } else {
                double forwardPush = distSq < 3.2 ? -0.14 : 0.12;
                Vector comboMove = horizDir.clone().multiply(forwardPush).add(strafeDir.clone().multiply(strafeSign * 0.26));
                bot.setVelocity(new Vector(comboMove.getX(), vy, comboMove.getZ()));

                if (now - data.lastAttackMs >= 420L) {
                    data.lastAttackMs = now;
                    data.comboHits++;
                    bot.swingMainHand();
                    target.damage(calculateSwordDamage(), bot);

                    Vector kb = horizDir.clone().multiply(0.34).setY(0.28);
                    target.setVelocity(kb);
                    target.getWorld().spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1.0, 0), 1, 0, 0, 0, 0);
                    target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.8f, 1.15f);
                }
            }
        }
    }

    private boolean placeCobwebBetweenOrUnder(Zombie bot, LivingEntity target, NullBot data, long now) {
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
        double dmg = 3.5;
        if (savedBotSword != null && !savedBotSword.getType().isAir()) {
            String typeName = savedBotSword.getType().name();
            if (typeName.contains("NETHERITE")) {
                dmg = 5.0;
            } else if (typeName.contains("DIAMOND")) {
                dmg = 4.5;
            }
            int sharpness = savedBotSword.getEnchantmentLevel(Enchantment.SHARPNESS);
            if (sharpness > 0) {
                dmg += 0.35 * sharpness;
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

    private void followOwnerInNeatRows(Zombie bot, Player owner, NullBot data) {
        Location leaderLoc = owner.getLocation();
        World world = bot.getWorld();

        if (!world.equals(leaderLoc.getWorld())) {
            Location safeDest = computeSquareSlotLocation(leaderLoc, 0, 1);
            bot.teleport(safeDest);
            lookDirectlyAtOwner(bot, owner);
            data.state = BotBehaviorState.FOLLOW;
            return;
        }

        List<NullBot> squad = getActiveUnstoppedBotsByOwner(data.ownerId);
        int idx = 0;
        for (int i = 0; i < squad.size(); i++) {
            if (squad.get(i).botId.equals(data.botId)) {
                idx = i;
                break;
            }
        }

        Location squarePos = computeSquareSlotLocation(leaderLoc, idx, Math.max(1, squad.size()));

        // Завжди вирівнюємо висоту по землі біля поточного положення, щоб бот «вставав» на блоки/сходинки
        double currentGroundY = resolveGroundY(world, bot.getLocation().getX(), bot.getLocation().getZ(), bot.getLocation().getY());
        if (Math.abs(bot.getLocation().getY() - currentGroundY) > 0.15 && bot.getLocation().getY() > currentGroundY) {
            Location snapped = bot.getLocation().clone();
            snapped.setY(currentGroundY);
            bot.teleport(snapped);
        }

        if (isAnyBotWatchedByOwner(owner, squad)) {
            data.state = BotBehaviorState.WATCH_STOP;
            bot.setVelocity(new Vector(0, 0, 0));
            lookDirectlyAtOwner(bot, owner);
            return;
        }

        data.state = BotBehaviorState.FOLLOW;

        double dx = squarePos.getX() - bot.getLocation().getX();
        double dz = squarePos.getZ() - bot.getLocation().getZ();
        double horizDistSq = dx * dx + dz * dz;

        if (horizDistSq > 900.0 || Math.abs(squarePos.getY() - bot.getLocation().getY()) > 12.0) {
            bot.teleport(squarePos);
            lookDirectlyAtOwner(bot, owner);
        } else if (horizDistSq > 0.09) {
            Vector step = new Vector(dx, 0, dz);
            double len = step.length();
            if (len > 0.001) {
                double moveStep = Math.min(len, 0.65);
                double nextX = bot.getLocation().getX() + (dx / len) * moveStep;
                double nextZ = bot.getLocation().getZ() + (dz / len) * moveStep;
                double targetY = resolveGroundY(world, nextX, nextZ, Math.max(bot.getLocation().getY(), squarePos.getY()));
                Location nextPos = new Location(world, nextX, targetY, nextZ);
                bot.teleport(nextPos);
            }
            lookDirectlyAtOwner(bot, owner);
        } else {
            double finalY = resolveGroundY(world, squarePos.getX(), squarePos.getZ(), squarePos.getY());
            Location finalPos = new Location(world, squarePos.getX(), finalY, squarePos.getZ());
            if (bot.getLocation().distanceSquared(finalPos) > 0.0025) {
                bot.teleport(finalPos);
            }
            bot.setVelocity(new Vector(0, 0, 0));
            lookDirectlyAtOwner(bot, owner);
        }
    }

    private void assignTargetToActiveLeaderBots(UUID leaderId, LivingEntity target) {
        if (!canBotAttackEntity(target, leaderId)) {
            return;
        }
        for (NullBot botData : getActiveUnstoppedBotsByOwner(leaderId)) {
            botData.currentTargetId = target.getUniqueId();
            botData.lastThreatTimeMs = System.currentTimeMillis();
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

    private int removeBotsSilently(List<NullBot> list) {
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

    private enum PvpStyle {
        COMBO,
        CRITS
    }

    private enum BotBehaviorState {
        FOLLOW,
        WATCH_STOP,
        MANUAL_STOP,
        COMBAT,
        EVADE_MACE,
        HEAL_RETREAT
    }

    private static final class NullBot {
        final UUID botId;
        final UUID ownerId;
        int goldenApples;
        int cobwebs;
        int xpBottles;
        Integer stopGroupId;

        UUID currentTargetId;
        int comboHits;
        long lastAttackMs;
        long lastJumpMs;
        long lastDamageTakenMs;
        long lastThreatTimeMs;
        long lastCobwebMs;
        long cobwebExpireMs;
        long lastXpThrowMs;
        Location placedCobwebLoc;

        boolean eatingApple;
        long appleEatStartMs;
        long lastAppleEffectMs;
        ItemStack previousMainHand;

        BotBehaviorState state = BotBehaviorState.FOLLOW;

        NullBot(UUID botId, UUID ownerId, int goldenApples, int cobwebs, int xpBottles) {
            this.botId = botId;
            this.ownerId = ownerId;
            this.goldenApples = goldenApples;
            this.cobwebs = cobwebs;
            this.xpBottles = xpBottles;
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
                return List.of("add", "armor", "sword", "shield", "clear", "stops", "starts").stream()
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
                if (second.equals("armor") || second.equals("sword") || second.equals("shield")) {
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
