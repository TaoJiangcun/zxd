package com.semple.zhixiaoduo.importer;

/**
 * 渠道账单提交前明细预校验结果。
 * <p>仅用于提交接口即时提示；异步任务仍会重新校验并以实际执行结果为准。</p>
 *
 * @param totalCount Excel 数据行总数
 * @param successCount 预校验可导入行数
 * @param failureCount 预校验失败行数
 */
public record EmployeeChannelBillImportPrecheckResult(
        int totalCount, int successCount, int failureCount) {

    /**
     * 是否所有 Excel 数据行均无法导入。
     *
     * @return 全部失败时返回 {@code true}
     */
    public boolean allRowsFailed() {
        return totalCount > 0 && successCount == 0 && failureCount == totalCount;
    }
}
