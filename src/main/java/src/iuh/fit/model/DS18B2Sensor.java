package src.iuh.fit.model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

public class DS18B2Sensor {
    public static final double DEVICE_NOT_FOUND = -1000.0;
    public static final double TEMP_NOT_FOUND = -2000.0;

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
            System.err.println("[DS18B2] Warming: Delay time >= 900ms");
            this.delayTime = 900; // Set to minimum if invalid
        } else {
            this.delayTime = delayTime;
        }
    }

    public void setPath(String path) {
        this.path = path;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    // Tìm thư mục cảm biến
    private String findSensorFolder() {
        File dir = new File(path);
        File[] files = dir.listFiles((d, name) -> name.startsWith("28-"));
        if (files != null && files.length > 0) {
            return files[0].getName();
        }
        return null;
    }
    // Đọc nhiệt độ từ cảm biến
    public double readTemperature() {
        String deviceFolder = null;
        while (deviceFolder == null) {
            deviceFolder = findSensorFolder();
            if (deviceFolder == null) {
                System.out.println("[DS18B2] Finding the device...");
                try {
                    Thread.sleep(delayTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return DEVICE_NOT_FOUND;
                }
            }
        }

        String filePath = path + deviceFolder + File.separator + fileName;
        String line;
        String tempLine = null;

        while (tempLine == null) {
            try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
                while ((line = br.readLine()) != null) {
                    if (line.contains("t=")) {
                        tempLine = line;
                        break;
                    }
                }
            } catch (IOException e) {
                System.out.println("[DS18B2] Finding temperature data...");
                try {
                    Thread.sleep(delayTime);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return TEMP_NOT_FOUND;
                }
            }

            if (tempLine == null) {
                System.out.println("[DS18B2] Finding temperature data...");
                try {
                    Thread.sleep(delayTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return TEMP_NOT_FOUND;
                }
            }
        }

        String tempString = tempLine.split("t=")[1];
        return Double.parseDouble(tempString) / 1000.0;
    }
}
