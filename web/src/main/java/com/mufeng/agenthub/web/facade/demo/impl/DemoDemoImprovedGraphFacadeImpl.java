//package com.mufeng.agenthub.web.facade.demo.impl;
//
//import com.alibaba.cloud.ai.graph.NodeOutput;
//import com.alibaba.cloud.ai.graph.OverAllState;
//import com.alibaba.cloud.ai.graph.RunnableConfig;
//import com.alibaba.cloud.ai.graph.async.AsyncGenerator;
//import com.mufeng.agenthub.agent.graph.AbstractMedicalGraph;
//import com.mufeng.agenthub.agent.graph.GraphType;
//import com.mufeng.agenthub.agent.graph.factory.MedicalGraphFactory;
//import com.mufeng.agenthub.agent.graph.process.GraphProcess;
//import com.mufeng.agenthub.infrastructure.domain.Result;
//import com.mufeng.agenthub.web.facade.demo.DemoImprovedGraphFacade;
//import com.mufeng.agenthub.web.facade.demo.param.DemoAgentRequestParam;
//import jakarta.annotation.Resource;
//import org.springframework.ai.chat.messages.AssistantMessage;
//import org.springframework.http.codec.ServerSentEvent;
//import org.springframework.stereotype.Service;
//import reactor.core.publisher.Flux;
//import reactor.core.publisher.Sinks;
//
//import java.util.HashMap;
//import java.util.Map;
//import java.util.Optional;
//
///**
// * ImprovedGraphFacadeImpl
// *
// * @author lith
// * @since 2025-09-23
// */
//@Service
//public class DemoDemoImprovedGraphFacadeImpl implements DemoImprovedGraphFacade {
//
//    @Resource
//    private MedicalGraphFactory graphFactory;
//
//    @Override
//    public Flux<ServerSentEvent<String>> queryStream(DemoAgentRequestParam demoAgentRequestParam) {
//        try {
//            Optional<AbstractMedicalGraph> graphOpt = graphFactory.getGraph("高血压", GraphType.STREAM);
//            if (graphOpt.isEmpty()) {
//                throw new IllegalArgumentException("不支持的疾病类型或流式处理: " + "高血压");
//            }
//
//            AbstractMedicalGraph graph = graphOpt.get();
//            String threadName = Thread.currentThread().getName();
//            RunnableConfig runnableConfig = RunnableConfig.builder().threadId(threadName).build();
//
//            GraphProcess graphProcess = new GraphProcess(graph.getCompiledGraph());
//            Sinks.Many<ServerSentEvent<String>> sink = Sinks.many().unicast().onBackpressureBuffer();
////            AsyncGenerator<NodeOutput> resultFuture = graph.executeStream("高血压", demoAgentRequestParam.getUserQuery(), runnableConfig);
////            graphProcess.processStream(resultFuture, sink);
//            return sink.asFlux();
//        } catch (Exception e) {
//            throw new RuntimeException("流式查询失败", e);
//        }
//    }
//
//    @Override
//    public Result<Map<String, String>> querySync(String disease, DemoAgentRequestParam demoAgentRequestParam) {
//        try {
//            Optional<AbstractMedicalGraph> graphOpt = graphFactory.getGraph(disease, GraphType.SYNC);
//            if (graphOpt.isEmpty()) {
//                throw new IllegalArgumentException("不支持的疾病类型或同步处理: " + disease);
//            }
//
//            AbstractMedicalGraph graph = graphOpt.get();
//            String threadName = Thread.currentThread().getName();
//            RunnableConfig runnableConfig = RunnableConfig.builder().threadId(threadName).build();
//            Optional<OverAllState> optional = graph.execute(disease, demoAgentRequestParam.getUserQuery(), runnableConfig);
//
//            Map<String, String> map = new HashMap<>();
//            if (optional.isPresent()) {
//                Optional<AssistantMessage> assistantMessage = optional.get().value("tnb_response");
//                assistantMessage.ifPresent(message -> map.put("result", message.getText()));
//            }
//            return Result.success(map);
//        } catch (Exception e) {
//            throw new RuntimeException("同步查询失败", e);
//        }
//    }
//
//    @Override
//    public Result<Map<String, Object>> getSupportedDiseases() {
//        try {
//            Map<String, Object> result = new HashMap<>();
//
//            graphFactory.getAllGraphs().forEach(graph -> {
//                String graphName = graph.getGraphName();
//                String[] diseases = graph.getSupportedDiseases();
//                GraphType type = graph.getGraphType();
//
//                result.put(graphName, Map.of(
//                    "diseases", diseases,
//                    "type", type.getDescription()
//                ));
//            });
//
//            return Result.success(result);
//        } catch (Exception e) {
//            throw new RuntimeException("获取支持的疾病列表失败", e);
//        }
//    }
//}
