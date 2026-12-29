// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.HashMap;
import java.util.Map;

/**
 * Pure Java HTML4/HTML5 named and numeric entity decoder extracted from
 * {@link WebRecipeParserUtil}. Uses strict length bounds so scanning remains
 * linear even on adversarial input.
 */
public final class HtmlEntityDecoder {

    private static final Map<String, Integer> NAMED_ENTITIES = new HashMap<>();

    static {
        NAMED_ENTITIES.put("Aacute", 193);
        NAMED_ENTITIES.put("aacute", 225);
        NAMED_ENTITIES.put("Acirc", 194);
        NAMED_ENTITIES.put("acirc", 226);
        NAMED_ENTITIES.put("acute", 180);
        NAMED_ENTITIES.put("AElig", 198);
        NAMED_ENTITIES.put("aelig", 230);
        NAMED_ENTITIES.put("Agrave", 192);
        NAMED_ENTITIES.put("agrave", 224);
        NAMED_ENTITIES.put("alefsym", 8501);
        NAMED_ENTITIES.put("Alpha", 913);
        NAMED_ENTITIES.put("alpha", 945);
        NAMED_ENTITIES.put("AMP", 38);
        NAMED_ENTITIES.put("amp", 38);
        NAMED_ENTITIES.put("and", 8743);
        NAMED_ENTITIES.put("ang", 8736);
        NAMED_ENTITIES.put("apos", 39);
        NAMED_ENTITIES.put("Aring", 197);
        NAMED_ENTITIES.put("aring", 229);
        NAMED_ENTITIES.put("ast", 42);
        NAMED_ENTITIES.put("asymp", 8776);
        NAMED_ENTITIES.put("Atilde", 195);
        NAMED_ENTITIES.put("atilde", 227);
        NAMED_ENTITIES.put("Auml", 196);
        NAMED_ENTITIES.put("auml", 228);
        NAMED_ENTITIES.put("bdquo", 8222);
        NAMED_ENTITIES.put("Beta", 914);
        NAMED_ENTITIES.put("beta", 946);
        NAMED_ENTITIES.put("brvbar", 166);
        NAMED_ENTITIES.put("bsol", 92);
        NAMED_ENTITIES.put("bull", 8226);
        NAMED_ENTITIES.put("cap", 8745);
        NAMED_ENTITIES.put("Ccedil", 199);
        NAMED_ENTITIES.put("ccedil", 231);
        NAMED_ENTITIES.put("cedil", 184);
        NAMED_ENTITIES.put("cent", 162);
        NAMED_ENTITIES.put("check", 10003);
        NAMED_ENTITIES.put("checkmark", 10003);
        NAMED_ENTITIES.put("Chi", 935);
        NAMED_ENTITIES.put("chi", 967);
        NAMED_ENTITIES.put("circ", 710);
        NAMED_ENTITIES.put("clubs", 9827);
        NAMED_ENTITIES.put("colon", 58);
        NAMED_ENTITIES.put("comma", 44);
        NAMED_ENTITIES.put("commat", 64);
        NAMED_ENTITIES.put("cong", 8773);
        NAMED_ENTITIES.put("COPY", 169);
        NAMED_ENTITIES.put("copy", 169);
        NAMED_ENTITIES.put("crarr", 8629);
        NAMED_ENTITIES.put("cross", 10007);
        NAMED_ENTITIES.put("cup", 8746);
        NAMED_ENTITIES.put("curren", 164);
        NAMED_ENTITIES.put("Dagger", 8225);
        NAMED_ENTITIES.put("dagger", 8224);
        NAMED_ENTITIES.put("dArr", 8659);
        NAMED_ENTITIES.put("darr", 8595);
        NAMED_ENTITIES.put("deg", 176);
        NAMED_ENTITIES.put("Delta", 916);
        NAMED_ENTITIES.put("delta", 948);
        NAMED_ENTITIES.put("diams", 9830);
        NAMED_ENTITIES.put("divide", 247);
        NAMED_ENTITIES.put("dollar", 36);
        NAMED_ENTITIES.put("Eacute", 201);
        NAMED_ENTITIES.put("eacute", 233);
        NAMED_ENTITIES.put("Ecirc", 202);
        NAMED_ENTITIES.put("ecirc", 234);
        NAMED_ENTITIES.put("Egrave", 200);
        NAMED_ENTITIES.put("egrave", 232);
        NAMED_ENTITIES.put("empty", 8709);
        NAMED_ENTITIES.put("emsp", 8195);
        NAMED_ENTITIES.put("ensp", 8194);
        NAMED_ENTITIES.put("Epsilon", 917);
        NAMED_ENTITIES.put("epsilon", 949);
        NAMED_ENTITIES.put("equals", 61);
        NAMED_ENTITIES.put("equiv", 8801);
        NAMED_ENTITIES.put("Eta", 919);
        NAMED_ENTITIES.put("eta", 951);
        NAMED_ENTITIES.put("ETH", 208);
        NAMED_ENTITIES.put("eth", 240);
        NAMED_ENTITIES.put("Euml", 203);
        NAMED_ENTITIES.put("euml", 235);
        NAMED_ENTITIES.put("euro", 8364);
        NAMED_ENTITIES.put("excl", 33);
        NAMED_ENTITIES.put("exist", 8707);
        NAMED_ENTITIES.put("female", 9792);
        NAMED_ENTITIES.put("fnof", 402);
        NAMED_ENTITIES.put("forall", 8704);
        NAMED_ENTITIES.put("frac12", 189);
        NAMED_ENTITIES.put("frac14", 188);
        NAMED_ENTITIES.put("frac34", 190);
        NAMED_ENTITIES.put("frasl", 8260);
        NAMED_ENTITIES.put("Gamma", 915);
        NAMED_ENTITIES.put("gamma", 947);
        NAMED_ENTITIES.put("ge", 8805);
        NAMED_ENTITIES.put("grave", 96);
        NAMED_ENTITIES.put("GT", 62);
        NAMED_ENTITIES.put("gt", 62);
        NAMED_ENTITIES.put("hArr", 8660);
        NAMED_ENTITIES.put("harr", 8596);
        NAMED_ENTITIES.put("Hat", 94);
        NAMED_ENTITIES.put("hearts", 9829);
        NAMED_ENTITIES.put("hellip", 8230);
        NAMED_ENTITIES.put("Iacute", 205);
        NAMED_ENTITIES.put("iacute", 237);
        NAMED_ENTITIES.put("Icirc", 206);
        NAMED_ENTITIES.put("icirc", 238);
        NAMED_ENTITIES.put("iexcl", 161);
        NAMED_ENTITIES.put("Igrave", 204);
        NAMED_ENTITIES.put("igrave", 236);
        NAMED_ENTITIES.put("image", 8465);
        NAMED_ENTITIES.put("infin", 8734);
        NAMED_ENTITIES.put("int", 8747);
        NAMED_ENTITIES.put("Iota", 921);
        NAMED_ENTITIES.put("iota", 953);
        NAMED_ENTITIES.put("iquest", 191);
        NAMED_ENTITIES.put("isin", 8712);
        NAMED_ENTITIES.put("Iuml", 207);
        NAMED_ENTITIES.put("iuml", 239);
        NAMED_ENTITIES.put("Kappa", 922);
        NAMED_ENTITIES.put("kappa", 954);
        NAMED_ENTITIES.put("Lambda", 923);
        NAMED_ENTITIES.put("lambda", 955);
        NAMED_ENTITIES.put("lang", 9001);
        NAMED_ENTITIES.put("laquo", 171);
        NAMED_ENTITIES.put("lArr", 8656);
        NAMED_ENTITIES.put("larr", 8592);
        NAMED_ENTITIES.put("lceil", 8968);
        NAMED_ENTITIES.put("lcub", 123);
        NAMED_ENTITIES.put("ldquo", 8220);
        NAMED_ENTITIES.put("le", 8804);
        NAMED_ENTITIES.put("lfloor", 8970);
        NAMED_ENTITIES.put("lowast", 8727);
        NAMED_ENTITIES.put("lowbar", 95);
        NAMED_ENTITIES.put("loz", 9674);
        NAMED_ENTITIES.put("lpar", 40);
        NAMED_ENTITIES.put("lrm", 8206);
        NAMED_ENTITIES.put("lsaquo", 8249);
        NAMED_ENTITIES.put("lsqb", 91);
        NAMED_ENTITIES.put("lsquo", 8216);
        NAMED_ENTITIES.put("LT", 60);
        NAMED_ENTITIES.put("lt", 60);
        NAMED_ENTITIES.put("macr", 175);
        NAMED_ENTITIES.put("male", 9794);
        NAMED_ENTITIES.put("mdash", 8212);
        NAMED_ENTITIES.put("micro", 181);
        NAMED_ENTITIES.put("middot", 183);
        NAMED_ENTITIES.put("minus", 8722);
        NAMED_ENTITIES.put("Mu", 924);
        NAMED_ENTITIES.put("mu", 956);
        NAMED_ENTITIES.put("nabla", 8711);
        NAMED_ENTITIES.put("nbsp", 160);
        NAMED_ENTITIES.put("ndash", 8211);
        NAMED_ENTITIES.put("ne", 8800);
        NAMED_ENTITIES.put("NewLine", 10);
        NAMED_ENTITIES.put("ni", 8715);
        NAMED_ENTITIES.put("not", 172);
        NAMED_ENTITIES.put("notin", 8713);
        NAMED_ENTITIES.put("nsub", 8836);
        NAMED_ENTITIES.put("Ntilde", 209);
        NAMED_ENTITIES.put("ntilde", 241);
        NAMED_ENTITIES.put("Nu", 925);
        NAMED_ENTITIES.put("nu", 957);
        NAMED_ENTITIES.put("num", 35);
        NAMED_ENTITIES.put("Oacute", 211);
        NAMED_ENTITIES.put("oacute", 243);
        NAMED_ENTITIES.put("Ocirc", 212);
        NAMED_ENTITIES.put("ocirc", 244);
        NAMED_ENTITIES.put("OElig", 338);
        NAMED_ENTITIES.put("oelig", 339);
        NAMED_ENTITIES.put("Ograve", 210);
        NAMED_ENTITIES.put("ograve", 242);
        NAMED_ENTITIES.put("oline", 8254);
        NAMED_ENTITIES.put("Omega", 937);
        NAMED_ENTITIES.put("omega", 969);
        NAMED_ENTITIES.put("Omicron", 927);
        NAMED_ENTITIES.put("omicron", 959);
        NAMED_ENTITIES.put("oplus", 8853);
        NAMED_ENTITIES.put("or", 8744);
        NAMED_ENTITIES.put("ordf", 170);
        NAMED_ENTITIES.put("ordm", 186);
        NAMED_ENTITIES.put("Oslash", 216);
        NAMED_ENTITIES.put("oslash", 248);
        NAMED_ENTITIES.put("Otilde", 213);
        NAMED_ENTITIES.put("otilde", 245);
        NAMED_ENTITIES.put("otimes", 8855);
        NAMED_ENTITIES.put("Ouml", 214);
        NAMED_ENTITIES.put("ouml", 246);
        NAMED_ENTITIES.put("para", 182);
        NAMED_ENTITIES.put("part", 8706);
        NAMED_ENTITIES.put("percnt", 37);
        NAMED_ENTITIES.put("period", 46);
        NAMED_ENTITIES.put("permil", 8240);
        NAMED_ENTITIES.put("perp", 8869);
        NAMED_ENTITIES.put("Phi", 934);
        NAMED_ENTITIES.put("phi", 966);
        NAMED_ENTITIES.put("phone", 9742);
        NAMED_ENTITIES.put("Pi", 928);
        NAMED_ENTITIES.put("pi", 960);
        NAMED_ENTITIES.put("piv", 982);
        NAMED_ENTITIES.put("plus", 43);
        NAMED_ENTITIES.put("plusmn", 177);
        NAMED_ENTITIES.put("pound", 163);
        NAMED_ENTITIES.put("Prime", 8243);
        NAMED_ENTITIES.put("prime", 8242);
        NAMED_ENTITIES.put("prod", 8719);
        NAMED_ENTITIES.put("prop", 8733);
        NAMED_ENTITIES.put("Psi", 936);
        NAMED_ENTITIES.put("psi", 968);
        NAMED_ENTITIES.put("quest", 63);
        NAMED_ENTITIES.put("QUOT", 34);
        NAMED_ENTITIES.put("quot", 34);
        NAMED_ENTITIES.put("radic", 8730);
        NAMED_ENTITIES.put("rang", 9002);
        NAMED_ENTITIES.put("raquo", 187);
        NAMED_ENTITIES.put("rArr", 8658);
        NAMED_ENTITIES.put("rarr", 8594);
        NAMED_ENTITIES.put("rceil", 8969);
        NAMED_ENTITIES.put("rcub", 125);
        NAMED_ENTITIES.put("rdquo", 8221);
        NAMED_ENTITIES.put("real", 8476);
        NAMED_ENTITIES.put("REG", 174);
        NAMED_ENTITIES.put("reg", 174);
        NAMED_ENTITIES.put("rfloor", 8971);
        NAMED_ENTITIES.put("Rho", 929);
        NAMED_ENTITIES.put("rho", 961);
        NAMED_ENTITIES.put("rlm", 8207);
        NAMED_ENTITIES.put("rpar", 41);
        NAMED_ENTITIES.put("rsaquo", 8250);
        NAMED_ENTITIES.put("rsqb", 93);
        NAMED_ENTITIES.put("rsquo", 8217);
        NAMED_ENTITIES.put("sbquo", 8218);
        NAMED_ENTITIES.put("Scaron", 352);
        NAMED_ENTITIES.put("scaron", 353);
        NAMED_ENTITIES.put("sdot", 8901);
        NAMED_ENTITIES.put("sect", 167);
        NAMED_ENTITIES.put("semi", 59);
        NAMED_ENTITIES.put("shy", 173);
        NAMED_ENTITIES.put("Sigma", 931);
        NAMED_ENTITIES.put("sigma", 963);
        NAMED_ENTITIES.put("sigmaf", 962);
        NAMED_ENTITIES.put("sim", 8764);
        NAMED_ENTITIES.put("sol", 47);
        NAMED_ENTITIES.put("spades", 9824);
        NAMED_ENTITIES.put("star", 9734);
        NAMED_ENTITIES.put("sub", 8834);
        NAMED_ENTITIES.put("sube", 8838);
        NAMED_ENTITIES.put("sum", 8721);
        NAMED_ENTITIES.put("sup", 8835);
        NAMED_ENTITIES.put("sup1", 185);
        NAMED_ENTITIES.put("sup2", 178);
        NAMED_ENTITIES.put("sup3", 179);
        NAMED_ENTITIES.put("supe", 8839);
        NAMED_ENTITIES.put("szlig", 223);
        NAMED_ENTITIES.put("Tab", 9);
        NAMED_ENTITIES.put("Tau", 932);
        NAMED_ENTITIES.put("tau", 964);
        NAMED_ENTITIES.put("there4", 8756);
        NAMED_ENTITIES.put("Theta", 920);
        NAMED_ENTITIES.put("theta", 952);
        NAMED_ENTITIES.put("thetasym", 977);
        NAMED_ENTITIES.put("thinsp", 8201);
        NAMED_ENTITIES.put("THORN", 222);
        NAMED_ENTITIES.put("thorn", 254);
        NAMED_ENTITIES.put("tilde", 732);
        NAMED_ENTITIES.put("times", 215);
        NAMED_ENTITIES.put("trade", 8482);
        NAMED_ENTITIES.put("Uacute", 218);
        NAMED_ENTITIES.put("uacute", 250);
        NAMED_ENTITIES.put("uArr", 8657);
        NAMED_ENTITIES.put("uarr", 8593);
        NAMED_ENTITIES.put("Ucirc", 219);
        NAMED_ENTITIES.put("ucirc", 251);
        NAMED_ENTITIES.put("Ugrave", 217);
        NAMED_ENTITIES.put("ugrave", 249);
        NAMED_ENTITIES.put("uml", 168);
        NAMED_ENTITIES.put("upsih", 978);
        NAMED_ENTITIES.put("Upsilon", 933);
        NAMED_ENTITIES.put("upsilon", 965);
        NAMED_ENTITIES.put("Uuml", 220);
        NAMED_ENTITIES.put("uuml", 252);
        NAMED_ENTITIES.put("verbar", 124);
        NAMED_ENTITIES.put("weierp", 8472);
        NAMED_ENTITIES.put("Xi", 926);
        NAMED_ENTITIES.put("xi", 958);
        NAMED_ENTITIES.put("Yacute", 221);
        NAMED_ENTITIES.put("yacute", 253);
        NAMED_ENTITIES.put("yen", 165);
        NAMED_ENTITIES.put("Yuml", 376);
        NAMED_ENTITIES.put("yuml", 255);
        NAMED_ENTITIES.put("ZeroWidthSpace", 8203);
        NAMED_ENTITIES.put("Zeta", 918);
        NAMED_ENTITIES.put("zeta", 950);
        NAMED_ENTITIES.put("zwj", 8205);
        NAMED_ENTITIES.put("zwnj", 8204);
    }

    // Longest entity reference considered, including "&" and ";". Anything
    // longer cannot be a valid entity and is left as-is, which also keeps
    // scanning linear on adversarial input.
    private static final int MAX_ENTITY_LENGTH = 32;

    private HtmlEntityDecoder() {
    }

    /**
     * If a valid entity reference starts at {@code start}, returns
     * {codePoint, index just past the ';'}; otherwise returns null.
     */
    public static int[] scanEntity(String text, int start) {
        int limit = Math.min(text.length(), start + MAX_ENTITY_LENGTH);
        int i = start + 1;
        if (i >= limit) return null;
        if (text.charAt(i) == '#') {
            i++;
            boolean hex = i < limit && (text.charAt(i) == 'x' || text.charAt(i) == 'X');
            if (hex) i++;
            int digitStart = i;
            long value = 0;
            boolean tooBig = false;
            while (i < limit) {
                int digit = asciiDigitValue(text.charAt(i), hex);
                if (digit < 0) break;
                if (!tooBig) {
                    value = value * (hex ? 16 : 10) + digit;
                    tooBig = value > Character.MAX_CODE_POINT;
                }
                i++;
            }
            if (i == digitStart || i >= text.length() || text.charAt(i) != ';') return null;
            if (tooBig || value == 0
                    || (value < 0x20 && value != '\t' && value != '\n'
                            && value != '\f' && value != '\r')
                    || (value >= 0x7F && value <= 0x9F)
                    || (value >= Character.MIN_SURROGATE && value <= Character.MAX_SURROGATE)) {
                return null;
            }
            return new int[]{(int) value, i + 1};
        }
        if (!isAsciiLetter(text.charAt(i))) return null;
        int nameStart = i;
        while (i < limit && isAsciiLetterOrDigit(text.charAt(i))) {
            i++;
        }
        if (i >= text.length() || text.charAt(i) != ';') return null;
        Integer codePoint = NAMED_ENTITIES.get(text.substring(nameStart, i));
        return codePoint == null ? null : new int[]{codePoint, i + 1};
    }

    /** Decodes HTML entities in {@code text} in linear time. */
    public static String decodeEntities(String text) {
        if (text == null || text.indexOf('&') < 0) return text == null ? "" : text;
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '&') {
                int[] entity = scanEntity(text, i);
                if (entity != null) {
                    out.appendCodePoint(entity[0]);
                    i = entity[1];
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    static boolean isAsciiLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    static boolean isAsciiLetterOrDigit(char c) {
        return isAsciiLetter(c) || (c >= '0' && c <= '9');
    }

    private static int asciiDigitValue(char c, boolean hex) {
        if (c >= '0' && c <= '9') return c - '0';
        if (hex && c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (hex && c >= 'A' && c <= 'F') return c - 'A' + 10;
        return -1;
    }
}
