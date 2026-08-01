package com.example.dish.memory.platform;
import io.micrometer.core.instrument.MeterRegistry; import org.springframework.stereotype.Component;
/** 平台治理低基数操作指标。 */
@Component public class PlatformGovernanceMetrics { private final MeterRegistry registry; public PlatformGovernanceMetrics(MeterRegistry registry){this.registry=registry;} public void record(String operation,String outcome){registry.counter("dish.platform.governance.operations.total","operation",operation,"outcome",outcome).increment();} }
