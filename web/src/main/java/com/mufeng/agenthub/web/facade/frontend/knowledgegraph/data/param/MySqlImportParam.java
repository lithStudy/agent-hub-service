package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.param;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MySQL脚本导入参数
 * 注意：当前版本中文件通过@RequestParam直接接收，此对象预留用于未来扩展
 *
 * @author System
 * @since 2025-01-21
 */
@Data
@NoArgsConstructor
public class MySqlImportParam {
    
    /**
     * SQL脚本文件（通过MultipartFile上传）
     * 注意：此字段在Controller层通过@RequestParam接收，不在此对象中
     */
}

