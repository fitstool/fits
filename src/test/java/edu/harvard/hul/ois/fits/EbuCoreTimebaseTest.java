package edu.harvard.hul.ois.fits;

import static org.junit.Assert.*;

import edu.harvard.hul.ois.ots.schemas.Ebucore.*;
import org.jdom2.Element;
import org.jdom2.Namespace;
import org.junit.Test;

/** FITS #390. Authored metadata only; no original media is required. */
public class EbuCoreTimebaseTest {
    private static final Namespace NS = Namespace.getNamespace(Fits.XML_NAMESPACE);

    private static Element field(String name, String value) {
        return new Element(name, NS).setAttribute("toolname", "MediaInfo").setText(value);
    }

    private static Element video(String id, String display, String exact, String mode) {
        Element result = field("track", "").setAttribute("type", "video").setAttribute("id", id);
        if (display != null) {
            Element rate = field("frameRate", display);
            if (exact != null) rate.setAttribute("exactRate", exact);
            result.addContent(rate);
        }
        if (mode != null) result.addContent(field("frameRateMode", mode));
        return result;
    }

    private static Element tc(String label, String sourceRate) {
        Element e = field("timecodeStart", label);
        if (sourceRate != null) e.setAttribute("timecodeRate", sourceRate);
        return e;
    }

    private static Format convert(Element... fields) {
        Element video = new Element("video", NS);
        for (Element field : fields) video.addContent(field);
        return ((EbuCoreMain) new XmlContentConverter().toEbuCoreVideo(null, video))
                .getCoreMetadata().getFormat();
    }

    private static void frame(FrameRate rate, String base, String n, String d) {
        assertNotNull(rate);
        assertEquals(base, rate.toValue());
        assertEquals(n, rate.getFactorNumerator());
        assertEquals(d, rate.getFactorDenominator());
    }

    @Test public void reportedMetadataHasOwnTimecodeRateInEitherTrackOrder() {
        for (boolean reverse : new boolean[] {false, true}) {
            Element primary = video("2", "23.976", "24000/1001", "Constant");
            // The ordinary FITS VFR field may contain a maximum, not the source average.
            Element sparse = video("5", "0.100", null, "Variable");
            Format f = convert(reverse ? sparse : primary, tc("00:00:00:00", "24000/1001"),
                    reverse ? primary : sparse, field("duration", "5049169"));
            frame(f.getVideoFormats().get(reverse ? 1 : 0).getFrameRate(), "24", "1000", "1001");
            assertNull(f.getVideoFormats().get(reverse ? 0 : 1).getFrameRate());
            EditUnitNumber start = f.getStart().getTimecode();
            assertEquals("24", start.getEditRate());
            assertEquals("1000", start.getFactorNumerator());
            assertEquals("1001", start.getFactorDenominator());
            assertEquals(Long.valueOf(0), start.toLong());
            assertEquals("1000", f.getDuration().getDuration().getEditRate());
            assertEquals(Long.valueOf(5049169), f.getDuration().getDuration().toLong());
        }
    }

    @Test public void decimalRateMayBeExactOrRoundedDisplayOfANonDecimalRate() {
        Format f = convert(video("1","29.970","29970/1000","CFR"),video("2","29.970","30000/1001","CFR"),
                video("3","0.200",null,"CFR"), video("4","25.000",null,"CFR"));
        frame(f.getVideoFormats().get(0).getFrameRate(),"1","2997","100");
        frame(f.getVideoFormats().get(1).getFrameRate(),"30","1000","1001");
        frame(f.getVideoFormats().get(2).getFrameRate(),"1","1","5");
        frame(f.getVideoFormats().get(3).getFrameRate(),"25","1","1");
    }

    @Test public void missingModeWithAuthoritativePairIsNotTheSameAsVfr() {
        Format f = convert(video("1","25.000","25/1",null),video("2","25",null,null),
                video("3","25","25/1","Variable"));
        frame(f.getVideoFormats().get(0).getFrameRate(),"25","1","1");
        assertNull(f.getVideoFormats().get(1).getFrameRate());
        assertNull(f.getVideoFormats().get(2).getFrameRate());
    }

    @Test public void ambiguousOrMissingTimebaseNeverUsesUnrelatedVideoTrack() {
        assertNull(convert(video("1","25.000","25/1","Constant"), tc("01:00:00:00",null)).getStart());
        assertNull(convert(tc("01:00:00:00","24/1"),tc("03:04:05:06","25/1")).getStart());
        assertNull(convert(video("1","25.000","25/1","Constant")).getStart());
    }

    @Test public void rejectsMalformedAndUnrepresentableFieldsWithoutThrowing() {
        for (String rate : new String[] {null,"","0","0.0","-1","1/0","/1","1/","nan","1e99","9999999999","0.0000000001"}) {
            assertFalse(new EbuCoreFrameRateRatio(rate).isValid());
            assertNull(convert(tc("01:00:00:00", rate)).getStart());
        }
        assertNull(convert(video("1","25","1/0","CFR")).getVideoFormats().get(0).getFrameRate());
    }

    @Test public void dropAndNonDropUseActualFrameNumbers() {
        assertEquals(Long.valueOf(107892),convert(tc("01:00:00;00","30000/1001")).getStart().getTimecode().toLong());
        assertEquals(Long.valueOf(3600),convert(tc("00:01:00;04","60000/1001")).getStart().getTimecode().toLong());
        assertEquals(Long.valueOf(893535),convert(tc("10:20:30:15","24000/1001")).getStart().getTimecode().toLong());
        assertEquals(Long.valueOf(17982),convert(tc("00:10:00;00","30000/1001")).getStart().getTimecode().toLong());
        assertNull(convert(tc("00:01:00;01","30000/1001")).getStart());
        assertNull(convert(tc("00:01:00;03","60000/1001")).getStart());
    }

    @Test public void rejectsUnsupportedLabelsAndRates() {
        for (String label : new String[] {"","24:00:00:00","01:60:00:00","00:01:60:00","00:00:00:25","00:00:00;00","1:02:03:04"}) {
            assertNull(convert(tc(label, "25/1")).getStart());
        }
        for (String rate : new String[] {"1/5", "2997/100", "23.976","100/1"}) {
            assertNull(convert(tc("00:00:00:00", rate)).getStart());
        }
    }
}
