package dev.lab.api.link.code;


import java.math.BigInteger;

public class CodeShuffler {
    protected static final long M = 3_521_614_606_208L;
    private static final long P = 1_580_030_173L;
    private static final long K = 123_456_789L;

    public static long shuffle(long number) {
        return BigInteger.valueOf(number)
                .multiply(BigInteger.valueOf(P))
                .add(BigInteger.valueOf(K))
                .mod(BigInteger.valueOf(M)).longValueExact();

    }
}
