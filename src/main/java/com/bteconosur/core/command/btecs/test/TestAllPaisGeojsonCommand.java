package com.bteconosur.core.command.btecs.test;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.locationtech.jts.geom.Polygon;

import com.bteconosur.core.BTEConoSur;
import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.config.ConfigHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.core.util.GeoJsonUtils;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Division;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.RegionDivision;
import com.bteconosur.db.model.RegionPais;
import com.bteconosur.db.registry.PaisRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class TestAllPaisGeojsonCommand extends BaseCommand {

    private final YamlConfiguration config;
    private final PaisRegistry paisRegistry;
    private final BTEConoSur plugin;

    public TestAllPaisGeojsonCommand() {
        super("allpaisgeojson", null, "btecs.command.btecs.test", CommandMode.CONSOLE_ONLY);
        config = ConfigHandler.getInstance().getConfig();
        paisRegistry = PaisRegistry.getInstance();
        plugin = BTEConoSur.getInstance();
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        PlayerLogger.info(sender, "Generando GeoJSON por país en segundo plano...", (String) null);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                List<Pais> paises = paisRegistry.getList();
                if (paises == null || paises.isEmpty()) {
                    PlayerLogger.error(sender, "No hay países cargados.", (String) null);
                    return;
                }

                String colorBorde = config.getString("map.project.border-color");
                String colorRelleno = config.getString("map.project.fill-color");
                ObjectMapper mapper = new ObjectMapper();
                File folder = new File(plugin.getDataFolder(), "geojson/output");
                Files.createDirectories(folder.toPath());

                int archivosGenerados = 0;
                for (Pais pais : paises) {
                    ArrayNode regionesDivision = mapper.createArrayNode();
                    ArrayNode regionesPais = mapper.createArrayNode();
                    ArrayNode ambasRegiones = mapper.createArrayNode();

                    for (Division division : paisRegistry.getDivisions(pais)) {
                        List<RegionDivision> regiones = paisRegistry.getRegionDivisions(division);
                        if (regiones == null) continue;

                        for (RegionDivision region : regiones) {
                            Polygon poligono = region.getPoligono();
                            if (poligono == null) continue;
                            ObjectNode feature = crearFeature(mapper, poligono, region.getId(), region.getNombre(),
                                "division", colorRelleno, colorBorde);
                            regionesDivision.add(feature);
                            ambasRegiones.add(feature);
                        }
                    }

                    List<RegionPais> regiones = paisRegistry.getRegions(pais);
                    if (regiones != null) {
                        for (RegionPais region : regiones) {
                            Polygon poligono = region.getPoligono();
                            if (poligono == null) continue;
                            ObjectNode feature = crearFeature(mapper, poligono, region.getId(), region.getNombre(),
                                "pais", colorRelleno, colorBorde);
                            regionesPais.add(feature);
                            ambasRegiones.add(feature);
                        }
                    }

                    String nombrePais = pais.getNombre().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
                    guardar(mapper, folder, nombrePais + "_divisiones.geojson", regionesDivision);
                    guardar(mapper, folder, nombrePais + "_regiones_pais.geojson", regionesPais);
                    guardar(mapper, folder, nombrePais + "_divisiones_y_regiones_pais.geojson", ambasRegiones);
                    archivosGenerados += 3;
                }

                PlayerLogger.info(sender, "GeoJSON generados por país: " + archivosGenerados
                    + " archivos en " + folder.getPath(), (String) null);
            } catch (Exception e) {
                ConsoleLogger.error("Error al generar GeoJSON por país", e);
                PlayerLogger.error(sender, "Error al guardar GeoJSON: " + e.getMessage(), (String) null);
            }
        });

        return true;
    }

    private ObjectNode crearFeature(ObjectMapper mapper, Polygon poligono, Long id, String nombre,
            String tipo, String colorRelleno, String colorBorde) throws Exception {
        String geoJson = GeoJsonUtils.polygonToGeoJson(poligono, colorRelleno, colorBorde);
        ObjectNode feature = mapper.readValue(geoJson, ObjectNode.class);
        if (!"Feature".equals(feature.path("type").asText())) {
            throw new IllegalStateException("No se pudo convertir a GeoJSON la región " + id);
        }
        feature.put("id", id);
        feature.put("nombre", nombre);
        feature.put("tipo", tipo);
        return feature;
    }

    private void guardar(ObjectMapper mapper, File folder, String nombreArchivo, ArrayNode features) throws Exception {
        ObjectNode featureCollection = mapper.createObjectNode();
        featureCollection.put("type", "FeatureCollection");
        featureCollection.set("features", features);
        Files.writeString(new File(folder, nombreArchivo).toPath(),
            mapper.writerWithDefaultPrettyPrinter().writeValueAsString(featureCollection));
    }
}
