//package com.mufeng.agenthub.web.facade.demo.impl;
//
//import com.alibaba.cloud.ai.graph.NodeOutput;
//import com.alibaba.cloud.ai.graph.OverAllState;
//import com.alibaba.cloud.ai.graph.RunnableConfig;
//import com.alibaba.cloud.ai.graph.async.AsyncGenerator;
//import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
//import com.mufeng.agenthub.agent.graph.impl.DefaultMedicalGraph;
//import com.mufeng.agenthub.agent.graph.impl.StreamMedicalGraph;
//import com.mufeng.agenthub.agent.graph.process.GraphProcess;
//import com.mufeng.agenthub.infrastructure.domain.Result;
//import com.mufeng.agenthub.infrastructure.util.AssertUtils;
//import com.mufeng.agenthub.web.facade.demo.DemoGraphFacade;
//import com.mufeng.agenthub.web.facade.demo.param.DemoAgentRequestParam;
//import com.mufeng.agenthub.web.facade.demo.vo.DemoDefaultVO;
//import jakarta.annotation.Resource;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Service;
//import org.springframework.ai.chat.messages.AssistantMessage;
//import org.springframework.http.codec.ServerSentEvent;
//import reactor.core.publisher.Flux;
//import reactor.core.publisher.Sinks;
//
//import java.util.Optional;
//
//@Slf4j
//@Service
//public class DemoGraphFacadeImpl implements DemoGraphFacade {
//
////    @Resource
////    private StreamMedicalGraph streamMedicalGraph;
//
//    @Resource
//    private DefaultMedicalGraph defaultMedicalGraph;
//    @Override
//    public Flux<ServerSentEvent<String>> query4Stream(DemoAgentRequestParam demoAgentRequestParam) {
//        AssertUtils.hasText(demoAgentRequestParam.getUserQuery(), "用户查询条件不能为空");
//        //获取线程名称 -- 可以根据需要配置标准的线程名
//        String threadName = Thread.currentThread().getName();
//        RunnableConfig runnableConfig = RunnableConfig.builder().threadId(threadName).build();
//
//        GraphProcess graphProcess = new GraphProcess(streamMedicalGraph.getCompiledGraph());
//        Sinks.Many<ServerSentEvent<String>> sink = Sinks.many().unicast().onBackpressureBuffer();
//        AsyncGenerator<NodeOutput> resultFuture = null;
////        try {
////            resultFuture = streamMedicalGraph.executeStream("高血压", demoAgentRequestParam.getUserQuery(), runnableConfig);
////        } catch (GraphRunnerException e) {
////            //TODO 异常处理
////            throw new RuntimeException(e);
////        }
////        graphProcess.processStream(resultFuture, sink);
//        return sink.asFlux();
//    }
//
//    @Override
//    public Result<DemoDefaultVO> query4Default(DemoAgentRequestParam demoAgentRequestParam) {
//        AssertUtils.hasText(demoAgentRequestParam.getUserQuery(), "用户查询条件不能为空");
//        //获取线程名称 -- 可以根据需要配置标准的线程名
//        String threadName = Thread.currentThread().getName();
//        RunnableConfig runnableConfig = RunnableConfig.builder().threadId(threadName).build();
//        Optional<OverAllState> optional = null;
//        try {
//            optional = defaultMedicalGraph.execute("糖尿病", demoAgentRequestParam.getUserQuery(), runnableConfig);
//        } catch (GraphRunnerException e) {
//            //TODO 处理异常
//            throw new RuntimeException(e);
//        }
//
//        DemoDefaultVO demoDefaultVO = new DemoDefaultVO();
//        if (optional.isPresent()) {
//            Optional<AssistantMessage> assistantMessage = optional.get().value("tnb_response");
//            assistantMessage.ifPresent(message -> demoDefaultVO.setResult(message.getText()));
//        }
//        return Result.success(demoDefaultVO);
//    }
//}
