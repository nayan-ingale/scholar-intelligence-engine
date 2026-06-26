package com.leap.sie.seed;

import com.leap.sie.entity.Course;
import com.leap.sie.entity.University;

import java.util.ArrayList;
import java.util.List;

/**
 * The catalog (LLD §20): 40 universities — exactly 10 across each of US/UK/Canada/Australia, each
 * with ~2 courses (~80 total), spanning the disciplines the archetypes target. Static demo data.
 */
public final class CatalogSeed {

    private CatalogSeed() {
    }

    /** A university + its two courses, ready to persist. */
    public record CatalogEntry(University university, List<Course> courses) {
    }

    /** Build all catalog entries (universities with their courses wired up). */
    public static List<CatalogEntry> build() {
        List<CatalogEntry> out = new ArrayList<>();
        // name, country, city, ranking, tuitionLpa, requiredExam, minScore,
        //   [ (courseName, degree, discipline, feeLpa) x2 ]
        // Most US/UK → IELTS (7.0 for the very top, else 6.0); a few Canada → PTE, a few Australia → DET.

        // ── USA (10) ────────────────────────────────────────────────────────
        out.add(uni("MIT", "USA", "Cambridge", 1, 55, "IELTS", 7,
                c("MS Electrical Engineering", "MASTERS", "Electrical Engineering", 55),
                c("MS Mechanical Engineering", "MASTERS", "Mechanical Engineering", 53)));
        out.add(uni("Stanford University", "USA", "Stanford", 3, 52, "IELTS", 7,
                c("MS Computer Science", "MASTERS", "Computer Science", 52),
                c("MS Data Science", "MASTERS", "Data Science", 50)));
        out.add(uni("Carnegie Mellon University", "USA", "Pittsburgh", 5, 48, "IELTS", 7,
                c("MS Computer Science", "MASTERS", "Computer Science", 48),
                c("MS Information Technology", "MASTERS", "Information Technology", 46)));
        out.add(uni("Cornell University", "USA", "Ithaca", 6, 50, "IELTS", 7,
                c("MEng Computer Science", "MASTERS", "Computer Science", 50),
                c("MS Mechanical Engineering", "MASTERS", "Mechanical Engineering", 48)));
        out.add(uni("University of California, Berkeley", "USA", "Berkeley", 8, 44, "IELTS", 7,
                c("MS Data Science", "MASTERS", "Data Science", 44),
                c("MEng Electrical Engineering", "MASTERS", "Electrical Engineering", 43)));
        out.add(uni("Georgia Institute of Technology", "USA", "Atlanta", 12, 38, "IELTS", 7,
                c("MS Computer Science", "MASTERS", "Computer Science", 38),
                c("MS Analytics", "MASTERS", "Data Science", 36)));
        out.add(uni("University of Texas at Austin", "USA", "Austin", 18, 34, "IELTS", 7,
                c("MS Computer Science", "MASTERS", "Computer Science", 34),
                c("MS Public Health", "MASTERS", "Public Health", 30)));
        out.add(uni("University of Illinois Urbana-Champaign", "USA", "Urbana", 21, 36, "IELTS", 7,
                c("MS Computer Science", "MASTERS", "Computer Science", 36),
                c("MS Data Science", "MASTERS", "Data Science", 35)));
        out.add(uni("University of Michigan", "USA", "Ann Arbor", 23, 40, "IELTS", 7,
                c("MS Computer Science", "MASTERS", "Computer Science", 40),
                c("MS Information Technology", "MASTERS", "Information Technology", 38)));
        out.add(uni("Columbia University", "USA", "New York", 25, 49, "IELTS", 7,
                c("MS Data Science", "MASTERS", "Data Science", 49),
                c("MS Financial Engineering", "MASTERS", "Finance", 51)));

        // ── UK (10) ─────────────────────────────────────────────────────────
        out.add(uni("University of Oxford", "UK", "Oxford", 2, 40, "IELTS", 7,
                c("MSc Economics", "MASTERS", "Economics", 40),
                c("MSc Business Analytics", "MASTERS", "Business Analytics", 42)));
        out.add(uni("University of Cambridge", "UK", "Cambridge", 4, 41, "IELTS", 7,
                c("MPhil Economics", "MASTERS", "Economics", 41),
                c("MSt Design", "MASTERS", "Design", 38)));
        out.add(uni("Imperial College London", "UK", "London", 7, 39, "IELTS", 7,
                c("MSc Business Analytics", "MASTERS", "Business Analytics", 39),
                c("MSc Marketing", "MASTERS", "Marketing", 37)));
        out.add(uni("London School of Economics", "UK", "London", 9, 38, "IELTS", 7,
                c("MSc Economics", "MASTERS", "Economics", 38),
                c("MSc Marketing", "MASTERS", "Marketing", 36)));
        out.add(uni("University College London", "UK", "London", 11, 35, "IELTS", 7,
                c("MSc Business Analytics", "MASTERS", "Business Analytics", 35),
                c("MA Design", "MASTERS", "Design", 33)));
        out.add(uni("University of Edinburgh", "UK", "Edinburgh", 21, 34, "IELTS", 7,
                c("MSc Computer Science", "MASTERS", "Computer Science", 34),
                c("MSc Data Science", "MASTERS", "Data Science", 33)));
        out.add(uni("University of Warwick", "UK", "Coventry", 24, 32, "IELTS", 7,
                c("MSc Business Analytics", "MASTERS", "Business Analytics", 32),
                c("MSc Finance", "MASTERS", "Finance", 34)));
        out.add(uni("University of Manchester", "UK", "Manchester", 26, 30, "IELTS", 6,
                c("MSc Business Analytics", "MASTERS", "Business Analytics", 30),
                c("MSc Mechanical Engineering", "MASTERS", "Mechanical Engineering", 29)));
        out.add(uni("King's College London", "UK", "London", 28, 33, "IELTS", 7,
                c("MSc Public Health", "MASTERS", "Public Health", 33),
                c("MSc Economics", "MASTERS", "Economics", 34)));
        out.add(uni("University of Bristol", "UK", "Bristol", 33, 29, "IELTS", 6,
                c("MSc Computer Science", "MASTERS", "Computer Science", 29),
                c("MSc Electrical Engineering", "MASTERS", "Electrical Engineering", 28)));

        // ── Canada (10) — several accept PTE ────────────────────────────────
        out.add(uni("University of Toronto", "Canada", "Toronto", 10, 30, "IELTS", 7,
                c("MSc Computer Science", "MASTERS", "Computer Science", 30),
                c("MPH Public Health", "MASTERS", "Public Health", 28)));
        out.add(uni("University of British Columbia", "Canada", "Vancouver", 14, 28, "PTE", 65,
                c("MSc Mechanical Engineering", "MASTERS", "Mechanical Engineering", 28),
                c("MSc Computer Science", "MASTERS", "Computer Science", 29)));
        out.add(uni("McGill University", "Canada", "Montreal", 16, 26, "PTE", 65,
                c("MPH Public Health", "MASTERS", "Public Health", 26),
                c("MEng Mechanical Engineering", "MASTERS", "Mechanical Engineering", 27)));
        out.add(uni("University of Waterloo", "Canada", "Waterloo", 20, 27, "IELTS", 7,
                c("MMath Computer Science", "MASTERS", "Computer Science", 27),
                c("MEng Electrical Engineering", "MASTERS", "Electrical Engineering", 26)));
        out.add(uni("University of Alberta", "Canada", "Edmonton", 30, 24, "IELTS", 6,
                c("MSc Computer Science", "MASTERS", "Computer Science", 24),
                c("MEng Mechanical Engineering", "MASTERS", "Mechanical Engineering", 23)));
        out.add(uni("McMaster University", "Canada", "Hamilton", 34, 25, "PTE", 60,
                c("MPH Public Health", "MASTERS", "Public Health", 25),
                c("MEng Electrical Engineering", "MASTERS", "Electrical Engineering", 24)));
        out.add(uni("Western University", "Canada", "London", 36, 24, "IELTS", 6,
                c("MSc Data Science", "MASTERS", "Data Science", 24),
                c("MSc Finance", "MASTERS", "Finance", 25)));
        out.add(uni("University of Calgary", "Canada", "Calgary", 44, 23, "PTE", 60,
                c("MSc Computer Science", "MASTERS", "Computer Science", 23),
                c("MEng Electrical Engineering", "MASTERS", "Electrical Engineering", 22)));
        out.add(uni("Queen's University", "Canada", "Kingston", 46, 24, "IELTS", 6,
                c("MSc Computer Science", "MASTERS", "Computer Science", 24),
                c("Master of Finance", "MASTERS", "Finance", 26)));
        out.add(uni("Université de Montréal", "Canada", "Montreal", 42, 22, "IELTS", 6,
                c("MSc Computer Science", "MASTERS", "Computer Science", 22),
                c("MSc Economics", "MASTERS", "Economics", 21)));

        // ── Australia (10) — several accept the Duolingo English Test (DET) ──
        out.add(uni("University of Melbourne", "Australia", "Melbourne", 13, 31, "IELTS", 7,
                c("MS Information Technology", "MASTERS", "Information Technology", 31),
                c("Master of Finance", "MASTERS", "Finance", 33)));
        out.add(uni("University of Sydney", "Australia", "Sydney", 15, 30, "DET", 120,
                c("MS Information Technology", "MASTERS", "Information Technology", 30),
                c("Master of Finance", "MASTERS", "Finance", 32)));
        out.add(uni("Australian National University", "Australia", "Canberra", 17, 29, "DET", 120,
                c("Master of Computing", "MASTERS", "Information Technology", 29),
                c("Master of Finance", "MASTERS", "Finance", 31)));
        out.add(uni("University of New South Wales", "Australia", "Sydney", 19, 30, "IELTS", 7,
                c("MS Information Technology", "MASTERS", "Information Technology", 30),
                c("Master of Commerce (Finance)", "MASTERS", "Finance", 32)));
        out.add(uni("Monash University", "Australia", "Melbourne", 22, 28, "DET", 115,
                c("Master of IT", "MASTERS", "Information Technology", 28),
                c("Master of Marketing", "MASTERS", "Marketing", 27)));
        out.add(uni("University of Queensland", "Australia", "Brisbane", 23, 29, "IELTS", 7,
                c("Master of Data Science", "MASTERS", "Data Science", 29),
                c("Master of Information Technology", "MASTERS", "Information Technology", 28)));
        out.add(uni("University of Adelaide", "Australia", "Adelaide", 35, 26, "DET", 110,
                c("Master of Computing", "MASTERS", "Information Technology", 26),
                c("Master of Finance", "MASTERS", "Finance", 27)));
        out.add(uni("University of Western Australia", "Australia", "Perth", 37, 27, "IELTS", 6,
                c("Master of Mechanical Engineering", "MASTERS", "Mechanical Engineering", 27),
                c("Master of Marketing", "MASTERS", "Marketing", 26)));
        out.add(uni("University of Technology Sydney", "Australia", "Sydney", 39, 25, "DET", 110,
                c("Master of Information Technology", "MASTERS", "Information Technology", 25),
                c("Master of Business Analytics", "MASTERS", "Business Analytics", 26)));
        out.add(uni("RMIT University", "Australia", "Melbourne", 45, 23, "IELTS", 6,
                c("Master of Design", "MASTERS", "Design", 23),
                c("Master of Marketing", "MASTERS", "Marketing", 22)));

        return out;
    }

    private static CatalogEntry uni(String name, String country, String city, int ranking,
                                    double tuitionLpa, String requiredExam, Integer minScore,
                                    Course... courses) {
        University u = new University();
        u.setName(name);
        u.setCountry(country);
        u.setCity(city);
        u.setRanking(ranking);
        u.setTuitionLpa(tuitionLpa);
        u.setRequiredExam(requiredExam);
        u.setMinScore(minScore);
        List<Course> list = new ArrayList<>(List.of(courses));
        list.forEach(c -> c.setUniversity(u));
        return new CatalogEntry(u, list);
    }

    private static Course c(String name, String degree, String discipline, double feeLpa) {
        Course course = new Course();
        course.setName(name);
        course.setDegreeLevel(degree);
        course.setDiscipline(discipline);
        course.setTuitionLpa(feeLpa);
        return course;
    }
}
