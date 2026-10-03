package com.bteconosur.core.command.chat;

import java.util.Collections;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import com.bteconosur.core.chat.ChatService;
import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.menu.chat.ChatSelectMenu;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.util.PlaceholderUtils;

public class ChatSetCommand extends BaseCommand {

    private final List<String> paises = PaisRegistry.getInstance().getPaisesNames();

    public ChatSetCommand() {
        super("set", "<nombre_jugador> [pais]", "btecs.command.chat.set", CommandMode.BOTH);
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Player player = null;
        Language language = Language.getDefault();
        if (sender instanceof org.bukkit.entity.Player) {
            player = PlayerRegistry.getInstance().get(sender);
            language = player.getLanguage();
        }

        if ((player != null && (args.length < 1 || args.length > 2)) || (player == null && args.length != 2)) {
            String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand().replace(" " + command, ""));
            PlayerLogger.info(sender, message, (String) null);
            return true;
        }

        org.bukkit.entity.Player bukkitPlayer = Bukkit.getPlayer(args[0]);

        if(bukkitPlayer == null) {
            String message = LanguageHandler.getText(language, "player-not-online").replace("%player%", args[0]);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        Player targetPlayer = PlayerRegistry.getInstance().get(bukkitPlayer.getUniqueId());
        if (args.length == 2) {
            String message;
            if (args[1].equalsIgnoreCase(LanguageHandler.getText(language, "placeholder.chat-ds.global").toLowerCase())) {
                ChatService.switchChatToGlobal(targetPlayer);
                message = PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "global-chat.set"), language, targetPlayer);
                PlayerLogger.info(sender, PlaceholderUtils.replaceMC(message, language, targetPlayer), (String) null);
                return true;
            }

            if (args[1].equalsIgnoreCase(LanguageHandler.getText(language, "placeholder.chat-ds.notepad").toLowerCase())) {
                ChatService.switchChatToNotePad(targetPlayer);
                message = PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "notepad.set"), language, targetPlayer);
                PlayerLogger.info(sender, PlaceholderUtils.replaceMC(message, language, targetPlayer), (String) null);
                return true;
            }
            Pais pais = PaisRegistry.getInstance().get(args[1]);
            if (pais == null) {
                PlayerLogger.error(sender, LanguageHandler.getText(language, "pais-not-found").replace("%search%", args[1]), (String) null);
                return true;
            }

            ChatService.switchChatToCountry(targetPlayer, pais);
            message = PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "country-chat.set"), language, targetPlayer);
            PlayerLogger.info(sender, PlaceholderUtils.replaceMC(message, language, targetPlayer), (String) null);
            return true;
        }

        if (player != null && args.length == 1) {
            String title = LanguageHandler.replaceMC("gui-titles.chat-set", language, targetPlayer);
            ChatSelectMenu menu = new ChatSelectMenu(player, title);
            menu.setBTECSPlayer(targetPlayer);
            menu.open();
            return true;
        }
        
        return true;
    }

    @Override
    protected List<String> tabCompleteArgs(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return PlayerRegistry.getInstance().getOnlinePlayerNames();
        }
        if (args.length == 2) {
            Language language = Language.getDefault();
            if (sender instanceof org.bukkit.entity.Player) language = PlayerRegistry.getInstance().get(sender).getLanguage();
            paises.add(LanguageHandler.getText(language, "placeholder.chat-ds.global").toLowerCase());
            paises.add(LanguageHandler.getText(language, "placeholder.chat-ds.notepad").toLowerCase());
            return paises.stream().filter(v -> v.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return Collections.emptyList();
    }

}
