package net.necrocraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.necrocraft.core.ModAttachments;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.ModEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.item.ModItems;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusType;
import net.necrocraft.world.item.bonus.BonusUtil;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Registers and handles the {@code /summon-minion} command, which lets a
 * game master spawn a tamed {@link AbstractMinion} owned by the executing player.
 */
public class NecroCraftCommands {

    /** Number of bonus slots of a minion. */
    private static final int MAX_BONUSES = 8;

    /** Suggests every minion registered in {@link ModEntity}. */
    private static final SuggestionProvider<CommandSourceStack> MINION_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(ModEntity.minions().keySet(), builder);

    /**
     * Registers the {@code /summon-minion} command against the given dispatcher.
     * <p>
     * The command requires {@link PermissionLevel#GAMEMASTERS} and takes a single
     * mandatory {@code type} argument, followed by an optional list of up to
     * {@value #MAX_BONUSES} bonuses: {@code {necrocraft:a, necrocraft:b}}.
     *
     * @param dispatcher the Brigadier command dispatcher to register the command with
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("summon-minion")
                        .requires(source -> source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests(MINION_SUGGESTIONS)
                                .executes(NecroCraftCommands::summonMinion)
                                .then(Commands.argument("bonuses", StringArgumentType.greedyString())
                                        .suggests(NecroCraftCommands::suggestBonuses)
                                        .executes(NecroCraftCommands::summonMinion)
                                )
                        )
        );

        dispatcher.register(
                Commands.literal("soul-gauge")
                        .requires(source -> source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                        .then(Commands.literal("add")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, 100f))
                                                .executes(ctx -> adjustSoulGauge(ctx, SoulGaugeOperation.ADD))
                                        )
                                )
                        )
                        .then(Commands.literal("remove")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, 100f))
                                                .executes(ctx -> adjustSoulGauge(ctx, SoulGaugeOperation.REMOVE))
                                        )
                                )
                        )
                        .then(Commands.literal("set")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, 100f))
                                                .executes(ctx -> adjustSoulGauge(ctx, SoulGaugeOperation.SET))
                                        )
                                )
                        )
        );
    }

    /**
     * The three ways {@code /soul-gauge} can update a player's soul gauge value.
     */
    private enum SoulGaugeOperation {
        ADD,
        REMOVE,
        SET
    }

    /**
     * Suggests the opening brace, then the bonuses compatible with those already in the list.
     * Only the entry being typed (after the last brace or comma) is replaced.
     */
    private static CompletableFuture<Suggestions> suggestBonuses(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String input = builder.getRemaining();

        if (input.isEmpty()) {
            return builder.suggest("{").buildFuture();
        }
        if (!input.startsWith("{") || input.contains("}")) {
            return builder.buildFuture();
        }

        int start = Math.max(input.indexOf('{'), input.lastIndexOf(',')) + 1;
        while (start < input.length() && input.charAt(start) == ' ') {
            start++;
        }
        String typed = input.substring(start).toLowerCase(Locale.ROOT);

        List<AbstractBonusItem> selected = new ArrayList<>();
        int lastComma = input.lastIndexOf(',');
        if (lastComma > 0) {
            for (String name : input.substring(1, lastComma).split(",")) {
                Identifier id = bonusId(name.trim());
                if (id != null) {
                    BonusUtil.resolve(id).ifPresent(selected::add);
                }
            }
        }

        SuggestionsBuilder entryBuilder = builder.createOffset(builder.getStart() + start);

        // A complete bonus name: offer to continue or close the list.
        Identifier typedId = bonusId(typed);
        AbstractBonusItem complete = typedId == null ? null : BonusUtil.resolve(typedId).orElse(null);
        if (complete != null && isCompatible(complete, selected)) {
            if (selected.size() + 1 < MAX_BONUSES) {
                entryBuilder.suggest(typed + ",");
            }
            entryBuilder.suggest(typed + "}");
        }

        if (selected.size() < MAX_BONUSES) {
            ModItems.ITEMS.getEntries().stream()
                    .filter(entry -> entry.get() instanceof AbstractBonusItem bonus && isCompatible(bonus, selected))
                    .map(entry -> entry.getId())
                    .filter(id -> id.toString().startsWith(typed) || id.getPath().startsWith(typed))
                    .forEach(id -> entryBuilder.suggest(id.toString()));
        }

        return entryBuilder.buildFuture();
    }

    /**
     * @return the identifier for {@code name} (the mod namespace is assumed when omitted),
     * or {@code null} if the name is empty or malformed
     */
    private static Identifier bonusId(String name) {
        if (name.isEmpty()) {
            return null;
        }
        return name.contains(":") ? Identifier.tryParse(name) : Identifier.tryBuild(NecroCraft.MODID, name);
    }

    /** No duplicates, at most one profession bonus and one post-mortem bonus. */
    private static boolean isCompatible(AbstractBonusItem candidate, List<AbstractBonusItem> selected) {
        if (selected.contains(candidate)) {
            return false;
        }
        BonusType type = candidate.getBonusTypes();
        return type == BonusType.PASSIVE
                || selected.stream().noneMatch(bonus -> bonus.getBonusTypes() == type);
    }

    /**
     * Executes {@code /summon-minion}: validates the bonuses, then spawns the minion
     * at the player's position with that player as its owner.
     *
     * @param ctx the Brigadier command context
     * @return {@code 1} on success, {@code 0} on failure
     */
    private static int summonMinion(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        String minionType = StringArgumentType.getString(ctx, "type");

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.necrocraft.summon_minion.not_player"));
            return 0;
        }

        // The "bonuses" argument is optional.
        boolean hasList = ctx.getNodes().stream().anyMatch(node -> node.getNode().getName().equals("bonuses"));
        String list = hasList ? StringArgumentType.getString(ctx, "bonuses").trim() : "{}";

        if (!list.startsWith("{") || !list.endsWith("}")) {
            source.sendFailure(Component.translatable("command.necrocraft.summon_minion.invalid_list"));
            return 0;
        }

        String content = list.substring(1, list.length() - 1).trim();
        String[] names = content.isEmpty() ? new String[0] : content.split(",", -1);

        if (names.length > MAX_BONUSES) {
            source.sendFailure(Component.translatable("command.necrocraft.summon_minion.too_many_bonuses", MAX_BONUSES));
            return 0;
        }

        List<Identifier> bonusIds = new ArrayList<>();
        List<AbstractBonusItem> bonuses = new ArrayList<>();
        for (String rawName : names) {
            String name = rawName.trim();
            Identifier id = bonusId(name);
            AbstractBonusItem bonus = id == null ? null : BonusUtil.resolve(id).orElse(null);

            if (bonus == null) {
                source.sendFailure(Component.translatable("command.necrocraft.summon_minion.unknown_bonus", name));
                return 0;
            }
            if (!isCompatible(bonus, bonuses)) {
                source.sendFailure(Component.translatable("command.necrocraft.summon_minion.incompatible_bonus", name));
                return 0;
            }
            bonusIds.add(id);
            bonuses.add(bonus);
        }

        ServerLevel level = source.getLevel();

        var type = ModEntity.minions().get(minionType.toLowerCase(Locale.ROOT));
        AbstractMinion minion = type == null ? null : type.get().create(level, EntitySpawnReason.COMMAND);

        if (minion == null) {
            source.sendFailure(Component.translatable("command.necrocraft.summon_minion.unknown_type", minionType));
            return 0;
        }

        minion.setOwner(player);
        minion.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        minion.setBonuses(bonusIds);
        level.addFreshEntity(minion);
        minion.fireSpawnTriggers();

        source.sendSuccess(
                () -> Component.translatable("command.necrocraft.summon_minion.success", minionType),
                false
        );

        return 1;
    }

    /**
     * Executes the {@code /soul-gauge <add|remove|set> <target> <value>} command:
     * updates the {@code target} player's {@link ModAttachments#SOUL_GAUGE} attachment
     * according to {@code operation}, then clamps the result to the {@code [0, 100]} range.
     * <p>
     * The {@code value} argument itself is already constrained to {@code [0, 100]} by its
     * Brigadier argument type, but the clamp is still applied after add/remove so the
     * resulting gauge value can never leave that range regardless of the current value.
     *
     * @param ctx       the Brigadier command context, providing the source, {@code target} and {@code value} arguments
     * @param operation whether to add, remove, or set the gauge value
     * @return {@code 1} on success
     */
    private static int adjustSoulGauge(CommandContext<CommandSourceStack> ctx, SoulGaugeOperation operation) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        float value = FloatArgumentType.getFloat(ctx, "value");

        float current = target.getData(ModAttachments.SOUL_GAUGE);
        float updated = switch (operation) {
            case ADD -> current + value;
            case REMOVE -> current - value;
            case SET -> value;
        };
        updated = Mth.clamp(updated, 0f, 100f);

        target.setData(ModAttachments.SOUL_GAUGE, updated);

        float finalUpdated = updated;
        source.sendSuccess(
                () -> Component.translatable("command.necrocraft.soul_gauge.success", target.getName(), finalUpdated),
                false
        );

        return 1;
    }
}