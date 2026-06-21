package org.leavesmc.leaves.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.jetbrains.annotations.NotNull;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.GREEN;
import static net.kyori.adventure.text.format.NamedTextColor.RED;

public final class CreeperCommand extends RootNode {

    public static final CreeperCommand INSTANCE = new CreeperCommand();
    public static final String PERMISSION = "leaves.command.creeper";

    private CreeperCommand() {
        super("creeper", PERMISSION);
        children(TargetNode::new);
    }

    @Override
    public boolean requires(@NotNull CommandSourceStack source) {
        return org.leavesmc.leaves.LeavesConfig.modify.isCommandCreeperAllowed(source.getSender());
    }

    private static boolean explode(CommandContext context, ServerPlayer target, float power) {
        if (power <= 0.0F) {
            context.getSender().sendMessage(text("爆炸威力必须大于 0", RED));
            return false;
        }

        target.level().explode(null, target.getX(), target.getY(), target.getZ(), power, false, Level.ExplosionInteraction.NONE);
        context.getSender().sendMessage(text("已在 " + target.getScoreboardName() + " 周围制造苦力怕爆炸", GREEN));
        return true;
    }

    private static final class TargetNode extends ArgumentNode<PlayerSelectorArgumentResolver> {
        private TargetNode() {
            super("target", ArgumentTypes.player());
            children(PowerNode::new);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) throws CommandSyntaxException {
            return explode(context, ((CraftPlayer) context.getArgument(TargetNode.class).resolve(context.getSource()).getFirst()).getHandle(), 3.0F);
        }
    }

    private static final class PowerNode extends ArgumentNode<Float> {
        private PowerNode() {
            super("power", FloatArgumentType.floatArg(0.1F, 32.0F));
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) throws CommandSyntaxException {
            return explode(
                context,
                ((CraftPlayer) context.getArgument(TargetNode.class).resolve(context.getSource()).getFirst()).getHandle(),
                context.getArgument(PowerNode.class)
            );
        }
    }
}
