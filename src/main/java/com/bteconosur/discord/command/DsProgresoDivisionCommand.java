package com.bteconosur.discord.command;

import java.util.Arrays;

import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

public class DsProgresoDivisionCommand extends DsSubcommand {

    public DsProgresoDivisionCommand() {
        super("division", LanguageHandler.getText("ds-help.discord.commands.progreso.division.description"), 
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
