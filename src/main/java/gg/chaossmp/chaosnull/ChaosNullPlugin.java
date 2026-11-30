package gg.chaossmp.chaosnull;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.NotNull;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class ChaosNullPlugin extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final String DEFAULT_STAGED_KEY = "__default__";
    private static final String NICK_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final String NULL_TEAM_NAME = "chaosnull_mask";

    private final SecureRandom random = new SecureRandom();
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<String> nullMembers = ConcurrentHashMap.newKeySet();
    private final Set<String> definedGroups = new LinkedHashSet<>();
    private final Map<String, ItemStack> groupShulkers = new LinkedHashMap<>();
    private final Map<String, String> userGroups = new HashMap<>();
    private final NamespacedKey nullTotemKey = new NamespacedKey(this, "totem_of_null");
    private final Map<UUID, Map<String, ItemStack>> stagedShulkers = new HashMap<>();

    private final Map<UUID, PlayerProfile> originalProfiles = new ConcurrentHashMap<>();
    private final Map<UUID, String> activeRandomNicks = new ConcurrentHashMap<>();
    private final Map<UUID, String> preLoginNicks = new ConcurrentHashMap<>();

    private String leaderName = "";
    private ItemStack savedStarterShulker = null;
    private volatile boolean disguiseEnabled = true;
    private volatile int randomNickLength = 11;

    private volatile boolean skinCommandEnabled = true;
    private volatile String skinCommandTemplate = "skin fullblack";
    private volatile boolean skinRunAsConsole = false;
    private volatile int skinCheckIntervalMinutes = 5;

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

        if (disguiseEnabled) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (isNullMember(online)) {
                    applyNullDisguise(online, false);
                }
            }
        }

        // Удерживаем случайный ник в TAB и над головой
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!disguiseEnabled) return;
            for (Player online : Bukkit.getOnlinePlayers()) {
                String fakeNick = activeRandomNicks.get(online.getUniqueId());
                if (fakeNick != null) {
                    syncTabAndNameTag(online, fakeNick);
                }
            }
        }, 20L, 40L);

        // Каждые N минут (по умолчанию 5 минут) выполняем команду скина для всех онлайн-участников NULL
        long periodTicks = Math.max(1L, skinCheckIntervalMinutes) * 60L * 20L;
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!skinCommandEnabled) return;
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (isNullMember(online)) {
                    runSkinCommandForMember(online);
                }
            }
        }, periodTicks, periodTicks);

        getLogger().info("NullFaction включён. Лидер: " + (leaderName.isEmpty() ? "не назначен" : leaderName)
                + ", участников: " + nullMembers.size()
                + ", авто-скин (" + skinCheckIntervalMinutes + " мин): " + (skinCommandEnabled ? "ВКЛ" : "ВЫКЛ"));
    }

    @Override
    public void onDisable() {
        for (Player online : Bukkit.getOnlinePlayers()) {
            restoreOriginalIdentity(online);
        }
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(NULL_TEAM_NAME);
        if (team != null) {
            team.unregister();
        }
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

        disguiseEnabled = getConfig().getBoolean("disguise.enabled", true);
        randomNickLength = Math.max(4, Math.min(16, getConfig().getInt("disguise.nick-length", 11)));

        skinCommandEnabled = getConfig().getBoolean("skin-command.enabled", true);
        String rawSkinCmd = getConfig().getString("skin-command.command", "skin fullblack");
        skinCommandTemplate = (rawSkinCmd == null || rawSkinCmd.isBlank())
                ? "skin fullblack"
                : rawSkinCmd.trim().replaceFirst("^/+", "");
        skinRunAsConsole = getConfig().getBoolean("skin-command.run-as-console", false);
        skinCheckIntervalMinutes = Math.max(1, getConfig().getInt("skin-command.interval-minutes", 5));
    }

    private void saveData() {
        getConfig().set("leader", leaderName);

        List<String> sortedMembers = new ArrayList<>(nullMembers);
        Collections.sort(sortedMembers);
        getConfig().set("members", sortedMembers);

        getConfig().set("starter-shulker", savedStarterShulker != null ? savedStarterShulker.clone() : null);

        getConfig().set("groups", null);
        for (String group : definedGroups) {
            getConfig().set("groups." + group + ".created", true);
            ItemStack shulker = groupShulkers.get(group);
            if (shulker != null) {
                getConfig().set("groups." + group + ".shulker", shulker.clone());
            }
        }

        getConfig().set("user-groups", null);
        for (Map.Entry<String, String> entry : userGroups.entrySet()) {
            if (definedGroups.contains(entry.getValue())) {
                getConfig().set("user-groups." + entry.getKey(), entry.getValue());
            }
        }

        getConfig().set("disguise.enabled", disguiseEnabled);
        getConfig().set("skin-command.enabled", skinCommandEnabled);
        saveConfig();
    }

    private void runSkinCommandForMember(Player player) {
        if (!skinCommandEnabled || player == null || !player.isOnline()) {
            return;
        }
        String realName = getRealName(player);
        String resolvedCommand = skinCommandTemplate.replace("{player}", realName);
        if (resolvedCommand.isBlank()) {
            return;
        }

        if (skinRunAsConsole) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolvedCommand);
        } else {
            player.performCommand(resolvedCommand);
        }
    }

    private String normalizeGroupName(String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.ROOT).replace('.', '_');
    }

    private boolean isNullMember(Player player) {
        UUID uuid = player.getUniqueId();
        PlayerProfile orig = originalProfiles.get(uuid);
        String realName = (orig != null && orig.getName() != null) ? orig.getName() : player.getName();
        return nullMembers.contains(realName.toLowerCase(Locale.ROOT));
    }

    private String getRealName(Player player) {
        PlayerProfile orig = originalProfiles.get(player.getUniqueId());
        return (orig != null && orig.getName() != null) ? orig.getName() : player.getName();
    }

    private Player findOnlineByRealName(String targetName) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (getRealName(online).equalsIgnoreCase(targetName) || online.getName().equalsIgnoreCase(targetName)) {
                return online;
            }
        }
        return null;
    }

    private String generateRandomNick(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(NICK_CHARS.charAt(random.nextInt(NICK_CHARS.length())));
        }
        return sb.toString();
    }

    private Team getOrCreateMaskTeam() {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        Team team = sb.getTeam(NULL_TEAM_NAME);
        if (team == null) {
            team = sb.registerNewTeam(NULL_TEAM_NAME);
        }
        team.color(NamedTextColor.DARK_GRAY);
        team.prefix(Component.empty());
        team.suffix(Component.empty());
        team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        return team;
    }

    private void syncTabAndNameTag(Player player, String randomNick) {
        Component nickComponent = Component.text(randomNick, NamedTextColor.DARK_GRAY);
        player.displayName(nickComponent);
        player.playerListName(nickComponent);

        Team team = getOrCreateMaskTeam();
        if (!team.hasEntry(randomNick)) {
            team.addEntry(randomNick);
        }
    }

    private void applyNullDisguise(Player player, boolean notifyPlayer) {
        if (!disguiseEnabled || !player.isOnline()) {
            return;
        }

        UUID uuid = player.getUniqueId();
        originalProfiles.computeIfAbsent(uuid, id -> player.getPlayerProfile().clone());

        String oldFake = activeRandomNicks.get(uuid);
        if (oldFake != null) {
            Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(NULL_TEAM_NAME);
            if (team != null) {
                team.removeEntry(oldFake);
            }
        }

        String randomNick = preLoginNicks.remove(uuid);
        if (randomNick == null || randomNick.isBlank()) {
            randomNick = generateRandomNick(randomNickLength);
        }
        activeRandomNicks.put(uuid, randomNick);

        PlayerProfile disguisedProfile = player.getPlayerProfile().clone();
        disguisedProfile.setName(randomNick);
        player.setPlayerProfile(disguisedProfile);

        syncTabAndNameTag(player, randomNick);
        refreshPlayerVisibility(player);

        if (notifyPlayer) {
            sendMsg(player, "mask-applied", "{nick}", randomNick);
        }
    }

    private void restoreOriginalIdentity(Player player) {
        UUID uuid = player.getUniqueId();
        preLoginNicks.remove(uuid);
        String oldFake = activeRandomNicks.remove(uuid);
        if (oldFake != null) {
            Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(NULL_TEAM_NAME);
            if (team != null) {
                team.removeEntry(oldFake);
            }
        }

        PlayerProfile original = originalProfiles.remove(uuid);
        if (original != null && player.isOnline()) {
            player.setPlayerProfile(original);
            String realName = original.getName() != null ? original.getName() : player.getName();
            player.displayName(Component.text(realName));
            player.playerListName(Component.text(realName));
            refreshPlayerVisibility(player);
        }
    }

    private void refreshPlayerVisibility(Player target) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.getUniqueId().equals(target.getUniqueId())) {
                viewer.hidePlayer(this, target);
            }
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!target.isOnline()) return;
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.getUniqueId().equals(target.getUniqueId())) {
                    viewer.showPlayer(this, target);
                }
            }
        }, 2L);
    }

    private boolean hasLeader() {
        return leaderName != null && !leaderName.isBlank();
    }

    private boolean isLeader(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        return hasLeader() && getRealName(player).equalsIgnoreCase(leaderName);
    }

    private boolean isStrictLeaderPlayer(CommandSender sender) {
        return sender instanceof Player player
                && hasLeader()
                && getRealName(player).equalsIgnoreCase(leaderName);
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
        return getRealName(player).equalsIgnoreCase(leaderName);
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

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (!disguiseEnabled) return;
        String realLower = event.getName().toLowerCase(Locale.ROOT);
        if (!nullMembers.contains(realLower)) return;

        UUID uuid = event.getUniqueId();
        originalProfiles.putIfAbsent(uuid, event.getPlayerProfile().clone());

        String randomNick = generateRandomNick(randomNickLength);
        preLoginNicks.put(uuid, randomNick);

        PlayerProfile profile = event.getPlayerProfile();
        profile.setName(randomNick);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String fakeNick = activeRandomNicks.get(player.getUniqueId());
        if (!disguiseEnabled || fakeNick == null) return;

        Component disguisedName = Component.text(fakeNick, NamedTextColor.DARK_GRAY);
        player.displayName(disguisedName);
        event.renderer((source, sourceDisplayName, message, viewer) ->
                Component.text("<")
                        .color(NamedTextColor.GRAY)
                        .append(disguisedName)
                        .append(Component.text("> ", NamedTextColor.GRAY))
                        .append(message));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String realLower = player.getName().toLowerCase(Locale.ROOT);
        if (!nullMembers.contains(realLower)) {
            return;
        }

        originalProfiles.putIfAbsent(player.getUniqueId(), player.getPlayerProfile().clone());

        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!player.isOnline() || !isNullMember(player)) {
                return;
            }

            if (disguiseEnabled) {
                applyNullDisguise(player, true);
            }

            runSkinCommandForMember(player);

            if (isCompletelyEmpty(player)) {
                String assignedGroup = userGroups.get(realLower);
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

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        preLoginNicks.remove(uuid);
        String oldFake = activeRandomNicks.remove(uuid);
        if (oldFake != null) {
            Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(NULL_TEAM_NAME);
            if (team != null) {
                team.removeEntry(oldFake);
            }
        }
        originalProfiles.remove(uuid);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (!hasLeader() || !getRealName(player).equalsIgnoreCase(leaderName)) {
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
            Player member = findOnlineByRealName(memberLower);
            if (member != null && member.isOnline() && !member.isDead()
                    && !member.getUniqueId().equals(player.getUniqueId())) {
                sendMsg(member, "totem-triggered-victim", "{leader}", getRealName(player));
                member.setHealth(0.0);
                killedCount++;
            }
        }

        sendMsg(player, "totem-triggered-leader", "{count}", String.valueOf(killedCount));
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (!canUseGeneralCommands(sender)) {
                sendMsg(sender, "no-permission");
            } else {
                sendMsg(sender, "usage");
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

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
                        saveData();
                        sendMsg(leaderPlayer, "shulker-cleared");
                    } else {
                        groupShulkers.remove(bufferKey);
                        saveData();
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
            case "mask" -> {
                if (args.length < 2) {
                    sendMsg(sender, "mask-usage");
                    return true;
                }
                String mode = args[1].toLowerCase(Locale.ROOT);
                switch (mode) {
                    case "on" -> {
                        disguiseEnabled = true;
                        saveData();
                        for (Player online : Bukkit.getOnlinePlayers()) {
                            if (isNullMember(online)) {
                                applyNullDisguise(online, true);
                                runSkinCommandForMember(online);
                            }
                        }
                        sendMsg(sender, "mask-enabled");
                    }
                    case "off" -> {
                        disguiseEnabled = false;
                        saveData();
                        for (Player online : Bukkit.getOnlinePlayers()) {
                            restoreOriginalIdentity(online);
                        }
                        sendMsg(sender, "mask-disabled");
                    }
                    case "reroll" -> {
                        if (!disguiseEnabled) {
                            disguiseEnabled = true;
                            saveData();
                        }
                        for (Player online : Bukkit.getOnlinePlayers()) {
                            if (isNullMember(online)) {
                                applyNullDisguise(online, true);
                                runSkinCommandForMember(online);
                            }
                        }
                        sendMsg(sender, "mask-rerolled");
                    }
                    default -> sendMsg(sender, "mask-usage");
                }
            }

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
                saveData();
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

                boolean isNewMember = nullMembers.add(targetLower);
                userGroups.put(targetLower, groupName);
                saveData();

                if (isNewMember) {
                    Player onlineTarget = findOnlineByRealName(targetName);
                    if (onlineTarget != null) {
                        if (disguiseEnabled) {
                            applyNullDisguise(onlineTarget, true);
                        }
                        runSkinCommandForMember(onlineTarget);
                    }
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

                Player onlineTarget = findOnlineByRealName(targetName);
                if (onlineTarget != null) {
                    if (disguiseEnabled) {
                        applyNullDisguise(onlineTarget, true);
                    }
                    runSkinCommandForMember(onlineTarget);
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
                saveData();

                Player onlineTarget = findOnlineByRealName(targetName);
                if (onlineTarget != null) {
                    restoreOriginalIdentity(onlineTarget);
                }

                sendMsg(sender, "removed", "{player}", targetName);
            }

            case "tp" -> {
                String targetName = args.length >= 2 ? args[1] : getRealName((Player) sender);
                Player anchor = findOnlineByRealName(targetName);
                if (anchor == null || !anchor.isOnline()) {
                    sendMsg(sender, "tp-target-offline", "{target}", targetName);
                    return true;
                }

                Location dest = anchor.getLocation();
                int count = 0;

                for (String memberLower : nullMembers) {
                    Player member = findOnlineByRealName(memberLower);
                    if (member != null && member.isOnline() && !member.getUniqueId().equals(anchor.getUniqueId())) {
                        member.teleport(dest);
                        sendMsg(member, "tp-summoned", "{target}", getRealName(anchor));
                        count++;
                    }
                }

                sendMsg(sender, "tp-success",
                        "{target}", getRealName(anchor),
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
                            Player p = findOnlineByRealName(name);
                            String groupTag = userGroups.containsKey(name) ? " <gray>[" + userGroups.get(name) + "]" : "";
                            if (p != null && p.isOnline()) {
                                String fake = activeRandomNicks.get(p.getUniqueId());
                                String maskTag = fake != null ? " <dark_gray>(" + fake + ")" : "";
                                return "<green>" + getRealName(p) + maskTag + groupTag + "<white>";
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

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!canUseGeneralCommands(sender)) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> subs = new ArrayList<>(List.of("add", "off", "tp", "totem", "list", "creategroup", "deletegroup", "group", "mask"));
            if (canManageLeader(sender)) {
                subs.add("leader");
            }
            if (isStrictLeaderPlayer(sender)) {
                subs.add("shulker");
            }
            return subs.stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);

            if (sub.equals("mask")) {
                return List.of("on", "off", "reroll").stream()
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
                        .map(this::getRealName)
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

            if (sub.equals("shulker") && isStrictLeaderPlayer(sender)
                    && (second.equals("add") || second.equals("safe") || second.equals("save") || second.equals("clear"))) {
                return definedGroups.stream()
                        .filter(g -> g.startsWith(prefix))
                        .sorted()
                        .toList();
            }

            if (sub.equals("group") && second.equals("user")) {
                Set<String> candidates = new LinkedHashSet<>(nullMembers);
                Bukkit.getOnlinePlayers().forEach(p -> candidates.add(getRealName(p)));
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
