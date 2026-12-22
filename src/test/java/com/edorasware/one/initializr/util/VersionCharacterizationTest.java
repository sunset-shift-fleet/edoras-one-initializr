package com.edorasware.one.initializr.util;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

/**
 * Characterization tests for {@link Version}, {@link VersionParser} and {@link VersionRange}.
 */
public class VersionCharacterizationTest {

    @Test
    public void parseSimple() {
        Version v = Version.parse("1.2.3");
        Assert.assertEquals(Integer.valueOf(1), v.getMajor());
        Assert.assertEquals(Integer.valueOf(2), v.getMinor());
        Assert.assertEquals(Integer.valueOf(3), v.getPatch());
        Assert.assertNull(v.getQualifier());
        Assert.assertEquals("1.2.3", v.toString());
    }

    @Test
    public void parseQualifierWithVersion() {
        Version v = Version.parse(" 1.2.3-RC2 ");
        Assert.assertEquals("RC", v.getQualifier().getQualifier());
        Assert.assertEquals(Integer.valueOf(2), v.getQualifier().getVersion());
        Assert.assertEquals("1.2.3.RC2", v.toString());
    }

    @Test
    public void parseQualifierWithoutVersion() {
        Version v = Version.parse("1.2.3-RELEASE");
        Assert.assertEquals("RELEASE", v.getQualifier().getQualifier());
        Assert.assertNull(v.getQualifier().getVersion());
        Assert.assertEquals("1.2.3.RELEASE", v.toString());
        Assert.assertEquals("Qualifier [qualifier=RELEASE, ]", v.getQualifier().toString());
    }

    @Test
    public void parseWildcardWithoutLatest() {
        Assert.assertEquals("1.999.999", Version.parse("1.x.x").toString());
        Assert.assertEquals("1.2.999", Version.parse("1.2.x").toString());
    }

    @Test
    public void parseWildcardWithLatest() {
        VersionParser parser = new VersionParser(Arrays.asList(
                Version.parse("1.3.7-RELEASE"), Version.parse("1.4.2-RELEASE")));
        Assert.assertEquals("1.3.7.RELEASE", parser.parse("1.3.x-RELEASE").toString());
        Assert.assertEquals("1.4.2.RELEASE", parser.parse("1.4.x-RELEASE").toString());
        Assert.assertEquals("1.5.999.RELEASE", parser.parse("1.5.x-RELEASE").toString());
    }

    @Test
    public void parseInvalid() {
        try {
            Version.parse("nope");
            Assert.fail("expected exception");
        }
        catch (InvalidVersionException ex) {
            Assert.assertTrue(ex.getMessage().startsWith("Could not determine version based on 'nope'"));
        }
        Assert.assertNull(Version.safeParse("1.2"));
        Assert.assertNull(VersionParser.DEFAULT.safeParse("1.2.3.RELEASE"));
        Assert.assertEquals("1.2.3", VersionParser.DEFAULT.safeParse("1.2.3").toString());
    }

    @Test(expected = IllegalArgumentException.class)
    public void parseNull() {
        Version.parse(null);
    }

    @Test
    public void compare() {
        Assert.assertTrue(Version.parse("1.2.3").compareTo(Version.parse("1.2.4")) < 0);
        Assert.assertTrue(Version.parse("2.0.0").compareTo(Version.parse("1.9.9")) > 0);
        Assert.assertTrue(Version.parse("1.3.0").compareTo(Version.parse("1.2.9")) > 0);
        Assert.assertEquals(0, Version.parse("1.2.3").compareTo(Version.parse("1.2.3-RELEASE")));
        Assert.assertEquals(1, Version.parse("1.2.3").compareTo(null));
    }

    @Test
    public void compareQualifiers() {
        Version m1 = Version.parse("1.0.0-M1");
        Version m2 = Version.parse("1.0.0-M2");
        Version rc1 = Version.parse("1.0.0-RC1");
        Version snap = Version.parse("1.0.0-BUILD-SNAPSHOT");
        Version rel = Version.parse("1.0.0-RELEASE");
        Assert.assertTrue(m1.compareTo(m2) < 0);
        Assert.assertTrue(m2.compareTo(rc1) < 0);
        Assert.assertTrue(rc1.compareTo(snap) < 0);
        Assert.assertTrue(snap.compareTo(rel) < 0);
        Assert.assertTrue(Version.parse("1.0.0-A").compareTo(Version.parse("1.0.0-B")) < 0);
    }

    @Test
    public void equalsAndHashCode() {
        Assert.assertEquals(Version.parse("1.2.3-RC1"), Version.parse("1.2.3-RC1"));
        Assert.assertEquals(Version.parse("1.2.3-RC1").hashCode(), Version.parse("1.2.3-RC1").hashCode());
        Assert.assertNotEquals(Version.parse("1.2.3-RC1"), Version.parse("1.2.3-RC2"));
        Assert.assertNotEquals(Version.parse("1.2.3"), Version.parse("1.2.3-RELEASE"));
        Assert.assertNotEquals(Version.parse("1.2.3"), null);
        Assert.assertNotEquals(Version.parse("1.2.3"), "1.2.3");
    }

    @Test
    public void parseRangeBounded() {
        VersionRange range = VersionParser.DEFAULT.parseRange("[1.2.0,1.3.0)");
        Assert.assertTrue(range.isLowerInclusive());
        Assert.assertFalse(range.isHigherInclusive());
        Assert.assertEquals("1.2.0", range.getLowerVersion().toString());
        Assert.assertEquals("1.3.0", range.getHigherVersion().toString());
        Assert.assertEquals(">=1.2.0 and <1.3.0", range.toString());
        Assert.assertTrue(range.match(Version.parse("1.2.0")));
        Assert.assertTrue(range.match(Version.parse("1.2.9")));
        Assert.assertFalse(range.match(Version.parse("1.3.0")));
        Assert.assertFalse(range.match(Version.parse("1.1.9")));
    }

    @Test
    public void parseRangeExclusiveLowerInclusiveHigher() {
        VersionRange range = VersionParser.DEFAULT.parseRange("(2.0.0,3.2.0]");
        Assert.assertFalse(range.match(Version.parse("2.0.0")));
        Assert.assertTrue(range.match(Version.parse("2.0.1")));
        Assert.assertTrue(range.match(Version.parse("3.2.0")));
        Assert.assertFalse(range.match(Version.parse("3.2.1")));
    }

    @Test
    public void parseRangeUnbounded() {
        VersionRange range = VersionParser.DEFAULT.parseRange("1.4.5");
        Assert.assertTrue(range.isLowerInclusive());
        Assert.assertNull(range.getHigherVersion());
        Assert.assertEquals(">=1.4.5", range.toString());
        Assert.assertTrue(range.match(Version.parse("1.4.5")));
        Assert.assertTrue(range.match(Version.parse("9.0.0")));
        Assert.assertFalse(range.match(Version.parse("1.4.4")));
    }

    @Test
    public void rangeEquality() {
        VersionRange a = VersionParser.DEFAULT.parseRange("[1.0.0,2.0.0)");
        VersionRange b = VersionParser.DEFAULT.parseRange("[1.0.0,2.0.0)");
        VersionRange c = VersionParser.DEFAULT.parseRange("[1.0.0,2.0.0]");
        Assert.assertEquals(a, b);
        Assert.assertEquals(a.hashCode(), b.hashCode());
        Assert.assertNotEquals(a, c);
        Assert.assertNotEquals(a, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void matchNull() {
        VersionParser.DEFAULT.parseRange("1.0.0").match(null);
    }

    @Test(expected = InvalidVersionException.class)
    public void parseRangeInvalid() {
        VersionParser.DEFAULT.parseRange("[foo,bar)");
    }
}
