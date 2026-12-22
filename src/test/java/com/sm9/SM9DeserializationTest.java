package com.sm9;

import org.junit.Before;
import org.junit.Test;

public class SM9DeserializationTest {

    private SM9Curve curve;
    private SM9 sm9;
    private KGC kgc;
    private MasterKeyPair masterKeyPair;

    @Before
    public void setUp() {
        curve = new SM9Curve();
        sm9 = new SM9(curve);
        kgc = new KGC(curve);
        masterKeyPair = kgc.genSignMasterKeyPair();
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullBytesRejected() {
        ResultSignature.fromByteArray(curve, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void truncatedBytesRejected() {
        ResultSignature.fromByteArray(curve, new byte[8]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void verifyRejectsEmptyData() throws Exception {
        PrivateKey sk = kgc.genPrivateKey(masterKeyPair.getPrivateKey(), "user@test.com", PrivateKeyType.KEY_SIGN);
        ResultSignature sig = sm9.sign(masterKeyPair.getPublicKey(), sk, "msg".getBytes());
        sm9.verify(masterKeyPair.getPublicKey(), "user@test.com", new byte[0], sig);
    }
}
