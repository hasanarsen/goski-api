package com.goski.api.support;

import com.goski.api.service.RedisMetrikService;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@Transactional
public abstract class AbstractPostgresIntegrationTest {

    @MockitoBean
    RedisMetrikService redisMetrikService;
}
