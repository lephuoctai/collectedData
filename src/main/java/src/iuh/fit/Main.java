package src.iuh.fit;
import src.iuh.fit.model.PZEMSensor;
import src.iuh.fit.model.PZEM_SLAVE;
import src.iuh.fit.model.DS18B2Sensor;

public class Main {
    static final long TIME_DELAY = 1000;
    public static void main(String[] args) {
        Thread pzemThread = new Thread(() -> {
            PZEMSensor pzemSensor = new PZEMSensor(TIME_DELAY, "/dev/serial0", 9600, PZEM_SLAVE.ILLEGAL_FUNCTION);
            pzemSensor.openPort();

            try {
                pzemSensor.notifyData();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                pzemSensor.closePort();
            }
        });
        Thread tempThread = new Thread(() -> {
            DS18B2Sensor tempSensor = new DS18B2Sensor(TIME_DELAY, "/sys/bus/w1/devices/", "w1_slave");
            try {
                while (true) {
                    tempSensor.notifyTemp();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        pzemThread.start();
        tempThread.start();
    }
}
