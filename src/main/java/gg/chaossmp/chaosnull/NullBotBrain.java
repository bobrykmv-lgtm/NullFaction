package gg.chaossmp.chaosnull;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class NullBotBrain {

    private static final double AGGRO_RANGE_SQ = 36.0 * 36.0;
    private static final double MELEE_HIT_RANGE_SQ = 2.85 * 2.85;
    private static final double BOT_NORMAL_HP = 7.0;
    private static final double BOT_MAX_HP = 20.0;
    private static final long APPLE_EAT_DURATION_MS = 1_500L;
    private static final long APPLE_TICK_EFFECT_MS = 350L;
    private static final long APPLE_COOLDOWN_MS = 4_000L;
    private static final long COBWEB_COOLDOWN_MS = 3_500L;
    private static final long XP_BOTTLE_COOLDOWN_MS = 1_200L;
    private static final long END_STONE_COOLDOWN_MS = 900L;
    private static final long PEARL_COOLDOWN_MS = 3_500L;
    private static final long DIG_COOLDOWN_MS = 450L;
    private static final double ARMOR_LOW_DURABILITY_RATIO = 0.30;
    private static final long TRADE_COOLDOWN_MS = 10_000L;
    private static final long REQUEST_COOLDOWN_MS = 8_000L;
    private static final long LEADER_COMBAT_FOCUS_TTL_MS = 25_000L;
    private static final long FORMATION_HOLD_MS = 10_000L;

    private final ChaosNullPlugin plugin;

    private final Map<UUID, NullBot> activeBots = new HashMap<>();
    private final Map<UUID, UUID> leaderFocusedTarget = new HashMap<>();
    private final Map<UUID, Long> leaderFocusedTargetUntil = new HashMap<>();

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
    private final DigitalCommunication digitalCommunication = new DigitalCommunication();

    private long lastSocialBanterMs = 0L;

    public NullBotBrain(ChaosNullPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadConfigValues(FileConfiguration config) {
        if (config == null) return;
        ConfigurationSection webSec = config.getConfigurationSection("work-web.professions");
        workWeb.loadWeightsFromConfig(webSec);
    }

    public void saveConfigValues(FileConfiguration config) {
        if (config == null) return;
        workWeb.saveWeightsToConfig(config);
    }

    public int getActiveBotCount() {
        return activeBots.size();
    }

    public boolean isBotEntity(UUID entityId) {
        return entityId != null && activeBots.containsKey(entityId);
    }

    public UUID getBotOwnerId(UUID botId) {
        NullBot bot = activeBots.get(botId);
        return bot != null ? bot.ownerId : null;
    }

    public UUID findAnyOwnerId() {
        return activeBots.values().stream()
                .map(b -> b.ownerId)
                .findFirst()
                .orElse(null);
    }

    public NullBot removeBotMind(UUID botId) {
        return activeBots.remove(botId);
    }

    public List<NullBot> getAllBotsSnapshot() {
        List<NullBot> list = new ArrayList<>(activeBots.values());
        list.sort(Comparator.comparing(b -> b.botId));
        return list;
    }

    public List<NullBot> getBotsByOwner(UUID ownerId) {
        List<NullBot> result = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId)) {
                result.add(b);
            }
        }
        result.sort(Comparator.comparing(b -> b.botId));
        return result;
    }

    public List<NullBot> getActiveUnstoppedBotsByOwner(UUID ownerId) {
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped()) {
                list.add(b);
            }
        }
        list.sort(Comparator.comparing(b -> b.botId));
        return list;
    }

    public boolean canSendLeaderFeed(UUID ownerId, String personaName, long now, long throttleMs) {
        for (NullBot bot : activeBots.values()) {
            if (bot.ownerId.equals(ownerId) && bot.personaName.equals(personaName)) {
                if (now - bot.lastLeaderChatMs < throttleMs) {
                    return false;
                }
                bot.lastLeaderChatMs = now;
                return true;
            }
        }
        return true;
    }

    public void registerSpawnedBot(Zombie bot,
                                   Player leader,
                                   int slotIndex,
                                   String personaName,
                                   boolean freeModeDefault,
                                   int goldenApples,
                                   int cobwebs,
                                   int xpBottles,
                                   int endStones,
                                   int enderPearls,
                                   long now) {
        Profession assignedProf = workWeb.chooseProfession(slotIndex);
        NullBot data = new NullBot(
                bot.getUniqueId(),
                leader.getUniqueId(),
                personaName,
                assignedProf,
                freeModeDefault,
                goldenApples,
                cobwebs,
                xpBottles,
                endStones,
                enderPearls
        );
        data.squadGroupIndex = (slotIndex % 2 == 0) ? 1 : 2;
        if (!freeModeDefault) {
            data.forcedFollowTickUntilMs = now + FORMATION_HOLD_MS;
            data.state = BotBehaviorState.FOLLOW;
        }
        seedStarterCivilizationResources(data);
        activeBots.put(bot.getUniqueId(), data);

        if (hardcoreMode.isActive()) {
            hardcoreMode.applyToBot(bot, data);
        }
    }

    private void seedStarterCivilizationResources(NullBot data) {
        data.addBackpackItem(Material.COBBLESTONE, 48);
        data.addBackpackItem(Material.OAK_PLANKS, 32);
        data.addBackpackItem(Material.OAK_LOG, 16);
        data.addBackpackItem(Material.RAW_IRON, 12);
        data.addBackpackItem(Material.BREAD, 16);
        if (data.primaryProfession == Profession.RAIDERS) {
            data.addBackpackItem(Material.FLINT_AND_STEEL, 1);
            data.addBackpackItem(Material.TNT, 6);
        }
    }

    public void putBotOnManualStop(NullBot botData, int groupId, Player leader) {
        botData.stopGroupId = groupId;
        botData.currentTargetId = null;
        botData.diggingToBase = false;
        botData.state = BotBehaviorState.MANUAL_STOP;
        botData.recordAction("Остановлен лидером в группе #" + groupId);
        Entity e = Bukkit.getEntity(botData.botId);
        if (e instanceof Zombie z) {
            cancelAppleEating(z, botData);
            z.setAI(false);
            z.setCollidable(false);
            z.setVelocity(new Vector(0, 0, 0));
            lookDirectlyAtOwner(z, leader);
        }
    }

    public int resumeStoppedGroup(UUID ownerId, Integer targetGroupId) {
        int resumed = 0;
        for (NullBot botData : getBotsByOwner(ownerId)) {
            if (!botData.isStopped()) continue;
            if (targetGroupId != null && !targetGroupId.equals(botData.stopGroupId)) continue;
            botData.stopGroupId = null;
            botData.restoreContextAfterInterruption();
            botData.recordAction("Возобновлён лидером из стопа");
            resumed++;
        }
        return resumed;
    }

    public void onLeaderAttackedTarget(UUID leaderId, LivingEntity victim, long now) {
        leaderFocusedTarget.put(leaderId, victim.getUniqueId());
        leaderFocusedTargetUntil.put(leaderId, now + LEADER_COMBAT_FOCUS_TTL_MS);
        assignCombatTargetToSquad(leaderId, victim, "Цель атаки лидера: " + victim.getName(), now);
    }

    public void onBotDamagedByEntity(UUID victimId, LivingEntity attacker, long now) {
        NullBot victimBot = activeBots.get(victimId);
        if (victimBot != null && !victimBot.isStopped() && plugin.canBotAttackEntity(attacker, victimBot.ownerId)) {
            assignCombatTargetToSquad(victimBot.ownerId, attacker, "Атака по бойцу " + victimBot.personaName, now);
        }
    }

    public void recordBotDamage(UUID botId, Zombie botLiving, double finalDamage) {
        NullBot botData = activeBots.get(botId);
        if (botData == null) return;
        botData.recordAction("Получен урон (" + String.format(Locale.ROOT, "%.1f", finalDamage) + ")");
        if (botData.isStopped()) {
            botLiving.setAI(false);
            botLiving.setVelocity(new Vector(0, 0, 0));
        }
    }

    public void assignCombatTargetToSquad(UUID leaderId, LivingEntity target, String reason, long now) {
        if (!plugin.canBotAttackEntity(target, leaderId)) {
            return;
        }
        List<NullBot> fighters = new ArrayList<>();
        for (NullBot botData : getActiveUnstoppedBotsByOwner(leaderId)) {
            if (botData.state != BotBehaviorState.COMBAT) {
                botData.saveContextBeforeInterruption();
            }
            botData.currentTargetId = target.getUniqueId();
            botData.diggingToBase = false;
            botData.state = BotBehaviorState.COMBAT;
            botData.lastBattleMemory = reason;
            botData.recordAction(reason + " (" + target.getName() + ")");
            fighters.add(botData);
        }

        int squadSize = fighters.size();
        for (int i = 0; i < squadSize; i++) {
            NullBot f = fighters.get(i);
            double angle = (2.0 * Math.PI * i) / Math.max(1, squadSize);
            f.combatOrbitAngle = angle;
            f.combatSlotIndex = i;
            f.combatSquadCount = squadSize;
        }

        if (!fighters.isEmpty()) {
            DigitalPacket alert = digitalEncoder.encodeCombatAlert(fighters.get(0), target, reason);
            if (digitalDecoder.isValidPacket(alert)) {
                plugin.sendLeaderFeed(leaderId, fighters.get(0).personaName, digitalDecoder.decodeToRussian(alert), now);
            }
        }
    }

    private LivingEntity resolveLeaderFocusedTarget(UUID leaderId, Zombie bot, long now) {
        Long until = leaderFocusedTargetUntil.get(leaderId);
        UUID focusedId = leaderFocusedTarget.get(leaderId);
        if (until == null || focusedId == null || now > until) {
            leaderFocusedTarget.remove(leaderId);
            leaderFocusedTargetUntil.remove(leaderId);
            return null;
        }
        Entity ent = Bukkit.getEntity(focusedId);
        if (!(ent instanceof LivingEntity living)
                || !plugin.canBotAttackEntity(living, leaderId)
                || !living.getWorld().equals(bot.getWorld())) {
            leaderFocusedTarget.remove(leaderId);
            leaderFocusedTargetUntil.remove(leaderId);
            return null;
        }
        return living;
    }

    public void activateHardcoreMode(Player deadLeader, long now) {
        hardcoreMode.activate(deadLeader, now);
    }

    public void resetHardcoreAll() {
        hardcoreMode.resetAll();
    }

    public String encodeLeaderWordsToDigits(String rawMessage, Integer rowsHint) {
        String lower = rawMessage.trim().toLowerCase(Locale.ROOT);
        int intentCode;
        int profCode;
        int taskCode;
        int param = rowsHint != null ? rowsHint : 1;

        if (containsAny(lower, "вторая команда", "вторую команду", "2 команда", "2-я команда",
                "друга команда", "другу команду", "друга група", "другу групу", "второй отряд", "вторую группу")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.FIGHTERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.GUARD_LEADER);
            param = rowsHint != null ? rowsHint : 2;
        } else if (containsAny(lower, "вы свободны", "свободны", "если что то не так", "если что-то не так", "вольный режим")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.GATHERERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.GUARD_LEADER);
            param = 2;
        } else if (containsAny(lower, "собираемся снова в строй", "в строй", "строй", "собираемся")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.FIGHTERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.GUARD_LEADER);
            param = 1;
        } else if (lower.equals("сделай это") || lower.equals("сделайте это") || lower.equals("ну ты понял") || lower.equals("понял?")) {
            intentCode = digitalDictionary.codeOf("CLARIFY");
            profCode = digitalDictionary.codeForProfession(Profession.BUILDERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.BUILD_BRIDGE);
            param = 0;
        } else if (containsAny(lower, "копайте", "копай", "копать") && !containsAny(lower, "рейдеры", "постройку", "дом")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.BUILDERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.RAID_DIG);
            param = 16;
        } else if (containsAny(lower, "билдеры", "строители", "мост", "укрытие", "проход", "лестниц", "почини", "ремонт")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.BUILDERS);
            CivilTaskKind k = containsAny(lower, "укрытие", "дом", "стена") ? CivilTaskKind.BUILD_SHELTER
                    : containsAny(lower, "проход", "лестниц") ? CivilTaskKind.BUILD_PASSAGE
                    : containsAny(lower, "почини", "ремонт") ? CivilTaskKind.REPAIR_STRUCTURE
                    : CivilTaskKind.BUILD_BRIDGE;
            taskCode = digitalDictionary.codeForTask(k);
            param = 8;
        } else if (containsAny(lower, "рейдеры", "загрифьте", "взорвите", "сломайте", "подожгите", "разберите постройку")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.RAIDERS);
            CivilTaskKind k = containsAny(lower, "взорвите", "tnt", "тнт") ? CivilTaskKind.RAID_TNT
                    : containsAny(lower, "подожгите", "огонь", "подожги") ? CivilTaskKind.RAID_BURN
                    : containsAny(lower, "сломайте", "сломай", "разбери") ? CivilTaskKind.RAID_BREAK
                    : containsAny(lower, "собирайте блоки", "лут", "заберите блоки") ? CivilTaskKind.RAID_LOOT
                    : CivilTaskKind.RAID_GRIEF;
            taskCode = digitalDictionary.codeForTask(k);
            param = 6;
        } else if (containsAny(lower, "добыватели", "добывайте", "собирайте", "убейте зомби", "поохотьтесь")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.GATHERERS);
            CivilTaskKind k = containsAny(lower, "дерев", "бревн", "доск") ? CivilTaskKind.GATHER_WOOD
                    : containsAny(lower, "угол") ? CivilTaskKind.GATHER_COAL
                    : containsAny(lower, "ед", "хлеб") ? CivilTaskKind.GATHER_FOOD
                    : containsAny(lower, "растен", "семен", "пшениц") ? CivilTaskKind.GATHER_CROPS
                    : containsAny(lower, "зомби", "моб") ? CivilTaskKind.GATHER_MOBS
                    : CivilTaskKind.GATHER_IRON;
            taskCode = digitalDictionary.codeForTask(k);
            param = 16;
        } else if (rowsHint != null || containsAny(lower, "стройте", "строй", "стройтесь", "постройтесь", "ряд", "ряды", "ряди")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.FIGHTERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.GUARD_LEADER);
            param = rowsHint != null ? rowsHint : 2;
        } else if (containsAny(lower, "следуйте", "следуй", "идите", "иди", "за мной", "за мною")) {
            intentCode = digitalDictionary.codeOf("COMMAND");
            profCode = digitalDictionary.codeForProfession(Profession.FIGHTERS);
            taskCode = digitalDictionary.codeForTask(CivilTaskKind.GUARD_LEADER);
            param = 1;
        } else {
            return "";
        }

        return String.format(Locale.ROOT, "%d%03d%03d%03d", intentCode, profCode, taskCode, Math.max(0, Math.min(999, param)));
    }

    public void recordLeaderDigits(List<NullBot> ownedBots, String digits) {
        for (NullBot bot : ownedBots) {
            bot.lastHeardLeaderDigits = digits;
            bot.recordAction("Считал цифровой сигнал лидера: " + digits);
        }
    }

    public void sendClarificationSignal(Player leader, String reason) {
        DigitalPacket clarify = digitalEncoder.encodeClarification("NULL_Squad", reason);
        if (digitalDecoder.isValidPacket(clarify)) {
            plugin.sendBotDirect(leader, "<yellow>Уточните, пожалуйста, задачу и объект (мост, укрытие, рейд или добычу).");
        }
    }

    public void startDiggingToBase(UUID ownerId) {
        for (NullBot bot : getBotsByOwner(ownerId)) {
            if (bot.isStopped()) continue;
            bot.saveContextBeforeInterruption();
            bot.currentTargetId = null;
            bot.desiredFormationRows = null;
            bot.activeCivilTask = null;
            bot.diggingToBase = true;
            bot.state = BotBehaviorState.DIGGING;
            bot.recordAction("Начал копать вниз по приказу лидера");
        }
    }

    public int assignTaskToProfession(Player leader,
                                      List<NullBot> ownedBots,
                                      Profession targetProf,
                                      CivilTaskKind kind,
                                      Material mat,
                                      int amount,
                                      boolean deliverToLeader,
                                      String summary) {
        int assigned = 0;
        for (NullBot bot : ownedBots) {
            if (bot.isStopped()) continue;
            if (bot.primaryProfession == targetProf || assigned == 0) {
                bot.saveContextBeforeInterruption();
                bot.diggingToBase = false;
                bot.deniedMaterialsThisCycle.clear();
                bot.activeCivilTask = new CivilTask(kind, true, deliverToLeader, mat, amount, new ArrayList<>());
                bot.recordAction("Получил приказ лидера: " + kind.name());
                assigned++;
            }
        }
        if (assigned == 0) {
            for (NullBot bot : ownedBots) {
                if (bot.isStopped()) continue;
                bot.saveContextBeforeInterruption();
                bot.diggingToBase = false;
                bot.deniedMaterialsThisCycle.clear();
                bot.activeCivilTask = new CivilTask(kind, true, deliverToLeader, mat, amount, new ArrayList<>());
                bot.recordAction("Временно принял приказ: " + kind.name());
                assigned++;
                break;
            }
        }
        DigitalPacket pkt = digitalEncoder.encodeLeaderCommand(leader.getName(), targetProf, kind, mat, amount, summary);
        digitalDecoder.isValidPacket(pkt);
        return assigned;
    }

    public int orderFormationRows(UUID ownerId, int targetRows, long now) {
        int count = 0;
        for (NullBot bot : getBotsByOwner(ownerId)) {
            if (bot.isStopped()) continue;
            bot.currentTargetId = null;
            bot.diggingToBase = false;
            bot.freeMode = false;
            bot.activeCivilTask = null;
            bot.hasSavedContext = false;
            bot.desiredFormationRows = targetRows;
            bot.forcedFollowTickUntilMs = now + FORMATION_HOLD_MS;
            bot.state = BotBehaviorState.FOLLOW;
            bot.recordAction("Построение в строй (" + targetRows + " ряд.)");
            count++;
        }
        return count;
    }

    public int formSecondTeamInFormation(UUID ownerId, int targetRows, long now) {
        List<NullBot> unstopped = getActiveUnstoppedBotsByOwner(ownerId);
        if (unstopped.isEmpty()) {
            return 0;
        }
        List<NullBot> secondTeam = new ArrayList<>();
        for (int i = 0; i < unstopped.size(); i++) {
            NullBot bot = unstopped.get(i);
            if (bot.squadGroupIndex == 2 || (unstopped.size() > 1 && i >= unstopped.size() / 2)) {
                secondTeam.add(bot);
            }
        }
        if (secondTeam.isEmpty()) {
            secondTeam.add(unstopped.get(unstopped.size() - 1));
        }

        int count = 0;
        for (NullBot bot : secondTeam) {
            bot.squadGroupIndex = 2;
            bot.currentTargetId = null;
            bot.diggingToBase = false;
            bot.freeMode = false;
            bot.activeCivilTask = null;
            bot.hasSavedContext = false;
            bot.desiredFormationRows = targetRows;
            bot.forcedFollowTickUntilMs = now + FORMATION_HOLD_MS;
            bot.state = BotBehaviorState.FOLLOW;
            bot.recordAction("Вторая команда вызвана в строй (" + targetRows + " ряд.)");
            count++;
        }
        return count;
    }

    public int orderFollowLeader(UUID ownerId, long now) {
        int count = 0;
        for (NullBot bot : getBotsByOwner(ownerId)) {
            if (bot.isStopped()) continue;
            bot.currentTargetId = null;
            bot.diggingToBase = false;
            bot.freeMode = false;
            bot.activeCivilTask = null;
            bot.hasSavedContext = false;
            bot.desiredFormationRows = null;
            bot.forcedFollowTickUntilMs = now + FORMATION_HOLD_MS;
            bot.state = BotBehaviorState.FOLLOW;
            bot.recordAction("Следует за лидером в строю");
            count++;
        }
        return count;
    }

    public int applyFreeMode(UUID ownerId, boolean enabled, long now) {
        int count = 0;
        for (NullBot bot : getBotsByOwner(ownerId)) {
            if (bot.isStopped()) continue;
            bot.freeMode = enabled;
            bot.diggingToBase = false;
            if (enabled) {
                bot.state = BotBehaviorState.FREE;
                bot.recordAction("Перешёл в свободный режим по приказу лидера");
            } else {
                bot.activeCivilTask = null;
                bot.hasSavedContext = false;
                bot.state = BotBehaviorState.FOLLOW;
                bot.forcedFollowTickUntilMs = now + FORMATION_HOLD_MS;
                bot.recordAction("Вернулся в строй по приказу лидера");
            }
            count++;
        }
        return count;
    }

    public void tickAllBots(long now) {
        if (activeBots.isEmpty()) {
            return;
        }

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

                if (hardcoreMode.isActive()) {
                    hardcoreMode.ensureBotBuffs(bot, data);
                } else {
                    hardcoreMode.restoreNormalHealthIfNeeded(bot, data);
                }

                Player owner = Bukkit.getPlayer(data.ownerId);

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

                if (hasLowDurabilityArmor(bot) && data.xpBottles > 0 && (now - data.lastXpBottleMs >= XP_BOTTLE_COOLDOWN_MS)) {
                    throwXpBottleUnderBot(bot, data, now);
                }

                LivingEntity target = resolveValidTarget(bot, data);
                if (target == null && owner != null && owner.isOnline()) {
                    target = resolveLeaderFocusedTarget(owner.getUniqueId(), bot, now);
                    if (target != null) {
                        if (data.state != BotBehaviorState.COMBAT) {
                            data.saveContextBeforeInterruption();
                        }
                        data.currentTargetId = target.getUniqueId();
                        data.state = BotBehaviorState.COMBAT;
                    }
                }
                if (target == null && hardcoreMode.isActive()) {
                    target = fighterAI.findHostileTarget(bot, data);
                }

                double currentMaxHp = BOT_NORMAL_HP;
                AttributeInstance hpAttr = bot.getAttribute(Attribute.MAX_HEALTH);
                if (hpAttr != null) {
                    currentMaxHp = hpAttr.getValue();
                }
                double healLimit = Math.min(plugin.getBotHealThresholdHp(), currentMaxHp * 0.65);
                boolean wantsApple = bot.getHealth() < healLimit && (now - data.lastAppleFinishedMs >= APPLE_COOLDOWN_MS);
                if ((wantsApple || data.eatingApple) && data.goldenApples > 0) {
                    processAppleEating(bot, target, data, now);
                    continue;
                } else {
                    cancelAppleEating(bot, data);
                }

                if (target != null && plugin.canBotAttackEntity(target, data.ownerId)) {
                    data.currentTargetId = target.getUniqueId();
                    data.diggingToBase = false;
                    data.state = BotBehaviorState.COMBAT;
                    bot.setAI(true);
                    fighterAI.stepCombat(bot, target, data, now);
                    continue;
                } else {
                    if (data.currentTargetId != null || data.state == BotBehaviorState.COMBAT) {
                        data.currentTargetId = null;
                        bot.setTarget(null);
                        workWeb.restoreAfterCombatIfNeeded(data);
                        data.restoreContextAfterInterruption();
                    }
                }

                if (data.diggingToBase) {
                    processDiggingToBase(bot, data, now);
                    continue;
                }

                if (owner != null && owner.isOnline() && !owner.isDead()
                        && data.activeCivilTask != null && data.activeCivilTask.leaderDirected) {
                    stepDirectedCivilTask(bot, owner, data, now);
                    continue;
                }

                if (data.freeMode || owner == null || !owner.isOnline() || owner.isDead()) {
                    data.state = BotBehaviorState.FREE;
                    stepCivilizationAutonomous(bot, owner, data, now);
                    continue;
                }

                bot.setAI(false);
                followOwnerInNeatRows(bot, owner, data, now);

            } catch (Throwable t) {
                plugin.getLogger().warning("Ошибка в tickAllBots для бота " + botId + ": " + t.getMessage());
            }
        }

        long banterInterval = plugin.getSocialBanterIntervalMs();
        if (now - lastSocialBanterMs >= banterInterval) {
            lastSocialBanterMs = now;
            digitalCommunication.triggerAmbientCivilizationExchange(now, banterInterval);
        }
    }

    public Location computeFormationSlot(Location leaderLoc, int index, int totalCount, Integer explicitRows) {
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

        double backDist = plugin.getFormationBackDistance();
        double rowSpacing = plugin.getFormationRowSpacing();
        double colSpacing = plugin.getFormationColSpacing();

        Location slot = leaderLoc.clone()
                .add(back.multiply(backDist + row * rowSpacing))
                .add(right.multiply(centeredCol * colSpacing));

        double groundY = world != null
                ? resolveGroundY(world, slot.getX(), slot.getZ(), leaderLoc.getY())
                : leaderLoc.getY();
        slot.setY(groundY);
        return slot;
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

    public void lookDirectlyAtOwner(Zombie bot, Player owner) {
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

        List<NullBot> squad = getActiveFormationBotsByOwner(data.ownerId);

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

        Location squarePos = computeFormationSlot(leaderLoc, idx, Math.max(1, squad.size()), data.desiredFormationRows);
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

    private List<NullBot> getActiveFormationBotsByOwner(UUID ownerId) {
        List<NullBot> list = new ArrayList<>();
        for (NullBot b : activeBots.values()) {
            if (b.ownerId.equals(ownerId) && !b.isStopped() && !b.freeMode
                    && b.state != BotBehaviorState.COMBAT
                    && b.state != BotBehaviorState.DIGGING
                    && (b.activeCivilTask == null || !b.activeCivilTask.leaderDirected)) {
                list.add(b);
            }
        }
        list.sort(Comparator.comparing(b -> b.botId));
        return list;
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

    private void stepDirectedCivilTask(Zombie bot, Player owner, NullBot data, long now) {
        CivilTask task = data.activeCivilTask;
        if (task == null) {
            followOwnerInNeatRows(bot, owner, data, now);
            return;
        }

        if (task.deliverToLeader && task.isComplete()) {
            boolean delivered = resourceTransfer.deliverTaskItemsToLeader(bot, data, owner, task.focusMaterial, now);
            if (delivered) {
                data.activeCivilTask = null;
                data.recordAction("Доставил ресурсы лидеру");
                data.restoreContextAfterInterruption();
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
            data.activeCivilTask = null;
            data.restoreContextAfterInterruption();
        }
    }

    private void stepCivilizationAutonomous(Zombie bot, Player owner, NullBot data, long now) {
        itemPickup.stepPickup(bot, data);
        digitalCommunication.stepInternalNeedsAndTrade(data, now);

        Profession effective = data.getEffectiveProfession();
        boolean acted = switch (effective) {
            case BUILDERS -> builderAI.stepAutonomous(bot, data, now);
            case RAIDERS -> raiderAI.stepAutonomous(bot, owner, data, now);
            case GATHERERS -> gathererAI.stepAutonomous(data, now);
            case FIGHTERS -> fighterAI.stepPatrol(bot, data, now);
        };

        if (!acted) {
            wanderNaturallyNearAnchor(bot, owner, data, now);
        }
    }

    private void wanderNaturallyNearAnchor(Zombie bot, Player owner, NullBot data, long now) {
        World world = bot.getWorld();
        if (owner != null && owner.isOnline() && owner.getWorld().equals(world)) {
            double distSq = bot.getLocation().distanceSquared(owner.getLocation());
            if (distSq > 28.0 * 28.0) {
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
                    ? owner.getLocation()
                    : bot.getLocation();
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

        ItemStack kirka = plugin.getSavedBotKirka();
        if (bot.getEquipment() != null && kirka != null && !kirka.getType().isAir()) {
            bot.getEquipment().setItemInMainHand(kirka.clone());
        }

        World world = bot.getWorld();
        Block below = bot.getLocation().clone().add(0, -1, 0).getBlock();
        if (below.getType() == Material.BEDROCK || below.getY() <= world.getMinHeight()) {
            data.diggingToBase = false;
            data.restoreContextAfterInterruption();
            restoreSwordToHand(bot, data);
            return;
        }

        if (!below.isPassable() && below.getType() != Material.BEDROCK) {
            bot.swingMainHand();
            below.breakNaturally(kirka);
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
            data.previousMainHand = ChaosNullPlugin.cloneOrNull(bot.getEquipment() != null ? bot.getEquipment().getItemInMainHand() : null);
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
            data.lastAppleFinishedMs = now;

            double maxHp = BOT_NORMAL_HP;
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
            bot.getEquipment().setItemInMainHand(ChaosNullPlugin.cloneOrNull(plugin.getSavedBotSword()));
        }
        data.previousMainHand = null;
    }

    private LivingEntity resolveValidTarget(LivingEntity bot, NullBot data) {
        if (data.currentTargetId == null) {
            return null;
        }
        Entity targetEntity = Bukkit.getEntity(data.currentTargetId);
        if (!(targetEntity instanceof LivingEntity living) || !plugin.canBotAttackEntity(living, data.ownerId)) {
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

    public void cleanupExpiredCobweb(NullBot data, long now) {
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
        ItemStack sword = plugin.getSavedBotSword();
        if (sword != null && !sword.getType().isAir()) {
            String typeName = sword.getType().name();
            if (typeName.contains("NETHERITE")) {
                dmg = 8.0;
            } else if (typeName.contains("DIAMOND")) {
                dmg = 7.0;
            }
            int sharpness = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
            if (sharpness > 0) {
                dmg += 0.5 * sharpness + 0.5;
            }
        }
        return dmg;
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

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }

    public enum BotBehaviorState {
        FOLLOW,
        WATCH_STOP,
        MANUAL_STOP,
        COMBAT,
        DIGGING,
        FREE
    }

    public enum Profession {
        BUILDERS("Билдеры"),
        RAIDERS("Рейдеры"),
        GATHERERS("Добыватели"),
        FIGHTERS("Бойцы");

        public final String russianLabel;

        Profession(String russianLabel) {
            this.russianLabel = russianLabel;
        }
    }

    public enum CivilTaskKind {
        BUILD_BRIDGE,
        BUILD_PASSAGE,
        BUILD_SHELTER,
        REPAIR_STRUCTURE,
        RAID_GRIEF,
        RAID_TNT,
        RAID_BREAK,
        RAID_BURN,
        RAID_DIG,
        RAID_LOOT,
        GATHER_IRON,
        GATHER_WOOD,
        GATHER_COAL,
        GATHER_FOOD,
        GATHER_CROPS,
        GATHER_MOBS,
        GUARD_LEADER
    }

    private enum MessageIntent {
        RESOURCE_REQUEST,
        RESOURCE_GRANT,
        RESOURCE_DENY,
        TRADE_OFFER,
        TRADE_COUNTER,
        TRADE_ACCEPT,
        TRADE_DECLINE,
        LEADER_COMMAND,
        CLARIFY_NEEDED,
        SOCIAL_BANTER,
        COMBAT_ALERT
    }

    private record DigitalPacket(
            String numericCipher,
            MessageIntent intent,
            String senderName,
            String receiverName,
            Profession targetProfession,
            CivilTaskKind taskKind,
            Material material,
            int amount,
            String reason,
            int priority,
            String summaryText
    ) {}

    private record TradeProposal(
            UUID proposerBotId,
            UUID targetBotId,
            Material offerMaterial,
            int offerAmount,
            Material requestMaterial,
            int requestAmount
    ) {}

    public static final class CivilTask {
        public final CivilTaskKind kind;
        public final boolean leaderDirected;
        public final boolean deliverToLeader;
        public final Material focusMaterial;
        public final int targetAmount;
        public final List<Location> plannedSpots;
        public int completedCount;
        public int cursorIndex;

        public CivilTask(CivilTaskKind kind, boolean leaderDirected, boolean deliverToLeader,
                         Material focusMaterial, int targetAmount, List<Location> plannedSpots) {
            this.kind = kind;
            this.leaderDirected = leaderDirected;
            this.deliverToLeader = deliverToLeader;
            this.focusMaterial = focusMaterial;
            this.targetAmount = Math.max(1, targetAmount);
            this.plannedSpots = plannedSpots != null ? plannedSpots : new ArrayList<>();
        }

        public boolean isComplete() {
            return completedCount >= targetAmount;
        }
    }

    public static final class NullBot {
        public final UUID botId;
        public final UUID ownerId;
        public final String personaName;
        public final Profession primaryProfession;
        public final EnumMap<Material, Integer> backpack = new EnumMap<>(Material.class);
        public final Set<Material> deniedMaterialsThisCycle = new HashSet<>();
        public final Deque<String> actionHistory = new ArrayDeque<>(12);
        public final List<String> wishlist = new ArrayList<>(List.of("Железо", "Тотем", "Золотые яблоки", "Обсидиан"));

        public int goldenApples;
        public int cobwebs;
        public int xpBottles;
        public int endStones;
        public int enderPearls;

        public int squadGroupIndex = 1;
        public boolean freeMode;
        public Integer stopGroupId;
        public Integer desiredFormationRows;
        public boolean diggingToBase;
        public long forcedFollowTickUntilMs;
        public String lastHeardLeaderDigits = "";

        public BotBehaviorState savedStateBeforeInterruption;
        public CivilTask savedTaskBeforeInterruption;
        public boolean savedFreeModeBeforeInterruption;
        public boolean hasSavedContext;

        public double combatOrbitAngle = 0.0;
        public int combatSlotIndex = 0;
        public int combatSquadCount = 1;

        public boolean eatingApple;
        public long appleEatStartMs;
        public long lastAppleEffectMs;
        public long lastAppleFinishedMs;
        public ItemStack previousMainHand;

        public long lastCobwebMs;
        public long cobwebExpireMs;
        public Location placedCobwebLoc;

        public long lastXpBottleMs;
        public long lastEndStoneMs;
        public long lastPearlMs;
        public long lastDigMs;
        public long lastWorkStepMs;
        public long lastRequestMs;
        public long lastTradeMs;
        public long lastLeaderChatMs;
        public long lastSocialChatMs;

        public UUID currentTargetId;
        public long lastAttackMs;
        public BotBehaviorState state;
        public Profession temporaryProfession;
        public CivilTask activeCivilTask;
        public TradeProposal pendingTradeOffer;
        public long pendingTradeExpiresMs;
        public Location wanderTarget;
        public long wanderDeadlineMs;
        public String lastBattleMemory = "Последняя стычка прошла в напряжении";
        public boolean hardcoreApplied;

        public NullBot(UUID botId, UUID ownerId, String personaName, Profession primaryProfession, boolean freeMode,
                       int goldenApples, int cobwebs, int xpBottles, int endStones, int enderPearls) {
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
        }

        public boolean isStopped() {
            return stopGroupId != null;
        }

        public Profession getEffectiveProfession() {
            return temporaryProfession != null ? temporaryProfession : primaryProfession;
        }

        public void saveContextBeforeInterruption() {
            if (hasSavedContext) {
                return;
            }
            this.savedStateBeforeInterruption = this.state;
            this.savedTaskBeforeInterruption = this.activeCivilTask;
            this.savedFreeModeBeforeInterruption = this.freeMode;
            this.hasSavedContext = true;
        }

        public void restoreContextAfterInterruption() {
            if (!hasSavedContext) {
                this.state = this.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW;
                return;
            }
            this.freeMode = this.savedFreeModeBeforeInterruption;
            if (this.savedTaskBeforeInterruption != null && !this.savedTaskBeforeInterruption.isComplete()) {
                this.activeCivilTask = this.savedTaskBeforeInterruption;
            }
            this.state = (this.savedStateBeforeInterruption != null && this.savedStateBeforeInterruption != BotBehaviorState.COMBAT)
                    ? this.savedStateBeforeInterruption
                    : (this.freeMode ? BotBehaviorState.FREE : BotBehaviorState.FOLLOW);
            this.savedStateBeforeInterruption = null;
            this.savedTaskBeforeInterruption = null;
            this.hasSavedContext = false;
        }

        public void recordAction(String entry) {
            if (entry == null || entry.isBlank()) return;
            if (actionHistory.size() >= 12) {
                actionHistory.pollFirst();
            }
            actionHistory.addLast(entry);
        }

        public int getItemCount(Material material) {
            if (material == null) return 0;
            return switch (material) {
                case GOLDEN_APPLE -> goldenApples;
                case COBWEB -> cobwebs;
                case EXPERIENCE_BOTTLE -> xpBottles;
                case END_STONE -> endStones;
                case ENDER_PEARL -> enderPearls;
                default -> backpack.getOrDefault(material, 0);
            };
        }

        public int getReservedCount(Material material) {
            if (material == null) return 0;
            int total = getItemCount(material);
            return Math.max(0, total / 4);
        }

        public int getAvailableToShare(Material material) {
            return Math.max(0, getItemCount(material) - getReservedCount(material));
        }

        public int usedBackpackStacks() {
            int stacks = 0;
            for (int count : backpack.values()) {
                if (count > 0) {
                    stacks += (int) Math.ceil(count / 64.0);
                }
            }
            return stacks;
        }

        public boolean addBackpackItem(Material material, int amount) {
            if (material == null || material.isAir() || amount <= 0) return false;
            switch (material) {
                case GOLDEN_APPLE -> {
                    goldenApples += amount;
                    return true;
                }
                case COBWEB -> {
                    cobwebs += amount;
                    return true;
                }
                case EXPERIENCE_BOTTLE -> {
                    xpBottles += amount;
                    return true;
                }
                case END_STONE -> {
                    endStones += amount;
                    return true;
                }
                case ENDER_PEARL -> {
                    enderPearls += amount;
                    return true;
                }
                default -> {
                    int current = backpack.getOrDefault(material, 0);
                    backpack.put(material, current + amount);
                    return true;
                }
            }
        }

        public boolean removeItem(Material material, int amount) {
            if (material == null || amount <= 0) return false;
            switch (material) {
                case GOLDEN_APPLE -> {
                    if (goldenApples < amount) return false;
                    goldenApples -= amount;
                    return true;
                }
                case COBWEB -> {
                    if (cobwebs < amount) return false;
                    cobwebs -= amount;
                    return true;
                }
                case EXPERIENCE_BOTTLE -> {
                    if (xpBottles < amount) return false;
                    xpBottles -= amount;
                    return true;
                }
                case END_STONE -> {
                    if (endStones < amount) return false;
                    endStones -= amount;
                    return true;
                }
                case ENDER_PEARL -> {
                    if (enderPearls < amount) return false;
                    enderPearls -= amount;
                    return true;
                }
                default -> {
                    int current = backpack.getOrDefault(material, 0);
                    if (current < amount) return false;
                    int next = current - amount;
                    if (next <= 0) {
                        backpack.remove(material);
                    } else {
                        backpack.put(material, next);
                    }
                    return true;
                }
            }
        }
    }

    private static final class DigitalDictionary {
        private final Map<String, Integer> tokenToCode = new LinkedHashMap<>();
        private final Map<Integer, String> codeToToken = new HashMap<>();

        DigitalDictionary() {
            register(101, "NULL_EMPIRE");
            register(102, "LEADER");
            register(103, "ALLY");
            register(104, "ENEMY");
            register(105, "VOID");

            register(201, "BUILDERS");
            register(202, "RAIDERS");
            register(203, "GATHERERS");
            register(204, "FIGHTERS");

            register(301, "REQUEST");
            register(302, "GRANT");
            register(303, "DENY");
            register(304, "TRADE_OFFER");
            register(305, "TRADE_COUNTER");
            register(306, "TRADE_ACCEPT");
            register(307, "TRADE_DECLINE");
            register(308, "COMMAND");
            register(309, "CLARIFY");
            register(310, "BANTER");
            register(311, "COMBAT");

            register(401, "BUILD_BRIDGE");
            register(402, "BUILD_PASSAGE");
            register(403, "BUILD_SHELTER");
            register(404, "REPAIR_STRUCTURE");
            register(405, "RAID_GRIEF");
            register(406, "RAID_TNT");
            register(407, "RAID_BREAK");
            register(408, "RAID_BURN");
            register(409, "RAID_DIG");
            register(410, "RAID_LOOT");
            register(411, "GATHER_IRON");
            register(412, "GATHER_WOOD");
            register(413, "GATHER_COAL");
            register(414, "GATHER_FOOD");
            register(415, "GATHER_CROPS");
            register(416, "GATHER_MOBS");
            register(417, "GUARD_LEADER");

            register(501, "COBBLESTONE");
            register(502, "OAK_PLANKS");
            register(503, "OAK_LOG");
            register(504, "RAW_IRON");
            register(505, "IRON_INGOT");
            register(506, "COAL");
            register(507, "BREAD");
            register(508, "GOLDEN_APPLE");
            register(509, "COBWEB");
            register(510, "EXPERIENCE_BOTTLE");
            register(511, "END_STONE");
            register(512, "ENDER_PEARL");
            register(513, "TNT");
            register(514, "FLINT_AND_STEEL");
            register(515, "WHEAT_SEEDS");
            register(516, "ROTTEN_FLESH");
            register(517, "BONE");
        }

        private void register(int code, String token) {
            tokenToCode.put(token, code);
            codeToToken.put(code, token);
        }

        int codeOf(String token) {
            return tokenToCode.getOrDefault(token, 999);
        }

        int codeForMaterial(Material mat) {
            if (mat == null) return codeOf("COBBLESTONE");
            return switch (mat) {
                case COBBLESTONE -> 501;
                case OAK_PLANKS -> 502;
                case OAK_LOG -> 503;
                case RAW_IRON -> 504;
                case IRON_INGOT -> 505;
                case COAL -> 506;
                case BREAD -> 507;
                case GOLDEN_APPLE -> 508;
                case COBWEB -> 509;
                case EXPERIENCE_BOTTLE -> 510;
                case END_STONE -> 511;
                case ENDER_PEARL -> 512;
                case TNT -> 513;
                case FLINT_AND_STEEL -> 514;
                case WHEAT_SEEDS -> 515;
                case ROTTEN_FLESH -> 516;
                case BONE -> 517;
                default -> 501;
            };
        }

        int codeForProfession(Profession prof) {
            if (prof == null) return 203;
            return switch (prof) {
                case BUILDERS -> 201;
                case RAIDERS -> 202;
                case GATHERERS -> 203;
                case FIGHTERS -> 204;
            };
        }

        int codeForTask(CivilTaskKind kind) {
            if (kind == null) return 411;
            return switch (kind) {
                case BUILD_BRIDGE -> 401;
                case BUILD_PASSAGE -> 402;
                case BUILD_SHELTER -> 403;
                case REPAIR_STRUCTURE -> 404;
                case RAID_GRIEF -> 405;
                case RAID_TNT -> 406;
                case RAID_BREAK -> 407;
                case RAID_BURN -> 408;
                case RAID_DIG -> 409;
                case RAID_LOOT -> 410;
                case GATHER_IRON -> 411;
                case GATHER_WOOD -> 412;
                case GATHER_COAL -> 413;
                case GATHER_FOOD -> 414;
                case GATHER_CROPS -> 415;
                case GATHER_MOBS -> 416;
                case GUARD_LEADER -> 417;
            };
        }
    }

    private static final class DigitalEncoder {
        private final DigitalDictionary dict;

        DigitalEncoder(DigitalDictionary dict) {
            this.dict = dict;
        }

        DigitalPacket encodeResourceRequest(NullBot sender, NullBot receiver, Material mat, int amount, String reason, int priority) {
            int intentCode = dict.codeOf("REQUEST");
            int matCode = dict.codeForMaterial(mat);
            int profCode = dict.codeForProfession(sender.getEffectiveProfession());
            int prio = Math.max(1, Math.min(5, priority));
            int clampedAmt = Math.max(1, Math.min(999, amount));
            String cipher = String.format(Locale.ROOT, "%d%03d%03d%03d%d", intentCode, profCode, matCode, clampedAmt, prio);
            String summary = "запрашивает " + clampedAmt + "x " + formatMaterialName(mat) + " (" + reason + ")";
            return new DigitalPacket(cipher, MessageIntent.RESOURCE_REQUEST, sender.personaName, receiver.personaName,
                    sender.getEffectiveProfession(), null, mat, clampedAmt, reason, prio, summary);
        }

        DigitalPacket encodeResourceDecision(NullBot sender, NullBot receiver, Material mat, int grantedAmount, boolean accepted) {
            int intentCode = dict.codeOf(accepted ? "GRANT" : "DENY");
            int matCode = dict.codeForMaterial(mat);
            int clampedAmt = Math.max(0, Math.min(999, grantedAmount));
            String cipher = String.format(Locale.ROOT, "%d%03d%03d", intentCode, matCode, clampedAmt);
            String summary = accepted
                    ? "передал " + clampedAmt + "x " + formatMaterialName(mat) + " -> " + receiver.personaName
                    : "отказал в выдаче " + formatMaterialName(mat) + " для " + receiver.personaName;
            return new DigitalPacket(cipher, accepted ? MessageIntent.RESOURCE_GRANT : MessageIntent.RESOURCE_DENY,
                    sender.personaName, receiver.personaName, sender.getEffectiveProfession(), null,
                    mat, clampedAmt, accepted ? "Поделился из запасов" : "Бережёт резерв", 2, summary);
        }

        DigitalPacket encodeTradeOffer(NullBot proposer, NullBot target, Material offerMat, int offerAmt, Material reqMat, int reqAmt, boolean isCounter) {
            int code = dict.codeOf(isCounter ? "TRADE_COUNTER" : "TRADE_OFFER");
            String cipher = String.format(Locale.ROOT, "%d%03d%02d%03d%02d",
                    code,
                    dict.codeForMaterial(offerMat), Math.min(99, Math.max(1, offerAmt)),
                    dict.codeForMaterial(reqMat), Math.min(99, Math.max(1, reqAmt)));
            String prefix = isCounter ? "встречное предложение обмена: " : "предлагает обмен: ";
            String summary = prefix + offerAmt + "x " + formatMaterialName(offerMat)
                    + " на " + reqAmt + "x " + formatMaterialName(reqMat) + " (" + target.personaName + ")";
            return new DigitalPacket(cipher, isCounter ? MessageIntent.TRADE_COUNTER : MessageIntent.TRADE_OFFER,
                    proposer.personaName, target.personaName, proposer.getEffectiveProfession(), null,
                    offerMat, offerAmt, isCounter ? "Встречный бартер" : "Бартер", 2, summary);
        }

        DigitalPacket encodeTradeResult(NullBot actor, NullBot partner, boolean accepted, String detail) {
            String cipher = String.valueOf(dict.codeOf(accepted ? "TRADE_ACCEPT" : "TRADE_DECLINE"))
                    + String.format(Locale.ROOT, "%03d", Math.abs(detail.hashCode() % 900 + 100));
            return new DigitalPacket(cipher, accepted ? MessageIntent.TRADE_ACCEPT : MessageIntent.TRADE_DECLINE,
                    actor.personaName, partner.personaName, actor.getEffectiveProfession(), null,
                    null, 0, detail, 2, detail);
        }

        DigitalPacket encodeLeaderCommand(String leaderName, Profession targetProf, CivilTaskKind taskKind, Material mat, int amount, String rawSummary) {
            String cipher = String.format(Locale.ROOT, "%d%03d%03d%03d",
                    dict.codeOf("COMMAND"),
                    dict.codeForProfession(targetProf),
                    dict.codeForTask(taskKind),
                    Math.max(1, Math.min(999, amount)));
            return new DigitalPacket(cipher, MessageIntent.LEADER_COMMAND, leaderName, "NULL_FACTION",
                    targetProf, taskKind, mat, amount, rawSummary, 5, rawSummary);
        }

        DigitalPacket encodeClarification(String botName, String reason) {
            String cipher = String.valueOf(dict.codeOf("CLARIFY"))
                    + String.format(Locale.ROOT, "%03d", Math.abs(reason.hashCode() % 900 + 100));
            return new DigitalPacket(cipher, MessageIntent.CLARIFY_NEEDED, botName, "LEADER",
                    null, null, null, 0, reason, 4, "уточняет приказ: " + reason);
        }

        DigitalPacket encodeCombatAlert(NullBot bot, LivingEntity target, String reason) {
            String cipher = String.valueOf(dict.codeOf("COMBAT"))
                    + String.format(Locale.ROOT, "%03d", Math.abs(target.getUniqueId().hashCode() % 900 + 100));
            return new DigitalPacket(cipher, MessageIntent.COMBAT_ALERT, bot.personaName, "SQUAD",
                    bot.getEffectiveProfession(), null, null, 0, reason, 4,
                    "боевой режим по цели " + target.getName() + " (" + reason + ")");
        }

        DigitalPacket encodeSocialBanter(NullBot speaker, String text) {
            String cipher = String.valueOf(dict.codeOf("BANTER"))
                    + String.format(Locale.ROOT, "%04d", Math.abs((speaker.personaName + text).hashCode() % 9000 + 1000));
            return new DigitalPacket(cipher, MessageIntent.SOCIAL_BANTER, speaker.personaName, "SQUAD",
                    speaker.getEffectiveProfession(), null, null, 0, text, 1, text);
        }

        static String formatMaterialName(Material mat) {
            if (mat == null) return "ресурсы";
            return switch (mat) {
                case COBBLESTONE -> "булыжник";
                case OAK_PLANKS -> "доски";
                case OAK_LOG -> "бревна";
                case RAW_IRON -> "сырое железо";
                case IRON_INGOT -> "железо";
                case COAL -> "уголь";
                case BREAD -> "хлеб";
                case GOLDEN_APPLE -> "золотые яблоки";
                case COBWEB -> "паутина";
                case EXPERIENCE_BOTTLE -> "пузырьки опыта";
                case END_STONE -> "эндерняк";
                case ENDER_PEARL -> "эндер-перлы";
                case TNT -> "TNT";
                case FLINT_AND_STEEL -> "огниво";
                case WHEAT_SEEDS -> "семена";
                case ROTTEN_FLESH -> "гнилая плоть";
                case BONE -> "кости";
                default -> mat.name().toLowerCase(Locale.ROOT);
            };
        }
    }

    private static final class DigitalDecoder {
        private final DigitalDictionary dict;

        DigitalDecoder(DigitalDictionary dict) {
            this.dict = dict;
        }

        boolean isValidPacket(DigitalPacket packet) {
            if (packet == null || packet.numericCipher() == null || packet.numericCipher().length() < 4) {
                return false;
            }
            for (int i = 0; i < packet.numericCipher().length(); i++) {
                if (!Character.isDigit(packet.numericCipher().charAt(i))) {
                    return false;
                }
            }
            return packet.intent() != null;
        }

        String decodeToRussian(DigitalPacket packet) {
            if (!isValidPacket(packet)) {
                return "некорректное цифровое сообщение";
            }
            return packet.summaryText();
        }
    }

    private final class ResourceTransfer {
        int decideGrantAmount(NullBot giver, Material mat, int requestedAmount) {
            int available = giver.getAvailableToShare(mat);
            if (available <= 0) {
                return 0;
            }
            double giverRatio = (double) available / Math.max(1, giver.getItemCount(mat) + 8);
            int grant;
            if (giverRatio >= 0.65) {
                grant = requestedAmount;
            } else if (giverRatio >= 0.40) {
                grant = Math.max(1, requestedAmount / 2);
            } else if (giverRatio >= 0.20) {
                grant = Math.max(1, requestedAmount / 4);
            } else if (available >= 2) {
                grant = 1;
            } else {
                grant = 0;
            }
            return Math.min(available, Math.min(requestedAmount, grant));
        }

        boolean transferBetweenBots(NullBot giver, NullBot receiver, Material mat, int amount) {
            if (giver == null || receiver == null || mat == null || amount <= 0) return false;
            if (giver.getAvailableToShare(mat) < amount) return false;
            if (!giver.removeItem(mat, amount)) return false;
            if (!receiver.addBackpackItem(mat, amount)) {
                giver.addBackpackItem(mat, amount);
                return false;
            }
            giver.recordAction("Передал " + amount + "x " + mat.name() + " -> " + receiver.personaName);
            receiver.recordAction("Получил " + amount + "x " + mat.name() + " от " + giver.personaName);
            return true;
        }

        boolean deliverTaskItemsToLeader(Zombie bot, NullBot data, Player leader, Material focusMaterial, long now) {
            if (leader == null || !leader.isOnline() || !leader.getWorld().equals(bot.getWorld())) {
                return false;
            }
            double distSq = bot.getLocation().distanceSquared(leader.getLocation());
            if (distSq > 9.0) {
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
            if (count <= 0) {
                return true;
            }
            int giveAmt = Math.min(64, count);
            if (!data.removeItem(toGive, giveAmt)) {
                return false;
            }
            ItemStack stack = new ItemStack(toGive, giveAmt);
            var overflow = leader.getInventory().addItem(stack);
            if (!overflow.isEmpty()) {
                overflow.values().forEach(rem -> leader.getWorld().dropItemNaturally(leader.getLocation(), rem));
            }
            plugin.sendLeaderFeed(data.ownerId, data.personaName, "принёс лидеру " + giveAmt + "x " + DigitalEncoder.formatMaterialName(toGive) + ".", now);
            return true;
        }
    }

    private final class BotTrading {
        private final ResourceTransfer transfer;

        BotTrading(ResourceTransfer transfer) {
            this.transfer = transfer;
        }

        void evaluateAndExecuteTrade(NullBot proposer, NullBot responder, TradeProposal proposal, long now) {
            if (proposer == null || responder == null || proposal == null || transfer == null) return;

            if (proposer.pendingTradeOffer != null && now > proposer.pendingTradeExpiresMs) {
                proposer.pendingTradeOffer = null;
            }
            if (responder.pendingTradeOffer != null && now > responder.pendingTradeExpiresMs) {
                responder.pendingTradeOffer = null;
            }

            proposer.pendingTradeOffer = proposal;
            proposer.pendingTradeExpiresMs = now + 8_000L;

            if (proposer.getItemCount(proposal.offerMaterial()) < proposal.offerAmount()) {
                proposer.pendingTradeOffer = null;
                return;
            }

            int responderHasReq = responder.getItemCount(proposal.requestMaterial());
            boolean responderNeedsOffer = responder.getItemCount(proposal.offerMaterial()) < 24;
            boolean responderCanSpareReq = responderHasReq >= proposal.requestAmount() + 4;

            if (responderNeedsOffer && responderCanSpareReq) {
                if (executeAtomicSwap(proposer, responder, proposal.offerMaterial(), proposal.offerAmount(),
                        proposal.requestMaterial(), proposal.requestAmount())) {
                    proposer.pendingTradeOffer = null;
                    responder.pendingTradeOffer = null;
                    DigitalPacket accept = digitalEncoder.encodeTradeResult(responder, proposer, true,
                            "обменялись: " + proposal.offerAmount() + "x " + DigitalEncoder.formatMaterialName(proposal.offerMaterial())
                                    + " <-> " + proposal.requestAmount() + "x " + DigitalEncoder.formatMaterialName(proposal.requestMaterial()));
                    plugin.sendLeaderFeed(responder.ownerId, responder.personaName, digitalDecoder.decodeToRussian(accept), now);
                }
                return;
            }

            Material counterWant = findMaterialProposerCanGive(proposer, proposal.offerMaterial());
            if (counterWant != null && responder.getAvailableToShare(counterWant) >= 4 && responderNeedsOffer) {
                int counterOfferAmt = Math.min(6, responder.getAvailableToShare(counterWant));
                int proposerAskAmt = Math.min(proposal.offerAmount(), proposer.getAvailableToShare(proposal.offerMaterial()));
                if (counterOfferAmt > 0 && proposerAskAmt > 0) {
                    DigitalPacket counterPkt = digitalEncoder.encodeTradeOffer(
                            responder, proposer, counterWant, counterOfferAmt, proposal.offerMaterial(), proposerAskAmt, true);
                    if (digitalDecoder.isValidPacket(counterPkt)
                            && executeAtomicSwap(responder, proposer, counterWant, counterOfferAmt, proposal.offerMaterial(), proposerAskAmt)) {
                        proposer.pendingTradeOffer = null;
                        responder.pendingTradeOffer = null;
                        plugin.sendLeaderFeed(responder.ownerId, responder.personaName, "встречный обмен принят: " + counterOfferAmt + "x "
                                + DigitalEncoder.formatMaterialName(counterWant) + " на " + proposerAskAmt + "x "
                                + DigitalEncoder.formatMaterialName(proposal.offerMaterial()) + " с " + proposer.personaName + ".", now);
                        return;
                    }
                }
            }

            proposer.pendingTradeOffer = null;
            responder.pendingTradeOffer = null;
            DigitalPacket decline = digitalEncoder.encodeTradeResult(responder, proposer, false,
                    "отклонил обмен с " + proposer.personaName + " (недостаточно свободного ресурса "
                            + DigitalEncoder.formatMaterialName(proposal.requestMaterial()) + ")");
            if (digitalDecoder.isValidPacket(decline)) {
                proposer.recordAction("Обмен отклонён: " + proposal.offerMaterial().name());
            }
        }

        private Material findMaterialProposerCanGive(NullBot proposer, Material exclude) {
            for (Map.Entry<Material, Integer> entry : proposer.backpack.entrySet()) {
                if (entry.getKey() != exclude && entry.getValue() >= 6) {
                    return entry.getKey();
                }
            }
            return null;
        }

        private boolean executeAtomicSwap(NullBot giveA, NullBot giveB,
                                          Material matA, int amtA,
                                          Material matB, int amtB) {
            if (amtA <= 0 || amtB <= 0) return false;
            if (giveA.getItemCount(matA) < amtA || giveB.getItemCount(matB) < amtB) {
                return false;
            }
            boolean removedA = giveA.removeItem(matA, amtA);
            boolean removedB = giveB.removeItem(matB, amtB);
            if (!removedA || !removedB) {
                if (removedA) giveA.addBackpackItem(matA, amtA);
                if (removedB) giveB.addBackpackItem(matB, amtB);
                return false;
            }
            boolean addedToB = giveB.addBackpackItem(matA, amtA);
            boolean addedToA = giveA.addBackpackItem(matB, amtB);
            if (!addedToB || !addedToA) {
                if (addedToB) giveB.removeItem(matA, amtA);
                if (addedToA) giveA.removeItem(matB, amtB);
                giveA.addBackpackItem(matA, amtA);
                giveB.addBackpackItem(matB, amtB);
                return false;
            }
            giveA.recordAction("Обмен: отдал " + amtA + "x " + matA.name() + ", получил " + amtB + "x " + matB.name());
            giveB.recordAction("Обмен: отдал " + amtB + "x " + matB.name() + ", получил " + amtA + "x " + matA.name());
            return true;
        }
    }

    private final class ItemPickup {
        void stepPickup(Zombie bot, NullBot data) {
            if (data.usedBackpackStacks() >= 20) {
                return;
            }
            World world = bot.getWorld();
            Item nearest = null;
            double bestDistSq = 16.0;

            for (Entity entity : world.getNearbyEntities(bot.getLocation(), 4.0, 2.5, 4.0)) {
                if (!(entity instanceof Item itemEntity) || !itemEntity.isValid() || itemEntity.isDead()) {
                    continue;
                }
                Material mat = itemEntity.getItemStack().getType();
                if (!isUsefulMaterial(data, mat)) {
                    continue;
                }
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
                case BUILDERS -> mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS
                        || mat == Material.OAK_LOG || mat == Material.END_STONE;
                case RAIDERS -> mat == Material.TNT || mat == Material.FLINT_AND_STEEL
                        || mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS || mat == Material.OAK_LOG;
                case GATHERERS -> mat == Material.RAW_IRON || mat == Material.IRON_INGOT || mat == Material.COAL
                        || mat == Material.OAK_LOG || mat == Material.OAK_PLANKS || mat == Material.BREAD
                        || mat == Material.WHEAT_SEEDS || mat == Material.ROTTEN_FLESH || mat == Material.BONE
                        || mat == Material.COBBLESTONE;
                case FIGHTERS -> mat == Material.GOLDEN_APPLE || mat == Material.COBWEB
                        || mat == Material.ENDER_PEARL || mat == Material.EXPERIENCE_BOTTLE || mat == Material.END_STONE;
            };
        }
    }

    private static final class WorkWeb {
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
            if (totalWeight() <= 0) {
                weights.put(Profession.GATHERERS, 1);
            }
        }

        void saveWeightsToConfig(FileConfiguration cfg) {
            cfg.set("work-web.professions.builders", weights.getOrDefault(Profession.BUILDERS, 2));
            cfg.set("work-web.professions.raiders", weights.getOrDefault(Profession.RAIDERS, 2));
            cfg.set("work-web.professions.gatherers", weights.getOrDefault(Profession.GATHERERS, 4));
            cfg.set("work-web.professions.fighters", weights.getOrDefault(Profession.FIGHTERS, 4));
        }

        private int totalWeight() {
            int sum = 0;
            for (int v : weights.values()) {
                sum += Math.max(0, v);
            }
            return sum;
        }

        Profession chooseProfession(int slotIndex) {
            int total = totalWeight();
            if (total <= 0) return Profession.GATHERERS;
            int pick = Math.floorMod(slotIndex, total);
            int acc = 0;
            for (Profession prof : Profession.values()) {
                acc += Math.max(0, weights.getOrDefault(prof, 0));
                if (pick < acc) {
                    return prof;
                }
            }
            return Profession.GATHERERS;
        }

        void restoreAfterCombatIfNeeded(NullBot bot) {
            if (bot.temporaryProfession != null && bot.currentTargetId == null) {
                bot.temporaryProfession = null;
                bot.recordAction("Вернулся к профессии " + bot.primaryProfession.russianLabel);
            }
        }
    }

    private final class BuilderAI {
        boolean stepAutonomous(Zombie bot, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_200L) {
                return true;
            }
            data.lastWorkStepMs = now;
            Material blockMat = pickBuilderMaterial(data);
            if (blockMat == null) {
                digitalCommunication.requestMissingResource(data, Material.COBBLESTONE, 24, "нужны блоки для постройки", 3, now);
                return false;
            }
            Block front = bot.getLocation().clone().add(bot.getLocation().getDirection().setY(0).normalize().multiply(2.0)).getBlock();
            Block under = front.getRelative(0, -1, 0);
            if (under.isPassable() && !under.isLiquid() && data.removeItem(blockMat, 1)) {
                under.setType(blockMat, false);
                bot.swingMainHand();
                data.recordAction("Поставил блок " + blockMat.name());
                return true;
            }
            return false;
        }

        boolean stepBuild(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                plugin.sendLeaderFeed(data.ownerId, data.personaName, "завершил строительство.", now);
                return false;
            }
            if (now - data.lastWorkStepMs < 900L) {
                return true;
            }
            data.lastWorkStepMs = now;

            Material blockMat = pickBuilderMaterial(data);
            if (blockMat == null) {
                if (!data.deniedMaterialsThisCycle.contains(Material.COBBLESTONE)) {
                    digitalCommunication.requestMissingResource(data, Material.COBBLESTONE, 32, "нехватка блоков на стройке", 4, now);
                }
                if (pickBuilderMaterial(data) == null) {
                    return true;
                }
                blockMat = pickBuilderMaterial(data);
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
                    block.setType(blockMat, false);
                    bot.swingMainHand();
                    task.completedCount++;
                    data.recordAction("Построил фрагмент (" + task.completedCount + "/" + task.targetAmount + ")");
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

    private final class RaiderAI {
        boolean stepAutonomous(Zombie bot, Player owner, NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_600L) {
                return true;
            }
            data.lastWorkStepMs = now;
            Block candidate = findBreakableBlockNearby(bot, owner, 3);
            if (candidate != null && !isProtectedNearLeader(candidate.getLocation(), owner)) {
                bot.swingMainHand();
                candidate.breakNaturally(plugin.getSavedBotKirka());
                data.addBackpackItem(candidate.getType(), 1);
                data.recordAction("Разобрал блок " + candidate.getType().name());
                return true;
            }
            return false;
        }

        boolean stepRaid(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                plugin.sendLeaderFeed(data.ownerId, data.personaName, "рейдерская задача выполнена.", now);
                return false;
            }
            if (now - data.lastWorkStepMs < 1_000L) {
                return true;
            }
            data.lastWorkStepMs = now;

            Block targetBlock = findBreakableBlockNearby(bot, owner, 5);
            if (targetBlock == null) {
                wanderNaturallyNearAnchor(bot, owner, data, now);
                Location anchor = owner != null ? owner.getLocation() : bot.getLocation();
                if (bot.getLocation().distanceSquared(anchor) > 400.0) {
                    task.completedCount = task.targetAmount;
                }
                return true;
            }

            if (isProtectedNearLeader(targetBlock.getLocation(), owner)) {
                return true;
            }

            if (bot.getLocation().distanceSquared(targetBlock.getLocation()) > 16.0) {
                bot.setAI(true);
                moveBotToward(bot, targetBlock.getLocation(), 0.32);
                return true;
            }

            switch (task.kind) {
                case RAID_BURN -> {
                    if (!plugin.isAllowFireRaiding()) {
                        plugin.sendLeaderFeed(data.ownerId, data.personaName, "поджог отключён настройками сервера.", now);
                        task.completedCount = task.targetAmount;
                        return false;
                    }
                    Block above = targetBlock.getRelative(0, 1, 0);
                    if (above.isPassable() && data.getItemCount(Material.FLINT_AND_STEEL) > 0) {
                        above.setType(Material.FIRE);
                        bot.swingMainHand();
                        task.completedCount++;
                    }
                }
                case RAID_TNT -> {
                    if (!plugin.isAllowTntRaiding()) {
                        plugin.sendLeaderFeed(data.ownerId, data.personaName, "использование TNT отключено настройками сервера.", now);
                        task.completedCount = task.targetAmount;
                        return false;
                    }
                    if (data.removeItem(Material.TNT, 1)) {
                        World w = bot.getWorld();
                        TNTPrimed primed = w.spawn(targetBlock.getLocation().add(0.5, 1.0, 0.5), TNTPrimed.class);
                        primed.setFuseTicks(60);
                        primed.setSource(bot);
                        task.completedCount++;
                    } else {
                        digitalCommunication.requestMissingResource(data, Material.TNT, 4, "нужен TNT для рейда", 4, now);
                    }
                }
                default -> {
                    targetBlock.breakNaturally(plugin.getSavedBotKirka());
                    bot.swingMainHand();
                    if (task.kind == CivilTaskKind.RAID_LOOT) {
                        data.addBackpackItem(targetBlock.getType(), 1);
                    }
                    task.completedCount++;
                }
            }
            return true;
        }

        private Block findBreakableBlockNearby(Zombie bot, Player owner, int radius) {
            World world = bot.getWorld();
            Location center = bot.getLocation();
            int bx = center.getBlockX();
            int by = center.getBlockY();
            int bz = center.getBlockZ();

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -1; dy <= 2; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        Block b = world.getBlockAt(bx + dx, by + dy, bz + dz);
                        Material type = b.getType();
                        if (type == Material.AIR || type == Material.BEDROCK || type == Material.WATER || type == Material.LAVA) {
                            continue;
                        }
                        if (Tag.PLANKS.isTagged(type) || Tag.LOGS.isTagged(type) || type == Material.COBBLESTONE || type == Material.STONE) {
                            if (!isProtectedNearLeader(b.getLocation(), owner)) {
                                return b;
                            }
                        }
                    }
                }
            }
            return null;
        }

        private boolean isProtectedNearLeader(Location loc, Player owner) {
            if (owner == null || !owner.isOnline() || !owner.getWorld().equals(loc.getWorld())) {
                return false;
            }
            int safeRadius = plugin.getProtectedRadiusFromLeader();
            double safeSq = safeRadius * safeRadius;
            return owner.getLocation().distanceSquared(loc) <= safeSq;
        }
    }

    private final class GathererAI {
        boolean stepAutonomous(NullBot data, long now) {
            if (now - data.lastWorkStepMs < 1_300L) {
                return true;
            }
            data.lastWorkStepMs = now;
            Material mat = pickGatherMaterial(data.primaryProfession);
            data.addBackpackItem(mat, 2);
            data.recordAction("Добыл 2x " + mat.name());
            return true;
        }

        boolean stepGather(Zombie bot, Player owner, NullBot data, CivilTask task, long now) {
            if (task.isComplete()) {
                if (!task.deliverToLeader) {
                    plugin.sendLeaderFeed(data.ownerId, data.personaName, "завершил добычу (" + DigitalEncoder.formatMaterialName(task.focusMaterial) + ").", now);
                    return false;
                }
                return true;
            }
            if (now - data.lastWorkStepMs < 1_000L) {
                return true;
            }
            data.lastWorkStepMs = now;

            if (task.kind == CivilTaskKind.GATHER_MOBS) {
                LivingEntity mob = findNearbyHostileMob(bot, 14.0);
                if (mob != null && plugin.canBotAttackEntity(mob, data.ownerId)) {
                    data.currentTargetId = mob.getUniqueId();
                    data.state = BotBehaviorState.COMBAT;
                    bot.setAI(true);
                    fighterAI.stepCombat(bot, mob, data, now);
                    if (mob.isDead()) {
                        task.completedCount++;
                    }
                    return true;
                }
            }

            Material targetMat = task.focusMaterial != null ? task.focusMaterial : Material.COBBLESTONE;
            int stepGain = Math.min(4, task.targetAmount - task.completedCount);
            data.addBackpackItem(targetMat, stepGain);
            task.completedCount += stepGain;
            data.recordAction("Добыл " + stepGain + "x " + targetMat.name());
            return true;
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
                        && !activeBots.containsKey(entity.getUniqueId())
                        && living.isValid() && !living.isDead()) {
                    return living;
                }
            }
            return null;
        }
    }

    private final class FighterAI {
        LivingEntity findHostileTarget(Zombie bot, NullBot data) {
            double bestDistSq = AGGRO_RANGE_SQ;
            LivingEntity best = null;
            for (Entity entity : bot.getNearbyEntities(24.0, 12.0, 24.0)) {
                if (!(entity instanceof LivingEntity living)) continue;
                if (!plugin.canBotAttackEntity(living, data.ownerId)) continue;
                if (living instanceof Player p && plugin.isNullMember(p)) continue;
                if (!(living instanceof Player) && !hardcoreMode.isActive()) continue;
                double dSq = living.getLocation().distanceSquared(bot.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    best = living;
                }
            }
            return best;
        }

        boolean stepPatrol(Zombie bot, NullBot data, long now) {
            LivingEntity hostile = findHostileTarget(bot, data);
            if (hostile != null) {
                data.saveContextBeforeInterruption();
                data.currentTargetId = hostile.getUniqueId();
                data.state = BotBehaviorState.COMBAT;
                bot.setAI(true);
                stepCombat(bot, hostile, data, now);
                return true;
            }
            return false;
        }

        void stepCombat(Zombie bot, LivingEntity target, NullBot data, long now) {
            if (!plugin.canBotAttackEntity(target, data.ownerId)) {
                data.currentTargetId = null;
                bot.setTarget(null);
                bot.setAI(false);
                bot.setVelocity(new Vector(0, 0, 0));
                workWeb.restoreAfterCombatIfNeeded(data);
                data.restoreContextAfterInterruption();
                return;
            }

            if (bot.getHealth() < 8.0 && !hardcoreMode.isActive()) {
                tryThrowEnderPearlToRetreat(bot, target, data, now);
            }

            if (bot.getHealth() < plugin.getBotHealThresholdHp() && data.cobwebs > 0 && (now - data.lastCobwebMs >= COBWEB_COOLDOWN_MS)) {
                placeCobwebUnderTargetOrBot(bot, target, data, now);
            }

            if (target.getLocation().getY() > bot.getLocation().getY() + 1.5
                    && data.endStones > 0
                    && (now - data.lastEndStoneMs >= END_STONE_COOLDOWN_MS)) {
                placeEndStoneUnderBotToStepUp(bot, data, now);
            }

            ItemStack sword = plugin.getSavedBotSword();
            ItemStack axe = plugin.getSavedBotAxe();
            boolean targetBlocking = (target instanceof Player pTarget && pTarget.isBlocking()) || target.isHandRaised();
            if (bot.getEquipment() != null) {
                if (targetBlocking && axe != null && !axe.getType().isAir()) {
                    bot.getEquipment().setItemInMainHand(axe.clone());
                } else if (sword != null && !sword.getType().isAir()) {
                    bot.getEquipment().setItemInMainHand(sword.clone());
                }
            }

            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();

            double orbitRadius = Math.min(1.6, 0.9 + data.combatSquadCount * 0.12);
            Location approachPoint = targetLoc.clone().add(
                    Math.cos(data.combatOrbitAngle) * orbitRadius,
                    0.0,
                    Math.sin(data.combatOrbitAngle) * orbitRadius
            );

            Vector toTarget = targetLoc.toVector().subtract(botLoc.toVector());
            if (toTarget.lengthSquared() > 0.0001) {
                Location lookAt = botLoc.clone().setDirection(toTarget);
                bot.setRotation(lookAt.getYaw(), lookAt.getPitch());
            }

            double distSq = botLoc.distanceSquared(targetLoc);

            if (distSq > MELEE_HIT_RANGE_SQ) {
                Location moveDest = distSq > 9.0 ? approachPoint : targetLoc;
                moveBotToward(bot, moveDest, hardcoreMode.isActive() ? 0.38 : 0.34);
            } else {
                stopHorizontalVelocity(bot);
                if (now - data.lastAttackMs >= 650L) {
                    data.lastAttackMs = now;
                    bot.swingMainHand();
                    if (targetBlocking && target instanceof Player pTarget) {
                        pTarget.setCooldown(Material.SHIELD, 100);
                    }
                    target.damage(calculateSwordDamage(), bot);
                    data.lastBattleMemory = "Атаковал " + target.getName() + " в ближнем бою";
                }
            }
        }
    }

    private final class HardcoreMode {
        private boolean active = false;
        private long expiresAtMs = 0L;
        private UUID lastLeaderId = null;

        boolean isActive() {
            return active;
        }

        void activate(Player deadLeader, long now) {
            this.active = true;
            this.expiresAtMs = now + plugin.getHardcoreDurationMs();
            this.lastLeaderId = deadLeader.getUniqueId();

            for (NullBot bot : activeBots.values()) {
                bot.stopGroupId = null;
                bot.saveContextBeforeInterruption();
                bot.freeMode = true;
                bot.diggingToBase = false;
                if (bot.temporaryProfession == null) {
                    bot.temporaryProfession = bot.primaryProfession;
                }
                bot.state = BotBehaviorState.COMBAT;
                bot.deniedMaterialsThisCycle.clear();
                bot.recordAction("Активирован HARDCORE MODE после гибели лидера");

                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) {
                    applyToBot(z, bot);
                }
            }

            deadLeader.sendMessage(net.kyori.adventure.text.Component.text("[NULLFACTION] ", net.kyori.adventure.text.format.NamedTextColor.DARK_RED)
                    .append(net.kyori.adventure.text.Component.text("Активирован HARDCORE MODE! Все нулли перешли в агрессивный режим.", net.kyori.adventure.text.format.NamedTextColor.RED)));
        }

        void applyToBot(Zombie bot, NullBot data) {
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            double hcHealth = plugin.getHardcoreHealth();
            if (maxHp != null) {
                maxHp.setBaseValue(hcHealth);
                bot.setHealth(hcHealth);
            }
            bot.addPotionEffect(new PotionEffect(
                    PotionEffectType.STRENGTH,
                    PotionEffect.INFINITE_DURATION,
                    plugin.getHardcoreStrengthAmplifier(),
                    false,
                    false,
                    false
            ));
            data.hardcoreApplied = true;
        }

        void ensureBotBuffs(Zombie bot, NullBot data) {
            if (!data.hardcoreApplied) {
                applyToBot(bot, data);
                return;
            }
            if (!bot.hasPotionEffect(PotionEffectType.STRENGTH)) {
                bot.addPotionEffect(new PotionEffect(
                        PotionEffectType.STRENGTH,
                        PotionEffect.INFINITE_DURATION,
                        plugin.getHardcoreStrengthAmplifier(),
                        false,
                        false,
                        false
                ));
            }
        }

        void restoreNormalHealthIfNeeded(Zombie bot, NullBot data) {
            if (!data.hardcoreApplied) {
                return;
            }
            bot.removePotionEffect(PotionEffectType.STRENGTH);
            AttributeInstance maxHp = bot.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(BOT_NORMAL_HP);
                if (bot.getHealth() > BOT_NORMAL_HP) {
                    bot.setHealth(BOT_NORMAL_HP);
                }
            }
            data.hardcoreApplied = false;
            data.temporaryProfession = null;
            data.currentTargetId = null;
            data.restoreContextAfterInterruption();
            data.recordAction("Вышел из HARDCORE MODE");
        }

        void tick(long now) {
            if (!active) return;
            if (now >= expiresAtMs) {
                deactivate();
            }
        }

        void deactivate() {
            this.active = false;
            this.expiresAtMs = 0L;
            for (NullBot bot : activeBots.values()) {
                Entity e = Bukkit.getEntity(bot.botId);
                if (e instanceof Zombie z && z.isValid() && !z.isDead()) {
                    restoreNormalHealthIfNeeded(z, bot);
                }
            }
            if (lastLeaderId != null) {
                Player leader = Bukkit.getPlayer(lastLeaderId);
                if (leader != null && leader.isOnline()) {
                    leader.sendMessage(net.kyori.adventure.text.Component.text("[NULLFACTION] ", net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE)
                            .append(net.kyori.adventure.text.Component.text("HARDCORE MODE завершён. Нулли вернулись к обычным параметрам.", net.kyori.adventure.text.format.NamedTextColor.GRAY)));
                }
            }
        }

        void resetAll() {
            this.active = false;
            this.expiresAtMs = 0L;
            for (NullBot bot : activeBots.values()) {
                bot.hardcoreApplied = false;
            }
        }
    }

    private final class DigitalCommunication {
        void requestMissingResource(NullBot requester, Material mat, int amount, String reason, int priority, long now) {
            if (now - requester.lastRequestMs < REQUEST_COOLDOWN_MS) {
                return;
            }
            if (requester.deniedMaterialsThisCycle.contains(mat)) {
                return;
            }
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
            if (!digitalDecoder.isValidPacket(reqPacket)) {
                return;
            }

            int granted = resourceTransfer.decideGrantAmount(supplier, mat, amount);
            if (granted > 0 && resourceTransfer.transferBetweenBots(supplier, requester, mat, granted)) {
                DigitalPacket grantPacket = digitalEncoder.encodeResourceDecision(supplier, requester, mat, granted, true);
                plugin.sendLeaderFeed(requester.ownerId, requester.personaName, digitalDecoder.decodeToRussian(grantPacket), now);
            } else {
                requester.deniedMaterialsThisCycle.add(mat);
                DigitalPacket denyPacket = digitalEncoder.encodeResourceDecision(supplier, requester, mat, 0, false);
                plugin.sendLeaderFeed(supplier.ownerId, supplier.personaName, digitalDecoder.decodeToRussian(denyPacket), now);
            }
        }

        void stepInternalNeedsAndTrade(NullBot data, long now) {
            if (now - data.lastTradeMs < TRADE_COOLDOWN_MS) {
                return;
            }
            if (activeBots.size() < 2) {
                return;
            }

            Material neededMat = switch (data.getEffectiveProfession()) {
                case BUILDERS -> Material.COBBLESTONE;
                case RAIDERS -> Material.TNT;
                case GATHERERS -> Material.BREAD;
                case FIGHTERS -> Material.GOLDEN_APPLE;
            };

            if (data.getItemCount(neededMat) >= 12) {
                return;
            }

            Material surplusMat = null;
            for (Map.Entry<Material, Integer> entry : data.backpack.entrySet()) {
                if (entry.getKey() != neededMat && entry.getValue() >= 12) {
                    surplusMat = entry.getKey();
                    break;
                }
            }
            if (surplusMat == null) {
                return;
            }

            for (NullBot partner : activeBots.values()) {
                if (partner.botId.equals(data.botId)) continue;
                if (partner.getAvailableToShare(neededMat) >= 4) {
                    data.lastTradeMs = now;
                    partner.lastTradeMs = now;
                    int offerAmt = Math.min(8, Math.max(1, data.getItemCount(surplusMat) / 2));
                    int reqAmt = Math.min(8, Math.max(1, partner.getAvailableToShare(neededMat)));
                    TradeProposal proposal = new TradeProposal(
                            data.botId, partner.botId, surplusMat, offerAmt, neededMat, reqAmt
                    );
                    DigitalPacket offerPacket = digitalEncoder.encodeTradeOffer(
                            data, partner, surplusMat, offerAmt, neededMat, reqAmt, false
                    );
                    if (digitalDecoder.isValidPacket(offerPacket)) {
                        botTrading.evaluateAndExecuteTrade(data, partner, proposal, now);
                    }
                    break;
                }
            }
        }

        void triggerAmbientCivilizationExchange(long now, long banterIntervalMs) {
            if (activeBots.isEmpty()) return;
            List<NullBot> pool = new ArrayList<>(activeBots.values());
            pool.sort(Comparator.comparing(b -> b.botId));

            NullBot speaker = null;
            for (NullBot candidate : pool) {
                if (!candidate.isStopped() && (candidate.freeMode || hardcoreMode.isActive())
                        && now - candidate.lastSocialChatMs >= banterIntervalMs) {
                    speaker = candidate;
                    break;
                }
            }
            if (speaker == null) return;

            speaker.lastSocialChatMs = now;
            String wish = speaker.wishlist.isEmpty() ? "железо" : speaker.wishlist.get(ThreadLocalRandom.current().nextInt(speaker.wishlist.size()));
            String line = switch (ThreadLocalRandom.current().nextInt(4)) {
                case 0 -> "обсуждает с отрядом: " + speaker.lastBattleMemory + ".";
                case 1 -> "хочет обменять ресурс: " + wish + " для следующих задач.";
                case 2 -> "делится планом: держим позиции и бережём запасы фракции.";
                default -> "проверяет инвентарь (" + speaker.primaryProfession.russianLabel + ") и координирует действия рядом.";
            };

            DigitalPacket packet = digitalEncoder.encodeSocialBanter(speaker, line);
            if (digitalDecoder.isValidPacket(packet)) {
                plugin.sendLeaderFeed(speaker.ownerId, speaker.personaName, digitalDecoder.decodeToRussian(packet), now);
            }
        }
    }
}
