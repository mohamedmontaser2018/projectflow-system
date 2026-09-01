package com.projectflow.service.cpm;

/**
 * The four standard project-scheduling dependency (precedence) relationships.
 *
 * <p>Given a predecessor task P and a successor task S with a lag of {@code L} days
 * (a negative lag is a "lead"):</p>
 * <ul>
 *   <li>{@link #FS} Finish-to-Start: S cannot start until L days after P finishes.
 *       {@code S.ES >= P.EF + L}</li>
 *   <li>{@link #SS} Start-to-Start: S cannot start until L days after P starts.
 *       {@code S.ES >= P.ES + L}</li>
 *   <li>{@link #FF} Finish-to-Finish: S cannot finish until L days after P finishes.
 *       {@code S.EF >= P.EF + L}</li>
 *   <li>{@link #SF} Start-to-Finish: S cannot finish until L days after P starts.
 *       {@code S.EF >= P.ES + L}</li>
 * </ul>
 */
public enum DependencyType {
    FS,
    SS,
    FF,
    SF
}
