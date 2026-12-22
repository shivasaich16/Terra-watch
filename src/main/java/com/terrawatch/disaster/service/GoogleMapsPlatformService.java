
package com.terrawatch.disaster.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrawatch.disaster.config.AppProperties;
import com.terrawatch.disaster.dto.GeocodeCheckResult;
import com.terrawatch.disaster.dto.RouteSummary;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GoogleMapsPlatformService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GoogleMapsPlatformService(
            AppProperties props,
            ObjectMapper objectMapper) {

        this.objectMapper = objectMapper;

        this.restClient = RestClient.builder()
                .defaultHeader("User-Agent",
                        "TerraWatchDisasterManagement/1.0")
                .build();
    }

    // OpenStreetMap Nominatim reverse geocoding
    public GeocodeCheckResult reverseGeocode(double lat, double lng) {

        try {
            String body = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("nominatim.openstreetmap.org")
                            .path("/reverse")
                            .queryParam("format", "jsonv2")
                            .queryParam("lat", lat)
                            .queryParam("lon", lng)
                            .build())
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(body);

            String address = root.path("display_name").asText("");

            JsonNode addressNode = root.path("address");

            String locality = addressNode.path("city").asText("");

            if (locality.isBlank()) {
                locality = addressNode.path("town").asText("");
            }

            if (locality.isBlank()) {
                locality = addressNode.path("village").asText("");
            }

            if (locality.isBlank()) {
                locality = addressNode.path("county").asText("");
            }

            if (address.isBlank()) {
                return new GeocodeCheckResult(
                        true,
                        "Unmapped zone (" + lat + ", " + lng + ")",
                        "",
                        true,
                        false);
            }

            return new GeocodeCheckResult(
                    true,
                    address,
                    locality,
                    locality.isBlank(),
                    false);

        } catch (Exception e) {

            return new GeocodeCheckResult(
                    false,
                    "Lookup unavailable",
                    "",
                    true,
                    false);
        }
    }

    // OSRM routing
    public RouteSummary computeRoute(
            double originLat,
            double originLng,
            double destLat,
            double destLng) {

        try {

            String coordinates = originLng + "," + originLat + ";"
                    + destLng + "," + destLat;

            String body = restClient.get()
                    .uri("https://router.project-osrm.org/route/v1/driving/"
                            + coordinates
                            + "?overview=full&geometries=polyline")
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(body);

            if (!"Ok".equals(root.path("code").asText())) {
                return fallbackEstimate(
                        originLat, originLng, destLat, destLng);
            }

            JsonNode routes = root.path("routes");

            if (!routes.isArray() || routes.isEmpty()) {
                return fallbackEstimate(
                        originLat, originLng, destLat, destLng);
            }

            JsonNode route = routes.get(0);

            double distanceKm = Math.round(
                    route.path("distance").asDouble() / 10.0) / 100.0;

            int etaMinutes = Math.max(
                    1,
                    (int) Math.ceil(
                            route.path("duration").asDouble() / 60.0));

            String polyline = route.path("geometry").asText("");

            return new RouteSummary(
                    true,
                    distanceKm,
                    etaMinutes,
                    polyline,
                    false,
                    false);

        } catch (Exception e) {

            return fallbackEstimate(
                    originLat, originLng, destLat, destLng);
        }
    }

    public static double haversineKm(
            double lat1,
            double lng1,
            double lat2,
            double lng2) {

        double r = 6371.0;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLng / 2)
                        * Math.sin(dLng / 2);

        return r * 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a));
    }

    private RouteSummary fallbackEstimate(
            double originLat,
            double originLng,
            double destLat,
            double destLng) {

        double km = Math.round(
                haversineKm(
                        originLat,
                        originLng,
                        destLat,
                        destLng) * 100.0)
                / 100.0;

        int eta = Math.max(
                5,
                (int) Math.ceil((km / 45.0) * 60.0));

        return new RouteSummary(
                true,
                km,
                eta,
                "",
                true,
                false);
    }
}
