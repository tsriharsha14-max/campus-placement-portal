package com.campusplacement.portal.util;

import java.util.*;

/**
 * Helpers for skill parsing and match score.
 */
public class SkillUtil {

    private SkillUtil() {}

    public static Set<String> parse(String csv) {
        if (csv == null || csv.isBlank()) return Collections.emptySet();
        Set<String> out = new LinkedHashSet<>();
        for (String s : csv.split(",")) {
            String t = s.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    /** Percent of required skills the student possesses (0..100). */
    public static int matchPercent(String requiredCsv, String studentCsv) {
        Set<String> req = parse(requiredCsv);
        if (req.isEmpty()) return 100;
        Set<String> have = parse(studentCsv);
        int matched = 0;
        for (String r : req) if (have.contains(r)) matched++;
        return (int) Math.round((matched * 100.0) / req.size());
    }
}
