package src.iuh.fit;

import src.iuh.fit.model.DS18B2Sensor;
import src.iuh.fit.model.PZEMSensor;
import src.iuh.fit.model.PZEM_SLAVE;
import src.iuh.fit.model.SensorReading;

public class SensorDataManager {
    private static SensorDataManager instance;
    private long delayTime = 900; // default delay time >= 900ms
    private String ds18b20Path = "/sys/bus/w1/devices/";
    private String ds18b20FileName = "w1_slave";
    private String pzemPort = "/dev/serial0";
    private int pzemBaudRate = 9600;
    private PZEM_SLAVE pzemSlave = PZEM_SLAVE.ILLEGAL_FUNCTION;

    private DS18B2Sensor tempSensor;
    private PZEMSensor pzemSensor;

    private SensorDataManager() {
        // Initialize sensors with default values
        tempSensor = new DS18B2Sensor(delayTime, ds18b20Path, ds18b20FileName);
        pzemSensor = new PZEMSensor(delayTime, pzemPort, pzemBaudRate, pzemSlave);
    }

    public static synchronized SensorDataManager getInstance() {
        if (instance == null) {
            instance = new SensorDataManager();
        }
        return instance;
    }

    public long getDelayTime() {
        return delayTime;
    }

    public void setDelayTime(long delayTime) {
        if (delayTime >= 900) {
            this.delayTime = delayTime;
            if (tempSensor != null) tempSensor.setDelayTime(delayTime);
            if (pzemSensor != null) pzemSensor.setDelayTime(delayTime);
        } else {
            System.err.println("Delay time must be at least 900ms.");
        }
    }

    public String getDs18b20Path() {
        return ds18b20Path;
    }

    public void setDs18b20Path(String ds18b20Path) {
        this.ds18b20Path = ds18b20Path;
        if (tempSensor != null) tempSensor.setPath(ds18b20Path);
    }

    public String getDs18b20FileName() {
        return ds18b20FileName;
    }

    public void setDs18b20FileName(String ds18b20FileName) {
        this.ds18b20FileName = ds18b20FileName;
        if (tempSensor != null) tempSensor.setFileName(ds18b20FileName);
    }

    public String getPzemPort() {
        return pzemPort;
    }

    public void setPzemPort(String pzemPort) {
        this.pzemPort = pzemPort;
        if (pzemSensor != null) pzemSensor.setPortName(pzemPort);
    }

    public int getPzemBaudRate() {
        return pzemBaudRate;
    }

    public void setPzemBaudRate(int pzemBaudRate) {
        this.pzemBaudRate = pzemBaudRate;
        if (pzemSensor != null) pzemSensor.setBaudRate(pzemBaudRate);
    }

    public PZEM_SLAVE getPzemSlave() {
        return pzemSlave;
    }

    public void setPzemSlave(PZEM_SLAVE pzemSlave) {
        this.pzemSlave = pzemSlave;
        if (pzemSensor != null) pzemSensor.setSlave(pzemSlave);
    }

    public void startCollectingData() {
        FirebaseService firebaseService = FirebaseService.getInstance();

        Thread pzemThread = new Thread(() -> {
            pzemSensor.openPort();
            while (true) {
                PZEMSensor.PZEMData pzemData = pzemSensor.readData();
                if (pzemData != null) {
                    System.out.println("PZEM Data: " + pzemData);
                    // Assuming a fixed sensorId for PZEM for now, you might want to make this configurable
                    SensorReading reading = new SensorReading("PZEM_1", 0, pzemData.getVoltage(), pzemData.getCurrent(), pzemData.getPower(), pzemData.getEnergy(), pzemData.getFrequency(), pzemData.getPowerFactor());
                    firebaseService.saveSensorReading(reading);
                }
                try {
                    Thread.sleep(delayTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("PZEM thread interrupted.");
                    break;
                }
            }
            pzemSensor.closePort();
        });

        Thread tempThread = new Thread(() -> {
            while (true) {
                double temperature = tempSensor.readTemperature();
                if (temperature != DS18B2Sensor.DEVICE_NOT_FOUND && temperature != DS18B2Sensor.TEMP_NOT_FOUND) {
                    System.out.println("Temperature: " + temperature + " °C");
                    // Assuming a fixed sensorId for DS18B20 for now
                    SensorReading reading = new SensorReading("DS18B20_1", temperature, 0, 0, 0, 0, 0, 0);
                    firebaseService.saveSensorReading(reading);
                }
                try {
                    Thread.sleep(delayTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Temperature thread interrupted.");
                    break;
                }
            }
        });

        pzemThread.start();
        tempThread.start();
    }
}
