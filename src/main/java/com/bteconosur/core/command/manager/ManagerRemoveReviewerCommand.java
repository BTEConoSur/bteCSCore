package com.bteconosur.core.command.manager;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import com.bteconosur.core.chat.ChatUtil;
import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.command.GenericHelpCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.DiscordLogger;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.PermissionManager;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.util.PlaceholderUtils;

public class ManagerRemoveReviewerCommand extends BaseCommand {

    private final Set<String> paises = PaisRegistry.getInstance().getMap().values().stream().map(Pais::getNombre).collect(Collectors.toSet());

    public ManagerRemoveReviewerCommand() {
        super("removereviewer", "<nombre_pais> <uuid/nombre_reviewer>", "btecs.command.manager", CommandMode.PLAYER_ONLY);
        this.addSubcommand(new GenericHelpCommand(this));
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        PermissionManager permissionManager = PermissionManager.getInstance();
        PlayerRegistry playerRegistry = PlayerRegistry.getInstance();
        Player commandPlayer = playerRegistry.get(sender);
        Language language = commandPlayer.getLanguage();

        if (args.length != 2) {
            String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand());
            PlayerLogger.info(sender, message, (String) null);
            return true;
        }

        UUID uuid;
        Player targetPlayer;
        
        Pais pais = PaisRegistry.getInstance().get(args[0].toLowerCase());

        if (pais == null) {
            String message = LanguageHandler.getText(language, "pais-not-found").replace("%search%", args[0]);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        if (!permissionManager.isManager(commandPlayer, pais)) {
            String message = LanguageHandler.replaceMC("manager.not-manager-country", language, pais);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        try {
            uuid = UUID.fromString(args[1]);
            targetPlayer = playerRegistry.get(uuid);
        } catch (IllegalArgumentException exception) {
            targetPlayer = playerRegistry.findByName(args[1]);
        }

        if (targetPlayer == null) {
            String message = LanguageHandler.getText(language, "player-not-registered").replace("%player%", args[1]);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        if (!permissionManager.isReviewer(targetPlayer, pais)) {
            String message = LanguageHandler.replaceMC("reviewer.not-reviewer", language, targetPlayer, pais);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        targetPlayer = permissionManager.removeReviewer(targetPlayer, pais);
        
        PlayerLogger.info(targetPlayer, LanguageHandler.replaceMC("reviewer.remove.for-target", targetPlayer.getLanguage(), pais),
            ChatUtil.getDsReviewerRemoved(pais, targetPlayer.getLanguage()));
        if (!commandPlayer.equals(targetPlayer)) PlayerLogger.info(sender, LanguageHandler.replaceMC("reviewer.remove.success", language, targetPlayer, pais), (String) null);
        String countryLog = LanguageHandler.replaceDS("reviewer.remove.log", Language.getDefault(), commandPlayer, targetPlayer);
        countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), pais);
        DiscordLogger.countryLog(countryLog, pais);

        return true;
    }

    @Override
    protected List<String> tabCompleteArgs(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return paises.stream().filter(p -> p.toLowerCase().startsWith(args[0].toLowerCase())).toList();
        if (args.length == 2) return PlayerRegistry.getInstance().getPlayerNames(args[1]);
        return Collections.emptyList();
    }

    @Override
    protected boolean customPermissionCheck(CommandSender sender) {
        Player commandPlayer = PlayerRegistry.getInstance().get(((org.bukkit.entity.Player) sender).getUniqueId());
        return PermissionManager.getInstance().isManager(commandPlayer);
    }

}
