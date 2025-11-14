package src.iuh.fit.model;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class DS18B2Sensor {
    private long delayTime;
    private String path;
    private String fileName;


    /** Khởi tạo cảm biến nhiệt độ
     * @param delayTime Độ trễ giữa các lần đọc dữ liệu (ms), tối thiểu 900ms
     * @param path Đường dẫn đến thư mục chứa cảm biến (ví dụ: "/sys/bus/w1/devices/")
     * @param fileName Tên tệp chứa dữ liệu nhiệt độ (ví dụ: "w1_slave")
     */
    public DS18B2Sensor(long delayTime, String path, String fileName) {
        setDelayTime(delayTime);
        this.path = path;
        this.fileName = fileName;
    }

    /** Set độ trễ giữa các lần đọc dữ liệu
     * @param delayTime Độ trễ (ms), tối thiểu 900ms
     */
    public void setDelayTime(long delayTime) {
        if (delayTime < 900) {
            throw new IllegalArgumentException("[DS18B2] Warming: Delay time >= 10");
        }
        this.delayTime = delayTime;
    }
    // Tìm thư mục cảm biến
    private String findSensorFolder() {
        while (true) {
            java.io.File dir = new java.io.File(path);
            java.io.File[] files = dir.listFiles((d, name) -> name.startsWith("28-"));
            if (files != null && files.length > 0) {
                return files[0].getName();
            }
            System.out.println("[DS18B2] Finding the device...");
            try {
                Thread.sleep(delayTime);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
    // Đọc nhiệt độ từ cảm biến
    public double readTemperature() {
        String deviceFolder = findSensorFolder();
        String filePath = path + deviceFolder + "/" + fileName;

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            String tempLine = null;

            while ((line = br.readLine()) != null) {
                if (line.contains("t=")) {
                    tempLine = line;
                }
            }
            if (tempLine != null) {
                String tempString = tempLine.split("t=")[1];
                return Double.parseDouble(tempString) / 1000.0;
            }
        } catch (IOException e) {
            System.out.println("[DS18B2] Finding temperature data...");
            return Double.NaN;
        }

        System.out.println("[DS18B2] Finding temperature data...");
        return Double.NaN;
    }
    // Thông báo nhiệt độ định kỳ
    public void notifyTemp() {
        while (true) {
            double temp = readTemperature();

            if (!Double.isNaN(temp)) {
                System.out.printf("[DS18B2] Temperature: %.2f°C%n", temp);
            }

            try {
                Thread.sleep(delayTime);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
