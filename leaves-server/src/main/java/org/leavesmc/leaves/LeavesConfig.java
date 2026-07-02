package org.leavesmc.leaves;

import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.kyori.adventure.text.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.MemorySection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.bot.BotList;
import org.leavesmc.leaves.bot.BotInventoryGui;
import org.leavesmc.leaves.bot.ServerBot;
import org.leavesmc.leaves.command.CreeperCommand;
import org.leavesmc.leaves.command.NoLightCommand;
import org.leavesmc.leaves.command.bot.BotCommand;
import org.leavesmc.leaves.command.bot.PlayerCommand;
import org.leavesmc.leaves.command.bot.TpbCommand;
import org.leavesmc.leaves.command.leaves.LeavesCommand;
import org.leavesmc.leaves.config.AnnotatedYamlConfigWriter;
import org.leavesmc.leaves.config.GlobalConfigManager;
import org.leavesmc.leaves.config.annotations.GlobalConfig;
import org.leavesmc.leaves.config.annotations.GlobalConfigCategory;
import org.leavesmc.leaves.config.annotations.TransferConfig;
import org.leavesmc.leaves.config.api.ConfigTransformer;
import org.leavesmc.leaves.config.api.ConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.BooleanConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.DoubleConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.EnumConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.IntConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.ListConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.LongConfigValidator;
import org.leavesmc.leaves.config.api.impl.ConfigValidatorImpl.StringConfigValidator;
import org.leavesmc.leaves.profile.LeavesMinecraftSessionService;
import org.leavesmc.leaves.protocol.CarpetServerProtocol.CarpetRule;
import org.leavesmc.leaves.protocol.CarpetServerProtocol.CarpetRules;
import org.leavesmc.leaves.protocol.PcaSyncProtocol;
import org.leavesmc.leaves.protocol.aprilfools.AprilFoolsProtocol;
import org.leavesmc.leaves.protocol.bladeren.BladerenProtocol.LeavesFeature;
import org.leavesmc.leaves.protocol.bladeren.BladerenProtocol.LeavesFeatureSet;
import org.leavesmc.leaves.protocol.rei.REIServerProtocol;
import org.leavesmc.leaves.protocol.servux.logger.DataLogger;
import org.leavesmc.leaves.protocol.syncmatica.SyncmaticaProtocol;
import org.leavesmc.leaves.region.IRegionFileFactory;
import org.leavesmc.leaves.region.RegionFileFormat;
import org.leavesmc.leaves.region.linear.LinearVersion;
import org.leavesmc.leaves.aprilfools.AprilFoolsRecipeHelper;
import org.leavesmc.leaves.util.IllegalItemRecipeHelper;
import org.leavesmc.leaves.util.LeavesUpdateHelper;
import org.leavesmc.leaves.util.MathUtils;
import org.leavesmc.leaves.util.McTechnicalModeHelper;
import org.leavesmc.leaves.util.ServerI18nUtil;
import org.leavesmc.leaves.util.VillagerInfiniteDiscountHelper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

@SuppressWarnings({"FieldMayBeFinal", "FieldCanBeLocal"})
public final class LeavesConfig {

    public static final String CONFIG_HEADER = "Configuration file for Leaves.";
    public static final int CURRENT_CONFIG_VERSION = 6;

    private static File configFile;
    public static YamlConfiguration config;

    public static void init(final @NotNull File file) {
        LeavesConfig.configFile = file;
        config = new YamlConfiguration();
        config.options().setHeader(Collections.singletonList(CONFIG_HEADER));
        config.options().copyDefaults(true);

        if (!file.exists()) {
            try {
                boolean is = file.createNewFile();
                if (!is) {
                    throw new IOException("Can't create file");
                }
            } catch (final Exception ex) {
                LeavesLogger.LOGGER.error("Failure to create leaves config", ex);
            }
        } else {
            try {
                config.load(file);
            } catch (final Exception ex) {
                LeavesLogger.LOGGER.error("Failure to load leaves config", ex);
                throw new RuntimeException(ex);
            }
        }

        LeavesConfig.config.set("config-version", CURRENT_CONFIG_VERSION);

        GlobalConfigManager.init();

        BotInventoryGui.INSTANCE.init();
        LeavesCommand.INSTANCE.register();
        PlayerCommand.INSTANCE.register();
        TpbCommand.INSTANCE.register();
        NoLightCommand.INSTANCE.register();
        CreeperCommand.INSTANCE.register();
        IllegalItemRecipeHelper.reloadRecipes();
        AprilFoolsRecipeHelper.reloadRecipes();
    }

    public static void reload() {
        if (!LeavesConfig.configFile.exists()) {
            throw new RuntimeException("Leaves config file not found, please restart the server");
        }

        try {
            config.load(LeavesConfig.configFile);
        } catch (final Exception ex) {
            LeavesLogger.LOGGER.error("Failure to reload leaves config", ex);
            throw new RuntimeException(ex);
        }

        GlobalConfigManager.reload();
        IllegalItemRecipeHelper.reloadRecipes();
        AprilFoolsRecipeHelper.reloadRecipes();
    }

    public static void save() {
        try {
            AnnotatedYamlConfigWriter.save(LeavesConfig.configFile);
        } catch (final Exception ex) {
            LeavesLogger.LOGGER.error("Unable to save leaves config", ex);
        }
    }

    public static ModifyConfig modify = new ModifyConfig();

    @GlobalConfigCategory(value = "modify", comment = {
        "功能开关与玩法改动。",
        "这一组主要包含假人、旧特性恢复、非法配方和分支新增玩法。"
    })
    public static class ModifyConfig {

        public boolean isCommandCreeperAllowed(@NotNull CommandSender sender) {
            return sender.hasPermission("leaves.command.creeper");
        }

        public FakeplayerConfig fakeplayer = new FakeplayerConfig();
        public IllegalItemRecipesConfig illegalItemRecipes = new IllegalItemRecipesConfig();

        @GlobalConfigCategory(value = "fakeplayer", comment = {
            "假人相关设置。",
            "控制 /bot、/player、背包 GUI 与假人行为扩展。"
        })
        public static class FakeplayerConfig {

            @TransferConfig("fakeplayer.enable")
            @GlobalConfig(value = "enable", validator = FakeplayerValidator.class, comment = {
                "是否启用假人系统。",
                "关闭后会注销假人命令并移除当前所有假人。"
            })
            public boolean enable = true;

            private static class FakeplayerValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (!value.equals(old)) {
                        if (value) {
                            BotCommand.INSTANCE.register();
                        } else {
                            BotCommand.INSTANCE.unregister();
                            BotList.INSTANCE.removeAll();
                        }
                    }
                }
            }

            @TransferConfig("fakeplayer.unable-fakeplayer-names")
            @GlobalConfig(value = "unable-fakeplayer-names", comment = "禁止作为假人名称使用的玩家名列表。")
            public List<String> unableNames = List.of("player-name");

            @GlobalConfig(value = "limit", comment = "服务器允许同时存在的假人数量上限。")
            public int limit = 10;

            @GlobalConfig(value = "prefix", comment = "假人名称前缀。")
            public String prefix = "";

            @GlobalConfig(value = "suffix", comment = "假人名称后缀。")
            public String suffix = "";

            @GlobalConfig(value = "regen-amount", validator = RegenAmountValidator.class, comment = {
                "假人每 tick 的生命恢复量。",
                "必须大于等于 0.0。"
            })
            public double regenAmount = 0.0;

            private static class RegenAmountValidator extends DoubleConfigValidator {
                @Override
                public void verify(Double old, Double value) throws IllegalArgumentException {
                    if (value < 0.0) {
                        throw new IllegalArgumentException("regen-amount need >= 0.0");
                    }
                }
            }

            @GlobalConfig(value = "resident-fakeplayer", comment = {
                "是否允许常驻假人。",
                "开启后假人可在没有真实玩家在线时继续保留。"
            })
            public boolean canResident = false;

            @GlobalConfig(value = "open-fakeplayer-inventory", comment = "是否允许打开假人背包 GUI。")
            public boolean canOpenInventory = false;

            @GlobalConfig(value = "use-action", validator = CanUseConfigValidator.class, comment = {
                "是否允许使用假人动作控制子命令。",
                "例如 use、attack、jump、move 等行为控制。"
            })
            public boolean canUseAction = true;

            private static class CanUseConfigValidator extends BotSubcommandValidator {
                private CanUseConfigValidator() {
                    super("use");
                }
            }

            @GlobalConfig(value = "modify-config", validator = CanModifyConfigValidator.class, comment = "是否允许通过命令修改假人配置。")
            public boolean canModifyConfig = false;

            private static class CanModifyConfigValidator extends BotSubcommandValidator {
                private CanModifyConfigValidator() {
                    super("config");
                }
            }

            @GlobalConfig(value = "manual-save-and-load", validator = CanManualSaveAndLoadValidator.class, comment = {
                "是否允许手动保存和加载假人数据。",
                "对应 save、load 等相关命令。"
            })
            public boolean canManualSaveAndLoad = false;

            private static class CanManualSaveAndLoadValidator extends BotSubcommandValidator {
                private CanManualSaveAndLoadValidator() {
                    super("save", "load");
                }
            }

            private static class BotSubcommandValidator extends BooleanConfigValidator {
                private final List<String> subcommands;

                private BotSubcommandValidator(String... subcommand) {
                    this.subcommands = List.of(subcommand);
                }

                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (old != null && !old.equals(value)) {
                        Bukkit.getOnlinePlayers().stream()
                            .filter(sender -> subcommands.stream().allMatch(subcommand -> BotCommand.hasPermission(sender, subcommand)))
                            .forEach(org.bukkit.entity.Player::updateCommands);
                    }
                }
            }

            @GlobalConfig(value = "cache-skin", lock = true, comment = {
                "是否启用假人皮肤缓存。",
                "重启后生效。"
            })
            public boolean useSkinCache = false;

            public InGameConfig inGame = new InGameConfig();

            @GlobalConfigCategory(value = "in-game", comment = "假人在游戏内的行为细节设置。")
            public static class InGameConfig {

                @TransferConfig("modify.fakeplayer.always-send-data")
                @GlobalConfig(value = "always-send-data", comment = "是否始终向客户端同步假人数据。")
                public boolean canSendDataAlways = true;

                @TransferConfig("modify.fakeplayer.skip-sleep-check")
                @GlobalConfig(value = "skip-sleep-check", comment = "是否跳过假人睡觉检查。")
                public boolean canSkipSleep = false;

                @TransferConfig("modify.fakeplayer.spawn-phantom")
                @GlobalConfig(value = "spawn-phantom", comment = "是否允许假人参与幻翼生成判定。")
                public boolean canSpawnPhantom = false;

                @TransferConfig("modify.fakeplayer.tick-type")
                @GlobalConfig(value = "tick-type", comment = {
                    "假人的 tick 模式。",
                    "用于控制假人的更新方式。"
                })
                public ServerBot.TickType tickType = ServerBot.TickType.NETWORK;

                @GlobalConfig(value = "simulation-distance", validator = BotSimulationDistanceValidator.class, comment = {
                    "假人模拟距离。",
                    "-1 表示沿用玩家自身模拟距离，其余必须在 2 到 32 之间。"
                })
                private int simulationDistance = -1;

                public int getSimulationDistance(ServerBot bot) {
                    return this.simulationDistance == -1 ? bot.getBukkitEntity().getSimulationDistance() : this.simulationDistance;
                }

                public static class BotSimulationDistanceValidator extends IntConfigValidator {
                    @Override
                    public void verify(Integer old, Integer value) throws IllegalArgumentException {
                        if ((value < 2 && value != -1) || value > 32) {
                            throw new IllegalArgumentException("simulation-distance must be a number between 2 and 32, got: " + value);
                        }
                    }
                }

                @GlobalConfig(value = "enable-locator-bar", comment = "是否为假人启用定位栏。")
                public boolean enableLocatorBar = false;
            }
        }

        @GlobalConfigCategory(value = "illegal-item-recipes", comment = {
            "非法物品配方开关。",
            "每个配方可以单独开启或关闭。"
        })
        public static class IllegalItemRecipesConfig {

            @GlobalConfig(value = "enable", comment = "是否启用非法物品配方系统。")
            public boolean enable = false;

            @GlobalConfig(value = "reinforced-deepslate", comment = "是否启用强化深板岩配方。")
            public boolean reinforcedDeepslate = false;

            @GlobalConfig(value = "bedrock", comment = "是否启用基岩配方。")
            public boolean bedrock = false;

            @GlobalConfig(value = "barrier", comment = "是否启用屏障配方。")
            public boolean barrier = false;

            @GlobalConfig(value = "end-portal-frame", comment = "是否启用末地传送门框架配方。")
            public boolean endPortalFrame = false;

            @GlobalConfig(value = "light-15", comment = "是否启用 15 级光源方块配方。")
            public boolean light15 = false;

            @GlobalConfig(value = "light-lower", comment = "是否启用 14 级及以下光源方块降级配方。")
            public boolean lightLower = false;
        }

        public MinecraftOLDConfig oldMC = new MinecraftOLDConfig();

        @GlobalConfigCategory(value = "minecraft-old", comment = "旧机制恢复与历史特性兼容设置。")
        public static class MinecraftOLDConfig {

            public BlockUpdaterConfig updater = new BlockUpdaterConfig();

            @GlobalConfigCategory(value = "block-updater", comment = "旧版方块更新机制与更新抑制相关选项。")
            public static class BlockUpdaterConfig {
                public static final String SHULKER_BOX_CCE_DISABLED = "false";
                public static final String SHULKER_BOX_CCE_DEFAULT = "true";
                public static final String SHULKER_BOX_CCE_NAME_CN = "更新抑制器";
                public static final String SHULKER_BOX_CCE_NAME_EN = "updateSuppression";
                @TransferConfig("modify.instant-block-updater-reintroduced")
                @TransferConfig("modify.minecraft-old.instant-block-updater-reintroduced")
                @GlobalConfig(value = "instant-block-updater-reintroduced", lock = true, comment = {
                    "重新引入瞬时方块更新器。",
                    "重启后生效。"
                })
                public boolean instantBlockUpdaterReintroduced = false;

                @TransferConfig("modify.minecraft-old.cce-update-suppression")
                @GlobalConfig(value = "cce-update-suppression", comment = "重新引入潜影盒 CCE 更新抑制器的旧配置项。")
                public String shulkerBoxCCEReintroduced = SHULKER_BOX_CCE_DISABLED;

                public boolean isShulkerBoxCCEReintroducedEnabled() {
                    return !SHULKER_BOX_CCE_DISABLED.equalsIgnoreCase(this.shulkerBoxCCEReintroduced);
                }

                public boolean matchesShulkerBoxCCEName(final net.minecraft.network.chat.Component name) {
                    if (!this.isShulkerBoxCCEReintroducedEnabled() || name == null) {
                        return false;
                    }

                    final String plainName = name.getString();
                    if (SHULKER_BOX_CCE_DEFAULT.equalsIgnoreCase(this.shulkerBoxCCEReintroduced)) {
                        return SHULKER_BOX_CCE_NAME_CN.equals(plainName) || SHULKER_BOX_CCE_NAME_EN.equals(plainName);
                    }

                    return this.shulkerBoxCCEReintroduced.equals(plainName);
                }

                public boolean matchesShulkerBoxCCEName(final net.minecraft.world.item.ItemStack stack) {
                    return this.matchesShulkerBoxCCEName(stack.getCustomName());
                }

                public boolean shouldRemoveShulkerBoxCCENameOnDispense(final net.minecraft.world.item.ItemStack stack) {
                    return this.matchesShulkerBoxCCEName(stack);
                }

                private static class ShulkerBoxCCEReintroducedValidator implements ConfigValidator<String> {
                    @Override
                    public String loadConvert(Object value) throws IllegalArgumentException {
                        return switch (value) {
                            case String stringValue -> stringValue;
                            case Boolean boolValue -> Boolean.toString(boolValue);
                            case null, default -> throw new IllegalArgumentException("shulker-box-cce-reintroduced need string or boolean");
                        };
                    }

                    @Override
                    public Object saveConvert(String value) {
                        if (BlockUpdaterConfig.SHULKER_BOX_CCE_DISABLED.equalsIgnoreCase(value)) {
                            return false;
                        }
                        if (BlockUpdaterConfig.SHULKER_BOX_CCE_DEFAULT.equalsIgnoreCase(value)) {
                            return true;
                        }
                        return value;
                    }

                    @Override
                    public String stringConvert(String value) throws IllegalArgumentException {
                        return value;
                    }

                    @Override
                    public void verify(String old, String value) throws IllegalArgumentException {
                        if (value == null || value.isBlank()) {
                            throw new IllegalArgumentException("shulker-box-cce-reintroduced cannot be blank");
                        }
                    }

                    @Override
                    public List<String> valueSuggest() {
                        return List.of("true", "false", "更新抑制器", "updateSuppression");
                    }
                }

                @GlobalConfig(value = "sound-update-suppression", comment = "是否启用声音更新抑制。")
                public boolean soundUpdateSuppression = false;

                @TransferConfig("modify.redstone-wire-dont-connect-if-on-trapdoor")
                @TransferConfig("modify.minecraft-old.redstone-wire-dont-connect-if-on-trapdoor")
                @TransferConfig("modify.minecraft-old.block-updater.redstone-wire-dont-connect-if-on-trapdoor")
                @GlobalConfig(value = "redstone-ignore-upwards-update", comment = "恢复红石忽略向上更新的旧行为。")
                public boolean redstoneIgnoreUpwardsUpdate = false;

                @TransferConfig("modify.minecraft-old.old-block-entity-behaviour")
                @TransferConfig("modify.minecraft-old.block-updater.old-block-entity-behaviour")
                @GlobalConfig(value = "old-block-remove-behaviour", comment = "恢复旧版方块移除行为。")
                public boolean oldBlockRemoveBehaviour = false;
            }

            @TransferConfig("shears-in-dispenser-can-zero-amount")
            @TransferConfig("modify.shears-in-dispenser-can-zero-amount")
            @GlobalConfig(value = "shears-in-dispenser-can-zero-amount", comment = "允许发射器中的剪刀耐久归零后仍参与该次逻辑。")
            public boolean shearsInDispenserCanZeroAmount = false;

            @SuppressWarnings("unused")
            @GlobalConfig(value = "villager-infinite-discounts", validator = VillagerInfiniteDiscountsValidator.class, comment = "启用村民无限折扣。")
            private boolean villagerInfiniteDiscounts = false;

            private static class VillagerInfiniteDiscountsValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    VillagerInfiniteDiscountHelper.doVillagerInfiniteDiscount(value);
                }
            }

            @GlobalConfig(value = "copper-bulb-1gt-delay", comment = "恢复铜灯 1gt 延迟行为。")
            public boolean copperBulb1gt = false;

            @GlobalConfig(value = "crafter-1gt-delay", comment = "恢复合成器 1gt 延迟行为。")
            public boolean crafter1gt = false;

            @TransferConfig("modify.zero-tick-plants")
            @GlobalConfig(value = "zero-tick-plants", comment = "恢复零刻植物生长相关行为。")
            public boolean zeroTickPlants = false;

            @TransferConfig("modify.minecraft-old.loot-world-random")
            @GlobalConfig(value = "rng-fishing", lock = true, validator = RNGFishingValidator.class, comment = {
                "启用 RNG 钓鱼相关旧行为。",
                "重启后生效。"
            })
            public boolean rngFishing = false;

            private static class RNGFishingValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    LeavesFeatureSet.register(LeavesFeature.of("rng_fishing", value));
                }
            }

            @GlobalConfig(value = "allow-entity-portal-with-passenger", comment = "允许带乘客的实体通过传送门。")
            public boolean allowEntityPortalWithPassenger = true;

            @GlobalConfig(value = "disable-gateway-portal-entity-ticking", comment = "禁用实体在末地折跃门中的持续 tick。")
            public boolean disableGatewayPortalEntityTicking = false;

            @GlobalConfig(value = "disable-LivingEntity-ai-step-alive-check", comment = "禁用 LivingEntity AI step 中的 alive 检查。")
            public boolean disableLivingEntityAiStepAliveCheck = false;

            @GlobalConfig(value = "spawn-invulnerable-time", comment = "恢复生成后的短暂无敌时间逻辑。")
            public boolean spawnInvulnerableTime = false;

            @GlobalConfig(value = "old-hopper-suck-in-behavior", comment = "恢复旧版漏斗吸取物品行为。")
            public boolean oldHopperSuckInBehavior = false;

            @GlobalConfig(value = "old-zombie-piglin-drop", comment = "恢复旧版僵尸猪灵掉落逻辑。")
            public boolean oldZombiePiglinDrop = false;

            @TransferConfig(value = "modify.minecraft-old.revert-raid-changes", transformer = RaidConfigTransformer.class)
            @GlobalConfig(value = "old-raid-behavior", comment = "恢复旧版袭击行为。")
            public boolean oldRaidBehavior = false;

            public static class RaidConfigTransformer implements ConfigTransformer<MemorySection, Boolean> {
                @Override
                public Boolean transform(@NotNull MemorySection raidConfig) {
                    return raidConfig.getBoolean("allow-bad-omen-trigger-raid")
                        || raidConfig.getBoolean("give-bad-omen-when-kill-patrol-leader")
                        || raidConfig.getBoolean("skip-height-check")
                        || raidConfig.getBoolean("use-old-find-spawn-position");
                }
            }

            @GlobalConfig(value = "old-zombie-reinforcement", comment = "恢复旧版僵尸增援逻辑。")
            public boolean oldZombieReinforcement = false;

            @GlobalConfig(value = "allow-anvil-destroy-item-entities", comment = "允许铁砧破坏物品实体。")
            public boolean allowAnvilDestroyItemEntities = false;

            public TripwireConfig tripwire = new TripwireConfig();

            @GlobalConfigCategory(value = "tripwire-and-hook-behavior", comment = "绊线与绊线钩的旧行为设置。")
            public static class TripwireConfig {
                @TransferConfig("modify.minecraft-old.string-tripwire-hook-duplicate")
                @GlobalConfig(value = "string-tripwire-hook-duplicate", comment = "恢复线与绊线钩复制相关旧行为。")
                public boolean stringTripwireHookDuplicate = false;

                @GlobalConfig(value = "tripwire-behavior", comment = "绊线行为模式。")
                public TripwireBehavior tripwireBehavior = TripwireBehavior.VANILLA_21;

                public enum TripwireBehavior {
                    VANILLA_20, VANILLA_21, MIXED
                }
            }

            @GlobalConfig(value = "void-trade", validator = VoidTradeValidator.class, comment = "启用虚空交易。")
            public boolean voidTrade = false;

            private static class VoidTradeValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (!value && old != null && LeavesConfig.modify.forceVoidTrade) {
                        throw new IllegalArgumentException("force-void-trade is enable, void-trade always need true");
                    }
                }
            }

            @GlobalConfig(value = "disable-item-damage-check", comment = "禁用物品耐久损坏检查。")
            public boolean disableItemDamageCheck = false;

            @GlobalConfig(value = "old-throwable-projectile-tick-order", comment = "恢复旧版可投掷物 tick 顺序。")
            public boolean oldThrowableProjectileTickOrder = false;

            @GlobalConfig(value = "keep-leash-connect-when-use-firework", comment = "使用烟花时尽量保持拴绳连接。")
            public boolean keepLeashConnectWhenUseFirework = false;

            @GlobalConfig(value = "tnt-wet-explosion-no-item-damage", comment = "湿 TNT 爆炸时不伤害物品。")
            public boolean tntWetExplosionNoItemDamage = false;

            @GlobalConfig(value = "old-projectile-explosion-behavior", comment = "恢复旧版投射物爆炸行为。")
            public boolean oldProjectileExplosionBehavior = false;

            @GlobalConfig(value = "ender-dragon-part-can-use-end-portal", comment = "允许末影龙部件使用末地传送门。")
            public boolean enderDragonPartCanUseEndPortal = false;

            @GlobalConfig(value = "old-minecart-motion-behavior", comment = "恢复旧版矿车运动行为。")
            public boolean oldMinecartMotionBehavior = false;

            @GlobalConfig(value = "allow-inf-nan-motion-values", comment = "允许 Inf / NaN 运动值。")
            public boolean allowInfNanMotionValues = true;
        }

        public ElytraAeronauticsConfig elytraAeronautics = new ElytraAeronauticsConfig();

        @GlobalConfigCategory(value = "elytra-aeronautics", comment = "鞘翅巡航与超远距离飞行辅助设置。")
        public static class ElytraAeronauticsConfig {
            @GlobalConfig(value = "no-chunk-load", comment = "启用不加载新区块的巡航模式。")
            public boolean enableNoChunkLoad = false;

            @GlobalConfig(value = "no-chunk-height", comment = "进入无新区块加载巡航模式的高度阈值。")
            public double noChunkHeight = 500.0D;

            @GlobalConfig(value = "no-chunk-speed", comment = "进入无新区块加载巡航模式的速度阈值，-1 表示不限制。")
            public double noChunkSpeed = -1.0D;

            @GlobalConfig(value = "message", comment = "是否发送巡航模式切换提示消息。")
            public boolean doSendMessages = true;

            @GlobalConfig(value = "message-start", comment = "进入巡航模式时显示的消息。")
            public String startMessage = "Flight enter cruise mode";

            @GlobalConfig(value = "message-end", comment = "退出巡航模式时显示的消息。")
            public String endMessage = "Flight exit cruise mode";
        }

        @TransferConfig("redstone-shears-wrench")
        @GlobalConfig(value = "redstone-shears-wrench", comment = "允许用剪刀作为红石扳手。")
        public boolean redstoneShearsWrench = false;

        @TransferConfig("budding-amethyst-can-push-by-piston")
        @TransferConfig("modify.budding-amethyst-can-push-by-piston")
        @GlobalConfig(value = "movable-budding-amethyst", validator = MovableBuddingAmethystValidator.class, comment = "允许紫水晶母岩被活塞推动。")
        public boolean movableBuddingAmethyst = false;

        private static class MovableBuddingAmethystValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                CarpetRules.register(CarpetRule.of("carpet", "movableAmethyst", value));
            }
        }

        @TransferConfig("spectator-dont-get-advancement")
        @GlobalConfig(value = "spectator-dont-get-advancement", comment = "旁观模式玩家不获得进度。")
        public boolean spectatorDontGetAdvancement = false;

        @TransferConfig("stick-change-armorstand-arm-status")
        @GlobalConfig(value = "stick-change-armorstand-arm-status", comment = "允许用木棍切换盔甲架手臂状态。")
        public boolean stickChangeArmorStandArmStatus = true;

        @TransferConfig("snowball-and-egg-can-knockback-player")
        @GlobalConfig(value = "snowball-and-egg-can-knockback-player", comment = "雪球和鸡蛋可以击退玩家。")
        public boolean snowballAndEggCanKnockback = true;

        @GlobalConfig(value = "flatten-triangular-distribution", comment = "压平部分三角分布随机结果。")
        public boolean flattenTriangularDistribution = false;

        @GlobalConfig(value = "player-operation-limiter", comment = "启用玩家操作限制器。")
        public boolean playerOperationLimiter = false;

        public AprilFoolsConfig aprilFools = new AprilFoolsConfig();

        @GlobalConfigCategory(value = "april-fools", comment = {
            "愚人节方块功能设置。",
            "控制 pickaxe block 与 place block 相关玩法。"
        })
        public static class AprilFoolsConfig {

            @GlobalConfig(value = "pickaxe-block", validator = AprilFoolsFeatureValidator.class, comment = "是否启用 pickaxe block。")
            public boolean pickaxeBlock = true;

            @GlobalConfig(value = "place-block", validator = AprilFoolsFeatureValidator.class, comment = "是否启用 place block。")
            public boolean placeBlock = true;

            @GlobalConfig(value = "place-block-consume-item-entities", validator = AprilFoolsRuntimeSyncValidator.class, comment = "place block 放置方块时是否消耗掉落物实体。")
            public boolean placeBlockConsumeItemEntities = true;

            @GlobalConfig(value = "pickaxe-block-break-unbreakable", validator = AprilFoolsRuntimeSyncValidator.class, comment = "pickaxe block 是否允许破坏不可破坏方块。")
            public boolean pickaxeBlockBreakUnbreakable = true;

            @GlobalConfig(value = "use-survival-drops", validator = AprilFoolsRuntimeSyncValidator.class, comment = "pickaxe block 破坏目标时是否使用生存模式掉落规则。")
            public boolean useSurvivalDrops = true;

            private static class AprilFoolsFeatureValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    LeavesFeatureSet.register(LeavesFeature.of("april_fools_blocks", value));
                    if (old != null && !old.equals(value)) {
                        AprilFoolsProtocol.broadcastState();
                    }
                }
            }

            @SuppressWarnings("unused")
            private static class AprilFoolsRuntimeSyncValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (old != null && !old.equals(value)) {
                        AprilFoolsProtocol.broadcastState();
                    }
                }
            }
        }

        @GlobalConfig(value = "renewable-elytra", validator = RenewableElytraValidator.class, comment = "可再生鞘翅概率，-1 表示关闭。")
        public double renewableElytra = -1.0F;

        private static class RenewableElytraValidator extends DoubleConfigValidator {
            @Override
            public void verify(Double old, Double value) throws IllegalArgumentException {
                if (value > 1.0) {
                    throw new IllegalArgumentException("renewable-elytra need <= 1.0f");
                }
            }
        }

        public ShulkerBoxConfig shulkerBox = new ShulkerBoxConfig();

        @GlobalConfigCategory(value = "shulker-box", comment = "潜影盒堆叠与相关行为设置。")
        public static class ShulkerBoxConfig {

            @TransferConfig("modify.stackable-shulker-boxes")
            @GlobalConfig(value = "stackable-shulker-boxes", validator = StackableShulkerValidator.class, comment = {
                "潜影盒最大堆叠数量。",
                "false/1 表示关闭，true/2 表示启用基础堆叠，也可直接填写数量。"
            })
            public int stackableShulkerBoxes = 1;

            private static class StackableShulkerValidator implements ConfigValidator<Integer> {

                @Override
                public Integer loadConvert(Object value) throws IllegalArgumentException {
                    return switch (value) {
                        case String stringValue -> stringValue.equals("true") ? 2
                            : !MathUtils.isNumeric(stringValue) ? 1
                            : Integer.parseInt(stringValue);
                        case Integer integerValue -> integerValue;
                        case Boolean boolValue -> boolValue ? 2 : 1;
                        case null, default -> throw new IllegalArgumentException("stackable-shulker-boxes need string or integer or boolean");
                    };
                }

                @Override
                public Object saveConvert(Integer value) {
                    return value == 1 ? false
                        : value == 2 ? true
                        : value;
                }

                @Override
                public Integer stringConvert(String value) throws IllegalArgumentException {
                    return loadConvert(value);
                }

                @Override
                public void verify(Integer old, Integer value) throws IllegalArgumentException {
                    if (value < 1 || value > 99) {
                        throw new IllegalArgumentException("stackable-shulker-boxes need >= 1 and <= 99");
                    }
                }

                @Override
                public List<String> valueSuggest() {
                    return List.of("true", "false", "64", "32");
                }
            }

            @GlobalConfig(value = "same-nbt-stackable", comment = "只允许相同 NBT 的潜影盒主动堆叠。")
            public boolean sameNbtStackable = false;
        }

        @GlobalConfig(value = "force-void-trade", validator = ForceVoidTradeValidator.class, comment = "强制开启虚空交易，并联动打开 void-trade。")
        public boolean forceVoidTrade = false;

        private static class ForceVoidTradeValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                if (value) {
                    LeavesConfig.modify.oldMC.voidTrade = true;
                }
            }

            @Override
            public void runAfterLoader(Boolean value, boolean reload) {
                if (value) {
                    LeavesConfig.modify.oldMC.voidTrade = true;
                }
            }
        }

        @GlobalConfig(value = "mc-technical-survival-mode", validator = McTechnicalModeValidator.class, lock = true, comment = {
            "启用技术生存模式兼容调整。",
            "重启后生效。"
        })
        public boolean mcTechnicalMode = true;

        private static class McTechnicalModeValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                if (value) {
                    McTechnicalModeHelper.doMcTechnicalMode();
                }
            }
        }

        @GlobalConfig(value = "return-nether-portal-fix", comment = "修复返回地狱门时的位置处理问题。")
        public boolean netherPortalFix = false;

        @GlobalConfig(value = "use-vanilla-random", lock = true, validator = UseVanillaRandomValidator.class, comment = {
            "使用原版随机源行为。",
            "重启后生效。"
        })
        public boolean useVanillaRandom = false;

        private static class UseVanillaRandomValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                LeavesFeatureSet.register(LeavesFeature.of("use_vanilla_random", value));
            }
        }

        @GlobalConfig(value = "fix-update-suppression-crash", comment = "修复更新抑制导致的崩溃。")
        public boolean updateSuppressionCrashFix = true;

        @GlobalConfig(value = "fix-stuck-zombified-piglin-anger-target", comment = "修复僵尸猪灵仇恨目标卡住的问题。")
        public boolean fixStuckZombifiedPiglinAngerTarget = false;

        @GlobalConfig(value = "bedrock-break-list", lock = true, comment = {
            "启用基岩破坏名单。",
            "重启后生效。"
        })
        public boolean bedrockBreakList = false;

        @GlobalConfig(value = "disable-distance-check-for-use-item", validator = DisableDistanceCheckForUseItemValidator.class, comment = "禁用使用物品时的距离检查。")
        public boolean disableDistanceCheckForUseItem = false;

        private static class DisableDistanceCheckForUseItemValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                if (!value && old != null && LeavesConfig.protocol.alternativeBlockPlacement != ProtocolConfig.AlternativePlaceType.NONE) {
                    throw new IllegalArgumentException("alternative-block-placement is enable, disable-distance-check-for-use-item always need true");
                }
            }
        }

        @GlobalConfig(value = "no-feather-falling-trample", comment = "拥有摔落保护时不踩坏耕地。")
        public boolean noFeatherFallingTrample = false;

        @GlobalConfig(value = "shared-villager-discounts", comment = "村民折扣可在玩家间共享。")
        public boolean sharedVillagerDiscounts = false;

        @GlobalConfig(value = "disable-check-out-of-order-command", comment = "禁用乱序命令检查。")
        public boolean disableCheckOutOfOrderCommand = false;

        @GlobalConfig(value = "command-creeper", validator = CommandCreeperValidator.class, comment = {
            "启用 /creeper 命令。",
            "false 为关闭，true 为仅 OP 可用，字符串则作为所需权限节点。"
        })
        public String commandCreeper = "false";

        private static class CommandCreeperValidator extends StringConfigValidator {
            @Override
            public void verify(String old, String value) throws IllegalArgumentException {
                if (value == null || value.isBlank()) {
                    throw new IllegalArgumentException("command-creeper cannot be blank");
                }
                if (old != null && !old.equals(value)) {
                    org.leavesmc.leaves.command.RootNode.reloadLeavesCommands();
                }
            }

            @Override
            public List<String> valueSuggest() {
                return List.of("false", "true", "leaves.command.creeper");
            }
        }

        public boolean isCommandCreeperEnabled() {
            return !"false".equalsIgnoreCase(this.commandCreeper);
        }

        @GlobalConfig(value = "super-charged-creeper", comment = "增强闪电苦力怕，多生物击杀时每个生物都掉落头颅。")
        public boolean superChargedCreeper = false;

        @GlobalConfig(value = "player-drop-head", comment = "玩家被闪电苦力怕杀死时掉落玩家头颅。")
        public boolean playerDropHead = false;

        @GlobalConfig(value = "soft-deepslate", comment = "启用后深板岩及其变种与石头或圆石有相同硬度。")
        public boolean softDeepslate = false;

        @GlobalConfig(value = "soft-obsidian", comment = "启用后黑曜石与末地石有相同硬度。")
        public boolean softObsidian = false;

        @GlobalConfig(value = "soft-ores", comment = "启用后矿石与对应母岩有相同硬度。")
        public boolean softOres = false;

        @GlobalConfig(value = "restore-sulfur-cube-dispenser-equip-bug", comment = "还原发射器给硫方怪穿装备的旧行为。")
        public boolean restoreSulfurCubeDispenserEquipBug = false;

        @GlobalConfig(value = "boat-leash-elastic-distance", comment = "船连接拴绳时开始产生弹性拉扯的距离。")
        public double boatLeashElasticDistance = 4.0D;

        @GlobalConfig(value = "boat-leash-snap-distance", comment = "船连接拴绳时断裂的最大距离。")
        public double boatLeashSnapDistance = 40.0D;

        @GlobalConfig(value = "despawn-enderman-with-block", comment = "允许手持方块的末影人自然消失。")
        public boolean despawnEndermanWithBlock = false;

        @GlobalConfig(value = "creative-no-clip", validator = CreativeNoClipValidator.class, comment = "启用创造模式穿墙。")
        public boolean creativeNoClip = false;

        private static class CreativeNoClipValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                CarpetRules.register(CarpetRule.of("carpet", "creativeNoClip", value));
            }
        }

        @GlobalConfig(value = "shave-snow-layers", comment = "允许更方便地削减雪层厚度。")
        public boolean shaveSnowLayers = true;

        @GlobalConfig(value = "disable-packet-limit", comment = "禁用部分数据包频率或数量限制。")
        public boolean disablePacketLimit = false;

        @GlobalConfig(value = "lava-riptide", validator = LavaRiptideValidator.class, comment = "允许在岩浆中使用激流。")
        public boolean lavaRiptide = false;

        private static class LavaRiptideValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                LeavesFeatureSet.register(LeavesFeature.of("lava_riptide", value));
            }
        }

        @GlobalConfig(value = "no-block-update-command", validator = NoBlockUpdateValidator.class, comment = "是否启用 /nolight 命令。")
        public boolean noBlockUpdateCommand = false;

        private static class NoBlockUpdateValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                if (old != null && !old.equals(value)) {
                    Bukkit.getOnlinePlayers().stream()
                        .filter(sender -> LeavesCommand.hasPermission(sender, "blockupdate"))
                        .forEach(org.bukkit.entity.Player::updateCommands);
                }
            }
        }

        @GlobalConfig(value = "no-tnt-place-update", comment = "放置 TNT 时不触发方块更新。")
        public boolean noTNTPlaceUpdate = false;

        @GlobalConfig(value = "container-passthrough", comment = "允许特定情形下穿透容器进行交互。")
        public boolean containerPassthrough = false;

        @GlobalConfig(value = "avoid-anvil-too-expensive", validator = AnvilNotExpensiveValidator.class, comment = "避免铁砧出现“过于昂贵”限制。")
        public boolean avoidAnvilTooExpensive = false;

        private static class AnvilNotExpensiveValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                CarpetRules.register(CarpetRule.of("pca", "avoidAnvilTooExpensive", value));
            }
        }

        @GlobalConfig(value = "bow-infinity-fix", comment = "修复弓无限附魔的相关问题。")
        public boolean bowInfinityFix = false;

        public HopperCounterConfig hopperCounter = new HopperCounterConfig();

        @GlobalConfigCategory(value = "hopper-counter", comment = "漏斗计数器设置。")
        public static class HopperCounterConfig {
            @TransferConfig(value = "modify.hopper-counter", transformer = HopperCounterTransfer.class)
            @TransferConfig("modify.counter.enable")
            @GlobalConfig(value = "enable", validator = HopperCounterValidator.class, comment = "是否启用漏斗计数器。")
            public boolean enable = false;

            private static class HopperCounterValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (old != null && !old.equals(value)) {
                        Bukkit.getOnlinePlayers().stream()
                            .filter(sender -> LeavesCommand.hasPermission(sender, "counter"))
                            .forEach(org.bukkit.entity.Player::updateCommands);
                    }
                }
            }

            @TransferConfig("modify.counter.unlimited-speed")
            @GlobalConfig(value = "unlimited-speed", comment = "是否启用无速度上限的漏斗计数。")
            public boolean unlimitedSpeed = false;

            private static class HopperCounterTransfer implements ConfigTransformer<Object, Boolean> {
                @Override
                public Boolean transform(Object object) throws StopTransformException {
                    if (object instanceof Boolean) {
                        return (Boolean) object;
                    } else {
                        throw new StopTransformException();
                    }
                }
            }
        }

        @GlobalConfig(value = "spider-jockeys-drop-gapples", validator = JockeysDropGAppleValidator.class, comment = "蜘蛛骑士掉落金苹果的概率，-1 表示关闭。")
        public double spiderJockeysDropGapples = -1.0;

        private static class JockeysDropGAppleValidator extends DoubleConfigValidator {
            @Override
            public void verify(Double old, Double value) throws IllegalArgumentException {
                if (value > 1.0) {
                    throw new IllegalArgumentException("spider-jockeys-drop-gapples need <= 1.0f");
                }
            }
        }

        @GlobalConfig(value = "renewable-deepslate", comment = "是否启用可再生深板岩。")
        public boolean renewableDeepslate = false;

        @GlobalConfig(value = "renewable-sponges", comment = "是否启用可再生海绵。")
        public boolean renewableSponges = false;

        @GlobalConfig(value = "renewable-coral", validator = RenewableCoralValidator.class, comment = "可再生珊瑚模式。")
        public RenewableCoralType renewableCoral = RenewableCoralType.FALSE;

        public enum RenewableCoralType {
            FALSE, TRUE, EXPANDED
        }

        private static class RenewableCoralValidator extends EnumConfigValidator<RenewableCoralType> {
            @Override
            public void verify(RenewableCoralType old, RenewableCoralType value) throws IllegalArgumentException {
                CarpetRules.register(CarpetRule.of("carpet", "renewableCoral", value));
            }
        }

        @GlobalConfig(value = "disable-vault-blacklist", comment = "禁用宝库的黑名单限制。")
        public boolean disableVaultBlacklist = false;

        @SuppressWarnings("unused")
        @GlobalConfig(value = "exp-orb-absorb-mode", validator = ExpOrbModeValidator.class, comment = "经验球吸收模式。")
        private ExpOrbAbsorbMode expOrbAbsorbMode = ExpOrbAbsorbMode.VANILLA;

        public Predicate<ServerPlayer> fastAbsorbPredicate = player -> false;

        public enum ExpOrbAbsorbMode {
            VANILLA, FAST, FAST_CREATIVE
        }

        private static class ExpOrbModeValidator extends EnumConfigValidator<ExpOrbAbsorbMode> {
            @Override
            public void verify(ExpOrbAbsorbMode old, ExpOrbAbsorbMode value) throws IllegalArgumentException {
                LeavesConfig.modify.fastAbsorbPredicate = switch (value) {
                    case FAST -> player -> true;
                    case VANILLA -> player -> false;
                    case FAST_CREATIVE -> Player::hasInfiniteMaterials;
                };
            }
        }

        @GlobalConfig(value = "follow-tick-sequence-merge", comment = "是否跟随 tick 序列合并逻辑。")
        public boolean followTickSequenceMerge = false;
    }

    public static PerformanceConfig performance = new PerformanceConfig();

    @GlobalConfigCategory(value = "performance", comment = "性能优化相关设置。部分选项偏实验性，建议结合实际玩法验证。")
    public static class PerformanceConfig {

        public PerformanceRemoveConfig remove = new PerformanceRemoveConfig();

        @GlobalConfigCategory(value = "remove", comment = "移除部分热点 Lambda 分配，减少额外对象创建。")
        public static class PerformanceRemoveConfig {
            @GlobalConfig(value = "tick-guard-lambda", comment = "优化 tick 守卫中的 Lambda 创建。")
            public boolean tickGuardLambda = true;

            @GlobalConfig(value = "damage-lambda", comment = "优化伤害处理中的 Lambda 创建。")
            public boolean damageLambda = true;
        }

        @GlobalConfig(value = "optimized-dragon-respawn", comment = "优化末影龙重生流程的性能开销。")
        public boolean optimizedDragonRespawn = false;

        @GlobalConfig(value = "dont-send-useless-entity-packets", comment = "不发送无意义的实体数据包，减少网络开销。")
        public boolean dontSendUselessEntityPackets = true;

        @GlobalConfig(value = "enable-suffocation-optimization", comment = "启用窒息检测优化。")
        public boolean enableSuffocationOptimization = true;

        @GlobalConfig(value = "inactive-goal-selector-disable", comment = "禁用非活跃实体的目标选择器更新。")
        public boolean throttleInactiveGoalSelectorTick = false;

        @GlobalConfig(value = "reduce-entity-allocations", comment = "减少实体相关对象分配。")
        public boolean reduceEntityAllocations = true;

        @GlobalConfig(value = "cache-climb-check", comment = "缓存攀爬检查结果。")
        public boolean cacheClimbCheck = true;

        @GlobalConfig(value = "reduce-chuck-load-and-lookup", comment = "减少区块加载与查找次数。")
        public boolean reduceChuckLoadAndLookup = true;

        @GlobalConfig(value = "cache-ignite-odds", comment = "缓存点燃概率计算结果。")
        public boolean cacheIgniteOdds = true;

        @GlobalConfig(value = "faster-chunk-serialization", comment = "启用更快的区块序列化。")
        public boolean fasterChunkSerialization = true;

        @GlobalConfig(value = "skip-secondary-POI-sensor-if-absent", comment = "缺少次级兴趣点时跳过对应传感器。")
        public boolean skipSecondaryPOISensorIfAbsent = true;

        @GlobalConfig(value = "store-mob-counts-in-array", comment = "使用数组存储生物数量统计。")
        public boolean storeMobCountsInArray = true;

        @GlobalConfig(value = "optimize-noise-generation", comment = "优化噪声生成过程。")
        public boolean optimizeNoiseGeneration = false;

        @GlobalConfig(value = "optimize-sun-burn-tick", comment = "优化生物日照燃烧 tick。")
        public boolean optimizeSunBurnTick = true;

        @GlobalConfig(value = "optimized-CubePointRange", comment = "优化 CubePointRange 相关计算。")
        public boolean optimizedCubePointRange = true;

        @GlobalConfig(value = "check-frozen-ticks-before-landing-block", comment = "落地方块前先检查冻结 tick，避免无效处理。")
        public boolean checkFrozenTicksBeforeLandingBlock = true;

        @GlobalConfig(value = "skip-entity-move-if-movement-is-zero", comment = "实体位移为 0 时跳过移动逻辑。")
        public boolean skipEntityMoveIfMovementIsZero = true;

        @GlobalConfig(value = "skip-cloning-advancement-criteria", comment = "跳过进度条件克隆以减少开销。")
        public boolean skipCloningAdvancementCriteria = false;

        @GlobalConfig(value = "skip-negligible-planar-movement-multiplication", comment = "忽略极小平面位移乘算。")
        public boolean skipNegligiblePlanarMovementMultiplication = true;

        @GlobalConfig(value = "sleeping-block-entity", lock = true, comment = "启用沉睡方块实体优化。")
        public boolean sleepingBlockEntity = false;

        @GlobalConfig(value = "equipment-tracking", lock = true, comment = "启用装备追踪优化。")
        public boolean equipmentTracking = false;
    }

    public static ProtocolConfig protocol = new ProtocolConfig();

    @GlobalConfigCategory(value = "protocol", comment = "客户端协议兼容与同步功能设置。")
    public static class ProtocolConfig {

        @GlobalConfig(value = "strict-mode", comment = "启用严格协议模式。")
        public boolean strictMode = false;

        public BladerenConfig bladeren = new BladerenConfig();

        @GlobalConfigCategory(value = "bladeren", comment = "Bladeren 协议设置。")
        public static class BladerenConfig {
            @GlobalConfig(value = "protocol", comment = "是否启用 Bladeren 协议支持。")
            public boolean enable = true;

            @GlobalConfig(value = "mspt-sync-protocol", validator = MSPTSyncValidator.class, comment = "是否启用 MSPT 同步协议。")
            public boolean msptSyncProtocol = false;

            private static class MSPTSyncValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    LeavesFeatureSet.register(LeavesFeature.of("mspt_sync", value));
                }
            }

            @GlobalConfig(value = "mspt-sync-tick-interval", validator = MSPTSyncIntervalValidator.class, comment = "MSPT 同步协议的同步间隔 tick 数。")
            public int msptSyncTickInterval = 20;

            private static class MSPTSyncIntervalValidator extends IntConfigValidator {
                @Override
                public void verify(Integer old, Integer value) throws IllegalArgumentException {
                    if (value <= 0) {
                        throw new IllegalArgumentException("mspt-sync-tick-interval need > 0");
                    }
                }
            }
        }

        public AprilFoolsConfig aprilFools = new AprilFoolsConfig();

        @GlobalConfigCategory(value = "april-fools", comment = "愚人节协议设置。")
        public static class AprilFoolsConfig {
            @GlobalConfig(value = "protocol", comment = "是否启用愚人节相关客户端协议。")
            public boolean enable = true;
        }

        public SyncmaticaConfig syncmatica = new SyncmaticaConfig();

        @GlobalConfigCategory(value = "syncmatica", comment = "Syncmatica 协议设置。")
        public static class SyncmaticaConfig {
            @GlobalConfig(value = "enable", validator = SyncmaticaValidator.class, comment = "是否启用 Syncmatica 协议。")
            public boolean enable = false;

            public static class SyncmaticaValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    SyncmaticaProtocol.init(value);
                }
            }

            @GlobalConfig(value = "quota", comment = "是否启用 Syncmatica 配额限制。")
            public boolean useQuota = false;

            @GlobalConfig(value = "quota-limit", comment = "Syncmatica 配额上限。")
            public int quotaLimit = 40000000;
        }

        public PCAConfig pca = new PCAConfig();

        @GlobalConfigCategory(value = "pca", comment = "PCA 同步协议设置。")
        public static class PCAConfig {
            @TransferConfig("protocol.pca-sync-protocol")
            @GlobalConfig(value = "pca-sync-protocol", validator = PcaValidator.class, comment = "是否启用 PCA 同步协议。")
            public boolean enable = false;

            public static class PcaValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (old != null && old != value) {
                        PcaSyncProtocol.onConfigModify(value);
                    }
                }
            }

            @TransferConfig("protocol.pca-sync-player-entity")
            @GlobalConfig(value = "pca-sync-player-entity", comment = "PCA 玩家实体同步范围。")
            public PcaPlayerEntityType syncPlayerEntity = PcaPlayerEntityType.OPS;

            public enum PcaPlayerEntityType {
                NOBODY, BOT, OPS, OPS_AND_SELF, EVERYONE
            }
        }

        public AppleSkinConfig appleskin = new AppleSkinConfig();

        @GlobalConfigCategory(value = "appleskin", comment = "AppleSkin 协议设置。")
        public static class AppleSkinConfig {
            @TransferConfig("protocol.appleskin-protocol")
            @GlobalConfig(value = "protocol", comment = "是否启用 AppleSkin 协议。")
            public boolean enable = false;

            @GlobalConfig(value = "sync-tick-interval", comment = "AppleSkin 数据同步间隔 tick 数。")
            public int syncTickInterval = 20;
        }

        public ServuxConfig servux = new ServuxConfig();

        @GlobalConfigCategory(value = "servux", comment = "Servux 协议设置。")
        public static class ServuxConfig {
            @TransferConfig("protocol.servux-protocol")
            @GlobalConfig(value = "structure-protocol", comment = "是否启用 Servux 结构协议。")
            public boolean structureProtocol = false;

            @GlobalConfig(value = "entity-protocol", comment = "是否启用 Servux 实体协议。")
            public boolean entityProtocol = false;

            @GlobalConfig(value = "hud-metadata-protocol", comment = "是否启用 HUD 元数据协议。")
            public boolean hudMetadataProtocol = false;

            @GlobalConfig(value = "hud-logger-protocol", comment = "是否启用 HUD 日志协议。")
            public boolean hudLoggerProtocol = false;

            @GlobalConfig(value = "hud-enabled-loggers", comment = "允许 HUD 显示的日志器列表。")
            public List<DataLogger.Type> hudEnabledLoggers = List.of(DataLogger.Type.TPS, DataLogger.Type.MOB_CAPS);

            @GlobalConfig(value = "hud-update-interval", comment = "HUD 更新间隔。")
            public int hudUpdateInterval = 1;

            @GlobalConfig(value = "hud-metadata-protocol-share-seed", comment = "HUD 元数据协议是否共享种子。")
            public boolean hudMetadataShareSeed = true;

            public LitematicsConfig litematics = new LitematicsConfig();

            @GlobalConfigCategory(value = "litematics", comment = "Litematics 协议设置。")
            public static class LitematicsConfig {

                @TransferConfig("protocol.servux.litematics-protocol")
                @GlobalConfig(value = "enable", validator = LitematicsProtocolValidator.class, comment = "是否启用 Litematics 协议。")
                public boolean enable = false;

                @GlobalConfig(value = "max-nbt-size", validator = MaxNbtSizeValidator.class, comment = "Litematics 单次传输允许的最大 NBT 大小。")
                public long maxNbtSize = 2097152;

                public static class MaxNbtSizeValidator extends LongConfigValidator {

                    @Override
                    public void verify(Long old, Long value) throws IllegalArgumentException {
                        if (value <= 0) {
                            throw new IllegalArgumentException("Max nbt size can not be <= 0");
                        }
                    }
                }

                public static class LitematicsProtocolValidator extends BooleanConfigValidator {
                    @Override
                    public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                        PluginManager pluginManager = MinecraftServer.getServer().server.getPluginManager();
                        if (value) {
                            if (pluginManager.getPermission("leaves.protocol.litematics") == null) {
                                pluginManager.addPermission(new Permission("leaves.protocol.litematics", PermissionDefault.OP));
                            }
                        } else {
                            pluginManager.removePermission("leaves.protocol.litematics");
                        }
                    }
                }
            }
        }

        @GlobalConfig(value = "bbor-protocol", comment = "是否启用 BBOR 协议。")
        public boolean bborProtocol = false;

        @GlobalConfig(value = "jade-protocol", comment = "是否启用 Jade 协议。")
        public boolean jadeProtocol = false;

        @GlobalConfig(value = "alternative-block-placement", validator = AlternativePlaceValidator.class, comment = "替代方块放置模式。")
        public AlternativePlaceType alternativeBlockPlacement = AlternativePlaceType.NONE;

        public enum AlternativePlaceType {
            NONE, CARPET, CARPET_FIX, LITEMATICA
        }

        private static class AlternativePlaceValidator extends EnumConfigValidator<AlternativePlaceType> {
            @Override
            public void verify(AlternativePlaceType old, AlternativePlaceType value) throws IllegalArgumentException {
                if (value != AlternativePlaceType.NONE) {
                    LeavesConfig.modify.disableDistanceCheckForUseItem = true;
                }
            }

            @Override
            public void runAfterLoader(AlternativePlaceType value, boolean reload) {
                if (value != AlternativePlaceType.NONE) {
                    LeavesConfig.modify.disableDistanceCheckForUseItem = true;
                }
            }
        }

        @GlobalConfig(value = "xaero-map-protocol", comment = "是否启用 Xaero 地图协议。")
        public boolean xaeroMapProtocol = false;

        @GlobalConfig(value = "xaero-map-server-id", comment = "Xaero 地图服务器 ID。")
        public int xaeroMapServerID = new Random().nextInt();

        @GlobalConfig(value = "leaves-carpet-support", comment = "是否启用 Leaves 与 Carpet 的协议兼容支持。")
        public boolean leavesCarpetSupport = false;

        @GlobalConfig(value = "rei-server-protocol", validator = ReiValidator.class, comment = "是否启用 REI 服务端协议。")
        public boolean reiServerProtocol = false;

        public static class ReiValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                if (old != value && value != null) {
                    REIServerProtocol.onConfigModify(value);
                }
            }
        }

        @GlobalConfig(value = "chat-image-protocol", comment = "是否启用聊天图片协议。")
        public boolean chatImageProtocol = false;
    }

    public static MiscConfig mics = new MiscConfig();

    @GlobalConfigCategory(value = "misc", comment = "杂项功能与服务端行为设置。")
    public static class MiscConfig {

        public AsyncKeepaliveConfig asyncKeepalive = new AsyncKeepaliveConfig();

        @GlobalConfigCategory(value = "async-keepalive", comment = "异步 keepalive 设置。")
        public static class AsyncKeepaliveConfig {

            @GlobalConfig(value = "enable", lock = true, comment = "是否启用异步 keepalive。")
            public boolean enable = false;

            @GlobalConfig(value = "timeout-seconds", lock = true, validator = TimeoutSecondsValidator.class, comment = "异步 keepalive 超时时间，单位秒。")
            public int timeoutSeconds = 20;

            public long getTimeoutMillis() {
                return this.timeoutSeconds * 1000L;
            }

            private static class TimeoutSecondsValidator extends IntConfigValidator {
                @Override
                public void verify(Integer old, Integer value) throws IllegalArgumentException {
                    if (value <= 0) {
                        throw new IllegalArgumentException("timeout-seconds need > 0");
                    }
                }
            }
        }

        public AutoUpdateConfig autoUpdate = new AutoUpdateConfig();

        @GlobalConfigCategory(value = "auto-update", comment = "自动更新设置。")
        public static class AutoUpdateConfig {
            @GlobalConfig(value = "enable", lock = true, validator = AutoUpdateValidator.class, comment = "是否启用自动更新。")
            public boolean enable = false;

            private static class AutoUpdateValidator extends BooleanConfigValidator {
                @Override
                public void runAfterLoader(Boolean value, boolean reload) {
                    if (!reload) {
                        LeavesUpdateHelper.init();
                        if (value) {
                            LeavesLogger.LOGGER.warn("Auto-Update is not completely safe. Enabling it may cause data security problems!");
                        }
                    }
                }
            }

            @GlobalConfig(value = "download-source", lock = true, validator = DownloadSourceValidator.class, comment = "自动更新的下载源。")
            public String source = "application";

            public static class DownloadSourceValidator extends StringConfigValidator {
                private static final List<String> suggestSourceList = List.of("application", "cloud");

                @Override
                public List<String> valueSuggest() {
                    return suggestSourceList;
                }
            }

            @GlobalConfig(value = "allow-experimental", comment = "是否允许自动更新到实验版本。")
            public Boolean allowExperimental = false;

            @GlobalConfig(value = "time", lock = true, comment = "自动更新检查时间列表。")
            public List<String> updateTime = List.of("14:00", "2:00");
        }

        public ExtraYggdrasilConfig yggdrasil = new ExtraYggdrasilConfig();

        @GlobalConfigCategory(value = "extra-yggdrasil-service", comment = "额外 Yggdrasil 验证服务设置。")
        public static class ExtraYggdrasilConfig {
            @GlobalConfig(value = "enable", validator = ExtraYggdrasilValidator.class, comment = "是否启用额外 Yggdrasil 服务。")
            public boolean enable = false;

            public static class ExtraYggdrasilValidator extends BooleanConfigValidator {
                @Override
                public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                    if (value) {
                        LeavesLogger.LOGGER.warn("extra-yggdrasil-service is an unofficial support. Enabling it may cause data security problems!");
                        GlobalConfiguration.get().unsupportedSettings.performUsernameValidation = true; // always check username
                    }
                }
            }

            @GlobalConfig(value = "login-protect", comment = "是否启用额外登录保护。")
            public boolean loginProtect = false;

            @SuppressWarnings("unused")
            @GlobalConfig(value = "urls", lock = true, validator = ExtraYggdrasilUrlsValidator.class, comment = "额外 Yggdrasil 服务地址列表。")
            private List<String> serviceList = List.of("https://url.with.authlib-injector-yggdrasil");

            public static class ExtraYggdrasilUrlsValidator extends ListConfigValidator.STRING {
                @Override
                public void verify(List<String> old, List<String> value) throws IllegalArgumentException {
                    LeavesMinecraftSessionService.initExtraYggdrasilList(value);
                }
            }
        }

        @GlobalConfig(value = "disable-method-profiler", comment = "禁用方法性能分析器。")
        public boolean disableMethodProfiler = true;

        @TransferConfig("no-chat-sign")
        @GlobalConfig(value = "no-chat-sign", comment = "禁用聊天签名要求。")
        public boolean noChatSign = true;

        @GlobalConfig(value = "dont-respond-ping-before-start-fully", comment = "服务端未完全启动前不响应 ping。")
        public boolean dontRespondPingBeforeStart = true;

        @GlobalConfig(value = "server-lang", lock = true, validator = ServerLangValidator.class, comment = "服务端语言。")
        public String serverLang = "en_us";

        private static class ServerLangValidator extends StringConfigValidator {
            private static final List<String> supportLang = new ArrayList<>(List.of("en_us"));

            @Override
            public void verify(String old, String value) throws IllegalArgumentException {
                if (!ServerI18nUtil.finishPreload ||
                    !ServerI18nUtil.tryAppendLanguages(supportLang)) {
                    return;
                }
                if (!supportLang.contains(value)) {
                    throw new IllegalArgumentException("lang " + value + " not supported");
                }
            }

            @Override
            public List<String> valueSuggest() {
                return supportLang;
            }
        }

        @GlobalConfig(value = "server-mod-name", comment = "服务器对外显示的模组名。")
        public String serverModName = "Leaves";

        @GlobalConfig(value = "bstats-privacy-mode", comment = "启用 bStats 隐私模式。")
        public boolean bstatsPrivacyMode = false;

        @GlobalConfig(value = "force-minecraft-command", lock = true, comment = "强制使用原版命令命名空间。")
        public boolean forceMinecraftCommand = false;

        @GlobalConfig(value = "leaves-packet-event", comment = "是否启用 Leaves 数据包事件。")
        public boolean leavesPacketEvent = false;
    }

    public static RegionConfig region = new RegionConfig();

    @GlobalConfigCategory(value = "region", comment = "区块区域文件格式与写盘设置。")
    public static class RegionConfig {

        @GlobalConfig(value = "format", lock = true, validator = RegionFormatValidator.class, comment = "区域文件格式。")
        public RegionFileFormat format = RegionFileFormat.ANVIL;

        private static class RegionFormatValidator extends EnumConfigValidator<RegionFileFormat> {
            @Override
            public void verify(RegionFileFormat old, RegionFileFormat value) throws IllegalArgumentException {
                IRegionFileFactory.initFirstRegion(value);
            }
        }

        public LinearConfig linear = new LinearConfig();

        @GlobalConfigCategory(value = "linear", comment = "Linear 区域格式设置。")
        public static class LinearConfig {

            @GlobalConfig(value = "version", lock = true, comment = "Linear 区域格式版本。")
            public LinearVersion version = LinearVersion.V2;

            @GlobalConfig(value = "flush-max-threads", lock = true, comment = "Linear 写盘最大线程数。小于等于 0 时按 CPU 核心数推导。")
            public int flushThreads = 6;

            public int getLinearFlushThreads() {
                if (flushThreads <= 0) {
                    return Math.max(Runtime.getRuntime().availableProcessors() + flushThreads, 1);
                } else {
                    return flushThreads;
                }
            }

            @GlobalConfig(value = "flush-delay-ms", lock = true, comment = "Linear 延迟写盘时间，单位毫秒。")
            public int flushDelayMs = 100;

            @GlobalConfig(value = "region-unload-idle-ms", lock = true, comment = "区域空闲多久后允许卸载，单位毫秒。")
            public int regionUnloadIdleMs = 600000;

            @GlobalConfig(value = "region-unload-check-interval-ms", lock = true, comment = "检查区域卸载的间隔，单位毫秒。")
            public int regionUnloadCheckIntervalMs = 30000;

            @GlobalConfig(value = "max-flush-per-run", lock = true, comment = "每轮最多刷新的区域数量。")
            public int maxFlushPerRun = 256;

            @GlobalConfig(value = "use-virtual-thread", lock = true, comment = "是否使用虚拟线程执行 Linear 写盘。")
            public boolean useVirtualThread = true;

            @GlobalConfig(value = "compression-level", lock = true, validator = LinearCompressValidator.class, comment = "Linear 压缩等级，范围 1 到 22。")
            public int compressionLevel = 1;

            private static class LinearCompressValidator extends IntConfigValidator {
                @Override
                public void verify(Integer old, Integer value) throws IllegalArgumentException {
                    if (value < 1 || value > 22) {
                        throw new IllegalArgumentException("linear.compression-level need between 1 and 22");
                    }
                }
            }
        }
    }

    public static FixConfig fix = new FixConfig();

    @GlobalConfigCategory(value = "fix", comment = "兼容性修复与行为纠正设置。")
    public static class FixConfig {
        @GlobalConfig(value = "vanilla-hopper", comment = "使用更接近原版的漏斗行为。")
        public boolean vanillaHopper = false;

        @GlobalConfig(value = "vanilla-display-name", validator = DisplayNameValidator.class, comment = "使用原版风格的玩家显示名。")
        public boolean vanillaDisplayName = true;

        private static class DisplayNameValidator extends BooleanConfigValidator {
            @Override
            public void verify(Boolean old, Boolean value) throws IllegalArgumentException {
                if (value == old) {
                    return;
                }
                for (ServerPlayer player : MinecraftServer.getServer().getPlayerList().getPlayers()) {
                    player.adventure$displayName = value ? PaperAdventure.asAdventure(player.getDisplayName()) : Component.text(player.getScoreboardName());
                }
            }
        }

        @GlobalConfig(value = "vanilla-portal-handle", comment = "使用原版传送门处理逻辑。")
        public boolean vanillaPortalHandle = true;

        @GlobalConfig(value = "collision-behavior", validator = CollisionBehaviorValidator.class, comment = "碰撞行为模式。")
        public CollisionBehavior collisionBehavior = CollisionBehavior.PAPER;

        public enum CollisionBehavior {
            VANILLA, PAPER
        }

        private static class CollisionBehaviorValidator extends EnumConfigValidator<CollisionBehavior> {
            @Override
            public CollisionBehavior stringConvert(@NotNull String value) throws IllegalArgumentException {
                if (value.equalsIgnoreCase("BLOCK_SHAPE_VANILLA")) {
                    LeavesLogger.LOGGER.warn("Paper has updated the collision behavior to BLOCK_SHAPE_VANILLA mode, converting this to PAPER...");
                    value = "PAPER";
                }
                return super.stringConvert(value);
            }
        }

        @GlobalConfig(value = "stacked-container-destroyed-drop", comment = "堆叠容器被破坏时按堆叠内容掉落物品。")
        public boolean stackedContainerDestroyedDrop = true;
    }
}
