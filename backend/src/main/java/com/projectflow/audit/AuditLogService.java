package com.projectflow.audit;

import com.projectflow.entity.AuditLog;
import com.projectflow.entity.User;
import com.projectflow.repository.AuditLogRepository;
import com.projectflow.repository.UserRepository;
import com.projectflow.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    /**
     * Writes one append-only audit row. Runs in its own new transaction (REQUIRES_NEW) so
     * an audit write for a successful action is never rolled back by an unrelated later
     * failure in the caller's transaction, and — just as important — audit writes for
     * actions that get rejected are never left half-committed.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String entity, Long entityId, String action, String oldValue, String newValue) {
        AuditLog log = new AuditLog();
        currentUserId().flatMap(userRepository::findById).ifPresent(log::setUser);
        log.setEntity(entity);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        auditLogRepository.save(log);
    }

    private java.util.Optional<Long> currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SecurityUser su) {
            return java.util.Optional.of(su.getUserId());
        }
        return java.util.Optional.empty();
    }
}
