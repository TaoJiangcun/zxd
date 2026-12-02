package com.semple.zhixiaoduo.service;

import com.semple.zhixiaoduo.importer.ImportContext;
import com.semple.zhixiaoduo.importer.ImportProcessResult;
import com.semple.zhixiaoduo.importer.NoImportParams;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelRow;

import java.util.List;

/** 历史人员专用导入服务。 */
public interface ChannelUserHistoryImportService {

    /** 在同一事务中仅写入历史人员，返回成功数量和行级失败结果。 */
    ImportProcessResult<ChannelUserHistoryExcelErrorRow> importUsers(
            List<ChannelUserHistoryExcelRow> rows, ImportContext<NoImportParams> context);
}
