package com.sm9;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.math.BigInteger;

import org.junit.Before;
import org.junit.Test;

/**
 * Coverage tests for the five NO_COVERAGE mutants reported by PITest.
 *
 * Issue #1: these paths were never executed by the baseline suite, so the
 * mutants generated in them could not be killed.
 */
public class SM9CoverageTest {

    private SM9Curve curve;
    private KGC kgc;
    private SM9 sm9;
    private MasterKeyPair masterKeyPair;

    @Before
    public void setUp() {
        curve = new SM9Curve();
        kgc = new KGC(curve);
        sm9 = new SM9(curve);
        masterKeyPair = kgc.genSignMasterKeyPair();
    }

    @Test
    public void kgcGetCurveReturnsCurve() {
        assertNotNull(kgc.getCurve());
    }

    @Test
    public void sm9GetCurveReturnsCurve() {
        assertNotNull(sm9.getCurve());
    }

    @Test
    public void curveToStringIsNotEmpty() {
        assertFalse(curve.toString().isEmpty());
    }

    @Test
    public void verifyRejectsOutOfRangeH() throws Exception {
        PrivateKey privateKey = kgc.genPrivateKey(
                masterKeyPair.getPrivateKey(), "test@user.com", PrivateKeyType.KEY_SIGN);
        ResultSignature valid = sm9.sign(masterKeyPair.getPublicKey(), privateKey, "message".getBytes());
        ResultSignature outOfRange = new ResultSignature(BigInteger.ZERO, valid.s);

        assertFalse(sm9.verify(masterKeyPair.getPublicKey(), "test@user.com", "message".getBytes(), outOfRange));
    }

    @Test
    public void verifyRejectsTamperedSignature() throws Exception {
        PrivateKey privateKey = kgc.genPrivateKey(
                masterKeyPair.getPrivateKey(), "test@user.com", PrivateKeyType.KEY_SIGN);
        ResultSignature valid = sm9.sign(masterKeyPair.getPublicKey(), privateKey, "message".getBytes());
        byte[] bytes = valid.toByteArray();
        bytes[bytes.length - 1] ^= 0x01;
        ResultSignature tampered = ResultSignature.fromByteArray(curve, bytes);

        assertFalse(sm9.verify(masterKeyPair.getPublicKey(), "test@user.com", "message".getBytes(), tampered));
    }
}
