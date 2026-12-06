package com.xiao.ios.remote.PairingData;

public enum PairingDataComponentType {
    METHOD(0x00),
    IDENTIFIER(0x01),
    SALT(0x02),
    PUBLIC_KEY(0x03),
    PROOF(0x04),
    ENCRYPTED_DATA(0x05),
    STATE(0x06),
    ERROR(0x07),
    RETRY_DELAY(0x08),
    CERTIFICATE(0x09),
    SIGNATURE(0x0a),
    PERMISSIONS(0x0b),
    FRAGMENT_DATA(0x0c),
    FRAGMENT_LAST(0x0d),
    SESSION_ID(0x0e),
    TTL(0x0f),
    EXTRA_DATA(0x10),
    INFO(0x11),
    ACL(0x12),
    FLAGS(0x13),
    VALIDATION_DATA(0x14),
    MFI_AUTH_TOKEN(0x15),
    MFI_PRODUCT_TYPE(0x16),
    SERIAL_NUMBER(0x17),
    MFI_AUTH_TOKEN_UUID(0x18),
    APP_FLAGS(0x19),
    OWNERSHIP_PROOF(0x1a),
    SETUP_CODE_TYPE(0x1b),
    PRODUCTION_DATA(0x1c),
    APP_INFO(0x1d),
    SEPARATOR(0xff);

    public final int value;
    PairingDataComponentType(int value) {
        this.value = value;
    }
}
