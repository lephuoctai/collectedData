package src.iuh.fit;

public class Main {
    public static void main(String[] args) {
        SensorDataManager manager = SensorDataManager.getInstance();
        // You can set custom delay time, paths, or file names here if needed
        // manager.setDelayTime(2000);
        // manager.setDs18b20Path("/new/path/");
        manager.startCollectingData();
    }
}
