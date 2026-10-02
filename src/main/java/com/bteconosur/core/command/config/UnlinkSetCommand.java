package com.bteconosur.core.command.config;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.menu.ConfirmationMenu;
import com.bteconosur.core.util.DiscordLogger;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.discord.util.LinkService;

public class UnlinkSetCommand extends BaseCommand {

    private ConfirmationMenu confirmationMenu;

    public UnlinkSetCommand() {
        super("set", "<uuid/nombre>", "btecs.command.unlink.set", CommandMode.PLAYER_ONLY);
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Player commandPlayer = Player.getBTECSPlayer((org.bukkit.entity.Player) sender);
        Language language = commandPlayer.getLanguage();
        if (args.length != 1) {
            String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand().replace(" " + command, ""));
            PlayerLogger.info(sender, message, (String) null);
            return true;
        }

        UUID uuid;
        Player targetPlayer;
        PlayerRegistry playerRegistry = PlayerRegistry.getInstance();

        try{
            uuid = UUID.fromString(args[0]);
            targetPlayer = playerRegistry.get(uuid);
        } catch (IllegalArgumentException exception){
            targetPlayer = playerRegistry.findByName(args[0]);
        }

        if (targetPlayer == null) {
            String message = LanguageHandler.getText(language, "player-not-registered").replace("%player%", args[0]);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        if (!LinkService.isPlayerLinked(targetPlayer)) {
            PlayerLogger.error(sender, LanguageHandler.getText(language, "link.mc-not-linked"), (String) null);
            return true;
        }
        
        org.bukkit.entity.Player bukkitPlayer = commandPlayer.getBukkitPlayer();
        final Player finalTargetPlayer = targetPlayer;
        long discordId = targetPlayer.getDsIdUsuario();
        confirmationMenu = new ConfirmationMenu(LanguageHandler.getText(language, "gui-titles.unlink-confirm"), bukkitPlayer, confirmClick -> {
                Player newTargetPlayer = LinkService.unlink(finalTargetPlayer);
                PlayerLogger.info(newTargetPlayer, LanguageHandler.getText(newTargetPlayer.getLanguage(), "link.unlink-success"), (String) null);
                if (!newTargetPlayer.equals(commandPlayer)) {
                    String message = LanguageHandler.replaceMC("link.unlink-set-success", language, finalTargetPlayer);
                    PlayerLogger.info(sender, message, (String) null);
                }
                DiscordLogger.staffLog(LanguageHandler.replaceDS("link.unlink-staff-log", Language.getDefault(), commandPlayer, finalTargetPlayer).replace("%discordId%", String.valueOf(discordId)));
                confirmationMenu.getGui().close(bukkitPlayer);
            }, (cancelClick -> {
                confirmationMenu.getGui().close(bukkitPlayer);
        }));
        confirmationMenu.open();
        return true;
    }

    @Override
    protected List<String> tabCompleteArgs(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return PlayerRegistry.getInstance().getPlayerNames(args[0]);
        }
        return Collections.emptyList();
    }
}
