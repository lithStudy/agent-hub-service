//package com.mufeng.agenthub.web.facade.demo;
//
//import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
//import com.mufeng.agenthub.infrastructure.domain.Result;
//import com.mufeng.agenthub.web.facade.demo.param.DemoAgentRequestParam;
//import org.springframework.http.codec.ServerSentEvent;
//import reactor.core.publisher.Flux;
//
//import java.util.Map;
//
///**
// * ImprovedGraphFacade
// *
// * @author lith
// * @since 2025-09-23
// */
//public interface DemoImprovedGraphFacade {
//
//    /**
//     * 通用流式输出接口
//     *
//     * @param demoAgentRequestParam 请求参数
//     * @return 流式响应
//     * @throws GraphRunnerException
//     */
//    Flux<ServerSentEvent<String>> queryStream(DemoAgentRequestParam demoAgentRequestParam);
//
//    /**
//     * 通用同步执行接口
//     *
//     * @param disease 疾病类型
//     * @param demoAgentRequestParam 请求参数
//     * @return 同步响应
//     * @throws GraphRunnerException
//     */
//    Result<Map<String, String>> querySync(String disease, DemoAgentRequestParam demoAgentRequestParam);
//
//    /**
//     * 获取支持的疾病列表
//     *
//     * @return 支持的疾病列表
//     */
//    Result<Map<String, Object>> getSupportedDiseases();
//}
