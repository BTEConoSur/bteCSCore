package com.bteconosur.discord.command;

import java.util.Arrays;

import com.bteconosur.core.chat.ChatUtil;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PlayerRegistry;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

public class DsProgresoMiembrosCommand extends DsSubcommand {

    public DsProgresoMiembrosCommand() {
        super("miembros", LanguageHandler.getText("ds-help.discord.commands.progreso.miembros.description"), 
            Arrays.asList()
        );
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Long userId = event.getUser().getIdLong();
        Player player = PlayerRegistry.getInstance().findByDiscordId(userId);
        Language language = player != null ? player.getLanguage() : Language.getDefault();
        
        event.replyEmbeds(ChatUtil.getDsProgresoMiembros(language)).setEphemeral(true).queue(
            success -> {},
            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
        );
    }
    
}
