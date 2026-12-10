package com.bteconosur.discord.action;

import java.util.ArrayList;
import java.util.List;

import com.bteconosur.core.chat.ChatUtil;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.db.model.Division;
import com.bteconosur.db.model.Interaction;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.InteractionRegistry;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;

import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;

public class ProgresoDivisionButtonAction implements ButtonAction {

    @Override
    public void handle(ButtonInteractionEvent event, Interaction ctx) {
        String buttonId = event.getComponentId();
        Player player = PlayerRegistry.getInstance().findByDiscordId(event.getUser().getIdLong());
        Language language = player != null ? player.getLanguage() : Language.getDefault();
        InteractionRegistry interactionRegistry = InteractionRegistry.getInstance();

        if (ctx.isExpired()) {
            event.getMessage().delete().queue(
                success -> {},
                error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.delete"), error)
            );
            event.reply(LanguageHandler.getText(language, "ds-interaction-expired")).setEphemeral(true).queue(
                success -> {},
                error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
            );
            interactionRegistry.unload(ctx.getId());
            return;
        }

        if (buttonId.equals("ds-progreso-division-cancel")) {
            event.deferEdit().queue(
                hook -> event.getMessage().delete().queue(
                    success -> {},
                    error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.delete"), error)
                ),
                error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
            );
            interactionRegistry.unload(ctx.getId());
            return;
        }

        if (!buttonId.equals("ds-progreso-division-previous")
                && !buttonId.equals("ds-progreso-division-next")) {
            event.reply(LanguageHandler.getText(language, "ds-invalid-action")).setEphemeral(true).queue(
                success -> {},
                error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
            );
            return;
        }

        event.deferEdit().queue(
            hook -> {
                String search = (String) ctx.getPayloadValue("search");
                Number countryId = (Number) ctx.getPayloadValue("pais");
                Pais pais = countryId == null ? null : PaisRegistry.getInstance().get(countryId.longValue());
                // Posible mejora: cachear resultados temporalmente por interacción.
                List<Division> divisions = PaisRegistry.getInstance().findDivisisionBySearch(
                    search,
                    countryId == null ? null : countryId.longValue()
                );

                Number currentPage = (Number) ctx.getPayloadValue("page");
                int totalPages = Math.max(1, (int) Math.ceil(divisions.size() / 25.0));
                int page = currentPage.intValue();
                if (buttonId.equals("ds-progreso-division-previous")) page--;
                else page++;
                page = Math.max(1, Math.min(page, totalPages));

                MessageEmbed embed = ChatUtil.getDsProgresoDivisionSearch(language, page, search, pais, divisions.size());

                Button previousButton = Button.success("ds-progreso-division-previous", LanguageHandler.getText(language, "ds-progreso.division.search.previous-page"));
                Button nextButton = Button.success("ds-progreso-division-next", LanguageHandler.getText(language, "ds-progreso.division.search.next-page"));
                if (page == 1) previousButton = previousButton.asDisabled();
                if (page == totalPages) nextButton = nextButton.asDisabled();

                String pageButton = LanguageHandler.getText(language, "ds-progreso.division.search.page").replace("%currentPage%", String.valueOf(page))
                    .replace("%totalPages%", String.valueOf(totalPages));
                List<Button> buttons = List.of(
                    previousButton,
                    Button.secondary("ds-progreso-division-page", pageButton).asDisabled(),
                    nextButton,
                    Button.danger("ds-progreso-division-cancel", LanguageHandler.getText(language, "ds-progreso.division.search.cancel"))
                );

                List<SelectOption> selectOptions = new ArrayList<>();
                int firstIndex = (page - 1) * 25;
                int lastIndex = Math.min(firstIndex + 25, divisions.size());
                for (int i = firstIndex; i < lastIndex; i++) {
                    Division division = divisions.get(i);
                    String name = LanguageHandler.replaceDS("ds-progreso.division.search.field-name", language, division);
                    String description = LanguageHandler.replaceDS("ds-progreso.division.search.field-desc", language, division);
                    selectOptions.add(SelectOption.of(name, String.valueOf(division.getId())).withDescription(description));
                }

                ctx.addPayloadValue("page", page);
                interactionRegistry.merge(ctx.getId());

                if (selectOptions.isEmpty()) {
                    hook.editOriginalEmbeds(embed)
                        .setComponents(ActionRow.of(buttons))
                        .queue(
                            success -> {},
                            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
                        );
                } else {
                    StringSelectMenu selectMenu = StringSelectMenu.create("command")
                        .setPlaceholder(LanguageHandler.getText(language, "ds-progreso.division.search.placeholder"))
                        .addOptions(selectOptions)
                        .build();
                    hook.editOriginalEmbeds(embed)
                        .setComponents(ActionRow.of(selectMenu), ActionRow.of(buttons))
                        .queue(
                            success -> {},
                            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
                        );
                }
            },
            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
        );
    }

}
