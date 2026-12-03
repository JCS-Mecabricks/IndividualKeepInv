package jcsmecabricks.individualkeepinv;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.server.players.NameAndId;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;

import static jcsmecabricks.individualkeepinv.KeepInvMap.kim;
import static net.minecraft.commands.Commands.literal;

public class IKeepInvCommand {

    public static void commandLogic (CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess, Commands.CommandSelection environment) {
        dispatcher.register(literal("ikeepinv")

                .then(literal("getdefault")
                        .requires (source -> source.permissions().hasPermission(Permission.Atom.create("command/level/2")))
                        .executes(ctx -> {
                            ctx.getSource().sendSystemMessage(Component.nullToEmpty("The current default state is: " + kim.keepInvDefault));
                            return 1;
                        }))

                .then(literal("default")
                        .requires (source -> source.permissions().hasPermission(Permission.Atom.create("command/level/2")))
                        .then(Commands.argument("boolean", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean bool = BoolArgumentType.getBool(ctx, "boolean");
                                    KeepInvMap.setDefaultState(bool);
                                    ctx.getSource().sendSystemMessage(Component.nullToEmpty("The default state is now: " + bool));
                                    return 1;
                                })))

                .then(literal("get")
                        .then(Commands.argument("target", GameProfileArgument.gameProfile())
                                .requires(source -> source.permissions().hasPermission(Permission.Atom.create("command/level/0")))
                                .executes(ctx -> {
                                    NameAndId player = singleProfile(ctx);
                                    if (player == null) return 0;
                                    if (ctx.getSource().permissions().hasPermission(Permission.Atom.create("command/level/2"))) {  // hasPermissionLevel also works for permission levels above specified, so this works for permission level 4 as well
                                        ctx.getSource().sendSystemMessage(Component.nullToEmpty(player.name() + "'s inventory state is currently: " + getPlayerState(ctx.getSource(), player)));
                                    }
                                    else if (isSelf(ctx.getSource(), player)) { // checks if player executing command is the same as the player passed to the command
                                        ctx.getSource().sendSystemMessage(Component.nullToEmpty(player.name() + "'s inventory state is currently: " + getPlayerState(ctx.getSource(), player)));
                                    }
                                    else {
                                        ctx.getSource().sendFailure(Component.nullToEmpty("Non-OP players cannot view other player's inventory states."));
                                    }
                                    return 1;
                                })))

                .then(literal("set")
                        .then(Commands.argument("target", GameProfileArgument.gameProfile())
                                .then(Commands.argument("boolean", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            NameAndId player = singleProfile(ctx);
                                            if (player == null) return 0;
                                            boolean bool = BoolArgumentType.getBool(ctx, "boolean");
                                            if (ctx.getSource().permissions().hasPermission(Permission.Atom.create("command/level/2"))) {  // hasPermissionLevel also works for permission levels above specified, so this works for permission level 4 as well
                                                setPlayerState(ctx.getSource(), player, bool);
                                                ctx.getSource().sendSystemMessage(Component.nullToEmpty(player.name() + "'s inventory state has been set to: " + bool));
                                            }
                                            else if (isSelf(ctx.getSource(), player)) { // checks if player executing command is the same as the player passed to the command
                                                setPlayerState(ctx.getSource(), player, bool);
                                                ctx.getSource().sendSystemMessage(Component.nullToEmpty(player.name() + "'s inventory state has been set to: " + bool));
                                            }
                                            else {
                                                ctx.getSource().sendFailure(Component.nullToEmpty("Non-OP players cannot alter other player's inventory states."));
                                            }
                                            return 1;
                                        })))));
    }

    private static NameAndId singleProfile(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        var profiles = GameProfileArgument.getGameProfiles(context, "target");
        if (profiles.size() == 1) return profiles.iterator().next();
        context.getSource().sendFailure(Component.literal("Specify exactly one player."));
        return null;
    }

    private static boolean isSelf(CommandSourceStack source, NameAndId target) {
        ServerPlayer player = source.getPlayer();
        return player != null && player.getUUID().equals(target.id());
    }

    private static boolean getPlayerState(CommandSourceStack source, NameAndId target) {
        KeepInvMap map = KeepInvMap.get(source.getServer().overworld());
        return map.invStateMap.getOrDefault(target.id(), map.keepInvDefault);
    }

    private static void setPlayerState(CommandSourceStack source, NameAndId target, boolean enabled) {
        KeepInvMap map = KeepInvMap.get(source.getServer().overworld());
        map.invStateMap.put(target.id(), enabled);
        map.setDirty();
    }
}
