package com.mufeng.agenthub.web.controller.frontendapi.knowledgegraph;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.DataSourcePO;
import com.mufeng.agenthub.biz.service.hmschemegraph.DataSourceService;
import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.DataSourceParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.DataSourceVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 数据来源控制器
 *
 * @author System
 * @since 2025-01-XX
 */
@Slf4j
@RestController
@RequestMapping("/frontendapi/knowledgegraph/datasource")
@Tag(name = "数据来源管理", description = "数据来源的CRUD接口")
public class DataSourceController {
    
    @Resource
    private DataSourceService dataSourceService;
    
    /**
     * 查询所有数据来源
     */
    @PostMapping("/query")
    @Operation(summary = "查询所有数据来源", description = "获取所有有效的数据来源列表")
    public Result<List<DataSourceVO>> getAllDataSources() {
        try {
            List<DataSourcePO> pos = dataSourceService.getAll();
            List<DataSourceVO> vos = pos.stream().map(this::convertToVO).collect(Collectors.toList());
            return Result.success(vos);
        } catch (Exception e) {
            log.error("查询数据来源列表失败", e);
            return Result.fail("查询数据来源列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID查询数据来源
     */
    @PostMapping("/getById")
    @Operation(summary = "根据ID查询数据来源", description = "根据ID获取数据来源详情")
    public Result<DataSourceVO> getDataSourceById(@RequestBody DataSourceParam param) {
        try {
            if (param.getId() == null || param.getId().trim().isEmpty()) {
                return Result.fail("数据来源ID不能为空");
            }
            
            DataSourcePO po = dataSourceService.getById(param.getId());
            if (po == null) {
                return Result.fail("数据来源不存在");
            }
            
            DataSourceVO vo = convertToVO(po);
            return Result.success(vo);
        } catch (Exception e) {
            log.error("查询数据来源失败", e);
            return Result.fail("查询数据来源失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建数据来源
     */
    @PostMapping("/create")
    @Operation(summary = "创建数据来源", description = "创建新的数据来源")
    public Result<DataSourceVO> createDataSource(@Validated @RequestBody DataSourceParam param) {
        try {
            DataSourcePO po = convertToPO(param);
            dataSourceService.create(po);
            DataSourceVO vo = convertToVO(po);
            return Result.success(vo);
        } catch (Exception e) {
            log.error("创建数据来源失败", e);
            return Result.fail("创建数据来源失败: " + e.getMessage());
        }
    }
    
    /**
     * 更新数据来源
     */
    @PostMapping("/update")
    @Operation(summary = "更新数据来源", description = "更新数据来源信息")
    public Result<DataSourceVO> updateDataSource(@Validated @RequestBody DataSourceParam param) {
        try {
            if (param.getId() == null || param.getId().trim().isEmpty()) {
                return Result.fail("数据来源ID不能为空");
            }
            
            DataSourcePO po = convertToPO(param);
            dataSourceService.update(po);
            DataSourceVO vo = convertToVO(po);
            return Result.success(vo);
        } catch (Exception e) {
            log.error("更新数据来源失败", e);
            return Result.fail("更新数据来源失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除数据来源
     */
    @PostMapping("/delete")
    @Operation(summary = "删除数据来源", description = "逻辑删除数据来源")
    public Result<Void> deleteDataSource(@RequestBody DataSourceParam param) {
        try {
            if (param.getId() == null || param.getId().trim().isEmpty()) {
                return Result.fail("数据来源ID不能为空");
            }
            
            dataSourceService.deleteById(param.getId());
            return Result.success(null);
        } catch (Exception e) {
            log.error("删除数据来源失败", e);
            return Result.fail("删除数据来源失败: " + e.getMessage());
        }
    }
    
    /**
     * 转换PO为VO
     */
    private DataSourceVO convertToVO(DataSourcePO po) {
        DataSourceVO vo = new DataSourceVO();
        BeanUtils.copyProperties(po, vo);
        return vo;
    }
    
    /**
     * 转换Param为PO
     */
    private DataSourcePO convertToPO(DataSourceParam param) {
        DataSourcePO po = new DataSourcePO();
        BeanUtils.copyProperties(param, po);
        return po;
    }
}

