package src.iuh.fit.model;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class SensorReading {
    private String sensorId;
    private double tempC;
    private double volt;
    private double ampe;
    private double watt;
    private double wattHour;
    private double hz;
    private double powerFactor;
    private String timestamp;

    public SensorReading(String sensorId, double tempC, double volt, double ampe, double watt, double wattHour, double hz, double powerFactor) {
        this.sensorId = sensorId;
        this.tempC = tempC;
        this.volt = volt;
        this.ampe = ampe;
        this.watt = watt;
        this.wattHour = wattHour;
        this.hz = hz;
        this.powerFactor = powerFactor;
        this.timestamp = Instant.now().atOffset(ZoneOffset.UTC).format(DateTimeFormatter.ISO_INSTANT);
    }

    // Getters (no setters needed as data is immutable after creation)
    public String getSensorId() {
        return sensorId;
    }

    public double getTempC() {
        return tempC;
    }

    public double getVolt() {
        return volt;
    }

    public double getAmpe() {
        return ampe;
    }

    public double getWatt() {
        return watt;
    }

    public double getWattHour() {
        return wattHour;
    }

    public double getHz() {
        return hz;
    }

    public double getPowerFactor() {
        return powerFactor;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("sensorId", sensorId);
        map.put("tempC", tempC);
        map.put("volt", volt);
        map.put("ampe", ampe);
        map.put("watt", watt);
        map.put("wattHour", wattHour);
        map.put("hz", hz);
        map.put("powerFactor", powerFactor);
        map.put("timestamp", timestamp);
        return map;
    }
}
