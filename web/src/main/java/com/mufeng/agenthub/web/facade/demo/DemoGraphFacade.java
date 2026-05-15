//package com.mufeng.agenthub.web.facade.demo;
//
//import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
//import com.mufeng.agenthub.infrastructure.domain.Result;
//import com.mufeng.agenthub.web.facade.demo.param.DemoAgentRequestParam;
//import com.mufeng.agenthub.web.facade.demo.vo.DemoDefaultVO;
//import org.springframework.http.codec.ServerSentEvent;
//import org.springframework.web.bind.annotation.RequestBody;
//import reactor.core.publisher.Flux;
//
//public interface DemoGraphFacade {
//    /**
//     * 流式输出demo
//     *
//     * @param demoAgentRequestParam
//     * @return
//     * @throws GraphRunnerException
//     */
//    Flux<ServerSentEvent<String>> query4Stream(@RequestBody DemoAgentRequestParam demoAgentRequestParam);
//    /**
//     * 采用内置节点demo
//     *
//     * @param demoAgentRequestParam
//     * @return
//     * @throws GraphRunnerException
//     */
//    Result<DemoDefaultVO> query4Default(@RequestBody DemoAgentRequestParam demoAgentRequestParam);
//}
