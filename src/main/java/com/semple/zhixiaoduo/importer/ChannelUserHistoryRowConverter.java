package com.semple.zhixiaoduo.importer;

import cn.hutool.json.JSONUtil;
import com.semple.zhixiaoduo.bean.ChannelUser;
import com.semple.zhixiaoduo.enums.ExceptionEnum;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelRow;
import com.semple.zhixiaoduo.utils.ChannelUserFieldValidator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.Date;
import java.util.List;

/** 历史人员基础字段转换；不负责关联匹配、审计账号或数据库写入。 */
public class ChannelUserHistoryRowConverter {
    private final ChannelUserFieldValidator validator = new ChannelUserFieldValidator();
    private static final DateTimeFormatter DATE_TIME = new DateTimeFormatterBuilder()
            .appendPattern("uuuu-M-d")
            .optionalStart().appendLiteral(' ').appendPattern("H:m")
            .optionalStart().appendPattern(":s").optionalEnd().optionalEnd()
            .parseDefaulting(ChronoField.HOUR_OF_DAY, 0)
            .parseDefaulting(ChronoField.MINUTE_OF_HOUR, 0)
            .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
            .toFormatter().withResolverStyle(ResolverStyle.STRICT);

    /** 校验并转换已定义的基础字段，保留原始行供失败文件使用。 */
    public ChannelUser convert(ChannelUserHistoryExcelRow row) {
        ChannelUser user = new ChannelUser();
        user.setUserName(validator.normalizeRequiredText(row.getUserName(), "人员姓名"));
        validator.normalizeRequiredText(row.getFactoryName(), "所属工厂");
        user.setContactPhone(validator.normalizeMainlandMobile(row.getContactPhone(), "联系方式"));
        user.setIdCardNo(validator.normalizeMainlandIdCard(row.getIdCardNo()));
        String status = validator.normalizeRequiredText(row.getEmployeeStatus(), "人员状态");
        if (!"在职".equals(status)) {
            throw invalid("人员状态仅支持在职");
        }
        user.setEmployeeStatus(7);
        user.setPolicyType(mapType(row.getPolicyName(), "长线", "短线", "人员政策类型", false));
        user.setUserPolicyDetail(validator.normalizeOptionalText(row.getUserPolicyDetail()));
        user.setChannelPolicyDetail(validator.normalizeOptionalText(row.getChannelPolicyDetail()));
        user.setTransportType(mapType(row.getTransportType(), "大巴", "自驾", "交通方式", true));
        String cost = validator.normalizeOptionalText(row.getTransportCost());
        if (user.getTransportType() == 2) {
            if (cost != null) {
                throw invalid("自驾的交通费用必须为空");
            }
            user.setTransportCost(null);
        } else {
            try {
                BigDecimal amount = cost == null ? null : new BigDecimal(cost);
                user.setTransportCost(validator.validateMoney(amount, "交通费用", true).setScale(2));
            } catch (NumberFormatException exception) {
                throw invalid("交通费用格式非法");
            }
        }
        user.setContractSignedTime(parseDateTime(row.getContractSignedTime(), "合同签署时间"));
        LocalDateTime employment = parseDateTime(row.getEmploymentDate(), "入职时间");
        user.setEmploymentDate(employment == null ? null : employment.toLocalDate());
        LocalDateTime created = parseDateTime(row.getCreateTime(), "录入时间");
        user.setCreateTime(created == null ? null : Date.from(created.atZone(ZoneId.of("Asia/Shanghai")).toInstant()));
        user.setIdCardFrontUrl(validator.normalizeOptionalText(row.getIdCardFrontUrl()));
        user.setIdCardBackUrl(validator.normalizeOptionalText(row.getIdCardBackUrl()));
        String contractUrl = validator.normalizeOptionalText(row.getContractFileUrls());
        user.setContractFileUrls(contractUrl == null ? null : JSONUtil.toJsonStr(List.of(contractUrl)));
        return user;
    }

    /** 将历史模板的两个中文选项映射为 1/2，可选项为空时返回 null。 */
    private Integer mapType(String value, String first, String second, String field, boolean required) {
        String text = required ? validator.normalizeRequiredText(value, field) : validator.normalizeOptionalText(value);
        if (text == null) {
            return null;
        }
        if (first.equals(text)) {
            return 1;
        }
        if (second.equals(text)) {
            return 2;
        }
        throw invalid(field + "仅支持" + first + "或" + second);
    }

    /** 严格解析斜杠或横线日期及可选时间，拒绝不存在的日期。 */
    private LocalDateTime parseDateTime(String value, String field) {
        String text = validator.normalizeOptionalText(value);
        if (text == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.replace('/', '-'), DATE_TIME);
        } catch (java.time.format.DateTimeParseException exception) {
            throw invalid(field + "格式非法");
        }
    }

    /** 生成与现有人员校验一致的中文字段错误。 */
    private BaseServiceException invalid(String message) {
        return new BaseServiceException(ExceptionEnum.PARAM_ERROR.getCode(), message);
    }
}
