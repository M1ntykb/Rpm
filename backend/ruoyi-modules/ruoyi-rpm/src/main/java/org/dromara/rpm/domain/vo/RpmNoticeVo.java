package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmNotice;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * RPM 公告视图
 */
@Data
@AutoMapper(target = RpmNotice.class)
public class RpmNoticeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long noticeId;

    private String title;

    private String content;

    private String noticeType;

    private String status;

    private Date publishTime;

    private Long publisherUserId;

    private String remark;

    private Date createTime;

    private List<Long> deptIds;
}
