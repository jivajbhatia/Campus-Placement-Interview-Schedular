package utility;

import model.JobRole;
import model.Student;

/**
 * Custom functional interface used with lambda expressions
 * to evaluate whether a student satisfies a specific placement rule.
 */
@FunctionalInterface
public interface EligibilityRule {
    boolean test(Student student, JobRole role);
}
