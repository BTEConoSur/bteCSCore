package com.bteconosur.core.command.btecs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.util.GeometryFixer;
import org.locationtech.jts.operation.union.UnaryUnionOp;

import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.config.ConfigHandler;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.model.Proyecto;
import com.bteconosur.db.model.RegionPais;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.registry.ProyectoRegistry;
import com.bteconosur.db.util.Estado;

public class BTECSCountrySizesCommand extends BaseCommand {

    public BTECSCountrySizesCommand() {
        super("tamanospaises", null, "btecs.command.btecs.tamanospaises", CommandMode.BOTH);
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Language language = Language.getDefault();
        if (sender instanceof org.bukkit.entity.Player) {
            Player player = PlayerRegistry.getInstance().get(sender);
            if (player != null) language = player.getLanguage();
        }
        String geoWarn = LanguageHandler.getText(language, "btecs-size.no-geometry");
        String unionWarn = LanguageHandler.getText(language, "btecs-size.union-error");

        PaisRegistry paisReg = PaisRegistry.getInstance();
        List<Pais> paises = paisReg.getList();
        if (paises.isEmpty()) {
            PlayerLogger.error(sender, LanguageHandler.getText(language, "btecs-size.no-countries"), (String) null);
            return true;
        }
        Map<String, Double> areasPais = new LinkedHashMap<>();
        List<String> proyectosSinArreglar = new ArrayList<>();

        for (Pais pais : paises) {
            double areaM2 = 0;
            List<RegionPais> regiones = paisReg.getRegions(pais);
            if (regiones == null || regiones.isEmpty()) {
                PlayerLogger.warn(sender, geoWarn
                    .replace("%pais%", pais.getNombrePublico())
                    .replace("%region%", "-"), (String) null);
                return true;
            }

            for (RegionPais region : regiones) {
                if (region == null || region.getPoligono() == null) {
                    PlayerLogger.warn(sender, geoWarn
                        .replace("%pais%", pais.getNombrePublico())
                        .replace("%region%", region == null ? "-" : region.getNombre()), (String) null);
                    return true;
                }

                double areaRegion = region.getPoligono().getArea();
                if (!Double.isFinite(areaRegion)) {
                    PlayerLogger.warn(sender, geoWarn
                        .replace("%pais%", pais.getNombrePublico())
                        .replace("%region%", region.getNombre()), (String) null);
                    return true;
                }
                areaM2 += areaRegion;
            }

            double areaKm2 = Math.round(areaM2 / 1000000.0 * 100.0) / 100.0;
            areasPais.put(pais.getNombre().toLowerCase(Locale.ROOT), areaKm2);
        }

        List<Geometry> polysComp = new ArrayList<>();
        List<Geometry> polysProg = new ArrayList<>();
        List<Proyecto> proyectos = ProyectoRegistry.getInstance().getList();
        for (Proyecto proyecto : proyectos) {
            if (proyecto == null) continue;
            Geometry poligono = proyecto.getPoligono();
            if (poligono == null || poligono.isEmpty()) {
                proyectosSinArreglar.add(String.valueOf(proyecto.getId()));
                continue;
            }
            if (!poligono.isValid()) {
                Geometry arreglado = GeometryFixer.fix(poligono);
                if (arreglado == null || arreglado.isEmpty() || arreglado.getDimension() != 2 || !arreglado.isValid()) {
                    proyectosSinArreglar.add(String.valueOf(proyecto.getId()));
                    continue;
                }
                poligono = arreglado;
            }
            if (proyecto.getEstado() == Estado.COMPLETADO) {
                polysComp.add(poligono);
            } else {
                polysProg.add(poligono);
            }
        }
        Geometry unionComp = polysComp.isEmpty() ? null : UnaryUnionOp.union(polysComp);
        double areaComp = unionComp == null ? 0 : unionComp.getArea();
        Geometry unionProg = polysProg.isEmpty() ? null : UnaryUnionOp.union(polysProg);
        double areaProg = unionProg == null ? 0 : unionProg.getArea();
        if (!Double.isFinite(areaComp) || !Double.isFinite(areaProg)) {
            PlayerLogger.warn(sender, unionWarn, (String) null);
            return true;
        }
        double areaConstruidaKm2 = Math.round(areaComp / 1000000.0 * 100.0) / 100.0;
        double areaProgKm2 = Math.round(areaProg / 1000000.0 * 100.0) / 100.0;

        YamlConfiguration datos = ConfigHandler.getInstance().getData();
        double areaTotalKm2 = 0;
        for (Map.Entry<String, Double> areaPais : areasPais.entrySet()) {
            datos.set("tamaños.total." + areaPais.getKey(), areaPais.getValue());
            areaTotalKm2 += areaPais.getValue();
        }
        areaTotalKm2 = Math.round(areaTotalKm2 * 100.0) / 100.0;
        datos.set("tamaños.total.total", areaTotalKm2);
        datos.set("tamaños.construido.total", areaConstruidaKm2);
        datos.set("tamaños.en-progreso.total", areaProgKm2);
        ConfigHandler.getInstance().save();

        for (Pais pais : paises) {
            double areaKm2 = areasPais.get(pais.getNombre().toLowerCase(Locale.ROOT));
            String mensaje = LanguageHandler.getText(language, "btecs-size.country-updated")
                .replace("%pais%", pais.getNombrePublico())
                .replace("%area%", String.format(Locale.ROOT, "%.2f", areaKm2));
            PlayerLogger.info(sender, mensaje, (String) null);
        }
        PlayerLogger.info(sender, LanguageHandler.getText(language, "btecs-size.built-updated")
            .replace("%area%", String.format(Locale.ROOT, "%.2f", areaConstruidaKm2)), (String) null);
        PlayerLogger.info(sender, LanguageHandler.getText(language, "btecs-size.progress-updated")
            .replace("%area%", String.format(Locale.ROOT, "%.2f", areaProgKm2)), (String) null);
        if (!proyectosSinArreglar.isEmpty()) {
            PlayerLogger.warn(sender, LanguageHandler.getText(language, "btecs-size.skipped")
                .replace("%proyectos%", String.join(", ", proyectosSinArreglar)), (String) null);
        }
        return true;
    }
}
