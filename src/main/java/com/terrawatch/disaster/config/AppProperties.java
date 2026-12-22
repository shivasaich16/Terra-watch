package com.terrawatch.disaster.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "terrawatch")
public class AppProperties {

    private Maps maps = new Maps();
    private Security security = new Security();

    public Maps getMaps() { return maps; }
    public void setMaps(Maps maps) { this.maps = maps; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }

    public static class Maps {
        private String apiKey = "";
        private String mapId = "DEMO_MAP_ID";
        private double detectionRadiusKm = 2.5;
        private int maxNearestTeams = 5;

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getMapId() { return mapId; }
        public void setMapId(String mapId) { this.mapId = mapId; }
        public double getDetectionRadiusKm() { return detectionRadiusKm; }
        public void setDetectionRadiusKm(double detectionRadiusKm) { this.detectionRadiusKm = detectionRadiusKm; }
        public int getMaxNearestTeams() { return maxNearestTeams; }
        public void setMaxNearestTeams(int maxNearestTeams) { this.maxNearestTeams = maxNearestTeams; }
    }

    public static class Security {
        private String bootstrapAdminEmail = "";
        private String bootstrapAdminPassword = "";

        public String getBootstrapAdminEmail() { return bootstrapAdminEmail; }
        public void setBootstrapAdminEmail(String bootstrapAdminEmail) { this.bootstrapAdminEmail = bootstrapAdminEmail; }
        public String getBootstrapAdminPassword() { return bootstrapAdminPassword; }
        public void setBootstrapAdminPassword(String bootstrapAdminPassword) { this.bootstrapAdminPassword = bootstrapAdminPassword; }
    }
}
