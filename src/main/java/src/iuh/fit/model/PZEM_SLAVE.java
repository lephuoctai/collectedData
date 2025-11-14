package src.iuh.fit.model;

public enum PZEM_SLAVE {
    BROADCAST((byte) 0x00), // Broadcast address
    DEFAULT_SLAVE_ID((byte) 0x01), // Default slave ID
    ILLEGAL_FUNCTION((byte) 0x01), // Example of an illegal function code, often used as a placeholder or error
    ILLEGAL_ADDRESS((byte) 0x02),
    ILLEGAL_DATA((byte) 0x03),
    SLAVE_ERROR((byte) 0x04);

    private final byte value;

    PZEM_SLAVE(byte value) {
        this.value = value;
    }

    public byte getValue() {
        return value;
    }
}
