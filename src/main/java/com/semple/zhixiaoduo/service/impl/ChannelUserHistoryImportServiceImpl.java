package com.semple.zhixiaoduo.service.impl;

import cn.hutool.core.util.IdUtil;
import com.semple.zhixiaoduo.bean.ChannelUser;
import com.semple.zhixiaoduo.enums.ExceptionEnum;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.importer.ImportContext;
import com.semple.zhixiaoduo.importer.ImportProcessResult;
import com.semple.zhixiaoduo.importer.NoImportParams;
import com.semple.zhixiaoduo.mapper.ChannelUserMapper;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelRow;
import com.semple.zhixiaoduo.service.ChannelUserHistoryImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 历史人员事务写入，不创建垫款或补造状态流转。 */
@Service
@RequiredArgsConstructor
public class ChannelUserHistoryImportServiceImpl implements ChannelUserHistoryImportService {
    private final ChannelUserHistoryPreparationService preparationService;
    private final ChannelUserMapper userMapper;

    /** 仅写入有效历史人员，返回成功数量和原始失败行供公共框架处理。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportProcessResult<ChannelUserHistoryExcelErrorRow> importUsers(
            List<ChannelUserHistoryExcelRow> rows, ImportContext<NoImportParams> context) {
        if (context == null || context.getEnterpriseId() == null || context.getOperatorId() == null
                || rows == null || rows.isEmpty()) {
            throw new BaseServiceException(ExceptionEnum.FILE_EMPTY_ERROR);
        }
        var result = preparationService.prepare(context.getEnterpriseId(), rows);
        List<ChannelUser> users = result.users();
        if (!users.isEmpty()) {
            users.forEach(user -> user.setId(IdUtil.getSnowflakeNextId()));
            if (userMapper.insertHistoryBatch(users) != users.size()) {
                throw new BaseServiceException(ExceptionEnum.INSERT_ERROR);
            }
        }
        return new ImportProcessResult<>(users.size(), result.failures());
    }
}
