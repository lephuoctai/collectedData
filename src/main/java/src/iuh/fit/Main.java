package src.iuh.fit;

import okhttp3.*;
import org.json.JSONObject;
import src.iuh.fit.model.DS18B2Sensor;
import src.iuh.fit.model.PZEMSensor;
import src.iuh.fit.model.PZEM_SLAVE;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class Main {
    static final long TIME_DELAY = 1000;
    private static final String API_ENDPOINT = "http://localhost:8080/api/v1/sensor-readings";

    public static void main(String[] args) {
        OkHttpClient client = new OkHttpClient();
        PZEMSensor pzemSensor = new PZEMSensor(TIME_DELAY, "/dev/serial0", 9600, PZEM_SLAVE.ILLEGAL_FUNCTION);
        DS18B2Sensor tempSensor = new DS18B2Sensor(TIME_DELAY, "/sys/bus/w1/devices/", "w1_slave");
        // Read data once
        pzemSensor.openPort();
        PZEMSensor.PZEMData pzemData = pzemSensor.readData();
        pzemSensor.closePort();

        double temperature = tempSensor.readTemperature();

        // Prepare JSON object
        JSONObject json = new JSONObject();
        json.put("sensorId", 1); // Assuming a primary sensor ID for the combined reading
        json.put("timestamp", LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ISO_DATE_TIME));
//        Test data
//        json.put("volt", 1);
//        json.put("ampe", 2);
//        json.put("watt", 3);
//        json.put("wattHour", 4);
//        json.put("tempC", 6);
        if (pzemData != null) {
            if (pzemData.getVoltage() != null) {
                json.put("volt", pzemData.getVoltage());
            }
            if (pzemData.getCurrent() != null) {
                json.put("ampe", pzemData.getCurrent());
            }
            if (pzemData.getPower() != null) {
                json.put("watt", pzemData.getPower());
            }
            if (pzemData.getEnergy() != null) {
                json.put("wattHour", pzemData.getEnergy());
            }
        }
        if (!Double.isNaN(temperature)) {
            json.put("tempC", temperature);
        }

        // Send data via OkHttp
        System.out.println("Sending combined sensor data: " + json.toString());
        RequestBody body = RequestBody.create(json.toString(), MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(API_ENDPOINT)
                .post(body)
                .build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                System.err.println("Failed to send combined sensor data: " + response.body().string());
            } else {
                System.out.println("Combined sensor data sent successfully: " + response.body().string());
            }
        } catch (IOException e) {
            System.err.println("Error sending combined sensor data: " + e.getMessage());
        }
    }
}
