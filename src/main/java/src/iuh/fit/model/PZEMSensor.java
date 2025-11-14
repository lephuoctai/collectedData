package src.iuh.fit.model;
import com.fazecast.jSerialComm.SerialPort;

public class PZEMSensor {
    private long delayTime;
    private String portName;
    private int baudRate;
    private PZEM_SLAVE slave;
    private SerialPort port;

    public PZEMSensor(long delayTime, String portName, int baudRate, PZEM_SLAVE slave) {
        setDelayTime(delayTime);
        this.portName = portName;
        this.baudRate = baudRate;
        this.slave = slave;
    }

    public void setDelayTime(long delayTime) {
        if (delayTime < 900) {
            System.err.println("[PZEM-004t] Warning: Delay time >= 900ms");
            this.delayTime = 900; // Set to minimum if invalid
        } else {
            this.delayTime = delayTime;
        }
    }

    public void setPortName(String portName) {
        this.portName = portName;
    }

    public void setBaudRate(int baudRate) {
        this.baudRate = baudRate;
    }

    public void setSlave(PZEM_SLAVE slave) {
        this.slave = slave;
    }

    // Mở kết nối UART
    public boolean openPort() {
        if (port != null && port.isOpen()) {
            return true; // Port is already open
        }
        while (true) {
            port = SerialPort.getCommPort(portName);
            port.setComPortParameters(baudRate, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
            port.setComPortTimeouts(SerialPort.TIMEOUT_READ_BLOCKING, 1000, 0);

            if (port.openPort()) {
                System.out.println("[PZEM-004t] UART opened: " + port.getSystemPortName());
                return true;
            }

            System.out.println("[PZEM-004t] Finding UART device...");
            try {
                Thread.sleep(delayTime);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
    }

    // Đóng kết nối
    public void closePort() {
        if (port != null && port.isOpen()) {
            port.closePort();
            System.out.println("[PZEM-004t] UART closed");
        }
    }

    // Đọc dữ liệu từ PZEM 1 lần
    public PZEMData readData() {
        if (port == null || !port.isOpen()) {
            System.out.println("[PZEM-004t] UART port is not opened. Attempting to open...");
            if (!openPort()) {
                System.out.println("[PZEM-004t] Failed to open port. Aborting read.");
                return null;
            }
        }
        try {
            // Gửi lệnh đọc 10 register từ 0x0000 để lấy V, I, P, E, F, PF
            byte[] readCmd = buildReadCommand(slave.getValue(), 0x0000, 10);
            port.writeBytes(readCmd, readCmd.length);

            // Chờ sensor phản hồi
            Thread.sleep(300);

            // Phản hồi cho 10 thanh ghi = 1+1+1+20+2 = 25 bytes
            byte[] buffer = new byte[25];
            int len = port.readBytes(buffer, buffer.length);

            if (len > 0) {
                // printBytes(buffer, len);

                // Kiểm tra độ dài (25 bytes) và mã chức năng (0x04)
                if (len >= 25 && buffer[1] == (byte)0x04 && buffer[2] == (byte)0x14) {
                    return parseData(buffer);
                } else {
                    System.out.println("[PZEM-004t] Invalid format data (" + len + " bytes), FC: " + String.format("%02X", buffer[1]));
                }
            } else {
                System.out.println("[PZEM-004t] Cannot read data from port! Retrying...");
                try {
                    Thread.sleep(delayTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[PZEM-004t] PZEM read interrupted: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[PZEM-004t] Error during read: " + e.getMessage());
            closePort(); // Attempt to close and reopen on error
            openPort();
        }
        return null;
    }

    // Tạo lệnh đọc Modbus với CRC16
    private byte[] buildReadCommand(byte slaveId, int startAddress, int numRegisters) {
        byte[] cmd = new byte[8];
        cmd[0] = slaveId;
        cmd[1] = 0x04; // Read Input Registers
        cmd[2] = (byte)(startAddress >> 8);
        cmd[3] = (byte)(startAddress & 0xFF);
        cmd[4] = (byte)(numRegisters >> 8);
        cmd[5] = (byte)(numRegisters & 0xFF);

        int crc = crc16(cmd, 6);
        cmd[6] = (byte)(crc & 0xFF); // CRC Low
        cmd[7] = (byte)((crc >> 8) & 0xFF); // CRC High

        return cmd;
    }

    // CRC16 Modbus (Đúng theo chuẩn 0xA001)
    private int crc16(byte[] data, int length) {
        int crc = 0xFFFF;
        for (int i = 0; i < length; i++) {
            crc ^= (data[i] & 0xFF);
            for (int j = 0; j < 8; j++) {
                if ((crc & 0x0001) != 0) {
                    crc >>= 1;
                    crc ^= 0xA001; // Polynomial 0xA001
                } else {
                    crc >>= 1;
                }
            }
        }
        return crc & 0xFFFF;
    }

    private void printBytes(byte[] data, int len) {
        System.out.print("[PZEM-004t] Data hex: ");
        for (int i = 0; i < len; i++) {
            System.out.printf("%02X ", data[i]);
        }
        System.out.println();
    }

    /**
     * Phân tích 20 byte payload từ phản hồi Modbus.
     * Cấu trúc data[] (25 bytes):
     * [0] = Slave ID
     * [1] = Func Code (0x04)
     * [2] = Byte Count (0x14 = 20)
     * [3-4] = Voltage
     * [5-6] = Current (Low Word)
     * [7-8] = Current (High Word)
     * [9-10] = Power (Low Word)
     * [11-12] = Power (High Word)
     * [13-14] = Energy (Low Word)
     * [15-16] = Energy (High Word)
     * [17-18] = Frequency
     * [19-20] = Power Factor
     * [21-22] = Alarm Status
     * [23-24] = CRC
     */
    private PZEMData parseData(byte[] data) {
        int voltageRaw = ((data[3] & 0xFF) << 8) | (data[4] & 0xFF);
        double v = voltageRaw / 10.0;

        long currentLow = ((data[5] & 0xFF) << 8) | (data[6] & 0xFF);
        long currentHigh = ((data[7] & 0xFF) << 8) | (data[8] & 0xFF);
        long currentRaw = (currentHigh << 16) | currentLow;
        double i = currentRaw / 1000.0;

        long powerLow = ((data[9] & 0xFF) << 8) | (data[10] & 0xFF);
        long powerHigh = ((data[11] & 0xFF) << 8) | (data[12] & 0xFF);
        long powerRaw = (powerHigh << 16) | powerLow;
        double p = powerRaw / 10.0;

        long energyLow = ((data[13] & 0xFF) << 8) | (data[14] & 0xFF);
        long energyHigh = ((data[15] & 0xFF) << 8) | (data[16] & 0xFF);
        long energyRaw = (energyHigh << 16) | energyLow;
        double e = energyRaw;

        int frequencyRaw = ((data[17] & 0xFF) << 8) | (data[18] & 0xFF);
        double f = frequencyRaw / 10.0;

        int powerFactorRaw = ((data[19] & 0xFF) << 8) | (data[20] & 0xFF);
        double pf = powerFactorRaw / 100.0;

        return new PZEMData(v, i, p, e, f, pf);
    }

    // Inner class để lưu dữ liệu đo
    public static class PZEMData {
        private final double voltage;
        private final double current;
        private final double power;
        private final double energy;
        private final double frequency;
        private final double powerFactor;

        public PZEMData(double voltage, double current, double power, double energy, double frequency, double powerFactor) {
            this.voltage = voltage;
            this.current = current;
            this.power = power;
            this.energy = energy;
            this.frequency = frequency;
            this.powerFactor = powerFactor;
        }

        public double getVoltage() {
            return voltage;
        }

        public double getCurrent() {
            return current;
        }

        public double getPower() {
            return power;
        }

        public double getEnergy() {
            return energy;
        }

        public double getFrequency() {
            return frequency;
        }

        public double getPowerFactor() {
            return powerFactor;
        }

        @Override
        public String toString() {
            String dataStr = String.format("[PZEM-004t] V: %.1f V, I: %.3f A, P: %.1f W, E: %.0f Wh, F: %.1f Hz, PF: %.2f",
                    voltage, current, power, energy, frequency, powerFactor);
            System.out.println(dataStr);
            return dataStr;
        }
    }
}