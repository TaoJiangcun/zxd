package com.semple.zhixiaoduo.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.semple.zhixiaoduo.bean.Account;
import com.semple.zhixiaoduo.bean.ChannelUser;
import com.semple.zhixiaoduo.bean.EmployeeChannel;
import com.semple.zhixiaoduo.bean.Factory;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.importer.ChannelUserHistoryRowConverter;
import com.semple.zhixiaoduo.mapper.AccountMapper;
import com.semple.zhixiaoduo.mapper.EmployeeChannelMapper;
import com.semple.zhixiaoduo.mapper.FactoryMapper;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 历史人员入库前的字段转换和企业内关联匹配，不产生数据库写入。 */
@Service
@RequiredArgsConstructor
public class ChannelUserHistoryPreparationService {
    private final FactoryMapper factoryMapper;
    private final EmployeeChannelMapper channelMapper;
    private final AccountMapper accountMapper;
    private final ChannelUserHistoryRowConverter converter = new ChannelUserHistoryRowConverter();

    /** 批量加载当前企业的有效关联数据，转换每行并保留原始失败内容。 */
    public PreparationResult prepare(Long enterpriseId, List<ChannelUserHistoryExcelRow> rows) {
        if (enterpriseId == null || enterpriseId <= 0) {
            throw new IllegalArgumentException("历史人员关联匹配必须指定登录企业");
        }
        Map<String, List<Long>> factories = index(factoryMapper.selectList(Wrappers.<Factory>lambdaQuery()
                .eq(Factory::getEnterpriseId, enterpriseId)
                .select(Factory::getId, Factory::getFactoryName)), Factory::getFactoryName, Factory::getId);
        Map<String, List<Long>> channels = index(channelMapper.selectList(Wrappers.<EmployeeChannel>lambdaQuery()
                .eq(EmployeeChannel::getEnterpriseId, enterpriseId)
                .select(EmployeeChannel::getId, EmployeeChannel::getChannelName)),
                EmployeeChannel::getChannelName, EmployeeChannel::getId);
        Map<String, List<Long>> accounts = index(accountMapper.selectList(Wrappers.<Account>lambdaQuery()
                .eq(Account::getEnterpriseId, enterpriseId)
                .select(Account::getId, Account::getName)), Account::getName, Account::getId);
        List<ChannelUser> users = new ArrayList<>();
        List<ChannelUserHistoryExcelErrorRow> failures = new ArrayList<>();
        for (ChannelUserHistoryExcelRow row : rows) {
            List<String> reasons = new ArrayList<>();
            Long factoryId = match(factories, row.getFactoryName(), "所属工厂", reasons);
            Long channelId = match(channels, row.getChannelName(), "所属渠道", reasons);
            Long creatorId = match(accounts, row.getCreateUserName(), "录入人", reasons);
            ChannelUser user = null;
            try {
                user = converter.convert(row);
            } catch (BaseServiceException exception) {
                reasons.add(exception.getMessage());
            }
            if (!reasons.isEmpty()) {
                failures.add(new ChannelUserHistoryExcelErrorRow(row, String.join("；", reasons)));
            } else {
                user.setEnterpriseId(enterpriseId);
                user.setFactoryId(factoryId);
                user.setChannelId(channelId);
                // 人员的历史录入账号来自 O 列，与导入任务的当前操作账号分开。
                user.setCreateBy(creatorId);
                users.add(user);
            }
        }
        return new PreparationResult(users, failures);
    }

    /** 按去除首尾空格后的名称分组，保留全部同名 ID 以识别歧义。 */
    private <T> Map<String, List<Long>> index(List<T> items, Function<T, String> name, Function<T, Long> id) {
        return items.stream().filter(item -> name.apply(item) != null)
                .collect(Collectors.groupingBy(item -> name.apply(item).trim(),
                        Collectors.mapping(id, Collectors.toList())));
    }

    /** 精确匹配唯一名称，空白、找不到和重名分别生成中文行错误。 */
    private Long match(Map<String, List<Long>> index, String name, String field, List<String> reasons) {
        String normalized = name == null ? "" : name.trim();
        if (normalized.isEmpty()) {
            reasons.add(field + "不能为空");
            return null;
        }
        List<Long> ids = index.getOrDefault(normalized, List.of());
        if (ids.isEmpty()) {
            reasons.add(field + "【" + normalized + "】在当前企业内找不到");
        } else if (ids.size() > 1) {
            reasons.add(field + "【" + normalized + "】在当前企业内匹配多个，无法确定");
        } else {
            return ids.get(0);
        }
        return null;
    }

    /** 可供历史入库流程使用的有效人员及十八列失败明细。 */
    public record PreparationResult(List<ChannelUser> users, List<ChannelUserHistoryExcelErrorRow> failures) {
    }
}
