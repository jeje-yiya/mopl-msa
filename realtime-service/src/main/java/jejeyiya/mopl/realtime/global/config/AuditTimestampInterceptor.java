package jejeyiya.mopl.realtime.global.config;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import jejeyiya.mopl.realtime.global.entity.CreateEntity;
import jejeyiya.mopl.realtime.global.entity.UpdateEntity;
import org.hibernate.Interceptor;
import org.hibernate.type.Type;

/**
 * Hibernate가 INSERT와 UPDATE에 사용할 상태에 UTC 시각을 기록합니다.
 */
final class AuditTimestampInterceptor implements Interceptor {

    private static final String CREATED_AT = "createdAt";
    private static final String UPDATED_AT = "updatedAt";

    @Override
    public boolean onPersist(Object entity, Object id, Object[] state, String[] propertyNames, Type[] types) {

        if (!(entity instanceof CreateEntity)) {
            return false;
        }

        LocalDateTime now = currentTime();
        boolean changed = setTimestamp(state, propertyNames, CREATED_AT, now);
        if (entity instanceof UpdateEntity) {
            changed |= setTimestamp(state, propertyNames, UPDATED_AT, now);
        }
        return changed;
    }

    @Override
    public boolean onFlushDirty(Object entity, Object id, Object[] currentState, Object[] previousState,
            String[] propertyNames, Type[] types) {

        return entity instanceof UpdateEntity && setTimestamp(currentState, propertyNames, UPDATED_AT, currentTime());
    }

    private LocalDateTime currentTime() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }

    private boolean setTimestamp(Object[] state, String[] propertyNames, String name, LocalDateTime timestamp) {
        for (int index = 0; index < propertyNames.length; index++) {
            if (name.equals(propertyNames[index])) {
                state[index] = timestamp;
                return true;
            }
        }

        return false;
    }
}
