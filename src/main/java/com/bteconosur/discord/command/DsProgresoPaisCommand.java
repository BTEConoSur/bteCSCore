package com.bteconosur.discord.command;

import java.util.Arrays;

import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

public class DsProgresoPaisCommand extends DsSubcommand {

    public DsProgresoPaisCommand() {
        super("pais", LanguageHandler.getText("ds-help.discord.commands.progreso.pais.description") , 
            Arrays.asList()
        );
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.reply("No deberías ver esto :)").setEphemeral(true).queue(
            success -> {},
            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
        );
    }

}
