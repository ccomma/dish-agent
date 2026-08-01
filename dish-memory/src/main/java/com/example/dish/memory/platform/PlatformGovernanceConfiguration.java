package com.example.dish.memory.platform;
import org.springframework.beans.factory.ObjectProvider; import org.springframework.beans.factory.annotation.Value; import org.springframework.context.annotation.*; import org.springframework.data.redis.core.StringRedisTemplate;
@Configuration public class PlatformGovernanceConfiguration {
 @Bean PlatformGovernanceStore platformGovernanceStore(@Value("${memory.mode:bootstrap}")String mode,ObjectProvider<StringRedisTemplate> redis){if("redis".equalsIgnoreCase(mode)){StringRedisTemplate template=redis.getIfAvailable();if(template==null)throw new IllegalStateException("memory.mode=redis 时必须配置 Redis");return new RedisPlatformGovernanceStore(template);}return new InMemoryPlatformGovernanceStore();}
}
