package com.bteconosur.discord.action;

import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.db.model.Division;
import com.bteconosur.db.model.Interaction;
import com.bteconosur.db.registry.InteractionRegistry;
import com.bteconosur.db.registry.PaisRegistry;

import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;

public class ProgresoDivisionSelectAction implements SelectAction {

    @Override
    public void handle(StringSelectInteractionEvent event, Interaction ctx) {
        event.deferEdit().queue(
            hook -> {
                Long divisionId = Long.valueOf(event.getValues().get(0));
                Division division = PaisRegistry.getInstance().findDivisionById(divisionId);
                String message = "Seleccionaste la división **" + division.getNam()
                    + "** (" + division.getContexto() + ", " + division.getPais().getNombrePublico() + ").";
                hook.editOriginal(message).setComponents().queue(
                    success -> InteractionRegistry.getInstance().unload(ctx.getId()),
                    error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
                );
            },
            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
        );
    }

}
