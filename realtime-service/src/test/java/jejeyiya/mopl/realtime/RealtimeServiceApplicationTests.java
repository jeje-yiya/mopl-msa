package jejeyiya.mopl.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class RealtimeServiceApplicationTests {

    @Test
    void 애플리케이션_컨텍스트를_로드한다(ApplicationContext context) {
        assertThat(context.getBean(RealtimeServiceApplication.class)).isNotNull();
    }
}
