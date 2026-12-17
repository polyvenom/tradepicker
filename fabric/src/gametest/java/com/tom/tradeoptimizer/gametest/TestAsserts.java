package com.tom.tradeoptimizer.gametest;

import net.minecraft.gametest.framework.GameTestHelper;

/** 1.20.1: GameTestHelper has no assertValueEqual; this reproduces it. */
public final class TestAsserts {
    private TestAsserts() {}

    public static <T> void assertValueEqual(GameTestHelper helper, T actual, T expected, String name) {
        helper.assertTrue(expected.equals(actual), "Expected " + name + " to be " + expected + ", but was " + actual);
    }
}
