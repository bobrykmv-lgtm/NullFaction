package gg.chaossmp.chaosnull;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Центральний мозок нулла (NullBotBrain) з інтегрованими модулями:
 * AutonomousTrading, ResourceExchange, TradeDecisionEngine, BattleResourceTransfer,
 * CombatDiscipline, RetreatCommandProcessor, EnderPearlDecisionEngine,
 * PositionEvaluator та CombatMovementPlanner.
 */
public final class NullBotBrain {

    private static final double AGGRO_RANGE_SQ = 36.0 * 36.0;
    private static final double MELEE_HIT_RANGE_SQ = 2.85 * 2.85;
    private static final long COBWEB_COOLDOWN_MS = 2_600L;
    private static final long END_STONE_COOLDOWN_MS = 900L;
    private static final long PEARL_COOLDOWN_MS = 3_000L;
    private static final long TRADE_COOLDOWN_MS = 5_500L;
    private static final long REQUEST_COOLDOWN_MS = 5_500L;
    private static final long VOLLEY_COOLDOWN_MS = 14_000L;
    private static final long BOW_CHARGE_DURATION_MS = 900L;
    private static final double VOLLEY_BLAST_RADIUS = 7.5;

    private static final Pattern RETREAT_EXACT_PATTERN = Pattern.compile(
            "^\\s*(?:ну+л+ь?\\s+)?(?:отступаем|відступаємо)[!?.\\s]*$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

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

    public enum BotMode {
        FOLLOW,
        WATCH_STOP,
        MANUAL_STOP,
        COMBAT,
        DIGGING,
        FREE,
        RETREAT
    }

    public enum Profession {
        BUILDERS("Білдери"),
        RAIDERS("Рейдери"),
        GATHERERS("Добувачі"),
        FIGHTERS("Бійці");

        public final String label;

        Profession(String label) {
            this.label = label;
        }
    }

    public enum ExchangeKind {
        ITEM_FOR_ITEM,
        MULTI_FOR_ONE,
        RESOURCE_FOR_FOOD,
        RESOURCE_FOR_GEAR,
        MUTUAL_AID,
        TEMPORARY_TASK_SUPPLY
    }

    public enum PearlDecision {
        TELEPORT_FORWARD,
        TELEPORT_SIDEWAYS,
        TELEPORT_TO_ALLY,
        TELEPORT_TO_LEADER,
        TELEPORT_BACKWARD,
        NO_TELEPORT
    }

    public record TradeProposal(
            UUID proposerId,
            UUID responderId,
            ExchangeKind kind,
            Map<Material, Integer> offeredItems,
            Map<Material, Integer> requestedItems,
            boolean temporarySupply,
            boolean counterProposal
    ) {}

    public record PearlEvaluation(
            PearlDecision decision,
            Location destination,
            String reason
    ) {}

    /**
     * Адаптер стану нулла, щоб NullBotBrain міг працювати з будь-якою реалізацією
     * сутності нулла без жорсткої прив'язки до приватних полів плагіна.
     */
    public interface BotContext {
        UUID getBotId();
        UUID getOwnerId();
        String getPersonaName();
        Profession getEffectiveProfession();
        Material getTaskFocusMaterial();
        boolean isStopped();
        boolean isFreeMode();
        void setFreeMode(boolean freeMode);
        boolean isRetreatActive();
        void setRetreatActive(boolean retreatActive);
        Location getRetreatDestination();
        void setRetreatDestination(Location destination);
        UUID getCurrentTargetId();
        void setCurrentTargetId(UUID targetId);
        BotMode getMode();
        void setMode(BotMode mode);
        boolean isEatingApple();
        boolean isChargingBow();
        void setChargingBow(boolean chargingBow);
        long getBowChargeStartMs();
        void setBowChargeStartMs(long startMs);
        UUID getBowTargetId();
        void setBowTargetId(UUID targetId);
        long getLastBowShotMs();
        void setLastBowShotMs(long shotMs);
        long getLastMaceThreatMs();
        void setLastMaceThreatMs(long threatMs);
        long getLastCobwebMs();
        void setLastCobwebMs(long ms);
        long getLastEndStoneMs();
        void setLastEndStoneMs(long ms);
        long getLastPearlMs();
        void setLastPearlMs(long ms);
        long getLastTradeMs();
        void setLastTradeMs(long ms);
        long getLastRequestMs();
        void setLastRequestMs(long ms);
        int getItemCount(Material material);
        int getSurvivalReserve(Material material);
        int getAvailableToShare(Material material);
        boolean addItem(Material material, int amount);
        boolean removeItem(Material material, int amount);
        void recordLoan(Material material, int amount);
        void recordAction(String action);
        void sendStatusToLeader(String message, long now);
        void sendNumericCode(String code, String message, long now);
        boolean isHostileTarget(LivingEntity entity);
        void holdItem(ItemStack stack, long durationMs, long now);
        void releaseHeldItem();
        void moveToward(Zombie bot, Location destination, double speed);
        void stopHorizontalMotion(Zombie bot);
        double getSwordDamage();
        ItemStack getSwordItem();
        ItemStack getAxeItem();
    }

    public final TradeDecisionEngine tradeDecisionEngine = new TradeDecisionEngine();
    public final ResourceExchange resourceExchange = new ResourceExchange();
    public final AutonomousTrading autonomousTrading = new AutonomousTrading(tradeDecisionEngine, resourceExchange);
    public final BattleResourceTransfer battleResourceTransfer = new BattleResourceTransfer(tradeDecisionEngine, resourceExchange);
    public final PositionEvaluator positionEvaluator = new PositionEvaluator();
    public final CombatMovementPlanner combatMovementPlanner = new CombatMovementPlanner(positionEvaluator);
    public final EnderPearlDecisionEngine enderPearlDecisionEngine = new EnderPearlDecisionEngine(positionEvaluator);
    public final CombatDiscipline combatDiscipline = new CombatDiscipline(enderPearlDecisionEngine, combatMovementPlanner);
    public final RetreatCommandProcessor retreatCommandProcessor = new RetreatCommandProcessor();

    private long lastCrowdVolleyMs = 0L;

    public void tick(Zombie bot, Player owner, BotContext ctx, Map<UUID, BotContext> squad, long now) {
        if (ctx.isChargingBow()) {
            if (stepBowChargeAndShoot(bot, ctx, now)) {
                return;
            }
        }

        if (ctx.isStopped()) {
            ctx.setCurrentTargetId(null);
            ctx.setRetreatActive(false);
            ctx.setMode(BotMode.MANUAL_STOP);
            ctx.releaseHeldItem();
            bot.setAI(false);
            ctx.stopHorizontalMotion(bot);
            return;
        }

        if (ctx.isRetreatActive()) {
            combatDiscipline.stepRetreat(bot, owner, ctx, now);
            return;
        }

        LivingEntity target = resolveTarget(bot, ctx);
        if (target != null) {
            battleResourceTransfer.stepBattleTransfer(bot, ctx, squad, now);
            ctx.setCurrentTargetId(target.getUniqueId());
            ctx.setMode(BotMode.COMBAT);
            bot.setAI(true);
            combatDiscipline.stepCombat(bot, owner, target, ctx, now);
            return;
        }

        ctx.setCurrentTargetId(null);
        if (!ctx.isEatingApple()) {
            autonomousTrading.stepTrade(bot, ctx, squad, now);
        }
    }

    public boolean tryHandleRetreatOrder(Player leader, String rawMessage, List<BotContext> ownedBots, long now) {
        if (!retreatCommandProcessor.isRetreatCommand(rawMessage)) {
            return false;
        }
        retreatCommandProcessor.applyRetreat(leader, ownedBots, now);
        return true;
    }

    public void tryCrowdVolley(Map<UUID, BotContext> squad, long now) {
        if (now - lastCrowdVolleyMs < VOLLEY_COOLDOWN_MS) return;

        List> archers = new ArrayList<>();
        LivingEntity commonTarget = null;

        for (BotContext ctx : squad.values()) {
            if (ctx.isStopped() || ctx.isRetreatActive() || ctx.getItemCount(Material.ARROW) <= 0) continue;
            Entity e = Bukkit.getEntity(ctx.getBotId());
            if (!(e instanceof Zombie z) || !z.isValid() || z.isDead()) continue;
            LivingEntity t = resolveTarget(z, ctx);
            if (t != null && z.getLocation().distanceSquared(t.getLocation()) <= 26.0 * 26.0) {
                archers.add(Map.entry(z, ctx));
                if (commonTarget == null) commonTarget = t;
            }
        }

        if (archers.size() < 2 || commonTarget == null) return;

        lastCrowdVolleyMs = now;
        BotContext lead = archers.get(0).getValue();
        String code = "311" + String.format(Locale.ROOT, "%02d", Math.min(99, archers.size()));
        lead.sendNumericCode(code, "СТРІЛЯЄМО ТОВПОЮ! Піднімаємо луки та перевіряємо радіус ураження.", now);

        for (Map.Entry<Zombie, BotContext> entry : archers) {
            beginBowCharge(entry.getKey(), entry.getValue(), commonTarget, now);
        }
    }

    public void beginBowCharge(Zombie bot, BotContext ctx, LivingEntity target, long now) {
        if (ctx.getItemCount(Material.ARROW) <= 0 || target == null || !target.isValid() || target.isDead()) return;
        ctx.setChargingBow(true);
        ctx.setBowChargeStartMs(now);
        ctx.setBowTargetId(target.getUniqueId());
        ctx.holdItem(new ItemStack(Material.BOW, 1), BOW_CHARGE_DURATION_MS + 650L, now);

        Vector dir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
        float yaw = dir.lengthSquared() > 0.001 ? bot.getLocation().clone().setDirection(dir).getYaw() : bot.getLocation().getYaw();
        bot.setRotation(yaw, -55.0f);
        bot.swingMainHand();
        bot.getWorld().playSound(bot.getLocation(), Sound.ITEM_BOW_PULL, 0.9f, 1.0f);
    }

    public boolean stepBowChargeAndShoot(Zombie bot, BotContext ctx, long now) {
        Entity rawTarget = ctx.getBowTargetId() != null ? Bukkit.getEntity(ctx.getBowTargetId()) : null;
        if (!(rawTarget instanceof LivingEntity target) || !ctx.isHostileTarget(target)
                || !target.getWorld().equals(bot.getWorld()) || ctx.getItemCount(Material.ARROW) <= 0) {
            ctx.setChargingBow(false);
            ctx.releaseHeldItem();
            return false;
        }

        long elapsed = now - ctx.getBowChargeStartMs();
        if (elapsed < BOW_CHARGE_DURATION_MS) {
            Vector dir = target.getEyeLocation().toVector().subtract(bot.getEyeLocation().toVector());
            float yaw = dir.lengthSquared() > 0.001 ? bot.getLocation().clone().setDirection(dir).getYaw() : bot.getLocation().getYaw();
            bot.setRotation(yaw, -55.0f);
            bot.getWorld().spawnParticle(Particle.CRIT, bot.getLocation().add(0, 1.5, 0), 2, 0.1, 0.1, 0.1, 0.01);
            return true;
        }

        LivingEntity bestTarget = pickTargetInBlastRadius(bot, target, VOLLEY_BLAST_RADIUS, ctx);
        ctx.setChargingBow(false);
        if (bestTarget == null) {
            ctx.releaseHeldItem();
            return false;
        }

        ctx.removeItem(Material.ARROW, 1);
        ctx.setLastBowShotMs(now);

        Location eye = bot.getEyeLocation();
        Vector aim = bestTarget.getEyeLocation().add(0, 0.15, 0).toVector().subtract(eye.toVector());
        double horizDist = Math.hypot(aim.getX(), aim.getZ());
        Vector vel = aim.normalize().add(new Vector(0, horizDist * 0.035, 0)).normalize().multiply(2.45);
        bot.setRotation(bot.getLocation().clone().setDirection(vel).getYaw(), bot.getLocation().clone().setDirection(vel).getPitch());

        Arrow arrow = bot.launchProjectile(Arrow.class, vel);
        arrow.setShooter(bot);
        arrow.setDamage(4.2);
        arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
        bot.swingMainHand();
        bot.getWorld().playSound(eye, Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.05f);
        ctx.releaseHeldItem();
        return false;
    }

    private LivingEntity pickTargetInBlastRadius(Zombie shooter, LivingEntity primary, double radius, BotContext ctx) {
        double rSq = radius * radius;
        LivingEntity best = ctx.isHostileTarget(primary) ? primary : null;
        int bestCluster = 0;
        List<LivingEntity> nearby = new ArrayList<>();
        for (Entity e : shooter.getNearbyEntities(28.0, 14.0, 28.0)) {
            if (e instanceof LivingEntity le && ctx.isHostileTarget(le)) {
                nearby.add(le);
            }
        }
        for (LivingEntity cand : nearby) {
            int hits = 0;
            for (LivingEntity other : nearby) {
                if (cand.getLocation().distanceSquared(other.getLocation()) <= rSq) hits++;
            }
            if (hits > bestCluster) {
                bestCluster = hits;
                best = cand;
            }
        }
        return best;
    }

    private LivingEntity resolveTarget(Zombie bot, BotContext ctx) {
        UUID id = ctx.getCurrentTargetId();
        if (id == null) return null;
        Entity e = Bukkit.getEntity(id);
        if (!(e instanceof LivingEntity le) || !ctx.isHostileTarget(le)) return null;
        if (!le.getWorld().equals(bot.getWorld())) return null;
        if (le.getLocation().distanceSquared(bot.getLocation()) > AGGRO_RANGE_SQ) return null;
        return le;
    }

    private double maxHpOf(LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Attribute.MAX_HEALTH);
        return attr != null ? attr.getValue() : 20.0;
    }

    private double resolveGroundY(World world, double x, double z, double refY) {
        int bx = Location.locToBlock(x);
        int bz = Location.locToBlock(z);
        int startY = Math.min(world.getMaxHeight() - 1, Math.max(world.getMinHeight(), Location.locToBlock(refY) + 2));
        int minY = Math.max(world.getMinHeight(), startY - 24);
        for (int y = startY; y >= minY; y--) {
            Block b = world.getBlockAt(bx, y, bz);
            if (!b.isPassable() && !b.isLiquid()) return y + 1.0;
        }
        return world.getHighestBlockYAt(bx, bz) + 1.0;
    }

    // ==================== 1. ТОРГІВЛЯ ТА ОБМІН ====================

    public static final class TradeDecisionEngine {
        public double valueOf(BotContext bot, Material mat) {
            if (mat == null) return 1.0;
            double base = switch (mat) {
                case GOLDEN_APPLE -> 9.0;
                case ENDER_PEARL -> 7.5;
                case COBWEB -> 6.5;
                case ARROW -> 5.8;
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
            Profession prof = bot.getEffectiveProfession();
            double profMult = switch (prof) {
                case BUILDERS -> (mat == Material.COBBLESTONE || mat == Material.OAK_PLANKS || mat == Material.OAK_LOG || mat == Material.END_STONE) ? 1.85 : 0.85;
                case GATHERERS -> (mat == Material.BREAD || mat == Material.COAL || mat == Material.RAW_IRON) ? 1.75 : 1.0;
                case FIGHTERS -> (mat == Material.ARROW || mat == Material.BOW || mat == Material.GOLDEN_APPLE || mat == Material.COBWEB || mat == Material.ENDER_PEARL) ? 1.85 : 0.8;
                case RAIDERS -> (mat == Material.TNT || mat == Material.FLINT_AND_STEEL || mat == Material.COBBLESTONE) ? 1.75 : 0.9;
            };
            if (bot.getTaskFocusMaterial() == mat) profMult += 0.7;
            int amt = bot.getItemCount(mat);
            double urgency = amt <= 2 ? 1.65 : (amt <= 8 ? 1.25 : (amt >= 32 ? 0.55 : 1.0));
            return base * profMult * urgency;
        }

        public List<Material> findNeeds(BotContext bot) {
            List<Material> needs = new ArrayList<>();
            if (bot.getItemCount(Material.GOLDEN_APPLE) <= 8) needs.add(Material.GOLDEN_APPLE);
            if (bot.getItemCount(Material.BREAD) <= 4) needs.add(Material.BREAD);
            if (bot.getEffectiveProfession() == Profession.FIGHTERS && bot.getItemCount(Material.ARROW) <= 12) needs.add(Material.ARROW);
            if (bot.getEffectiveProfession() == Profession.BUILDERS && bot.getItemCount(Material.COBBLESTONE) <= 12) needs.add(Material.COBBLESTONE);
            if (bot.getTaskFocusMaterial() != null && bot.getItemCount(bot.getTaskFocusMaterial()) < 8) needs.add(bot.getTaskFocusMaterial());
            for (Material m : TRADEABLE_POOL) {
                if (!needs.contains(m) && bot.getItemCount(m) <= 4 && valueOf(bot, m) >= 5.5) needs.add(m);
            }
            return needs;
        }

        public TradeProposal createProposal(BotContext proposer, BotContext responder, boolean inCombat) {
            List<Material> needs = findNeeds(proposer);
            if (needs.isEmpty()) return null;

            Material reqMat = null;
            double bestVal = 0.0;
            for (Material candidateNeed : needs) {
                if (responder.getAvailableToShare(candidateNeed) <= 0) continue;
                double val = valueOf(proposer, candidateNeed);
                if (val > bestVal) {
                    bestVal = val;
                    reqMat = candidateNeed;
                }
            }
            if (reqMat == null) return null;

            if (proposer.getTaskFocusMaterial() == reqMat && responder.getAvailableToShare(reqMat) >= 6) {
                int supplyAmt = Math.min(8, responder.getAvailableToShare(reqMat));
                return new TradeProposal(proposer.getBotId(), responder.getBotId(),
                        ExchangeKind.TEMPORARY_TASK_SUPPLY, Map.of(), Map.of(reqMat, supplyAmt), true, false);
            }

            List<Material> surplus = new ArrayList<>();
            for (Material m : TRADEABLE_POOL) {
                if (m == reqMat) continue;
                if (proposer.getAvailableToShare(m) >= 2 && responder.getItemCount(m) <= 20) {
                    surplus.add(m);
                }
            }
            if (surplus.isEmpty()) {
                if (responder.getAvailableToShare(reqMat) >= 10 && proposer.getItemCount(reqMat) <= 4) {
                    return new TradeProposal(proposer.getBotId(), responder.getBotId(),
                            ExchangeKind.MUTUAL_AID, Map.of(), Map.of(reqMat, Math.min(4, responder.getAvailableToShare(reqMat))), false, false);
                }
                return null;
            }

            surplus.sort(Comparator.comparingDouble(m -> valueOf(proposer, m)));
            Material offer1 = surplus.get(0);
            int offer1Amt = Math.min(proposer.getAvailableToShare(offer1), inCombat ? 6 : 10);
            int reqAmt = Math.min(responder.getAvailableToShare(reqMat), inCombat ? 6 : 8);
            if (offer1Amt <= 0 || reqAmt <= 0) return null;

            ExchangeKind kind = (reqMat == Material.BREAD || reqMat == Material.GOLDEN_APPLE)
                    ? ExchangeKind.RESOURCE_FOR_FOOD
                    : (reqMat == Material.BOW || reqMat == Material.ARROW || reqMat == Material.COBWEB || reqMat == Material.ENDER_PEARL)
                    ? ExchangeKind.RESOURCE_FOR_GEAR
                    : ExchangeKind.ITEM_FOR_ITEM;

            Map<Material, Integer> offered = new LinkedHashMap<>();
            offered.put(offer1, offer1Amt);

            if (valueOf(responder, offer1) * offer1Amt < valueOf(responder, reqMat) * reqAmt * 0.75 && surplus.size() >= 2) {
                Material offer2 = surplus.get(1);
                int offer2Amt = Math.min(4, proposer.getAvailableToShare(offer2));
                if (offer2Amt > 0) {
                    offered.put(offer2, offer2Amt);
                    kind = ExchangeKind.MULTI_FOR_ONE;
                }
            }

            return new TradeProposal(proposer.getBotId(), responder.getBotId(), kind,
                    offered, Map.of(reqMat, reqAmt), false, false);
        }

        public TradeProposal createCounterProposal(BotContext proposer, BotContext responder, TradeProposal base) {
            if (base.kind() == ExchangeKind.MUTUAL_AID || base.kind() == ExchangeKind.TEMPORARY_TASK_SUPPLY) return null;
            for (Map.Entry<Material, Integer> entry : base.requestedItems().entrySet()) {
                int avail = responder.getAvailableToShare(entry.getKey());
                if (avail > 0 && avail < entry.getValue()) {
                    return new TradeProposal(proposer.getBotId(), responder.getBotId(), base.kind(),
                            base.offeredItems(), Map.of(entry.getKey(), avail), base.temporarySupply(), true);
                }
            }
            return null;
        }

        public boolean acceptProposal(BotContext responder, TradeProposal proposal) {
            if (proposal == null) return false;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                if (responder.getAvailableToShare(req.getKey()) < req.getValue()) return false;
            }
            if (proposal.temporarySupply()) return true;
            if (proposal.kind() == ExchangeKind.MUTUAL_AID) {
                for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                    if (responder.getAvailableToShare(req.getKey()) < req.getValue() + 3) return false;
                }
                return true;
            }
            double gain = 0.0;
            for (Map.Entry<Material, Integer> off : proposal.offeredItems().entrySet()) {
                gain += valueOf(responder, off.getKey()) * off.getValue();
            }
            double loss = 0.0;
            for (Map.Entry<Material, Integer> req : proposal.requestedItems().entrySet()) {
                loss += valueOf(responder, req.getKey()) * req.getValue() * 1.15;
            }
            return gain >= loss * 0.70;
        }
    }

    public static final class ResourceExchange {
        public boolean executeAtomic(BotContext proposer, BotContext responder, TradeProposal proposal, long now) {
            if (proposer == null || responder == null || proposal == null || proposer.getBotId().equals(responder.getBotId())) {
                return false;
            }
            EnumMap<Material, Integer> takenProposer = new EnumMap<>(Material.class);
            EnumMap<Material, Integer> takenResponder = new EnumMap<>(Material.class);
            try {
                for (Map.Entry<Material, Integer> e : proposal.offeredItems().entrySet()) {
                    if (!proposer.removeItem(e.getKey(), e.getValue())) throw new IllegalStateException("Offer error");
                    takenProposer.put(e.getKey(), e.getValue());
                }
                for (Map.Entry<Material, Integer> e : proposal.requestedItems().entrySet()) {
                    if (!responder.removeItem(e.getKey(), e.getValue())) throw new IllegalStateException("Request error");
                    takenResponder.put(e.getKey(), e.getValue());
                }
                for (Map.Entry<Material, Integer> e : takenProposer.entrySet()) {
                    if (!responder.addItem(e.getKey(), e.getValue())) throw new IllegalStateException("Add responder error");
                }
                for (Map.Entry<Material, Integer> e : takenResponder.entrySet()) {
                    if (!proposer.addItem(e.getKey(), e.getValue())) throw new IllegalStateException("Add proposer error");
                    if (proposal.temporarySupply()) proposer.recordLoan(e.getKey(), e.getValue());
                }

                String summary = format(proposer, responder, proposal);
                proposer.recordAction("Обмін: " + summary);
                responder.recordAction("Обмін: " + summary);
                responder.sendNumericCode("305101", summary, now);
                return true;
            } catch (Throwable ex) {
                for (Map.Entry<Material, Integer> e : takenProposer.entrySet()) {
                    responder.removeItem(e.getKey(), e.getValue());
                    proposer.addItem(e.getKey(), e.getValue());
                }
                for (Map.Entry<Material, Integer> e : takenResponder.entrySet()) {
                    proposer.removeItem(e.getKey(), e.getValue());
                    responder.addItem(e.getKey(), e.getValue());
                }
                return false;
            }
        }

        private String format(BotContext p, BotContext r, TradeProposal prop) {
            String off = prop.offeredItems().isEmpty() ? "допомога"
                    : prop.offeredItems().entrySet().stream().map(e -> e.getValue() + "x " + e.getKey().name()).collect(Collectors.joining(" + "));
            String req = prop.requestedItems().entrySet().stream().map(e -> e.getValue() + "x " + e.getKey().name()).collect(Collectors.joining(" + "));
            return p.getPersonaName() + " <-> " + r.getPersonaName() + ": " + off + " за " + req;
        }
    }

    public static final class AutonomousTrading {
        private final TradeDecisionEngine engine;
        private final ResourceExchange exchange;

        public AutonomousTrading(TradeDecisionEngine engine, ResourceExchange exchange) {
            this.engine = engine;
            this.exchange = exchange;
        }

        public void stepTrade(Zombie bot, BotContext ctx, Map<UUID, BotContext> squad, long now) {
            if (now - ctx.getLastTradeMs() < TRADE_COOLDOWN_MS || squad.size() < 2) return;
            List<BotContext> nearby = new ArrayList<>();
            for (BotContext other : squad.values()) {
                if (other.getBotId().equals(ctx.getBotId()) || other.isStopped()) continue;
                Entity e = Bukkit.getEntity(other.getBotId());
                if (e instanceof Zombie oz && oz.isValid() && oz.getWorld().equals(bot.getWorld())
                        && oz.getLocation().distanceSquared(bot.getLocation()) <= 24.0 * 24.0) {
                    nearby.add(other);
                }
            }
            if (nearby.isEmpty()) return;

            BotContext partner = nearby.get(ThreadLocalRandom.current().nextInt(nearby.size()));
            TradeProposal proposal = engine.createProposal(ctx, partner, false);
            if (proposal == null) return;

            ctx.setLastTradeMs(now);
            partner.setLastTradeMs(now);

            if (engine.acceptProposal(partner, proposal)) {
                exchange.executeAtomic(ctx, partner, proposal, now);
                return;
            }
            TradeProposal counter = engine.createCounterProposal(ctx, partner, proposal);
            if (counter != null && engine.acceptProposal(partner, counter)) {
                exchange.executeAtomic(ctx, partner, counter, now);
            }
        }
    }

    public static final class BattleResourceTransfer {
        private final TradeDecisionEngine engine;
        private final ResourceExchange exchange;

        public BattleResourceTransfer(TradeDecisionEngine engine, ResourceExchange exchange) {
            this.engine = engine;
            this.exchange = exchange;
        }

        public void stepBattleTransfer(Zombie bot, BotContext ctx, Map<UUID, BotContext> squad, long now) {
            if (now - ctx.getLastRequestMs() < REQUEST_COOLDOWN_MS || squad.size() < 2) return;
            boolean needArrows = ctx.getItemCount(Material.ARROW) <= 8 && ctx.getItemCount(Material.BOW) > 0;
            boolean needBlocks = ctx.getEffectiveProfession() == Profession.BUILDERS && ctx.getItemCount(Material.COBBLESTONE) <= 6;
            if (!needArrows && !needBlocks) return;

            BotContext ally = null;
            double bestDistSq = 20.0 * 20.0;
            for (BotContext cand : squad.values()) {
                if (cand.getBotId().equals(ctx.getBotId()) || cand.isStopped()) continue;
                Entity e = Bukkit.getEntity(cand.getBotId());
                if (!(e instanceof Zombie oz) || !oz.isValid() || oz.isDead() || !oz.getWorld().equals(bot.getWorld())) continue;
                if (oz.getHealth() < 5.0) continue;
                double dSq = oz.getLocation().distanceSquared(bot.getLocation());
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    ally = cand;
                }
            }
            if (ally == null) return;

            Material want = needArrows ? Material.ARROW : Material.COBBLESTONE;
            int avail = ally.getAvailableToShare(want);
            if (avail <= 0) return;

            ctx.setLastRequestMs(now);
            ally.setLastRequestMs(now);
            int amt = Math.min(avail, needArrows ? 16 : 8);
            TradeProposal transfer = new TradeProposal(ctx.getBotId(), ally.getBotId(),
                    ExchangeKind.TEMPORARY_TASK_SUPPLY, Map.of(), Map.of(want, amt), true, false);
            if (engine.acceptProposal(ally, transfer)) {
                exchange.executeAtomic(ctx, ally, transfer, now);
            }
        }
    }

    // ==================== 2. ПОЗИЦІЇ, ПЕРЛИ ТА ПЕРЕСУВАННЯ ====================

    public static final class PositionEvaluator {
        public boolean isSafeLanding(World world, Location loc, LivingEntity threat) {
            if (world == null || loc == null) return false;
            int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
            if (y <= world.getMinHeight() + 1 || y >= world.getMaxHeight() - 2) return false;
            Block feet = world.getBlockAt(x, y, z);
            Block head = world.getBlockAt(x, y + 1, z);
            Block below = world.getBlockAt(x, y - 1, z);
            if (!feet.isPassable() || !head.isPassable()) return false;
            if (feet.isLiquid() || head.isLiquid() || below.isLiquid()) return false;
            if (below.isPassable()) return false;
            boolean hasExit = world.getBlockAt(x + 1, y, z).isPassable()
                    || world.getBlockAt(x - 1, y, z).isPassable()
                    || world.getBlockAt(x, y, z + 1).isPassable()
                    || world.getBlockAt(x, y, z - 1).isPassable();
            if (!hasExit) return false;
            if (threat != null && threat.getWorld().equals(world) && loc.distanceSquared(threat.getLocation()) < 1.5 * 1.5) {
                return false;
            }
            return true;
        }
    }

    public final class CombatMovementPlanner {
        private final PositionEvaluator evaluator;

        public CombatMovementPlanner(PositionEvaluator evaluator) {
            this.evaluator = evaluator;
        }

        public void planMovement(Zombie bot, LivingEntity target, BotContext ctx, long now) {
            Location botLoc = bot.getLocation();
            Location targetLoc = target.getLocation();

            boolean maceThreat = (now - ctx.getLastMaceThreatMs() < 3_500L)
                    || (target.getEquipment() != null && target.getEquipment().getItemInMainHand().getType() == Material.MACE)
                    || (!target.isOnGround() && target.getFallDistance() > 1.2f && botLoc.distanceSquared(targetLoc) < 64.0);

            if (maceThreat) {
                if (ctx.getItemCount(Material.COBWEB) > 0 && now - ctx.getLastCobwebMs() >= COBWEB_COOLDOWN_MS) {
                    Block webBlock = (botLoc.distanceSquared(targetLoc) > 9.0 ? botLoc : targetLoc).getBlock();
                    if (webBlock.getType().isAir() && ctx.removeItem(Material.COBWEB, 1)) {
                        ctx.setLastCobwebMs(now);
                        webBlock.setType(Material.COBWEB);
                        bot.swingMainHand();
                    }
                }
                Vector away = botLoc.toVector().subtract(targetLoc.toVector()).setY(0);
                if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
                Vector dodge = new Vector(-away.normalize().getZ(), 0, away.normalize().getX()).multiply(0.38);
                bot.setVelocity(new Vector(dodge.getX(), Math.max(bot.getVelocity().getY(), 0.25), dodge.getZ()));
                return;
            }

            if (targetLoc.getY() > botLoc.getY() + 1.5 && ctx.getItemCount(Material.END_STONE) > 0
                    && now - ctx.getLastEndStoneMs() >= END_STONE_COOLDOWN_MS) {
                Block feet = botLoc.getBlock();
                if (feet.getType().isAir() && ctx.removeItem(Material.END_STONE, 1)) {
                    ctx.setLastEndStoneMs(now);
                    feet.setType(Material.END_STONE, false);
                    bot.teleport(botLoc.add(0, 1.05, 0));
                    bot.swingMainHand();
                }
            }

            if (botLoc.distanceSquared(targetLoc) > MELEE_HIT_RANGE_SQ) {
                ctx.moveToward(bot, targetLoc, 0.35);
            } else {
                ctx.stopHorizontalMotion(bot);
            }

            double dist = botLoc.distance(targetLoc);
            if (!ctx.isChargingBow() && ctx.getItemCount(Material.ARROW) > 0 && dist >= 7.0 && dist <= 22.0
                    && (now - ctx.getLastBowShotMs() >= 4_500L)
                    && ThreadLocalRandom.current().nextInt(100) < 25) {
                beginBowCharge(bot, ctx, target, now);
            }
        }
    }

    public final class EnderPearlDecisionEngine {
        private final PositionEvaluator evaluator;

        public EnderPearlDecisionEngine(PositionEvaluator evaluator) {
            this.evaluator = evaluator;
        }

        public PearlEvaluation evaluate(Zombie bot, Player owner, LivingEntity target, BotContext ctx, long now) {
            if (ctx.isRetreatActive()) return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Відступ");
            if (ctx.getItemCount(Material.ENDER_PEARL) <= 0 || now - ctx.getLastPearlMs() < PEARL_COOLDOWN_MS) {
                return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Немає перлів або перезарядка");
            }

            World world = bot.getWorld();
            Location origin = bot.getLocation();
            double hpRatio = bot.getHealth() / Math.max(1.0, maxHpOf(bot));

            Location goal = null;
            String reason = null;
            PearlDecision decision = PearlDecision.TELEPORT_FORWARD;

            if (target != null && target.getWorld().equals(world)) {
                double distSq = origin.distanceSquared(target.getLocation());
                if (distSq > 8.0 * 8.0) {
                    goal = target.getLocation();
                    reason = "Наближення до цілі";
                    decision = PearlDecision.TELEPORT_FORWARD;
                } else if (hpRatio < 0.25 && target instanceof Warden) {
                    goal = target.getLocation();
                    reason = "Тактичний зміг вбік проти Вардена при низькому HP";
                    decision = PearlDecision.TELEPORT_SIDEWAYS;
                }
            } else if (owner != null && owner.isOnline() && owner.getWorld().equals(world)
                    && origin.distanceSquared(owner.getLocation()) > 22.0 * 22.0) {
                goal = owner.getLocation();
                reason = "Рух до лідера";
                decision = PearlDecision.TELEPORT_TO_LEADER;
            }

            if (goal == null) return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Немає причини");

            Vector dir = goal.toVector().subtract(origin.toVector()).setY(0);
            if (dir.lengthSquared() < 0.001) dir = origin.getDirection().setY(0);
            dir.normalize();

            List<Location> spots = new ArrayList<>();
            if (decision == PearlDecision.TELEPORT_SIDEWAYS) {
                Vector right = new Vector(-dir.getZ(), 0, dir.getX());
                spots.add(origin.clone().add(right.clone().multiply(5.0)));
                spots.add(origin.clone().add(right.clone().multiply(-5.0)));
            } else {
                spots.add(origin.clone().add(dir.clone().multiply(6.0)));
                spots.add(origin.clone().add(dir.clone().multiply(4.0)));
            }

            double curDist = origin.distance(goal);
            for (Location rawSpot : spots) {
                double gy = resolveGroundY(world, rawSpot.getX(), rawSpot.getZ(), origin.getY());
                Location candidate = new Location(world, rawSpot.getX(), gy, rawSpot.getZ());
                if (!evaluator.isSafeLanding(world, candidate, target)) continue;
                if (decision == PearlDecision.TELEPORT_FORWARD && candidate.distance(goal) > curDist + 1.0) continue;
                return new PearlEvaluation(decision, candidate, reason);
            }

            return new PearlEvaluation(PearlDecision.NO_TELEPORT, null, "Безпечну точку не знайдено");
        }

        public boolean executeIfNeeded(Zombie bot, Player owner, LivingEntity target, BotContext ctx, long now) {
            PearlEvaluation eval = evaluate(bot, owner, target, ctx, now);
            if (eval.decision() == PearlDecision.NO_TELEPORT || eval.destination() == null) return false;
            if (!ctx.removeItem(Material.ENDER_PEARL, 1)) return false;

            ctx.setLastPearlMs(now);
            Location dest = eval.destination();
            EnderPearl pearl = bot.launchProjectile(EnderPearl.class,
                    dest.toVector().subtract(bot.getLocation().toVector()).normalize().multiply(1.4));
            pearl.setShooter(bot);
            bot.teleport(dest);
            bot.getWorld().spawnParticle(Particle.PORTAL, dest.add(0, 1.0, 0), 14, 0.25, 0.35, 0.25, 0.04);
            bot.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 1.05f);
            ctx.recordAction("Перл [" + eval.decision().name() + "]: " + eval.reason());
            return true;
        }
    }

    // ==================== 3. БОЙОВА ДИСЦИПЛІНА ТА ВІДСТУП ====================

    public final class CombatDiscipline {
        private final EnderPearlDecisionEngine pearlEngine;
        private final CombatMovementPlanner movementPlanner;

        public CombatDiscipline(EnderPearlDecisionEngine pearlEngine, CombatMovementPlanner movementPlanner) {
            this.pearlEngine = pearlEngine;
            this.movementPlanner = movementPlanner;
        }

        public void stepCombat(Zombie bot, Player owner, LivingEntity target, BotContext ctx, long now) {
            pearlEngine.executeIfNeeded(bot, owner, target, ctx, now);
            movementPlanner.planMovement(bot, target, ctx, now);

            boolean blocking = (target instanceof Player pt && pt.isBlocking()) || target.isHandRaised();
            if (!ctx.isChargingBow()) {
                ItemStack weapon = (blocking && ctx.getAxeItem() != null) ? ctx.getAxeItem() : ctx.getSwordItem();
                if (weapon != null && bot.getEquipment() != null) {
                    bot.getEquipment().setItemInMainHand(weapon.clone());
                }
            }

            Vector toTarget = target.getLocation().toVector().subtract(bot.getLocation().toVector());
            if (toTarget.lengthSquared() > 0.0001) {
                Location look = bot.getLocation().clone().setDirection(toTarget);
                bot.setRotation(look.getYaw(), look.getPitch());
            }

            if (bot.getLocation().distanceSquared(target.getLocation()) <= MELEE_HIT_RANGE_SQ) {
                ctx.stopHorizontalMotion(bot);
                bot.swingMainHand();
                if (blocking && target instanceof Player pt) pt.setCooldown(Material.SHIELD, 100);
                target.damage(ctx.getSwordDamage(), bot);
            }
        }

        public void stepRetreat(Zombie bot, Player owner, BotContext ctx, long now) {
            ctx.setMode(BotMode.RETREAT);
            ctx.setCurrentTargetId(null);
            ctx.setChargingBow(false);
            ctx.releaseHeldItem();

            Location dest = ctx.getRetreatDestination() != null
                    ? ctx.getRetreatDestination()
                    : (owner != null && owner.isOnline() ? owner.getLocation() : bot.getLocation());

            if (!bot.getWorld().equals(dest.getWorld())) {
                bot.teleport(dest);
                ctx.setRetreatActive(false);
                ctx.setMode(ctx.isFreeMode() ? BotMode.FREE : BotMode.FOLLOW);
                ctx.sendStatusToLeader("організовано відступив до точки збору.", now);
                return;
            }

            if (bot.getLocation().distanceSquared(dest) <= 4.0) {
                ctx.stopHorizontalMotion(bot);
                bot.setAI(false);
                ctx.setRetreatActive(false);
                ctx.setMode(ctx.isFreeMode() ? BotMode.FREE : BotMode.FOLLOW);
                ctx.sendStatusToLeader("зайняв позицію відступу за наказом лідера.", now);
                return;
            }

            bot.setAI(true);
            ctx.moveToward(bot, dest, 0.36);
        }
    }

    public static final class RetreatCommandProcessor {
        public boolean isRetreatCommand(String message) {
            if (message == null) return false;
            String trimmed = message.trim();
            if (RETREAT_EXACT_PATTERN.matcher(trimmed).matches()) return true;
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (lower.contains("?") || lower.contains("почему") || lower.contains("чому")
                    || lower.contains("не отступаем") || lower.contains("не відступаємо") || lower.contains("слово")) {
                return false;
            }
            return lower.equals("отступаем!") || lower.equals("отступаем")
                    || lower.equals("нулл отступаем!") || lower.equals("нулл отступаем")
                    || lower.equals("відступаємо!") || lower.equals("відступаємо");
        }

        public void applyRetreat(Player leader, List<BotContext> bots, long now) {
            Location rally = leader.getLocation().clone()
                    .add(leader.getLocation().getDirection().setY(0).normalize().multiply(-4.0));
            if (rally.getWorld() != null) {
                rally.setY(resolveGroundY(rally.getWorld(), rally.getX(), rally.getZ(), leader.getLocation().getY()));
            }
            String code = "310" + String.format(Locale.ROOT, "%02d", Math.min(99, bots.size()));
            for (BotContext bot : bots) {
                if (bot.isStopped()) continue;
                bot.setCurrentTargetId(null);
                bot.setChargingBow(false);
                bot.setRetreatActive(true);
                bot.setRetreatDestination(rally.clone());
                bot.setMode(BotMode.RETREAT);
                bot.recordAction("Наказ відступу [" + code + "]");
            }
            if (!bots.isEmpty()) {
                bots.get(0).sendNumericCode(code, "Отримано наказ «Отступаем!». Відхід розпочато.", now);
            }
        }

        private double resolveGroundY(World world, double x, double z, double refY) {
            int bx = Location.locToBlock(x);
            int bz = Location.locToBlock(z);
            int startY = Math.min(world.getMaxHeight() - 1, Math.max(world.getMinHeight(), Location.locToBlock(refY) + 2));
            int minY = Math.max(world.getMinHeight(), startY - 24);
            for (int y = startY; y >= minY; y--) {
                Block b = world.getBlockAt(bx, y, bz);
                if (!b.isPassable() && !b.isLiquid()) return y + 1.0;
            }
            return world.getHighestBlockYAt(bx, bz) + 1.0;
        }
    }
}
