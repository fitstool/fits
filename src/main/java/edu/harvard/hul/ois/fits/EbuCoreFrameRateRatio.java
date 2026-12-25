//
// Copyright (c) 2016 by The President and Fellows of Harvard College
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License. You may obtain a copy of the License at:
// http://www.apache.org/licenses/LICENSE-2.0
// Unless required by applicable law or agreed to in writing, software distributed under the License is
// distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permission and limitations under the License.
//

package edu.harvard.hul.ois.fits;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Positive rational frame rate. Prefer the elementary stream's exact fields to its rounded display. */
public class EbuCoreFrameRateRatio {
    private static final Pattern RATE = Pattern.compile("([0-9]{1,10}(?:\\.[0-9]{1,9})?)(?:\\s*\\(([0-9]{1,10})/([0-9]{1,10})\\))?(?:\\s+fps)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern FRACTION = Pattern.compile("([0-9]{1,10})/([0-9]{1,10})");
    private int base, numerator, denominator;

    public EbuCoreFrameRateRatio(String text) {
        if (text == null || text.length() > 80) return;
        text = text.trim();
        Matcher rational = FRACTION.matcher(text);
        Matcher rate = RATE.matcher(text);
        try {
            BigInteger n, d;
            if (rational.matches()) {
                n = new BigInteger(rational.group(1));
                d = new BigInteger(rational.group(2));
            } else if (rate.matches()) {
                if (rate.group(2) != null) {
                    n = new BigInteger(rate.group(2));
                    d = new BigInteger(rate.group(3));
                } else {
                    BigDecimal decimal = new BigDecimal(rate.group(1));
                    n = decimal.unscaledValue();
                    d = BigInteger.TEN.pow(decimal.scale());
                }
            } else return;
            if (n.signum() <= 0 || d.signum() <= 0) return;
            BigInteger gcd = n.gcd(d);
            int a = n.divide(gcd).intValueExact();
            int b = d.divide(gcd).intValueExact();
            if (b == 1) {
                base = a;
                numerator = denominator = 1;
            } else if (b == 1001 && a % 1000 == 0) {
                base = a / 1000;
                numerator = 1000;
                denominator = 1001;
            } else {
                base = 1;
                numerator = a;
                denominator = b;
            }
        } catch (ArithmeticException ex) {
            // OTS models edit-rate components as signed Java ints; do not truncate.
        }
    }

    public boolean isValid() { return base > 0; }
    public String getValue() { return String.valueOf(base); }
    public String getNumerator() { return String.valueOf(numerator); }
    public String getDenominator() { return String.valueOf(denominator); }

    // Frame labels have two digits. Arbitrary fractional rates do not define a nominal SMPTE base.
    int nominalTimecodeBase() {
        if (base < 1 || base > 99) return 0;
        if (numerator == 1 && denominator == 1) return base;
        if (numerator == 1000 && denominator == 1001
                && (base == 24 || base == 30 || base == 48 || base == 60)) return base;
        return 0;
    }

    int dropFramesPerMinute() {
        return numerator == 1000 && denominator == 1001 && (base == 30 || base == 60)
                ? base / 15 : 0;
    }
}
