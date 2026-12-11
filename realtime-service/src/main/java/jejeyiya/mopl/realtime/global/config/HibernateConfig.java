package jejeyiya.mopl.realtime.global.config;

import org.hibernate.cfg.SessionEventSettings;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class HibernateConfig {

    /**
     * 엔티티의 생성·수정 시각을 기록하는 인터셉터를 세션 팩토리에 등록합니다.
     */
    @Bean
    HibernatePropertiesCustomizer auditTimestampInterceptorCustomizer() {
        return properties -> properties.put(
                SessionEventSettings.INTERCEPTOR,
                new AuditTimestampInterceptor()
        );
    }
}
