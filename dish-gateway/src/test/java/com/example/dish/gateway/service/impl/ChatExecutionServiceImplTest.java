package com.example.dish.gateway.service.impl;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import com.example.dish.common.contract.AgentExecutionStep;
import com.example.dish.common.contract.AgentResponse;
import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.common.runtime.ExecutionNodeStatus;
import com.example.dish.control.execution.model.ExecutionGraphViewResult;
import com.example.dish.gateway.agent.RoutingAgent;
import com.example.dish.gateway.conversation.ContextResolutionOutcome;
import com.example.dish.gateway.conversation.ConversationClarificationPolicy;
import com.example.dish.gateway.conversation.ConversationContextResolution;
import com.example.dish.gateway.conversation.ConversationContextResolver;
import com.example.dish.gateway.conversation.ConversationState;
import com.example.dish.gateway.conversation.ConversationTurnWriter;
import com.example.dish.gateway.dto.GatewayResponse;
import com.example.dish.gateway.observability.ConversationMetricsService;
import com.example.dish.gateway.service.ExecutionEventPublisher;
import com.example.dish.gateway.service.OrchestrationControlService;
import com.example.dish.gateway.service.ResponseAggregator;
import com.example.dish.gateway.service.StepEvaluation;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

class ChatExecutionServiceImplTest {

    @Test
    void shouldRejectBlankMessageBeforeRouting() throws Exception {
        ChatExecutionServiceImpl service = new ChatExecutionServiceImpl();
        CountingRoutingAgent routingAgent = new CountingRoutingAgent();
        inject(service, "routingAgent", routingAgent);

        GatewayResponse response = service.process("  ", "SESSION-1", "STORE-1", "trace-1");

        Assertions.assertFalse(response.isSuccess());
        Assertions.assertEquals("消息不能为空", response.getContent());
        Assertions.assertEquals(0, routingAgent.routeCount);
    }

    @Test
    void shouldExecutePlannedStepAndPublishSummary() throws Exception {
        ChatExecutionServiceImpl service = new ChatExecutionServiceImpl();
        AgentExecutionStep step = AgentExecutionStep.builder()
                .stepId("s1")
                .targetAgent(RoutingDecision.TARGET_CHAT)
                .nodeType("AGENT_CALL")
                .build();
        RoutingDecision routing = RoutingDecision.builder()
                .intent(IntentType.GENERAL_CHAT)
                .targetAgent(RoutingDecision.TARGET_CHAT)
                .reason("test")
                .context(AgentContext.builder()
                        .sessionId("SESSION-2")
                        .storeId("STORE-2")
                        .userInput("你好")
                        .intent(IntentType.GENERAL_CHAT)
                        .build())
                .planId("plan-2")
                .executionMode("single")
                .build();
        FakeOrchestrationControlService orchestration = new FakeOrchestrationControlService(step);
        FakeExecutionEventPublisher events = new FakeExecutionEventPublisher();

        inject(service, "routingAgent", new CountingRoutingAgent(routing));
        inject(service, "orchestrationControlService", orchestration);
        inject(service, "executionEventPublisher", events);
        inject(service, "executionFlowSupport", new ExecutionFlowSupport());
        inject(service, "executionStepRunner", new SuccessfulStepRunner());
        inject(service, "responseAggregator", new FakeResponseAggregator());
        injectConversationComponents(service, new PassthroughContextResolver(ContextResolutionOutcome.EMPTY, List.of()));

        GatewayResponse response = service.process("你好", "SESSION-2", "STORE-2", "trace-2");

        Assertions.assertTrue(response.isSuccess());
        Assertions.assertEquals("step-ok", response.getContent());
        Assertions.assertEquals(1, orchestration.summaryWrites);
        Assertions.assertEquals(List.of(ExecutionNodeStatus.SUCCEEDED), events.nodeStatuses);
        Assertions.assertEquals(ExecutionNodeStatus.SUCCEEDED, events.summaryStatus);
        Assertions.assertEquals(ConversationState.COMPLETED.name(), response.getConversationState());
    }

    @Test
    void shouldClarifyBeforePlanningWhenRequiredSlotIsMissing() throws Exception {
        ChatExecutionServiceImpl service = new ChatExecutionServiceImpl();
        RoutingDecision routing = routing(IntentType.QUERY_INVENTORY, null, null, null);
        CountingOrchestrationControlService orchestration = new CountingOrchestrationControlService();
        CountingExecutionEventPublisher events = new CountingExecutionEventPublisher();
        CapturingTurnWriter writer = new CapturingTurnWriter();

        inject(service, "routingAgent", new CountingRoutingAgent(routing));
        inject(service, "orchestrationControlService", orchestration);
        inject(service, "executionEventPublisher", events);
        inject(service, "conversationContextResolver", new PassthroughContextResolver(ContextResolutionOutcome.EMPTY, List.of()));
        inject(service, "conversationClarificationPolicy", new ConversationClarificationPolicy());
        inject(service, "conversationTurnWriter", writer);
        inject(service, "conversationMetricsService", new ConversationMetricsService(new SimpleMeterRegistry()));

        GatewayResponse response = service.process("查库存", "SESSION-2", "STORE-2", "trace-c");

        Assertions.assertFalse(response.isSuccess());
        Assertions.assertEquals(ConversationState.NEEDS_CLARIFICATION.name(), response.getConversationState());
        Assertions.assertEquals(List.of("dishName"), response.getMissingSlots());
        Assertions.assertEquals(0, response.getExecutedStepCount());
        Assertions.assertEquals(0, orchestration.planCount);
        Assertions.assertEquals(0, events.startCount);
        Assertions.assertEquals(1, writer.writeCount);
    }

    @Test
    void shouldContinueExecutionWithResolvedContext() throws Exception {
        ChatExecutionServiceImpl service = new ChatExecutionServiceImpl();
        RoutingDecision original = routing(IntentType.CREATE_REFUND, null, null, "送太慢");
        RoutingDecision resolved = routing(IntentType.CREATE_REFUND, null, "ORDER-9", "送太慢");
        AgentExecutionStep step = AgentExecutionStep.builder()
                .stepId("refund")
                .targetAgent(RoutingDecision.TARGET_WORK_ORDER)
                .nodeType("AGENT_CALL")
                .build();
        FakeOrchestrationControlService orchestration = new FakeOrchestrationControlService(step);

        inject(service, "routingAgent", new CountingRoutingAgent(original));
        inject(service, "orchestrationControlService", orchestration);
        inject(service, "executionEventPublisher", new FakeExecutionEventPublisher());
        inject(service, "executionFlowSupport", new ExecutionFlowSupport());
        inject(service, "executionStepRunner", new SuccessfulStepRunner());
        inject(service, "responseAggregator", new FakeResponseAggregator());
        inject(service, "conversationContextResolver", new FixedContextResolver(resolved));
        inject(service, "conversationClarificationPolicy", new ConversationClarificationPolicy());
        inject(service, "conversationTurnWriter", new CapturingTurnWriter());
        inject(service, "conversationMetricsService", new ConversationMetricsService(new SimpleMeterRegistry()));

        GatewayResponse response = service.process("帮我退掉，送太慢", "SESSION-2", "STORE-2", "trace-r");

        Assertions.assertTrue(response.isSuccess());
        Assertions.assertTrue(response.isContextResolved());
        Assertions.assertEquals(List.of("orderId"), response.getResolvedSlots());
        Assertions.assertEquals(ConversationState.CONTEXT_RESOLVED.name(), response.getConversationState());
    }

    private RoutingDecision routing(IntentType intent, String dishName, String orderId, String refundReason) {
        String target = intent == IntentType.QUERY_INVENTORY || intent == IntentType.CREATE_REFUND
                ? RoutingDecision.TARGET_WORK_ORDER : RoutingDecision.TARGET_CHAT;
        return RoutingDecision.builder()
                .intent(intent)
                .targetAgent(target)
                .context(AgentContext.builder()
                        .sessionId("SESSION-2")
                        .storeId("STORE-2")
                        .userInput("test")
                        .intent(intent)
                        .dishName(dishName)
                        .orderId(orderId)
                        .refundReason(refundReason)
                        .build())
                .planId("plan-2")
                .executionMode("single")
                .metadata(Map.of())
                .build();
    }

    private void injectConversationComponents(ChatExecutionServiceImpl service,
                                              ConversationContextResolver resolver) throws Exception {
        inject(service, "conversationContextResolver", resolver);
        inject(service, "conversationClarificationPolicy", new ConversationClarificationPolicy());
        inject(service, "conversationTurnWriter", new CapturingTurnWriter());
        inject(service, "conversationMetricsService", new ConversationMetricsService(new SimpleMeterRegistry()));
    }

    private static class CountingRoutingAgent extends RoutingAgent {
        private final RoutingDecision routing;
        private int routeCount;

        CountingRoutingAgent() {
            this.routing = null;
        }

        CountingRoutingAgent(RoutingDecision routing) {
            this.routing = routing;
        }

        @Override
        public RoutingDecision route(String userInput, String sessionId, String requestStoreId, AgentContext existingContext) {
            routeCount++;
            return routing;
        }
    }

    private static class SuccessfulStepRunner extends ExecutionStepRunner {
        @Override
        public StepRunResult run(ExecutionGraphViewResult graph,
                                 RoutingDecision routing,
                                 AgentExecutionStep step,
                                 int stepIndex,
                                 int stepCount,
                                 String traceId,
                                 String spanName,
                                 String runningReason) {
            return new StepRunResult(AgentResponse.success("step-ok", "chat-agent", routing.context()), 12L);
        }
    }

    private static class FakeOrchestrationControlService implements OrchestrationControlService {
        private final AgentExecutionStep step;
        private int summaryWrites;

        FakeOrchestrationControlService(AgentExecutionStep step) {
            this.step = step;
        }

        @Override
        public List<AgentExecutionStep> planSteps(RoutingDecision routing, String traceId) {
            return List.of(step);
        }

        @Override
        public com.example.dish.gateway.service.StepEvaluation evaluateStep(AgentExecutionStep step, RoutingDecision routing, String traceId) {
            return com.example.dish.gateway.service.StepEvaluation.ALLOWED;
        }

        @Override
        public void writeExecutionSummary(RoutingDecision routing, int executedStepCount, boolean success, String traceId) {
            summaryWrites++;
        }

        @Override
        public String createApprovalTicket(RoutingDecision routing, String executionId, AgentExecutionStep step, String traceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public GatewayResponse buildApprovalPendingResponse(RoutingDecision routing, String traceId, String approvalId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public GatewayResponse buildPolicyBlockedResponse(RoutingDecision routing, String traceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.example.dish.gateway.dto.control.PlanPreviewResponse preview(RoutingDecision routing, String traceId) {
            throw new UnsupportedOperationException();
        }
    }

    private static class FakeExecutionEventPublisher implements ExecutionEventPublisher {
        private final List<ExecutionNodeStatus> nodeStatuses = new ArrayList<>();
        private ExecutionNodeStatus summaryStatus;

        @Override
        public ExecutionGraphViewResult startExecution(RoutingDecision routing, List<AgentExecutionStep> steps, String traceId) {
            return new ExecutionGraphViewResult(
                    "exec-2",
                    routing.planId(),
                    routing.context().getSessionId(),
                    routing.context().getStoreId(),
                    traceId,
                    routing.intent().name(),
                    routing.executionMode(),
                    ExecutionNodeStatus.PENDING,
                    Instant.now(),
                    null,
                    0L,
                    Map.of(),
                    routing.context() != null ? routing.context().getUserInput() : null,
                    routing.targetAgent(),
                    routing.confidence(),
                    List.of(),
                    List.of(),
                    0
            );
        }

        @Override
        public void publishNodeStatus(ExecutionGraphViewResult graph,
                                      AgentExecutionStep step,
                                      ExecutionNodeStatus status,
                                      int stepIndex,
                                      int stepCount,
                                      String traceId,
                                      String statusReason,
                                      long latencyMs,
                                      AgentResponse response,
                                      String approvalId) {
            nodeStatuses.add(status);
        }

        @Override
        public void publishExecutionSummary(ExecutionGraphViewResult graph,
                                            ExecutionNodeStatus status,
                                            String traceId,
                                            String statusReason,
                                            long durationMs,
                                            int executedSteps) {
            summaryStatus = status;
        }

        @Override
        public SseEmitter subscribe(String executionId) {
            throw new UnsupportedOperationException();
        }
    }

    private static class FakeResponseAggregator implements ResponseAggregator {

        @Override
        public GatewayResponse aggregate(AgentResponse response, RoutingDecision routing) {
            return build(response, routing);
        }

        @Override
        public GatewayResponse aggregate(List<AgentResponse> responses, RoutingDecision routing) {
            return build(responses.get(0), routing);
        }

        @Override
        public GatewayResponse aggregate(AgentResponse response) {
            return build(response, null);
        }

        private GatewayResponse build(AgentResponse agentResponse, RoutingDecision routing) {
            GatewayResponse response = new GatewayResponse();
            response.setSuccess(true);
            response.setContent(agentResponse.getContent());
            response.setSessionId(routing != null ? routing.context().getSessionId() : null);
            return response;
        }
    }

    private static class PassthroughContextResolver extends ConversationContextResolver {
        private final ContextResolutionOutcome outcome;
        private final List<String> resolvedSlots;

        private PassthroughContextResolver(ContextResolutionOutcome outcome, List<String> resolvedSlots) {
            this.outcome = outcome;
            this.resolvedSlots = resolvedSlots;
        }

        @Override
        public ConversationContextResolution resolve(RoutingDecision routing, String traceId) {
            return new ConversationContextResolution(routing, outcome, resolvedSlots);
        }
    }

    private static class FixedContextResolver extends ConversationContextResolver {
        private final RoutingDecision routing;

        private FixedContextResolver(RoutingDecision routing) {
            this.routing = routing;
        }

        @Override
        public ConversationContextResolution resolve(RoutingDecision ignored, String traceId) {
            return new ConversationContextResolution(routing, ContextResolutionOutcome.RESOLVED, List.of("orderId"));
        }
    }

    private static class CapturingTurnWriter extends ConversationTurnWriter {
        private int writeCount;

        @Override
        public void write(RoutingDecision routing, GatewayResponse response, String traceId) {
            writeCount++;
        }
    }

    private static class CountingOrchestrationControlService implements OrchestrationControlService {
        private int planCount;

        @Override
        public List<AgentExecutionStep> planSteps(RoutingDecision routing, String traceId) {
            planCount++;
            return List.of();
        }

        @Override
        public StepEvaluation evaluateStep(AgentExecutionStep step, RoutingDecision routing, String traceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String createApprovalTicket(RoutingDecision routing, String executionId, AgentExecutionStep step, String traceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public GatewayResponse buildApprovalPendingResponse(RoutingDecision routing, String traceId, String approvalId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public GatewayResponse buildPolicyBlockedResponse(RoutingDecision routing, String traceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.example.dish.gateway.dto.control.PlanPreviewResponse preview(RoutingDecision routing, String traceId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void writeExecutionSummary(RoutingDecision routing, int executedStepCount, boolean success, String traceId) {
        }
    }

    private static class CountingExecutionEventPublisher implements ExecutionEventPublisher {
        private int startCount;

        @Override
        public ExecutionGraphViewResult startExecution(RoutingDecision routing, List<AgentExecutionStep> steps, String traceId) {
            startCount++;
            return null;
        }

        @Override
        public void publishNodeStatus(ExecutionGraphViewResult graph, AgentExecutionStep step,
                                      ExecutionNodeStatus status, int stepIndex, int stepCount,
                                      String traceId, String statusReason, long latencyMs,
                                      AgentResponse response, String approvalId) {
        }

        @Override
        public void publishExecutionSummary(ExecutionGraphViewResult graph, ExecutionNodeStatus status,
                                            String traceId, String statusReason, long durationMs,
                                            int executedSteps) {
        }

        @Override
        public SseEmitter subscribe(String executionId) {
            throw new UnsupportedOperationException();
        }
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
